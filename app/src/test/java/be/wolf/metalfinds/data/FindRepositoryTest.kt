package be.wolf.metalfinds.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

class FindRepositoryTest {

    @Test
    fun `updateEditableFields normalizes and forwards valid transition`() = runBlocking {
        val dao = RecordingFindDao()
        val repo = FindRepository(dao, NoopFindImageDao())

        repo.updateEditableFields(
            id = "id-1",
            tagsCsv = "coin,roman",
            notes = "edited",
            groupName = "north-sector",
            acquiredAt = 1000L,
            currentStatus = "review",
            nextStatus = " CONFIRMED ",
            updatedAt = 42L
        )

        assertEquals("id-1", dao.lastId)
        assertEquals("coin,roman", dao.lastTags)
        assertEquals("edited", dao.lastNotes)
        assertEquals("confirmed", dao.lastStatus)
        assertEquals(42L, dao.lastUpdatedAt)
    }

    @Test
    fun `updateEditableFields rejects illegal transition`() = runBlocking {
        val dao = RecordingFindDao()
        val repo = FindRepository(dao, NoopFindImageDao())

        try {
            repo.updateEditableFields(
                id = "id-1",
                tagsCsv = "coin",
                notes = "edited",
                groupName = "north-sector",
                acquiredAt = 1000L,
                currentStatus = "draft",
                nextStatus = "confirmed",
                updatedAt = 42L
            )
            fail("Expected IllegalArgumentException")
        } catch (_: IllegalArgumentException) {
            // expected
        }

        assertEquals(null, dao.lastId)
    }

    @Test
    fun `updateEditableFields rejects ready when requirements are missing`() = runBlocking {
        val dao = RecordingFindDao().apply {
            entity = sample(status = "draft", photoUri = null)
        }
        val repo = FindRepository(dao, NoopFindImageDao())

        try {
            repo.updateEditableFields(
                id = "id-1",
                tagsCsv = "coin",
                notes = "edited",
                groupName = "north-sector",
                acquiredAt = 1000L,
                currentStatus = "draft",
                nextStatus = "ready",
                updatedAt = 42L
            )
            fail("Expected IllegalArgumentException")
        } catch (_: IllegalArgumentException) {
            // expected
        }

        assertEquals(null, dao.lastId)
    }

    @Test
    fun `updateEditableFields allows ready when requirements are met`() = runBlocking {
        val dao = RecordingFindDao().apply {
            entity = sample(status = "draft", photoUri = "file://photo.jpg")
        }
        val repo = FindRepository(dao, NoopFindImageDao())

        repo.updateEditableFields(
            id = "id-1",
            tagsCsv = "coin",
            notes = "edited",
            groupName = "north-sector",
            acquiredAt = 1000L,
            currentStatus = "draft",
            nextStatus = "ready",
            updatedAt = 42L
        )

        assertEquals("ready", dao.lastStatus)
    }


    @Test
    fun `updateEditableFields clears exportedAt when exported find returns to draft`() = runBlocking {
        val dao = RecordingFindDao().apply {
            entity = sample(status = "exported", photoUri = "file://photo.jpg").copy(exportedAt = 99L)
        }
        val repo = FindRepository(dao, NoopFindImageDao())

        repo.updateEditableFields(
            id = "id-1",
            tagsCsv = "coin",
            notes = "edited",
            groupName = "north-sector",
            acquiredAt = 1000L,
            currentStatus = "exported",
            nextStatus = "draft",
            updatedAt = 42L
        )

        assertEquals("draft", dao.lastStatus)
        assertNull(dao.entity?.exportedAt)
    }

    @Test
    fun `updateEditableFields allows ready when zone is assigned but legacy zone polygon is empty`() = runBlocking {
        val dao = RecordingFindDao().apply {
            entity = sample(status = "draft", photoUri = "file://photo.jpg").copy(
                zonePolygonDraft = "",
                zonePolygonDraftJson = null,
                zoneName = "Home"
            )
        }
        val repo = FindRepository(dao, NoopFindImageDao())

        repo.updateEditableFields(
            id = "id-1",
            tagsCsv = "coin",
            notes = "edited",
            groupName = "north-sector",
            acquiredAt = 1000L,
            currentStatus = "draft",
            nextStatus = "ready",
            updatedAt = 42L
        )

        assertEquals("ready", dao.lastStatus)
    }

    @Test
    fun `deleteFind deletes safe managed image assets before deleting find`() = runBlocking {
        val dao = RecordingFindDao().apply {
            entity = sample(status = "draft", photoUri = "storage://internal/display/current-main.jpg").copy(id = "find-1")
            all = listOf(entity!!, sample(status = "draft", photoUri = "storage://internal/display/shared-main.jpg").copy(id = "find-2"))
        }
        val imageDao = RecordingFindImageDao().apply {
            imagesByFindId = listOf(
                FindImageEntity(
                    id = "img-1",
                    findId = "find-1",
                    imageUri = "storage://internal/display/one.jpg",
                    sourceImageUri = "storage://internal/originals/one.jpg",
                    cropLeft = null,
                    cropTop = null,
                    cropWidth = null,
                    cropHeight = null,
                    createdAt = 1L,
                    updatedAt = 1L
                ),
                FindImageEntity(
                    id = "img-2",
                    findId = "find-1",
                    imageUri = "storage://internal/display/current-main.jpg",
                    sourceImageUri = "storage://internal/originals/two.jpg",
                    cropLeft = null,
                    cropTop = null,
                    cropWidth = null,
                    cropHeight = null,
                    createdAt = 2L,
                    updatedAt = 2L
                ),
                FindImageEntity(
                    id = "img-3",
                    findId = "find-1",
                    imageUri = "storage://internal/display/shared-main.jpg",
                    sourceImageUri = "content://shared/original.jpg",
                    cropLeft = null,
                    cropTop = null,
                    cropWidth = null,
                    cropHeight = null,
                    createdAt = 3L,
                    updatedAt = 3L
                )
            )
            all = imagesByFindId + FindImageEntity(
                id = "img-4",
                findId = "find-2",
                imageUri = "storage://internal/display/shared-main.jpg",
                sourceImageUri = "storage://internal/originals/shared.jpg",
                cropLeft = null,
                cropTop = null,
                cropWidth = null,
                cropHeight = null,
                createdAt = 4L,
                updatedAt = 4L
            )
        }
        val repo = FindRepository(dao, imageDao)

        val deletedAssets = mutableListOf<String>()

        repo.deleteFind("find-1") { deletedAssets += it }

        assertEquals("find-1", imageDao.lastDeletedFindId)
        assertEquals("find-1", dao.lastDeletedId)
        assertEquals(
            listOf(
                "storage://internal/display/current-main.jpg",
                "storage://internal/display/one.jpg",
                "storage://internal/originals/one.jpg",
                "storage://internal/originals/two.jpg"
            ),
            deletedAssets
        )
    }

    @Test
    fun `deleteFind preserves legacy implicit refs so compat deletion can resolve old root after root change`() = runBlocking {
        val dao = RecordingFindDao().apply {
            entity = sample(status = "draft", photoUri = "storage://photo.jpg").copy(id = "find-1")
            all = listOf(
                entity!!,
                sample(status = "draft", photoUri = "storage://root-new/photo.jpg").copy(id = "find-2")
            )
        }
        val imageDao = RecordingFindImageDao().apply {
            imagesByFindId = listOf(
                FindImageEntity(
                    id = "img-1",
                    findId = "find-1",
                    imageUri = "storage://photo.jpg",
                    sourceImageUri = "storage://originals/photo.jpg",
                    cropLeft = null,
                    cropTop = null,
                    cropWidth = null,
                    cropHeight = null,
                    createdAt = 1L,
                    updatedAt = 1L
                )
            )
            all = imagesByFindId + FindImageEntity(
                id = "img-2",
                findId = "find-2",
                imageUri = "storage://root-new/photo.jpg",
                sourceImageUri = null,
                cropLeft = null,
                cropTop = null,
                cropWidth = null,
                cropHeight = null,
                createdAt = 2L,
                updatedAt = 2L
            )
        }
        val repo = FindRepository(dao, imageDao)

        val deletedAssets = mutableListOf<String>()

        repo.deleteFind("find-1") { deletedAssets += it }

        assertEquals(
            listOf(
                "storage://photo.jpg",
                "storage://originals/photo.jpg"
            ),
            deletedAssets
        )
    }

    @Test
    fun `deleteFinds applies cleanup for each selected find`() = runBlocking {
        val findOne = sample(status = "draft", photoUri = "storage://internal/display/one-main.jpg").copy(id = "find-1")
        val findTwo = sample(status = "draft", photoUri = "storage://internal/display/two-main.jpg").copy(id = "find-2")
        val dao = RecordingFindDao().apply {
            all = listOf(findOne, findTwo)
        }
        val imageDao = RecordingFindImageDao().apply {
            all = listOf(
                FindImageEntity(
                    id = "img-1",
                    findId = "find-1",
                    imageUri = "storage://internal/display/one-main.jpg",
                    sourceImageUri = "storage://internal/originals/one.jpg",
                    cropLeft = null,
                    cropTop = null,
                    cropWidth = null,
                    cropHeight = null,
                    createdAt = 1L,
                    updatedAt = 1L
                ),
                FindImageEntity(
                    id = "img-2",
                    findId = "find-2",
                    imageUri = "storage://internal/display/two-main.jpg",
                    sourceImageUri = "storage://internal/originals/two.jpg",
                    cropLeft = null,
                    cropTop = null,
                    cropWidth = null,
                    cropHeight = null,
                    createdAt = 2L,
                    updatedAt = 2L
                )
            )
        }
        val repo = FindRepository(dao, imageDao)
        val deletedAssets = mutableListOf<String>()

        repo.deleteFinds(listOf("find-1", "find-2")) { deletedAssets += it }

        assertEquals(listOf("find-1", "find-2"), dao.deletedIds)
        assertEquals(listOf("find-1", "find-2"), imageDao.deletedFindIds)
        assertEquals(
            listOf(
                "storage://internal/display/one-main.jpg",
                "storage://internal/originals/one.jpg",
                "storage://internal/display/two-main.jpg",
                "storage://internal/originals/two.jpg"
            ),
            deletedAssets
        )
    }

    @Test
    fun `deleteImageRecord deletes managed assets and sets fallback photo when primary is removed`() = runBlocking {
        val dao = RecordingFindDao().apply {
            entity = sample(status = "draft", photoUri = "storage://internal/display/primary.jpg").copy(id = "find-1")
            all = listOf(entity!!)
        }
        val deletedImage = FindImageEntity(
            id = "img-1",
            findId = "find-1",
            imageUri = "storage://internal/display/primary.jpg",
            sourceImageUri = "storage://internal/originals/primary.jpg",
            cropLeft = null,
            cropTop = null,
            cropWidth = null,
            cropHeight = null,
            createdAt = 1L,
            updatedAt = 1L
        )
        val imageDao = RecordingFindImageDao().apply {
            imageById = deletedImage
            fallbackImage = deletedImage.copy(
                id = "img-2",
                imageUri = "storage://internal/display/fallback.jpg",
                storagePath = "display/fallback.jpg",
                sourceImageUri = "storage://internal/originals/fallback.jpg"
            )
            all = listOf(deletedImage, requireNotNull(fallbackImage))
        }
        val repo = FindRepository(dao, imageDao)
        val deletedAssets = mutableListOf<String>()

        repo.deleteImageRecord(findId = "find-1", imageId = "img-1") { deletedAssets += it }

        assertEquals("img-1", imageDao.lastDeletedId)
        assertEquals("find-1", dao.lastPhotoSetId)
        assertEquals("storage://internal/display/fallback.jpg", dao.lastPhotoSetUri)
        assertEquals(
            listOf(
                "storage://internal/display/primary.jpg",
                "storage://internal/originals/primary.jpg"
            ),
            deletedAssets
        )
    }

    @Test
    fun `deleteImageRecord keeps shared managed refs that are still used elsewhere`() = runBlocking {
        val dao = RecordingFindDao().apply {
            entity = sample(status = "draft", photoUri = "storage://internal/display/shared.jpg").copy(id = "find-1")
            all = listOf(
                entity!!,
                sample(status = "draft", photoUri = "storage://internal/display/other.jpg").copy(id = "find-2")
            )
        }
        val deletedImage = FindImageEntity(
            id = "img-1",
            findId = "find-1",
            imageUri = "storage://internal/display/shared.jpg",
            sourceImageUri = "storage://internal/originals/shared.jpg",
            cropLeft = null,
            cropTop = null,
            cropWidth = null,
            cropHeight = null,
            createdAt = 1L,
            updatedAt = 1L
        )
        val imageDao = RecordingFindImageDao().apply {
            imageById = deletedImage
            fallbackImage = deletedImage.copy(
                id = "img-2",
                imageUri = "storage://internal/display/fallback.jpg",
                storagePath = "display/fallback.jpg",
                sourceImageUri = null
            )
            all = listOf(
                deletedImage,
                requireNotNull(fallbackImage),
                FindImageEntity(
                    id = "img-3",
                    findId = "find-2",
                    imageUri = "storage://internal/display/other.jpg",
                    sourceImageUri = "storage://internal/originals/shared.jpg",
                    cropLeft = null,
                    cropTop = null,
                    cropWidth = null,
                    cropHeight = null,
                    createdAt = 2L,
                    updatedAt = 2L
                )
            )
        }
        val repo = FindRepository(dao, imageDao)
        val deletedAssets = mutableListOf<String>()

        repo.deleteImageRecord(findId = "find-1", imageId = "img-1") { deletedAssets += it }

        assertEquals(listOf("storage://internal/display/shared.jpg"), deletedAssets)
    }

    @Test
    fun `deleteImageRecord preserves legacy implicit refs for compat deletion`() = runBlocking {
        val dao = RecordingFindDao().apply {
            entity = sample(status = "draft", photoUri = "storage://display/legacy.jpg").copy(id = "find-1")
            all = listOf(entity!!)
        }
        val deletedImage = FindImageEntity(
            id = "img-1",
            findId = "find-1",
            imageUri = "storage://display/legacy.jpg",
            sourceImageUri = "storage://originals/legacy.jpg",
            cropLeft = null,
            cropTop = null,
            cropWidth = null,
            cropHeight = null,
            createdAt = 1L,
            updatedAt = 1L
        )
        val imageDao = RecordingFindImageDao().apply {
            imageById = deletedImage
            all = listOf(deletedImage)
        }
        val repo = FindRepository(dao, imageDao)
        val deletedAssets = mutableListOf<String>()

        repo.deleteImageRecord(findId = "find-1", imageId = "img-1") { deletedAssets += it }

        assertEquals(
            listOf(
                "storage://display/legacy.jpg",
                "storage://originals/legacy.jpg"
            ),
            deletedAssets
        )
    }

    @Test
    fun `updateAcquisitionTime forwards valid timestamp`() = runBlocking {
        val dao = RecordingFindDao()
        val repo = FindRepository(dao, NoopFindImageDao())

        repo.updateAcquisitionTime(id = "find-1", acquiredAt = 123456L, updatedAt = 654321L)

        assertEquals("find-1", dao.lastAcquisitionFindId)
        assertEquals(123456L, dao.lastAcquisitionAcquiredAt)
        assertEquals(654321L, dao.lastAcquisitionUpdatedAt)
    }

    @Test
    fun `updateAcquisitionTime rejects non-positive timestamp`() = runBlocking {
        val dao = RecordingFindDao()
        val repo = FindRepository(dao, NoopFindImageDao())

        try {
            repo.updateAcquisitionTime(id = "find-1", acquiredAt = 0L, updatedAt = 10L)
            fail("Expected IllegalArgumentException")
        } catch (_: IllegalArgumentException) {
            // expected
        }

        assertEquals(null, dao.lastAcquisitionFindId)
    }

    private class RecordingFindDao : FindDao {
        var lastId: String? = null
        var lastTags: String? = null
        var lastNotes: String? = null
        var lastStatus: String? = null
        var lastUpdatedAt: Long? = null
        var lastDeletedId: String? = null
        val deletedIds = mutableListOf<String>()
        var lastPhotoSetId: String? = null
        var lastPhotoSetUri: String? = null
        var lastPhotoClearedId: String? = null
        var lastAcquisitionFindId: String? = null
        var lastAcquisitionAcquiredAt: Long? = null
        var lastAcquisitionUpdatedAt: Long? = null
        var entity: FindEntity? = null
        var all: List<FindEntity> = emptyList()

        override fun observeAll(): Flow<List<FindEntity>> = emptyFlow()

        override suspend fun getAll(): List<FindEntity> = all

        override fun observeById(id: String): Flow<FindEntity?> = emptyFlow()

        override suspend fun upsert(entity: FindEntity) = Unit

        override suspend fun getById(id: String): FindEntity? = all.firstOrNull { it.id == id } ?: entity?.takeIf { it.id == id }

        override suspend fun updateEditableFields(
            id: String,
            tagsCsv: String,
            notes: String,
            status: String,
            groupName: String,
            acquiredAt: Long?,
            updatedAt: Long
        ) {
            lastId = id
            lastTags = tagsCsv
            lastNotes = notes
            lastStatus = status
            lastUpdatedAt = updatedAt
            entity = entity?.takeIf { it.id == id }?.copy(
                tagsCsv = tagsCsv,
                notes = notes,
                status = status,
                exportedAt = if (status == FindStatusPolicy.EXPORTED) entity?.exportedAt ?: updatedAt else null,
                groupName = groupName,
                acquiredAt = acquiredAt,
                updatedAt = updatedAt
            )
        }

        override suspend fun updateZoneDraft(
            id: String,
            zonePolygonDraft: String,
            zonePolygonDraftJson: String,
            updatedAt: Long
        ) = Unit

        override suspend fun deleteById(id: String) {
            lastDeletedId = id
            deletedIds += id
            all = all.filterNot { it.id == id }
            if (entity?.id == id) entity = null
        }

        override suspend fun setPhotoUri(id: String, photoUri: String?, photoStoragePath: String?, updatedAt: Long) {
            lastPhotoSetId = id
            lastPhotoSetUri = photoUri
        }

        override suspend fun clearPhotoUri(id: String, updatedAt: Long) {
            lastPhotoClearedId = id
        }

        override suspend fun updateAcquisitionTime(id: String, acquiredAt: Long, updatedAt: Long) {
            lastAcquisitionFindId = id
            lastAcquisitionAcquiredAt = acquiredAt
            lastAcquisitionUpdatedAt = updatedAt
        }

        override suspend fun updateStatusBatch(ids: List<String>, status: String, updatedAt: Long): Int = 0

        override suspend fun updateStatusBatchWithExportedAt(ids: List<String>, status: String, exportedAt: Long?, updatedAt: Long): Int = 0

        override suspend fun deleteAll() = Unit
    }

    private class RecordingFindImageDao : FindImageDao {
        var lastDeletedId: String? = null
        var lastDeletedFindId: String? = null
        val deletedFindIds = mutableListOf<String>()
        var imageById: FindImageEntity? = null
        var fallbackImage: FindImageEntity? = null
        var imagesByFindId: List<FindImageEntity> = emptyList()
        var all: List<FindImageEntity> = emptyList()

        override fun observeByFindId(findId: String): Flow<List<FindImageEntity>> = emptyFlow()
        override suspend fun getByFindId(findId: String): List<FindImageEntity> =
            all.filter { it.findId == findId }.ifEmpty { imagesByFindId.filter { it.findId == findId } }
        override fun observeAll(): Flow<List<FindImageEntity>> = emptyFlow()
        override suspend fun getById(id: String): FindImageEntity? = imageById
        override suspend fun getAll(): List<FindImageEntity> = all
        override suspend fun upsert(entity: FindImageEntity) = Unit
        override suspend fun getLatestByFindIdExcluding(findId: String, excludedImageId: String): FindImageEntity? = fallbackImage

        override suspend fun deleteById(id: String) {
            lastDeletedId = id
        }

        override suspend fun deleteByFindId(findId: String) {
            lastDeletedFindId = findId
            deletedFindIds += findId
            all = all.filterNot { it.findId == findId }
            imagesByFindId = imagesByFindId.filterNot { it.findId == findId }
        }

        override suspend fun deleteAll() = Unit
    }

    private class NoopFindImageDao : FindImageDao {
        override fun observeByFindId(findId: String): Flow<List<FindImageEntity>> = emptyFlow()
        override suspend fun getByFindId(findId: String): List<FindImageEntity> = emptyList()
        override fun observeAll(): Flow<List<FindImageEntity>> = emptyFlow()
        override suspend fun getById(id: String): FindImageEntity? = null
        override suspend fun getAll(): List<FindImageEntity> = emptyList()
        override suspend fun upsert(entity: FindImageEntity) = Unit
        override suspend fun getLatestByFindIdExcluding(findId: String, excludedImageId: String): FindImageEntity? = null
        override suspend fun deleteById(id: String) = Unit
        override suspend fun deleteByFindId(findId: String) = Unit
        override suspend fun deleteAll() = Unit
    }

    private fun sample(status: String, photoUri: String?): FindEntity = FindEntity(
        id = "id-1",
        createdAt = 1L,
        updatedAt = 1L,
        photoUri = photoUri,
        latitude = 50.0,
        longitude = 4.0,
        gpsAccuracyMeters = 5f,
        foundAt = 1L,
        tagsCsv = "coin",
        notes = "n",
        status = status,
        zonePolygonDraft = "50.0,4.0\n50.0,4.001\n50.001,4.001",
        zonePolygonDraftJson = ZonePolygon.toJson(
            listOf(
                ZonePoint(50.0, 4.0),
                ZonePoint(50.0, 4.001),
                ZonePoint(50.001, 4.001)
            )
        ),
        zoneName = "Home"
    )
}

