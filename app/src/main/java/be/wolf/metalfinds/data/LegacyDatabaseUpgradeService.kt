package be.wolf.metalfinds.data

import android.content.Context
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object LegacyDatabaseUpgradeService {
    private const val DB_NAME = "metal-finds.db"
    private const val RESTORE_GUIDE_ENTRY_NAME = "RESTORE.txt"

    data class LegacyUpgradeSummary(
        val relativeFindPhotoCount: Int,
        val relativeFindImageCount: Int,
        val relativeSourceImageCount: Int,
        val relativeZonePreviewCount: Int
    ) {
        val totalCount: Int = relativeFindPhotoCount + relativeFindImageCount + relativeSourceImageCount + relativeZonePreviewCount
    }

    data class LegacyAssetIssue(
        val scope: String,
        val ownerId: String,
        val rawReference: String,
        val reason: String,
        val detail: String,
        val action: String
    ) {
        fun toUserMessage(): String = "$scope $ownerId: $reason ($action) — $detail"
    }

    data class LegacyUpgradeResult(
        val backupFile: File,
        val before: LegacyUpgradeSummary,
        val after: LegacyUpgradeSummary?,
        val issues: List<LegacyAssetIssue> = emptyList(),
        val reportFile: File? = null,
        val prunedRowCount: Int = 0,
        val clearedReferenceCount: Int = 0
    ) {
        val resolvedCount: Int = before.totalCount - (after?.totalCount ?: 0)
        val unresolvedCount: Int = after?.totalCount ?: 0
    }

    suspend fun detect(db: AppDb): LegacyUpgradeSummary? {
        val finds = db.findDao().getAll()
        val images = db.findImageDao().getAll()
        val zones = db.zoneDao().getAll()

        val summary = LegacyUpgradeSummary(
            relativeFindPhotoCount = finds.count { isLegacyRelativePath(it.photoUri) },
            relativeFindImageCount = images.count { isLegacyRelativePath(it.imageUri) },
            relativeSourceImageCount = images.count { isLegacyRelativePath(it.sourceImageUri) },
            relativeZonePreviewCount = zones.count { isLegacyRelativePath(it.previewImagePath) }
        )
        return summary.takeIf { it.totalCount > 0 }
    }

    suspend fun backupThenUpgrade(context: Context, db: AppDb): LegacyUpgradeResult {
        val before = detect(db) ?: LegacyUpgradeSummary(0, 0, 0, 0)
        val backupFile = createDatabaseBackup(context, db)
        val migrationSummary = ImageStorageMigrationService.migrateLegacyRowsOrPrune(context, db)

        val zoneDao = db.zoneDao()
        val now = System.currentTimeMillis()
        val zoneIssues = mutableListOf<LegacyAssetIssue>()
        var clearedZoneRefs = 0
        zoneDao.getAll().forEach { zone ->
            if (isLegacyRelativePath(zone.previewImagePath)) {
                val resolvedPath = ImageStorageService.resolveLegacyLocalFile(context, zone.previewImagePath)?.absolutePath
                    ?.takeIf { File(it).exists() }
                if (resolvedPath != null) {
                    zoneDao.upsert(zone.copy(previewImagePath = resolvedPath, updatedAt = now))
                } else {
                    val failure = ImageStorageService.legacyAssetAccessFailure(context, zone.previewImagePath)
                    zoneDao.upsert(zone.copy(previewImagePath = null, updatedAt = now))
                    clearedZoneRefs += 1
                    zoneIssues += LegacyAssetIssue(
                        scope = "zone_preview",
                        ownerId = zone.id,
                        rawReference = zone.previewImagePath.orEmpty(),
                        reason = failure.reason,
                        detail = failure.detail,
                        action = "cleared preview reference"
                    )
                }
            }
        }
        val allIssues = migrationSummary.issues + zoneIssues
        return LegacyUpgradeResult(
            backupFile = backupFile,
            before = before,
            after = detect(db),
            issues = allIssues,
            reportFile = writeUpgradeReport(context, backupFile, before, allIssues),
            prunedRowCount = migrationSummary.prunedRowCount,
            clearedReferenceCount = migrationSummary.clearedReferenceCount + clearedZoneRefs
        )
    }

    internal fun isLegacyRelativePath(raw: String?): Boolean {
        val value = raw?.trim()?.takeIf { it.isNotBlank() } ?: return false
        if (ImageStorageService.isStorageReference(value)) return false
        if ("://" in value) return false
        if (value.startsWith("/")) return false
        return !File(value).isAbsolute
    }

    internal fun createDatabaseBackup(context: Context, db: AppDb): File {
        val dbFile = context.getDatabasePath(DB_NAME)
        require(dbFile.exists()) { "Database not found" }

        val backupDir = File(context.filesDir, "legacy-upgrade-backups").apply { mkdirs() }
        val timestamp = System.currentTimeMillis()
        val archiveFile = File(backupDir, "${DB_NAME.removeSuffix(".db")}-pre-legacy-upgrade-$timestamp.zip")
        val snapshotFile = File(backupDir, "${DB_NAME.removeSuffix(".db")}-pre-legacy-upgrade-$timestamp.db")
        if (snapshotFile.exists()) snapshotFile.delete()
        if (archiveFile.exists()) archiveFile.delete()

        exportConsistentDatabaseSnapshot(db, snapshotFile)
        try {
            ZipOutputStream(archiveFile.outputStream().buffered()).use { zip ->
                zip.putNextEntry(ZipEntry(DB_NAME))
                snapshotFile.inputStream().buffered().use { input -> input.copyTo(zip) }
                zip.closeEntry()

                zip.putNextEntry(ZipEntry(RESTORE_GUIDE_ENTRY_NAME))
                zip.write(buildRestoreInstructions().toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        } finally {
            snapshotFile.delete()
        }
        return archiveFile
    }

    private fun exportConsistentDatabaseSnapshot(db: AppDb, outputFile: File) {
        val database = db.openHelper.writableDatabase
        database.query("PRAGMA wal_checkpoint(FULL)").use { }
        database.execSQL("VACUUM INTO '${escapeSqlStringLiteral(outputFile.absolutePath)}'")
    }

    internal fun buildRestoreInstructions(): String = """
        Vestigia legacy-upgrade recovery snapshot
        ========================================

        This archive contains a consistent SQLite snapshot of ${DB_NAME} taken immediately before the legacy media-path upgrade.

        If you ever need to roll back manually:
        1. Force close Vestigia on the device.
        2. Extract ${DB_NAME} from this ZIP archive.
        3. Replace the app database at the device path for ${DB_NAME} while the app remains closed.
        4. Reopen Vestigia.

        This is a local emergency rollback snapshot for the database state only. It is not the normal in-app import/export backup ZIP.
    """.trimIndent()

    internal fun escapeSqlStringLiteral(value: String): String = value.replace("'", "''")

    internal fun buildUpgradeReport(
        backupFile: File,
        before: LegacyUpgradeSummary,
        issues: List<LegacyAssetIssue>
    ): String = buildString {
        appendLine("Vestigia legacy media-path upgrade report")
        appendLine("=======================================")
        appendLine()
        appendLine("Recovery ZIP: ${backupFile.absolutePath}")
        appendLine("Legacy refs detected before upgrade: ${before.totalCount}")
        appendLine("- Primary photos: ${before.relativeFindPhotoCount}")
        appendLine("- Image rows: ${before.relativeFindImageCount}")
        appendLine("- Source images: ${before.relativeSourceImageCount}")
        appendLine("- Zone previews: ${before.relativeZonePreviewCount}")
        appendLine()
        appendLine("Issues (${issues.size}):")
        if (issues.isEmpty()) {
            appendLine("- None")
        } else {
            issues.forEachIndexed { index, issue ->
                appendLine("${index + 1}. ${issue.toUserMessage()}")
                appendLine("   raw reference: ${issue.rawReference}")
            }
        }
    }

    internal fun writeUpgradeReport(
        context: Context,
        backupFile: File,
        before: LegacyUpgradeSummary,
        issues: List<LegacyAssetIssue>
    ): File? = runCatching {
        writeUpgradeReport(
            reportDir = File(context.filesDir, "legacy-upgrade-reports"),
            backupFile = backupFile,
            before = before,
            issues = issues
        )
    }.getOrNull()

    internal fun writeUpgradeReport(
        reportDir: File,
        backupFile: File,
        before: LegacyUpgradeSummary,
        issues: List<LegacyAssetIssue>
    ): File {
        if (!reportDir.exists()) {
            check(reportDir.mkdirs()) { "Could not create legacy upgrade report dir: ${reportDir.absolutePath}" }
        }
        check(reportDir.isDirectory) { "Legacy upgrade report dir is not a directory: ${reportDir.absolutePath}" }

        val reportFile = File(reportDir, "legacy-upgrade-${System.currentTimeMillis()}.txt")
        reportFile.writeText(buildUpgradeReport(backupFile, before, issues))
        return reportFile
    }
}
