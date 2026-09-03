package be.wolf.metalfinds.data

import androidx.room.InvalidationTracker
import androidx.sqlite.db.SupportSQLiteOpenHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MediaMaintenanceServiceTest {

    @Test
    fun `analyze reports missing refs orphan rows orphan files and legacy refs`() {
        val finds = listOf(
            sampleFind(id = "find-1", photoUri = "storage://internal/display/ok.jpg"),
            sampleFind(id = "find-2", photoUri = "legacy/photo.jpg")
        )
        val images = listOf(
            sampleImage(id = "img-1", findId = "find-1", imageUri = "storage://internal/display/ok.jpg", sourceImageUri = "storage://internal/originals/source-ok.jpg"),
            sampleImage(id = "img-2", findId = "missing-find", imageUri = "storage://internal/display/missing.jpg", sourceImageUri = "storage://internal/originals/source-missing.jpg"),
            sampleImage(id = "img-3", findId = "find-1", imageUri = "legacy/display.jpg", sourceImageUri = "legacy/source.jpg")
        )

        val existing = setOf(
            "storage://internal/display/ok.jpg",
            "storage://internal/originals/source-ok.jpg",
            "legacy/display.jpg"
        )
        val managedFiles = listOf(
            "storage://internal/display/ok.jpg",
            "storage://internal/originals/source-ok.jpg",
            "storage://internal/display/orphan.jpg"
        )

        val report = MediaMaintenanceService.analyze(
            finds = finds,
            images = images,
            fileExists = { it in existing },
            managedFiles = { managedFiles },
            currentRootId = { "internal" },
            previousManagedRootCount = { 0 }
        )

        assertEquals(listOf("find-2"), report.missingFindPhotoRefs)
        assertEquals(listOf("img-2"), report.missingImageFileRefs)
        assertEquals(listOf("img-2"), report.orphanedImageRows.map { it.id })
        assertEquals(listOf("storage://internal/display/orphan.jpg"), report.orphanedManagedFiles)
        assertTrue(report.orphanedManagedFilesInPreviousRoots.isEmpty())
        assertEquals(0, report.previousManagedRootCount)
        assertEquals(listOf("find-2"), report.legacyFindPhotoRefs)
        assertEquals(listOf("img-3"), report.legacyImageFileRefs)
        assertEquals(listOf("img-3"), report.legacySourceImageRefs)
        assertEquals(listOf("img-2", "img-3"), report.staleSourceImageRefs)
        assertTrue(report.hasCleanupActions)
    }

    @Test
    fun `cleanup plan only applies actions still present at execution time`() {
        val approvedReport = MediaMaintenanceService.analyze(
            finds = listOf(sampleFind(id = "find-1", photoUri = null)),
            images = listOf(
                sampleImage(id = "img-orphan", findId = "missing-find", imageUri = "storage://internal/display/orphan.jpg", sourceImageUri = "storage://internal/originals/stale.jpg"),
                sampleImage(id = "img-legacy", findId = "find-1", imageUri = "legacy/display.jpg", sourceImageUri = null)
            ),
            fileExists = { raw -> raw == "legacy/display.jpg" },
            managedFiles = { listOf("storage://internal/display/orphan-file.jpg") },
            currentRootId = { "internal" },
            previousManagedRootCount = { 0 }
        )

        val currentReport = MediaMaintenanceService.analyze(
            finds = listOf(sampleFind(id = "find-1", photoUri = null), sampleFind(id = "missing-find", photoUri = null)),
            images = listOf(
                sampleImage(id = "img-orphan", findId = "missing-find", imageUri = "storage://internal/display/orphan.jpg", sourceImageUri = "storage://internal/originals/fixed.jpg")
            ),
            fileExists = { true },
            managedFiles = { emptyList() },
            currentRootId = { "internal" },
            previousManagedRootCount = { 0 }
        )

        val plan = MediaMaintenanceService.buildCleanupPlan(approvedReport, currentReport)

        assertTrue(plan.orphanedImageRows.isEmpty())
        assertTrue(plan.orphanedManagedFiles.isEmpty())
        assertTrue(plan.staleSourceImageIds.isEmpty())
        assertFalse(plan.shouldRunLegacyUpgrade)
    }

    @Test
    fun `cleanup plan keeps only approved issues that still exist`() {
        val approvedReport = MediaMaintenanceService.analyze(
            finds = listOf(sampleFind(id = "find-1", photoUri = "legacy/photo.jpg")),
            images = listOf(
                sampleImage(id = "img-stale", findId = "find-1", imageUri = "storage://internal/display/ok.jpg", sourceImageUri = "storage://internal/originals/stale.jpg"),
                sampleImage(id = "img-orphan", findId = "missing-find", imageUri = "storage://internal/display/orphan.jpg", sourceImageUri = null)
            ),
            fileExists = { raw -> raw == "storage://internal/display/ok.jpg" },
            managedFiles = { listOf("storage://internal/display/orphan-file.jpg") },
            currentRootId = { "internal" },
            previousManagedRootCount = { 0 }
        )

        val currentReport = MediaMaintenanceService.analyze(
            finds = listOf(sampleFind(id = "find-1", photoUri = "legacy/photo.jpg")),
            images = listOf(
                sampleImage(id = "img-stale", findId = "find-1", imageUri = "storage://internal/display/ok.jpg", sourceImageUri = "storage://internal/originals/stale.jpg"),
                sampleImage(id = "img-orphan", findId = "missing-find", imageUri = "storage://internal/display/orphan.jpg", sourceImageUri = null)
            ),
            fileExists = { raw -> raw == "storage://internal/display/ok.jpg" },
            managedFiles = { listOf("storage://internal/display/orphan-file.jpg") },
            currentRootId = { "internal" },
            previousManagedRootCount = { 0 }
        )

        val plan = MediaMaintenanceService.buildCleanupPlan(approvedReport, currentReport)

        assertEquals(listOf("img-orphan"), plan.orphanedImageRows.map { it.id })
        assertEquals(listOf("storage://internal/display/orphan-file.jpg"), plan.orphanedManagedFiles)
        assertEquals(setOf("img-stale"), plan.staleSourceImageIds)
        assertTrue(plan.shouldRunLegacyUpgrade)
    }

    @Test
    fun `analyze surfaces unreferenced files retained in previous roots separately`() {
        val report = MediaMaintenanceService.analyze(
            finds = listOf(sampleFind(id = "find-1", photoUri = "storage://root-new/display/live.jpg")),
            images = emptyList(),
            fileExists = { true },
            managedFiles = {
                listOf(
                    "storage://root-new/display/live.jpg",
                    "storage://root-old/display/retained.jpg"
                )
            },
            currentRootId = { "root-new" },
            previousManagedRootCount = { 1 }
        )

        assertEquals(listOf("storage://root-old/display/retained.jpg"), report.orphanedManagedFiles)
        assertEquals(listOf("storage://root-old/display/retained.jpg"), report.orphanedManagedFilesInPreviousRoots)
        assertEquals(1, report.previousManagedRootCount)
    }

    @Test
    fun `analyze ignores referenced managed files across display and source refs`() {
        val finds = listOf(sampleFind(id = "find-1", photoUri = null))
        val images = listOf(
            sampleImage(
                id = "img-1",
                findId = "find-1",
                imageUri = "storage://internal/display/a.jpg",
                sourceImageUri = "storage://internal/originals/a.jpg"
            )
        )

        val report = MediaMaintenanceService.analyze(
            finds = finds,
            images = images,
            fileExists = { raw -> raw != null && raw.startsWith("storage://") },
            managedFiles = {
                listOf(
                    "storage://internal/display/a.jpg",
                    "storage://internal/originals/a.jpg"
                )
            },
            currentRootId = { "internal" },
            previousManagedRootCount = { 0 }
        )

        assertTrue(report.orphanedManagedFiles.isEmpty())
        assertEquals(0, report.missingReferencedFileCount)
        assertEquals(0, report.legacyReferenceCount)
    }

    @Test
    fun `analyze matches managed files by physical storage identity when custom root ids drift`() {
        val images = listOf(
            sampleImage(
                id = "img-1",
                findId = "find-1",
                imageUri = "storage://old-custom-id/display/a.jpg",
                sourceImageUri = null
            )
        )

        val report = MediaMaintenanceService.analyze(
            finds = listOf(sampleFind(id = "find-1", photoUri = null)),
            images = images,
            fileExists = { true },
            managedFiles = { listOf("storage://new-custom-id/display/a.jpg") },
            currentRootId = { "new-custom-id" },
            previousManagedRootCount = { 0 },
            managedIdentity = { raw ->
                when (raw) {
                    "storage://old-custom-id/display/a.jpg",
                    "storage://new-custom-id/display/a.jpg" -> "tree://content://custom-root/display/a.jpg"
                    else -> raw
                }
            }
        )

        assertTrue(report.orphanedManagedFiles.isEmpty())
        assertEquals(0, report.missingReferencedFileCount)
    }

    @Test
    fun `analyze deduplicates duplicate orphan candidates that point to same physical file`() {
        val report = MediaMaintenanceService.analyze(
            finds = emptyList(),
            images = emptyList(),
            fileExists = { true },
            managedFiles = {
                listOf(
                    "storage://custom-a/display/orphan.jpg",
                    "storage://custom-b/display/orphan.jpg"
                )
            },
            currentRootId = { "custom-b" },
            previousManagedRootCount = { 1 },
            managedIdentity = { raw ->
                when (raw) {
                    "storage://custom-a/display/orphan.jpg",
                    "storage://custom-b/display/orphan.jpg" -> "tree://content://same-sd-card/display/orphan.jpg"
                    else -> raw
                }
            }
        )

        assertEquals(1, report.orphanedManagedFiles.size)
        assertEquals(listOf("storage://custom-a/display/orphan.jpg"), report.orphanedManagedFiles)
        assertEquals(listOf("storage://custom-a/display/orphan.jpg"), report.orphanedManagedFilesInPreviousRoots)
    }

    @Test
    fun `cleanup deletes approved rows and files clears stale source refs and runs legacy upgrade`() = runBlocking {
        val orphanRow = sampleImage(
            id = "img-orphan",
            findId = "missing-find",
            imageUri = "storage://internal/display/orphan.jpg",
            sourceImageUri = null,
            updatedAt = 10L
        )
        val staleRow = sampleImage(
            id = "img-stale",
            findId = "find-1",
            imageUri = "storage://internal/display/live.jpg",
            sourceImageUri = "storage://internal/originals/stale.jpg",
            updatedAt = 20L
        )
        val keepRow = sampleImage(
            id = "img-keep",
            findId = "find-1",
            imageUri = "storage://internal/display/keep.jpg",
            sourceImageUri = "storage://internal/originals/keep.jpg",
            updatedAt = 30L
        )
        val approvedReport = report(
            orphanedImageRows = listOf(orphanRow),
            orphanedManagedFiles = listOf("storage://internal/display/orphan-file.jpg"),
            staleSourceImageRefs = listOf("img-stale"),
            legacyFindPhotoRefs = listOf("find-1")
        )
        val currentReport = approvedReport.copy()
        val imageDao = FakeFindImageDao(mutableListOf(orphanRow, staleRow, keepRow))
        val db = FakeAppDb(imageDao = imageDao)
        val deletedFiles = mutableListOf<String>()
        var legacyRuns = 0
        val legacyResult = sampleLegacyResult()

        val summary = MediaMaintenanceService.cleanup(
            db = db,
            report = approvedReport,
            scanReport = { currentReport },
            deleteManagedFile = { raw -> deletedFiles += raw },
            runLegacyUpgrade = {
                legacyRuns += 1
                legacyResult
            },
            nowMs = { 999L }
        )

        assertEquals(listOf("img-orphan"), imageDao.deletedIds)
        assertEquals(listOf("storage://internal/display/orphan-file.jpg"), deletedFiles)
        assertEquals(1, imageDao.upserts.size)
        assertEquals("img-stale", imageDao.upserts.single().id)
        assertNull(imageDao.upserts.single().sourceImageUri)
        assertEquals(999L, imageDao.upserts.single().updatedAt)
        assertEquals(1, summary.deletedImageRows)
        assertEquals(1, summary.deletedManagedFiles)
        assertEquals(1, summary.clearedSourceImageRefs)
        assertEquals(1, legacyRuns)
        assertEquals(legacyResult, summary.legacyUpgradeResult)
    }

    @Test
    fun `cleanup skips items fixed after approval and skips legacy upgrade when no legacy refs remain`() = runBlocking {
        val approvedReport = report(
            orphanedImageRows = listOf(sampleImage(id = "img-orphan", findId = "missing-find", imageUri = "storage://internal/display/orphan.jpg", sourceImageUri = null)),
            orphanedManagedFiles = listOf("storage://internal/display/orphan-file.jpg"),
            staleSourceImageRefs = listOf("img-stale"),
            legacyImageFileRefs = listOf("img-legacy")
        )
        val currentReport = report()
        val imageDao = FakeFindImageDao(
            mutableListOf(
                sampleImage(id = "img-stale", findId = "find-1", imageUri = "storage://internal/display/live.jpg", sourceImageUri = "storage://internal/originals/live.jpg")
            )
        )
        val db = FakeAppDb(imageDao = imageDao)
        var legacyRuns = 0
        val deletedFiles = mutableListOf<String>()

        val summary = MediaMaintenanceService.cleanup(
            db = db,
            report = approvedReport,
            scanReport = { currentReport },
            deleteManagedFile = { raw -> deletedFiles += raw },
            runLegacyUpgrade = {
                legacyRuns += 1
                sampleLegacyResult()
            },
            nowMs = { 111L }
        )

        assertTrue(imageDao.deletedIds.isEmpty())
        assertTrue(imageDao.upserts.isEmpty())
        assertTrue(deletedFiles.isEmpty())
        assertEquals(0, legacyRuns)
        assertEquals(0, summary.deletedImageRows)
        assertEquals(0, summary.deletedManagedFiles)
        assertEquals(0, summary.clearedSourceImageRefs)
        assertNull(summary.legacyUpgradeResult)
    }

    @Test
    fun `cleanup runs legacy upgrade when approved and current reports still contain legacy zone previews`() = runBlocking {
        val approvedReport = report(legacyZonePreviewRefs = 2)
        val currentReport = report(legacyZonePreviewRefs = 1)
        val db = FakeAppDb(imageDao = FakeFindImageDao(mutableListOf()))
        var legacyRuns = 0

        val summary = MediaMaintenanceService.cleanup(
            db = db,
            report = approvedReport,
            scanReport = { currentReport },
            deleteManagedFile = { error("should not delete files") },
            runLegacyUpgrade = {
                legacyRuns += 1
                sampleLegacyResult()
            },
            nowMs = { 333L }
        )

        assertEquals(1, legacyRuns)
        assertTrue(summary.normalizedLegacyRefs)
        assertEquals(0, summary.deletedImageRows)
        assertEquals(0, summary.deletedManagedFiles)
        assertEquals(0, summary.clearedSourceImageRefs)
    }

    @Test
    fun `cleanup counts only successful file deletes and only clears rows still present`() = runBlocking {
        val staleRow = sampleImage(
            id = "img-stale",
            findId = "find-1",
            imageUri = "storage://internal/display/live.jpg",
            sourceImageUri = "storage://internal/originals/stale.jpg"
        )
        val approvedReport = report(
            orphanedManagedFiles = listOf(
                "storage://internal/display/fail-delete.jpg",
                "storage://internal/display/success-delete.jpg"
            ),
            staleSourceImageRefs = listOf("img-stale", "img-missing")
        )
        val imageDao = FakeFindImageDao(mutableListOf(staleRow))
        val db = FakeAppDb(imageDao = imageDao)
        val deletedFiles = mutableListOf<String>()

        val summary = MediaMaintenanceService.cleanup(
            db = db,
            report = approvedReport,
            scanReport = { approvedReport },
            deleteManagedFile = { raw ->
                if (raw.contains("fail")) error("boom")
                deletedFiles += raw
            },
            runLegacyUpgrade = { error("should not run") },
            nowMs = { 222L }
        )

        assertEquals(listOf("storage://internal/display/success-delete.jpg"), deletedFiles)
        assertEquals(1, summary.deletedManagedFiles)
        assertEquals(1, summary.clearedSourceImageRefs)
        assertEquals(1, imageDao.upserts.size)
        assertEquals("img-stale", imageDao.upserts.single().id)
        assertNull(imageDao.upserts.single().sourceImageUri)
        assertEquals(222L, imageDao.upserts.single().updatedAt)
    }

    private fun report(
        missingFindPhotoRefs: List<String> = emptyList(),
        missingImageFileRefs: List<String> = emptyList(),
        orphanedImageRows: List<FindImageEntity> = emptyList(),
        orphanedManagedFiles: List<String> = emptyList(),
        orphanedManagedFilesInPreviousRoots: List<String> = emptyList(),
        previousManagedRootCount: Int = 0,
        legacyFindPhotoRefs: List<String> = emptyList(),
        legacyImageFileRefs: List<String> = emptyList(),
        legacySourceImageRefs: List<String> = emptyList(),
        legacyZonePreviewRefs: Int = 0,
        staleSourceImageRefs: List<String> = emptyList()
    ) = MediaMaintenanceService.MaintenanceReport(
        missingFindPhotoRefs = missingFindPhotoRefs,
        missingImageFileRefs = missingImageFileRefs,
        orphanedImageRows = orphanedImageRows,
        orphanedManagedFiles = orphanedManagedFiles,
        orphanedManagedFilesInPreviousRoots = orphanedManagedFilesInPreviousRoots,
        previousManagedRootCount = previousManagedRootCount,
        legacyFindPhotoRefs = legacyFindPhotoRefs,
        legacyImageFileRefs = legacyImageFileRefs,
        legacySourceImageRefs = legacySourceImageRefs,
        legacyZonePreviewRefs = legacyZonePreviewRefs,
        staleSourceImageRefs = staleSourceImageRefs
    )

    private fun sampleFind(id: String, photoUri: String?): FindEntity = FindEntity(
        id = id,
        createdAt = 1L,
        updatedAt = 1L,
        photoUri = photoUri,
        latitude = null,
        longitude = null,
        gpsAccuracyMeters = null,
        foundAt = 1L,
        tagsCsv = "",
        notes = "",
        status = "draft",
        zonePolygonDraft = null,
        zonePolygonDraftJson = null
    )

    private fun sampleImage(
        id: String,
        findId: String,
        imageUri: String,
        sourceImageUri: String?,
        updatedAt: Long = 1L
    ): FindImageEntity = FindImageEntity(
        id = id,
        findId = findId,
        imageUri = imageUri,
        sourceImageUri = sourceImageUri,
        createdAt = 1L,
        updatedAt = updatedAt
    )

    private fun sampleLegacyResult(): LegacyDatabaseUpgradeService.LegacyUpgradeResult {
        val before = LegacyDatabaseUpgradeService.LegacyUpgradeSummary(
            relativeFindPhotoCount = 1,
            relativeFindImageCount = 1,
            relativeSourceImageCount = 0,
            relativeZonePreviewCount = 0
        )
        val after = before.copy(
            relativeFindPhotoCount = 0,
            relativeFindImageCount = 0
        )
        return LegacyDatabaseUpgradeService.LegacyUpgradeResult(
            backupFile = File("/tmp/legacy-backup.zip"),
            before = before,
            after = after
        )
    }

    private class FakeAppDb(
        private val findDaoImpl: FindDao = FakeFindDao(),
        private val zoneDaoImpl: ZoneDao = FakeZoneDao(),
        private val imageDao: FakeFindImageDao,
        private val trackingLogDaoImpl: TrackingLogDao = FakeTrackingLogDao()
    ) : AppDb() {
        override fun findDao(): FindDao = findDaoImpl
        override fun zoneDao(): ZoneDao = zoneDaoImpl
        override fun findImageDao(): FindImageDao = imageDao
        override fun trackingLogDao(): TrackingLogDao = trackingLogDaoImpl
        override fun clearAllTables() = Unit
        override fun createOpenHelper(config: androidx.room.DatabaseConfiguration): SupportSQLiteOpenHelper =
            throw UnsupportedOperationException("Not needed in unit tests")
        override fun createInvalidationTracker(): InvalidationTracker = InvalidationTracker(this)
    }

    private class FakeFindDao : FindDao {
        override fun observeAll(): Flow<List<FindEntity>> = emptyFlow()
        override suspend fun getAll(): List<FindEntity> = emptyList()
        override fun observeById(id: String): Flow<FindEntity?> = emptyFlow()
        override suspend fun upsert(entity: FindEntity) = Unit
        override suspend fun getById(id: String): FindEntity? = null
        override suspend fun updateEditableFields(id: String, tagsCsv: String, notes: String, status: String, groupName: String, acquiredAt: Long?, updatedAt: Long) = Unit
        override suspend fun updateZoneDraft(id: String, zonePolygonDraft: String, zonePolygonDraftJson: String, updatedAt: Long) = Unit
        override suspend fun deleteById(id: String) = Unit
        override suspend fun setPhotoUri(id: String, photoUri: String?, photoStoragePath: String?, updatedAt: Long) = Unit
        override suspend fun clearPhotoUri(id: String, updatedAt: Long) = Unit
        override suspend fun updateAcquisitionTime(id: String, acquiredAt: Long, updatedAt: Long) = Unit
        override suspend fun updateStatusBatch(ids: List<String>, status: String, updatedAt: Long): Int = 0

        override suspend fun updateStatusBatchWithExportedAt(ids: List<String>, status: String, exportedAt: Long?, updatedAt: Long): Int = 0
        override suspend fun deleteAll() = Unit
    }

    private class FakeZoneDao : ZoneDao {
        override fun observeAll(): Flow<List<ZoneEntity>> = emptyFlow()
        override suspend fun getAll(): List<ZoneEntity> = emptyList()
        override fun observeById(id: String): Flow<ZoneEntity?> = emptyFlow()
        override suspend fun insertIgnore(entity: ZoneEntity): Long = -1L
        override suspend fun update(entity: ZoneEntity): Int = 0
        override suspend fun getByIdOrNull(id: String): ZoneEntity? = null
        override suspend fun deleteById(id: String) = Unit
        override suspend fun deleteAll() = Unit
    }

    private class FakeTrackingLogDao : TrackingLogDao {
        override fun observeAll(): Flow<List<TrackingLogEntity>> = emptyFlow()
        override fun observeByZone(zoneId: String): Flow<List<TrackingLogEntity>> = emptyFlow()
        override suspend fun getAll(): List<TrackingLogEntity> = emptyList()
        override suspend fun getByZone(zoneId: String): List<TrackingLogEntity> = emptyList()
        override suspend fun insert(entity: TrackingLogEntity) = Unit
        override suspend fun deleteByZoneAndTimestampRange(zoneId: String, startInclusive: Long, endInclusive: Long): Int = 0
        override suspend fun deleteByZone(zoneId: String): Int = 0
        override suspend fun deleteAll() = Unit
    }

    private class FakeFindImageDao(
        initialRows: MutableList<FindImageEntity>
    ) : FindImageDao {
        private val rows = initialRows.associateBy { it.id }.toMutableMap()
        val deletedIds = mutableListOf<String>()
        val upserts = mutableListOf<FindImageEntity>()

        override fun observeByFindId(findId: String): Flow<List<FindImageEntity>> = emptyFlow()
        override suspend fun getByFindId(findId: String): List<FindImageEntity> = rows.values.filter { it.findId == findId }.sortedBy { it.id }
        override fun observeAll(): Flow<List<FindImageEntity>> = emptyFlow()
        override suspend fun getById(id: String): FindImageEntity? = rows[id]
        override suspend fun getAll(): List<FindImageEntity> = rows.values.sortedBy { it.id }
        override suspend fun upsert(entity: FindImageEntity) {
            rows[entity.id] = entity
            upserts += entity
        }
        override suspend fun getLatestByFindIdExcluding(findId: String, excludedImageId: String): FindImageEntity? = null
        override suspend fun deleteById(id: String) {
            rows.remove(id)
            deletedIds += id
        }
        override suspend fun deleteByFindId(findId: String) {
            rows.values.filter { it.findId == findId }.map { it.id }.forEach { id ->
                rows.remove(id)
                deletedIds += id
            }
        }
        override suspend fun deleteAll() {
            rows.clear()
        }
    }

}
