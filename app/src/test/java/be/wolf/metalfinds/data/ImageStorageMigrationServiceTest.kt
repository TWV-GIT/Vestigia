package be.wolf.metalfinds.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.concurrent.atomic.AtomicReference

class ImageStorageMigrationServiceTest {

    @Test
    fun `issue dedup key collapses duplicate reports for same owner asset`() {
        val displayFailureKey = ImageStorageMigrationService.issueDedupKey(
            ownerId = "img-1",
            rawReference = "file:///legacy/broken.jpg"
        )
        val fallbackFailureKey = ImageStorageMigrationService.issueDedupKey(
            ownerId = "img-1",
            rawReference = "file:///legacy/broken.jpg"
        )
        val differentOwnerKey = ImageStorageMigrationService.issueDedupKey(
            ownerId = "find-1",
            rawReference = "file:///legacy/broken.jpg"
        )

        assertEquals(displayFailureKey, fallbackFailureKey)
        org.junit.Assert.assertNotEquals(displayFailureKey, differentOwnerKey)
    }

    @Test
    fun `primary migration reuses migrated image row when find photo matched original image uri`() {
        val find = baseFind(photoUri = "file:///legacy/primary.jpg")
        val original = listOf(
            FindImageEntity(
                id = "img-1",
                findId = find.id,
                imageUri = "file:///legacy/primary.jpg",
                storagePath = null,
                sourceImageUri = "file:///legacy/source.jpg",
                cropLeft = 0.1f,
                cropTop = 0.2f,
                cropWidth = 0.5f,
                cropHeight = 0.5f,
                rotationDegrees = 0,
                createdAt = 1L,
                updatedAt = 1L
            )
        )
        val migrated = listOf(original.first().copy(imageUri = "storage://root-1/migrated.jpg", storagePath = "migrated.jpg", sourceImageUri = null))

        assertEquals(
            "storage://root-1/migrated.jpg",
            ImageStorageMigrationService.migratedPrimaryForFind(find, original, migrated)
        )
    }

    @Test
    fun `primary migration reuses migrated image row when find photo matched original source uri`() {
        val find = baseFind(photoUri = "file:///legacy/source.jpg")
        val original = listOf(
            FindImageEntity(
                id = "img-1",
                findId = find.id,
                imageUri = "file:///legacy/display.jpg",
                storagePath = null,
                sourceImageUri = "file:///legacy/source.jpg",
                cropLeft = null,
                cropTop = null,
                cropWidth = null,
                cropHeight = null,
                rotationDegrees = 0,
                createdAt = 1L,
                updatedAt = 1L
            )
        )
        val migrated = listOf(original.first().copy(imageUri = "storage://root-1/display.jpg", storagePath = "display.jpg", sourceImageUri = null))

        assertEquals(
            "storage://root-1/display.jpg",
            ImageStorageMigrationService.migratedPrimaryForFind(find, original, migrated)
        )
    }

    @Test
    fun `migration prefers display uri as canonical legacy asset when both legacy uris exist`() {
        val image = FindImageEntity(
            id = "img-1",
            findId = "find-1",
            imageUri = "file:///legacy/display.jpg",
            storagePath = null,
            sourceImageUri = "file:///legacy/source.jpg",
            cropLeft = 0.1f,
            cropTop = 0.2f,
            cropWidth = 0.5f,
            cropHeight = 0.5f,
            rotationDegrees = 90,
            createdAt = 1L,
            updatedAt = 1L
        )

        assertEquals("file:///legacy/display.jpg", ImageStorageMigrationService.displayLegacyUri(image))
        assertEquals("file:///legacy/source.jpg", ImageStorageMigrationService.sourceLegacyUri(image))
        assertEquals("file:///legacy/display.jpg", ImageStorageMigrationService.canonicalLegacyUri(image))
    }

    @Test
    fun `mixed legacy and modern cropped rows only clear source uri for legacy migrated rows`() {
        val legacyRow = FindImageEntity(
            id = "img-legacy",
            findId = "find-1",
            imageUri = "file:///legacy/display.jpg",
            storagePath = null,
            sourceImageUri = "content://imports/source.jpg",
            cropLeft = 0.1f,
            cropTop = 0.2f,
            cropWidth = 0.5f,
            cropHeight = 0.5f,
            rotationDegrees = 90,
            createdAt = 1L,
            updatedAt = 1L
        )
        val modernCroppedRow = FindImageEntity(
            id = "img-modern",
            findId = "find-1",
            imageUri = "storage://root-a/display/cropped.jpg",
            storagePath = "display/cropped.jpg",
            sourceImageUri = "storage://root-a/originals/original.jpg",
            cropLeft = 0.15f,
            cropTop = 0.25f,
            cropWidth = 0.45f,
            cropHeight = 0.35f,
            rotationDegrees = 0,
            createdAt = 1L,
            updatedAt = 1L
        )

        val legacyMigrated = ImageStorageMigrationService.normalizedMigratedImage(
            image = legacyRow,
            resolvedDisplayRef = "storage://root-a/display/migrated.jpg",
            legacySourceUri = ImageStorageMigrationService.sourceLegacyUri(legacyRow),
            updatedAt = 2L
        )

        assertEquals("file:///legacy/display.jpg", ImageStorageMigrationService.displayLegacyUri(legacyRow))
        assertEquals("content://imports/source.jpg", ImageStorageMigrationService.sourceLegacyUri(legacyRow))
        assertEquals("storage://root-a/display/migrated.jpg", legacyMigrated.imageUri)
        assertEquals("display/migrated.jpg", legacyMigrated.storagePath)
        assertNull(legacyMigrated.sourceImageUri)

        assertEquals(false, ImageStorageMigrationService.needsManagedMigration(modernCroppedRow.imageUri))
        assertEquals(false, ImageStorageMigrationService.needsManagedMigration(modernCroppedRow.sourceImageUri))
        assertNull(ImageStorageMigrationService.displayLegacyUri(modernCroppedRow))
        assertNull(ImageStorageMigrationService.sourceLegacyUri(modernCroppedRow))
        assertEquals("storage://root-a/display/cropped.jpg", modernCroppedRow.imageUri)
        assertEquals("storage://root-a/originals/original.jpg", modernCroppedRow.sourceImageUri)
    }

    @Test
    fun `migrated rows drop source image uri after canonical import succeeds`() {
        val image = FindImageEntity(
            id = "img-1",
            findId = "find-1",
            imageUri = "storage://root-a/display/display.jpg",
            storagePath = "display/display.jpg",
            sourceImageUri = "content://downloads/source.jpg",
            cropLeft = null,
            cropTop = null,
            cropWidth = null,
            cropHeight = null,
            rotationDegrees = 0,
            createdAt = 1L,
            updatedAt = 1L
        )

        val normalized = image.copy(
            imageUri = "storage://root-a/display/display.jpg",
            storagePath = ImageStorageService.relativePathFromReference("storage://root-a/display/display.jpg"),
            sourceImageUri = null,
            updatedAt = 2L
        )

        assertEquals("storage://root-a/display/display.jpg", normalized.imageUri)
        assertEquals("display/display.jpg", normalized.storagePath)
        assertNull(normalized.sourceImageUri)
    }

    @Test
    fun `legacy implicit storage ref gets pinned to original root and survives later root switch`() {
        val pinned = ImageStorageMigrationService.pinLegacyStorageReference(
            rawUri = "storage://photo.jpg",
            resolveLegacyRootId = { "root-a" }
        )
        val reparsedAfterSwitch = ImageStorageMigrationService.pinLegacyStorageReference(
            rawUri = pinned,
            resolveLegacyRootId = { "root-b" }
        )

        assertEquals("storage://root-a/photo.jpg", pinned)
        assertEquals("storage://root-a/photo.jpg", reparsedAfterSwitch)
        assertEquals(
            "root-a",
            ImageStorageService.parseStorageReference(reparsedAfterSwitch)?.rootId
        )
    }

    @Test
    fun `migration pins legacy implicit ref to old owner when storage root switched before first resolution`() {
        val currentRootId = AtomicReference("root-new")
        val remembered = mutableMapOf<String, String>()
        val rootsWithAsset = mapOf(
            "root-old" to setOf("photo.jpg"),
            "root-new" to emptySet()
        )

        val resolveLegacyRootId: (String) -> String = { relativePath ->
            ImageStorageService.resolveLegacyImplicitRootId(
                relativePath = relativePath,
                currentRootId = { currentRootId.get() },
                rememberedLegacyRootId = remembered::get,
                candidateRootIds = { listOf("root-old", "root-new") },
                rootHasRelativePath = { rootId, candidate -> rootsWithAsset[rootId].orEmpty().contains(candidate) },
                rememberLegacyRootId = { candidate, rootId -> remembered[candidate] = rootId }
            )
        }

        val pinnedAfterSwitch = ImageStorageMigrationService.pinLegacyStorageReference(
            rawUri = "storage://photo.jpg",
            resolveLegacyRootId = resolveLegacyRootId
        )

        currentRootId.set("root-future")

        val reparsedPinned = ImageStorageMigrationService.pinLegacyStorageReference(
            rawUri = pinnedAfterSwitch,
            resolveLegacyRootId = resolveLegacyRootId
        )

        assertEquals("storage://root-old/photo.jpg", pinnedAfterSwitch)
        assertEquals("storage://root-old/photo.jpg", reparsedPinned)
        assertEquals(mapOf("photo.jpg" to "root-old"), remembered)
    }

    @Test
    fun `migrateOne returns null instead of throwing when import fails`() {
        val deleted = mutableListOf<String>()

        val migrated = ImageStorageMigrationService.migrateOne(
            rawUri = "file:///legacy/photo.jpg",
            assetKind = ImageStorageService.AssetKind.DISPLAY,
            isStorageReference = { false },
            pinLegacyStorageReference = { error("should not pin legacy storage refs") },
            openInputStream = { ByteArrayInputStream(byteArrayOf(1, 2, 3)) },
            importIntoStorage = { _, _, _ -> error("Storage root unavailable") },
            deleteLegacyIfManaged = deleted::add
        )

        assertNull(migrated)
        assertEquals(emptyList<String>(), deleted)
    }

    @Test
    fun `migrateOne deletes legacy file after successful import`() {
        val deleted = mutableListOf<String>()
        val payload = byteArrayOf(7, 8, 9)
        var importedExtension: String? = null
        var importedPayload: ByteArray? = null
        var importedKind: ImageStorageService.AssetKind? = null

        val migrated = ImageStorageMigrationService.migrateOne(
            rawUri = "file:///legacy/photo.png",
            assetKind = ImageStorageService.AssetKind.ORIGINAL,
            isStorageReference = { false },
            pinLegacyStorageReference = { error("should not pin legacy storage refs") },
            openInputStream = { ByteArrayInputStream(payload) },
            importIntoStorage = { input, extension, assetKind ->
                importedExtension = extension
                importedPayload = input.readBytes()
                importedKind = assetKind
                "storage://root-a/migrated.png"
            },
            deleteLegacyIfManaged = deleted::add
        )

        assertEquals("storage://root-a/migrated.png", migrated)
        assertEquals("png", importedExtension)
        assertArrayEquals(payload, importedPayload)
        assertEquals(ImageStorageService.AssetKind.ORIGINAL, importedKind)
        assertEquals(listOf("file:///legacy/photo.png"), deleted)
    }

    private fun baseFind(photoUri: String?) = FindEntity(
        id = "find-1",
        createdAt = 1L,
        updatedAt = 1L,
        photoUri = photoUri,
        photoStoragePath = null,
        latitude = null,
        longitude = null,
        gpsAccuracyMeters = null,
        foundAt = 1L,
        tagsCsv = "coin",
        notes = "note",
        status = "draft",
        zonePolygonDraft = null,
        zonePolygonDraftJson = null,
        groupName = "",
        acquiredAt = null,
        zoneName = "Field"
    )
}
