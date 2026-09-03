package be.wolf.metalfinds.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import java.io.File

object MediaMaintenanceService {
    data class MaintenanceReport(
        val missingFindPhotoRefs: List<String>,
        val missingImageFileRefs: List<String>,
        val orphanedImageRows: List<FindImageEntity>,
        val orphanedManagedFiles: List<String>,
        val orphanedManagedFilesInPreviousRoots: List<String>,
        val previousManagedRootCount: Int,
        val legacyFindPhotoRefs: List<String>,
        val legacyImageFileRefs: List<String>,
        val legacySourceImageRefs: List<String>,
        val legacyZonePreviewRefs: Int,
        val staleSourceImageRefs: List<String>
    ) {
        val missingReferencedFileCount: Int = missingFindPhotoRefs.size + missingImageFileRefs.size
        val legacyReferenceCount: Int = legacyFindPhotoRefs.size + legacyImageFileRefs.size + legacySourceImageRefs.size + legacyZonePreviewRefs
        val hasCleanupActions: Boolean = orphanedImageRows.isNotEmpty() || orphanedManagedFiles.isNotEmpty() || staleSourceImageRefs.isNotEmpty() || legacyReferenceCount > 0
    }

    data class CleanupSummary(
        val deletedImageRows: Int,
        val deletedManagedFiles: Int,
        val clearedSourceImageRefs: Int,
        val legacyUpgradeResult: LegacyDatabaseUpgradeService.LegacyUpgradeResult?
    ) {
        val normalizedLegacyRefs: Boolean = legacyUpgradeResult != null
    }

    internal data class CleanupPlan(
        val orphanedImageRows: List<FindImageEntity>,
        val orphanedManagedFiles: List<String>,
        val staleSourceImageIds: Set<String>,
        val shouldRunLegacyUpgrade: Boolean
    )

    suspend fun scan(context: Context, db: AppDb): MaintenanceReport {
        val finds = db.findDao().getAll()
        val images = db.findImageDao().getAll()
        val zones = db.zoneDao().getAll()
        return analyze(
            finds = finds,
            images = images,
            legacyZonePreviewRefs = zones.count { LegacyDatabaseUpgradeService.isLegacyRelativePath(it.previewImagePath) },
            fileExists = { raw -> ImageStorageService.openInputStream(context, raw)?.use { true } == true },
            managedFiles = { listManagedStorageReferences(context) },
            currentRootId = { ImageStoragePreferences.getCurrentRootId(context) },
            previousManagedRootCount = {
                val currentPhysicalRootKey = rootPhysicalKey(context, ImageStoragePreferences.getCurrentRootId(context))
                ImageStoragePreferences.getRoots(context)
                    .mapNotNull { root -> rootPhysicalKey(context, root.id) }
                    .distinct()
                    .count { it != currentPhysicalRootKey }
            },
            normalizeManagedReference = { raw -> normalizeManagedReference(context, raw) },
            managedIdentity = { raw -> canonicalManagedIdentity(context, raw) }
        )
    }

    suspend fun cleanup(context: Context, db: AppDb, report: MaintenanceReport): CleanupSummary = cleanup(
        db = db,
        report = report,
        scanReport = { scan(context, it) },
        deleteManagedFile = { raw -> ImageStorageService.delete(context, raw) },
        runLegacyUpgrade = { database -> LegacyDatabaseUpgradeService.backupThenUpgrade(context, database) },
        nowMs = { System.currentTimeMillis() }
    )

    internal suspend fun cleanup(
        db: AppDb,
        report: MaintenanceReport,
        scanReport: suspend (AppDb) -> MaintenanceReport,
        deleteManagedFile: (String) -> Unit,
        runLegacyUpgrade: suspend (AppDb) -> LegacyDatabaseUpgradeService.LegacyUpgradeResult,
        nowMs: () -> Long
    ): CleanupSummary {
        val imageDao = db.findImageDao()
        val currentReport = scanReport(db)
        val plan = buildCleanupPlan(approvedReport = report, currentReport = currentReport)
        var deletedFiles = 0
        var clearedSourceRefs = 0

        plan.orphanedImageRows.forEach { imageDao.deleteById(it.id) }

        plan.orphanedManagedFiles.forEach { raw ->
            runCatching {
                deleteManagedFile(raw)
                deletedFiles += 1
            }
        }

        if (plan.staleSourceImageIds.isNotEmpty()) {
            val staleRows = imageDao.getAll().filter { it.id in plan.staleSourceImageIds }
            val now = nowMs()
            staleRows.forEach { row ->
                imageDao.upsert(row.copy(sourceImageUri = null, updatedAt = now))
                clearedSourceRefs += 1
            }
        }

        val legacyUpgradeResult = if (plan.shouldRunLegacyUpgrade) {
            runLegacyUpgrade(db)
        } else {
            null
        }

        return CleanupSummary(
            deletedImageRows = plan.orphanedImageRows.size,
            deletedManagedFiles = deletedFiles,
            clearedSourceImageRefs = clearedSourceRefs,
            legacyUpgradeResult = legacyUpgradeResult
        )
    }

    internal fun analyze(
        finds: List<FindEntity>,
        images: List<FindImageEntity>,
        legacyZonePreviewRefs: Int = 0,
        fileExists: (String?) -> Boolean,
        managedFiles: () -> List<String>,
        currentRootId: () -> String = { ImageStorageService.INTERNAL_ROOT_ID },
        previousManagedRootCount: () -> Int = { 0 },
        normalizeManagedReference: (String?) -> String? = ::normalizeManagedReference,
        managedIdentity: (String?) -> String? = normalizeManagedReference
    ): MaintenanceReport {
        val findIds = finds.map { it.id }.toSet()
        val missingFindPhotoRefs = finds
            .filter { !it.photoUri.isNullOrBlank() }
            .filterNot { fileExists(it.photoUri) }
            .map { it.id }

        val missingImageFileRefs = images
            .filterNot { fileExists(it.imageUri) }
            .map { it.id }

        val orphanedImageRows = images.filter { it.findId !in findIds }

        val legacyFindPhotoRefs = finds
            .filter { LegacyDatabaseUpgradeService.isLegacyRelativePath(it.photoUri) }
            .map { it.id }

        val legacyImageFileRefs = images
            .filter { LegacyDatabaseUpgradeService.isLegacyRelativePath(it.imageUri) }
            .map { it.id }

        val legacySourceImageRefs = images
            .filter { LegacyDatabaseUpgradeService.isLegacyRelativePath(it.sourceImageUri) }
            .map { it.id }

        val staleSourceImageRefs = images
            .filter { !it.sourceImageUri.isNullOrBlank() }
            .filterNot { fileExists(it.sourceImageUri) }
            .map { it.id }

        val referencedManagedFiles = buildSet {
            finds.mapNotNullTo(this) { managedIdentity(it.photoUri) }
            images.mapNotNullTo(this) { managedIdentity(it.imageUri) }
            images.mapNotNullTo(this) { managedIdentity(it.sourceImageUri) }
        }

        val currentRoot = currentRootId()
        val orphanedManagedFiles = managedFiles()
            .distinctBy { managedIdentity(it) ?: it }
            .filterNot { managedIdentity(it) in referencedManagedFiles }
        val orphanedManagedFilesInPreviousRoots = orphanedManagedFiles.filter { raw ->
            ImageStorageService.parseStorageReference(raw)?.rootId?.let { it != currentRoot } == true
        }

        return MaintenanceReport(
            missingFindPhotoRefs = missingFindPhotoRefs,
            missingImageFileRefs = missingImageFileRefs,
            orphanedImageRows = orphanedImageRows,
            orphanedManagedFiles = orphanedManagedFiles.sorted(),
            orphanedManagedFilesInPreviousRoots = orphanedManagedFilesInPreviousRoots.sorted(),
            previousManagedRootCount = previousManagedRootCount(),
            legacyFindPhotoRefs = legacyFindPhotoRefs,
            legacyImageFileRefs = legacyImageFileRefs,
            legacySourceImageRefs = legacySourceImageRefs,
            legacyZonePreviewRefs = legacyZonePreviewRefs,
            staleSourceImageRefs = staleSourceImageRefs
        )
    }

    internal fun buildCleanupPlan(
        approvedReport: MaintenanceReport,
        currentReport: MaintenanceReport
    ): CleanupPlan {
        val approvedOrphanIds = approvedReport.orphanedImageRows.map { it.id }.toSet()
        val approvedOrphanFiles = approvedReport.orphanedManagedFiles.toSet()
        val approvedStaleSourceIds = approvedReport.staleSourceImageRefs.toSet()
        val approvedLegacyIds = (
            approvedReport.legacyFindPhotoRefs +
                approvedReport.legacyImageFileRefs +
                approvedReport.legacySourceImageRefs
            ).toSet()
        val currentLegacyIds = (
            currentReport.legacyFindPhotoRefs +
                currentReport.legacyImageFileRefs +
                currentReport.legacySourceImageRefs
            ).toSet()

        return CleanupPlan(
            orphanedImageRows = currentReport.orphanedImageRows.filter { it.id in approvedOrphanIds },
            orphanedManagedFiles = currentReport.orphanedManagedFiles.filter { it in approvedOrphanFiles },
            staleSourceImageIds = currentReport.staleSourceImageRefs.filter { it in approvedStaleSourceIds }.toSet(),
            shouldRunLegacyUpgrade = approvedLegacyIds.intersect(currentLegacyIds).isNotEmpty() || (approvedReport.legacyZonePreviewRefs > 0 && currentReport.legacyZonePreviewRefs > 0)
        )
    }

    private fun normalizeManagedReference(raw: String?): String? {
        val parsed = ImageStorageService.parseStorageReference(raw) ?: return null
        return ImageStorageService.createStorageReference(parsed.rootId, parsed.relativePath)
    }

    private fun normalizeManagedReference(context: Context, raw: String?): String? {
        val parsed = ImageStorageService.parseStorageReferenceCompat(context, raw) ?: return null
        return ImageStorageService.createStorageReference(parsed.rootId, parsed.relativePath)
    }

    private fun canonicalManagedIdentity(context: Context, raw: String?): String? {
        val parsed = ImageStorageService.parseStorageReferenceCompat(context, raw) ?: return null
        rootPhysicalKey(context, parsed.rootId)?.let { return "$it/${parsed.relativePath}" }

        val matchingPhysicalRoots = ImageStoragePreferences.getRoots(context)
            .filter { root -> ImageStorageService.hasRelativePath(context, root.id, parsed.relativePath) }
            .mapNotNull { root -> rootPhysicalKey(context, root.id) }
            .distinct()

        return when (matchingPhysicalRoots.size) {
            1 -> "${matchingPhysicalRoots.single()}/${parsed.relativePath}"
            else -> ImageStorageService.createStorageReference(parsed.rootId, parsed.relativePath)
        }
    }

    private fun listManagedStorageReferences(context: Context): List<String> {
        val rootsByPhysicalKey = ImageStoragePreferences.getRoots(context)
            .groupBy { root -> rootPhysicalKey(context, root.id) ?: "id://${root.id}" }
            .mapValues { (_, roots) -> roots.last() }
            .values

        return rootsByPhysicalKey.flatMap { root ->
            if (root.id == ImageStorageService.INTERNAL_ROOT_ID || root.treeUri.isNullOrBlank()) {
                val baseDir = File(context.filesDir, "find-images")
                if (!baseDir.exists()) {
                    emptyList()
                } else {
                    baseDir.walkTopDown()
                        .filter { it.isFile }
                        .mapNotNull { file ->
                            val relative = file.relativeTo(baseDir).invariantSeparatorsPath.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                            ImageStorageService.createStorageReference(root.id, relative)
                        }
                        .toList()
                }
            } else {
                DocumentFile.fromTreeUri(context, Uri.parse(root.treeUri))
                    ?.let { rootDoc -> collectDocumentFiles(context, root.id, rootDoc, prefix = "") }
                    .orEmpty()
            }
        }
    }

    private fun rootPhysicalKey(context: Context, rootId: String): String? {
        val root = ImageStoragePreferences.getRootById(context, rootId) ?: return null
        if (root.id == ImageStorageService.INTERNAL_ROOT_ID || root.treeUri.isNullOrBlank()) {
            return "internal://find-images"
        }
        val treeUri = Uri.parse(root.treeUri)
        val documentId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: runCatching { DocumentsContract.getDocumentId(treeUri) }.getOrNull()
        return when {
            !documentId.isNullOrBlank() -> "tree://${treeUri.authority}/${documentId.trim('/')}"
            else -> "tree://${treeUri.authority}/${treeUri.path.orEmpty().trim('/')}"
        }
    }

    private fun collectDocumentFiles(
        context: Context,
        rootId: String,
        directory: DocumentFile,
        prefix: String
    ): List<String> {
        val children = runCatching { directory.listFiles().toList() }.getOrDefault(emptyList())
        return children.flatMap { child ->
            val name = child.name?.trim('/').orEmpty()
            if (name.isBlank()) {
                emptyList()
            } else {
                val relativePath = listOf(prefix, name).filter { it.isNotBlank() }.joinToString("/")
                when {
                    child.isDirectory -> collectDocumentFiles(context, rootId, child, relativePath)
                    child.isFile -> listOf(ImageStorageService.createStorageReference(rootId, relativePath))
                    else -> emptyList()
                }
            }
        }
    }
}
