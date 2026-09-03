package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExportImageProtectionPolicyTest {

    @Test
    fun `non-exported finds do not protect any photos`() {
        val find = sampleFind(status = FindStatusPolicy.DRAFT, exportedAt = 400L, updatedAt = 300L, createdAt = 200L)
        val images = listOf(
            sampleImage(id = "older", createdAt = 100L),
            sampleImage(id = "newer", createdAt = 350L)
        )

        assertNull(ExportImageProtectionPolicy.exportCutoff(find))
        assertEquals(emptySet<String>(), ExportImageProtectionPolicy.protectedImageIds(find, images))
    }

    @Test
    fun `exported finds protect photos up to exportedAt`() {
        val find = sampleFind(status = FindStatusPolicy.EXPORTED, exportedAt = 250L, updatedAt = 300L, createdAt = 200L)
        val images = listOf(
            sampleImage(id = "older", createdAt = 100L),
            sampleImage(id = "equal", createdAt = 250L),
            sampleImage(id = "newer", createdAt = 260L)
        )

        assertEquals(250L, ExportImageProtectionPolicy.exportCutoff(find))
        assertEquals(setOf("older", "equal"), ExportImageProtectionPolicy.protectedImageIds(find, images))
    }

    @Test
    fun `legacy exported finds fall back to updatedAt only when status is exported`() {
        val find = sampleFind(status = FindStatusPolicy.EXPORTED, exportedAt = null, updatedAt = 250L, createdAt = 200L)
        val images = listOf(
            sampleImage(id = "older", createdAt = 100L),
            sampleImage(id = "newer", createdAt = 260L)
        )

        assertEquals(250L, ExportImageProtectionPolicy.exportCutoff(find))
        assertEquals(setOf("older"), ExportImageProtectionPolicy.protectedImageIds(find, images))
    }

    private fun sampleFind(
        status: String,
        exportedAt: Long?,
        updatedAt: Long,
        createdAt: Long
    ) = FindEntity(
        id = "find-1",
        createdAt = createdAt,
        updatedAt = updatedAt,
        photoUri = null,
        latitude = null,
        longitude = null,
        gpsAccuracyMeters = null,
        foundAt = createdAt,
        tagsCsv = "",
        notes = "",
        status = status,
        exportedAt = exportedAt,
        zonePolygonDraft = null,
        zonePolygonDraftJson = null
    )

    private fun sampleImage(id: String, createdAt: Long) = FindImageEntity(
        id = id,
        findId = "find-1",
        imageUri = "file://$id.jpg",
        createdAt = createdAt,
        updatedAt = createdAt
    )
}
