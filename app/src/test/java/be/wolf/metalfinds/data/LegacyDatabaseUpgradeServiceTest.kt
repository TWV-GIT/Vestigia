package be.wolf.metalfinds.data

import java.io.File
import kotlin.io.path.createTempDirectory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LegacyDatabaseUpgradeServiceTest {

    @Test
    fun `upgrade report includes every issue without truncation`() {
        val before = LegacyDatabaseUpgradeService.LegacyUpgradeSummary(
            relativeFindPhotoCount = 1,
            relativeFindImageCount = 1,
            relativeSourceImageCount = 1,
            relativeZonePreviewCount = 1
        )
        val issues = listOf(
            LegacyDatabaseUpgradeService.LegacyAssetIssue("find_image", "img-1", "a.jpg", "missing", "Missing local file A", "pruned image row when no usable display asset remained"),
            LegacyDatabaseUpgradeService.LegacyAssetIssue("find_photo", "find-1", "b.jpg", "missing", "Missing local file B", "cleared primary photo reference"),
            LegacyDatabaseUpgradeService.LegacyAssetIssue("zone_preview", "zone-1", "c.jpg", "missing", "Missing local file C", "cleared preview reference"),
            LegacyDatabaseUpgradeService.LegacyAssetIssue("find_image_source", "img-2", "d.jpg", "missing", "Missing local file D", "cleared stale source reference")
        )

        val report = LegacyDatabaseUpgradeService.buildUpgradeReport(
            backupFile = java.io.File("/tmp/legacy.zip"),
            before = before,
            issues = issues
        )

        assertTrue(report.contains("Issues (4):"))
        issues.forEachIndexed { index, issue ->
            assertTrue(report.contains("${index + 1}. ${issue.toUserMessage()}"))
            assertTrue(report.contains("raw reference: ${issue.rawReference}"))
        }
    }

    @Test
    fun `legacy relative path detection only flags plain relative file values`() {
        assertTrue(LegacyDatabaseUpgradeService.isLegacyRelativePath("find-imports/photo.jpg"))
        assertTrue(LegacyDatabaseUpgradeService.isLegacyRelativePath("zone-previews/zone-1.png"))

        assertFalse(LegacyDatabaseUpgradeService.isLegacyRelativePath("/data/user/0/app/files/find-imports/photo.jpg"))
        assertFalse(LegacyDatabaseUpgradeService.isLegacyRelativePath("file:///data/user/0/app/files/find-imports/photo.jpg"))
        assertFalse(LegacyDatabaseUpgradeService.isLegacyRelativePath("content://media/external/images/media/1"))
        assertFalse(LegacyDatabaseUpgradeService.isLegacyRelativePath("storage://internal/display/photo.jpg"))
        assertFalse(LegacyDatabaseUpgradeService.isLegacyRelativePath(null))
    }

    @Test
    fun `sql literal escaping doubles single quotes for vacuum into paths`() {
        assertEquals(
            "/tmp/metal''finds/snapshot.db",
            LegacyDatabaseUpgradeService.escapeSqlStringLiteral("/tmp/metal'finds/snapshot.db")
        )
    }

    @Test
    fun `restore instructions describe sqlite snapshot rollback archive`() {
        val instructions = LegacyDatabaseUpgradeService.buildRestoreInstructions()

        assertTrue(instructions.contains("consistent SQLite snapshot"))
        assertTrue(instructions.contains("Extract metal-finds.db from this ZIP archive"))
        assertTrue(instructions.contains("not the normal in-app import/export backup ZIP"))
    }

    @Test
    fun `legacy asset issue user message keeps scope owner action and detail`() {
        val issue = LegacyDatabaseUpgradeService.LegacyAssetIssue(
            scope = "find_photo",
            ownerId = "find-42",
            rawReference = "find-imports/missing.jpg",
            reason = "missing",
            detail = "Missing local file /tmp/find-imports/missing.jpg",
            action = "cleared primary photo reference"
        )

        val message = issue.toUserMessage()

        assertTrue(message.contains("find_photo find-42"))
        assertTrue(message.contains("missing"))
        assertTrue(message.contains("cleared primary photo reference"))
        assertTrue(message.contains("Missing local file"))
    }

    @Test
    fun `legacy upgrade result tracks pruned cleared and unresolved counts`() {
        val before = LegacyDatabaseUpgradeService.LegacyUpgradeSummary(
            relativeFindPhotoCount = 2,
            relativeFindImageCount = 1,
            relativeSourceImageCount = 1,
            relativeZonePreviewCount = 1
        )
        val after = before.copy(
            relativeFindPhotoCount = 0,
            relativeFindImageCount = 0,
            relativeSourceImageCount = 0,
            relativeZonePreviewCount = 0
        )

        val result = LegacyDatabaseUpgradeService.LegacyUpgradeResult(
            backupFile = java.io.File("/tmp/legacy.zip"),
            before = before,
            after = after,
            issues = listOf(
                LegacyDatabaseUpgradeService.LegacyAssetIssue(
                    scope = "find_image",
                    ownerId = "img-1",
                    rawReference = "find-imports/missing.jpg",
                    reason = "missing",
                    detail = "Missing local file",
                    action = "pruned image row when no usable display asset remained"
                )
            ),
            prunedRowCount = 1,
            clearedReferenceCount = 2
        )

        assertEquals(5, before.totalCount)
        assertEquals(5, result.resolvedCount)
        assertEquals(0, result.unresolvedCount)
        assertEquals(1, result.prunedRowCount)
        assertEquals(2, result.clearedReferenceCount)
        assertEquals(1, result.issues.size)
    }

    @Test
    fun `write upgrade report persists file when directory is writable`() {
        val tempRoot = createTempDirectory("legacy-upgrade-report-").toFile()
        val reportDir = File(tempRoot, "reports")
        val before = LegacyDatabaseUpgradeService.LegacyUpgradeSummary(1, 0, 0, 0)

        try {
            val reportFile = LegacyDatabaseUpgradeService.writeUpgradeReport(
                reportDir = reportDir,
                backupFile = File(tempRoot, "legacy.zip"),
                before = before,
                issues = emptyList()
            )

            assertNotNull(reportFile)
            assertTrue(reportFile.exists())
            assertTrue(reportFile.readText().contains("Legacy refs detected before upgrade: 1"))
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `write upgrade report returns null when persistence fails`() {
        val tempRoot = createTempDirectory("legacy-upgrade-report-").toFile()
        val blockingFile = File(tempRoot, "not-a-directory").apply { writeText("blocking file") }
        val before = LegacyDatabaseUpgradeService.LegacyUpgradeSummary(1, 0, 0, 0)

        val reportFile = runCatching {
            LegacyDatabaseUpgradeService.writeUpgradeReport(
                reportDir = blockingFile,
                backupFile = File(tempRoot, "legacy.zip"),
                before = before,
                issues = emptyList()
            )
        }.getOrNull()

        try {
            assertNull(reportFile)
        } finally {
            tempRoot.deleteRecursively()
        }
    }
}
