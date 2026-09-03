package be.wolf.metalfinds.data

import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.newSingleThreadContext
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ZipBackupServiceTest {

    @Test
    fun `find identity key normalizes tag ordering and casing`() {
        val a = FindEntity(
            id = "a",
            createdAt = 1L,
            updatedAt = 2L,
            photoUri = null,
            latitude = 51.0,
            longitude = 4.0,
            gpsAccuracyMeters = null,
            foundAt = 10L,
            tagsCsv = "Coin, Roman",
            notes = "Near oak",
            status = "draft",
            zonePolygonDraft = null,
            zonePolygonDraftJson = null,
            groupName = "",
            acquiredAt = null,
            zoneName = "Field A"
        )
        val b = a.copy(id = "b", tagsCsv = "roman,coin", notes = " near oak ", zoneName = "field a")

        assertEquals(ZipBackupService.findIdentityKey(a), ZipBackupService.findIdentityKey(b))
    }

    @Test
    fun `zone identity key distinguishes polygon changes`() {
        val a = ZoneEntity(
            id = "a",
            name = "North",
            description = "",
            groupName = "alpha",
            tagsCsv = "",
            polygonDraft = "1,1",
            polygonJson = "[{\"latitude\":1.0,\"longitude\":1.0}]",
            previewImagePath = null,
            createdAt = 1L,
            updatedAt = 2L
        )
        val b = a.copy(id = "b", polygonJson = "[{\"latitude\":2.0,\"longitude\":2.0}]")

        assertNotEquals(ZipBackupService.zoneIdentityKey(a), ZipBackupService.zoneIdentityKey(b))
    }

    @Test
    fun `image identity key tracks crop and file identity`() {
        val a = FindImageEntity(
            id = "a",
            findId = "find-1",
            imageUri = "file:///tmp/photo-a.jpg",
            sourceImageUri = null,
            cropLeft = 0.1f,
            cropTop = 0.2f,
            cropWidth = 0.5f,
            cropHeight = 0.5f,
            rotationDegrees = 90,
            createdAt = 1L,
            updatedAt = 2L
        )
        val b = a.copy(id = "b", imageUri = "file:///tmp/photo-b.jpg")

        assertNotEquals(ZipBackupService.imageIdentityKey(a), ZipBackupService.imageIdentityKey(b))
    }

    @Test
    fun `tracking log identity key ignores row id but keeps content`() {
        val a = TrackingLogEntity(
            id = "log-a",
            zoneId = "zone-1",
            timestamp = 100L,
            latitude = 50.0,
            longitude = 4.0,
            accuracyMeters = 3f,
            trackingSessionId = "session-a",
            captureIntervalMillis = 60_000L
        )
        val b = a.copy(id = "log-b")
        val changed = a.copy(id = "log-c", captureIntervalMillis = 120_000L)

        assertEquals(ZipBackupService.trackingLogIdentityKey(a), ZipBackupService.trackingLogIdentityKey(b))
        assertNotEquals(ZipBackupService.trackingLogIdentityKey(a), ZipBackupService.trackingLogIdentityKey(changed))
    }

    @Test
    fun `missing asset paths flags absent image payloads`() {
        val existingAsset = kotlin.io.path.createTempFile().toFile()
        try {
            val missing = ZipBackupService.missingAssetPaths(
                expectedAssetPaths = listOf("images/a.jpg", "images/b.jpg", "images/b.jpg"),
                extractedAssets = mapOf("images/a.jpg" to existingAsset)
            )

            assertEquals(listOf("images/b.jpg"), missing)
        } finally {
            existingAsset.delete()
        }
    }

    @Test
    fun `resolve restored find photo reuses imported image uri when asset matches`() {
        val restoredPhotoUri = ZipBackupService.resolveRestoredFindPhotoUri(
            photoAssetPath = "images/primary.jpg",
            copiedAssetUriByPath = mapOf(
                "images/primary.jpg" to "file:///managed/find_1.jpg",
                "images/source.jpg" to "file:///managed/source_1.jpg"
            )
        )

        assertEquals("file:///managed/find_1.jpg", restoredPhotoUri)
    }

    @Test
    fun `resolve restored find photo falls back to standalone photo copy`() {
        val restoredPhotoUri = ZipBackupService.resolveRestoredFindPhotoUri(
            photoAssetPath = "images/primary.jpg",
            copiedAssetUriByPath = emptyMap(),
            standalonePhotoUri = "file:///managed/find_standalone.jpg"
        )

        assertEquals("file:///managed/find_standalone.jpg", restoredPhotoUri)
    }

    @Test
    fun `normalize backup asset path accepts bundled image references from manifest`() {
        assertEquals("images/primary.jpg", ZipBackupService.normalizeBackupAssetPath("images/primary.jpg"))
        assertEquals("images/primary.jpg", ZipBackupService.normalizeBackupAssetPath("./images/primary.jpg"))
        assertEquals("images/primary.jpg", ZipBackupService.normalizeBackupAssetPath("images\\primary.jpg"))
        assertNull(ZipBackupService.normalizeBackupAssetPath("file:///data/user/0/app/cache/crop_1.jpg"))
    }

    @Test
    fun `resolve manifest asset path falls back to portable entity uri when explicit field missing`() {
        val existingAsset = kotlin.io.path.createTempFile().toFile()
        try {
            val resolved = ZipBackupService.resolveManifestAssetPath(
                explicitAssetPath = null,
                rawUri = "images\\primary.jpg",
                assets = mapOf("images/primary.jpg" to existingAsset)
            )

            assertEquals("images/primary.jpg", resolved)
        } finally {
            existingAsset.delete()
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class, DelicateCoroutinesApi::class)
    @Test
    fun `run backup export shifts work off caller thread`() = runBlocking {
        val callerThread = Thread.currentThread().name
        val exportThread = newSingleThreadContext("backup-export-test")
        try {
            val workerThread = ZipBackupService.runBackupExport(dispatcher = exportThread) {
                Thread.currentThread().name
            }

            assertTrue(workerThread.contains("backup-export-test"))
            assertNotEquals(callerThread, workerThread)
        } finally {
            exportThread.close()
        }
    }

    @Test
    fun `storage paths under managed root can distinguish display and original folders`() {
        val displayRef = ImageStorageService.createStorageReference("root-a", "display/photo.jpg")
        val originalRef = ImageStorageService.createStorageReference("root-a", "originals/photo.jpg")

        assertEquals("display/photo.jpg", ImageStorageService.relativePathFromReference(displayRef))
        assertEquals("originals/photo.jpg", ImageStorageService.relativePathFromReference(originalRef))
    }

    @Test
    fun `image asset uris keep display and distinct source variants`() {
        val image = FindImageEntity(
            id = "img-1",
            findId = "find-1",
            imageUri = "storage://root-a/display.jpg",
            storagePath = "display.jpg",
            sourceImageUri = "storage://root-a/source.jpg",
            cropLeft = 0.1f,
            cropTop = 0.2f,
            cropWidth = 0.3f,
            cropHeight = 0.4f,
            rotationDegrees = 90,
            createdAt = 1L,
            updatedAt = 2L
        )

        assertEquals(
            Pair("storage://root-a/display.jpg", "storage://root-a/source.jpg"),
            ZipBackupService.imageAssetUris(image)
        )
    }

    @Test
    fun `canonical image asset uri ignores duplicate source asset when display asset exists`() {
        val image = FindImageEntity(
            id = "img-1",
            findId = "find-1",
            imageUri = "storage://root-a/display.jpg",
            storagePath = "display.jpg",
            sourceImageUri = "storage://root-a/source.jpg",
            cropLeft = 0.1f,
            cropTop = 0.2f,
            cropWidth = 0.3f,
            cropHeight = 0.4f,
            rotationDegrees = 90,
            createdAt = 1L,
            updatedAt = 2L
        )

        assertEquals("storage://root-a/display.jpg", ZipBackupService.canonicalImageAssetUri(image))
        assertEquals(
            Pair("storage://root-a/display.jpg", "storage://root-a/source.jpg"),
            ZipBackupService.imageAssetUris(image)
        )
    }
}
