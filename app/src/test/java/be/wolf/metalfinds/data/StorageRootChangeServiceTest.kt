package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Test

class StorageRootChangeServiceTest {

    @Test
    fun `copy plan counts migrated source copies retained in previous roots`() {
        val plan = StorageRootChangeService.CopyPlan(
            refMap = mapOf("storage://root-old/display/find.jpg" to "storage://root-new/display/find.jpg"),
            movedCount = 1,
            skippedCount = 0,
            failedRefs = emptyList(),
            sourceRootIdsByRef = mapOf(
                "storage://root-old/display/find.jpg" to "root-old",
                "storage://root-new/display/already-there.jpg" to "root-new"
            )
        )

        assertEquals(1, plan.retainedSourceCopyCount(setOf("root-old")))
    }

    @Test
    fun `buildMigrationRequests collects only managed find display image and source refs`() {
        val requests = StorageRootChangeService.buildMigrationRequests(
            findings = listOf(
                sampleFind(photoUri = "storage://root-a/display/find.jpg"),
                sampleFind(id = "find-2", photoUri = "file:///legacy.jpg")
            ),
            images = listOf(
                sampleImage(
                    id = "img-1",
                    imageUri = "storage://root-a/display/image.jpg",
                    sourceImageUri = "storage://root-a/originals/image.jpg"
                ),
                sampleImage(id = "img-2", imageUri = "file:///legacy-display.jpg", sourceImageUri = null)
            )
        )

        assertEquals(
            listOf(
                StorageRootChangeService.RefRequest("storage://root-a/display/find.jpg", ImageStorageService.AssetKind.DISPLAY),
                StorageRootChangeService.RefRequest("storage://root-a/display/image.jpg", ImageStorageService.AssetKind.DISPLAY),
                StorageRootChangeService.RefRequest("storage://root-a/originals/image.jpg", ImageStorageService.AssetKind.ORIGINAL)
            ),
            requests
        )
    }

    private fun sampleFind(id: String = "find-1", photoUri: String?): FindEntity = FindEntity(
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
        zonePolygonDraftJson = null,
        groupName = "",
        acquiredAt = null,
        zoneName = "Field"
    )

    private fun sampleImage(id: String, imageUri: String, sourceImageUri: String?): FindImageEntity = FindImageEntity(
        id = id,
        findId = "find-1",
        imageUri = imageUri,
        sourceImageUri = sourceImageUri,
        createdAt = 1L,
        updatedAt = 1L
    )
}
