package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ZoneListPresentationPolicyTest {
    @Test
    fun `findCountsByZoneName groups case insensitively`() {
        val finds = listOf(
            findEntity(id = "1", zoneName = "Alpha"),
            findEntity(id = "2", zoneName = " alpha "),
            findEntity(id = "3", zoneName = "Beta")
        )

        val counts = ZoneListPresentationPolicy.findCountsByZoneName(finds)

        assertEquals(2, counts["alpha"])
        assertEquals(1, counts["beta"])
    }

    @Test
    fun `sortByFindCount orders zones by linked find total descending`() {
        val zones = listOf(
            zoneEntity(id = "1", name = "Alpha"),
            zoneEntity(id = "2", name = "Beta"),
            zoneEntity(id = "3", name = "Gamma")
        )
        val counts = mapOf(
            "alpha" to 1,
            "beta" to 3,
            "gamma" to 2
        )

        val sorted = ZoneListPresentationPolicy.sortByFindCount(
            zones = zones,
            findCountsByZoneName = counts,
            descending = true
        )

        assertEquals(listOf("Beta", "Gamma", "Alpha"), sorted.map { it.name })
    }

    private fun findEntity(id: String, zoneName: String) = FindEntity(
        id = id,
        createdAt = 0L,
        updatedAt = 0L,
        photoUri = null,
        latitude = null,
        longitude = null,
        gpsAccuracyMeters = null,
        foundAt = 0L,
        tagsCsv = "",
        notes = "",
        zonePolygonDraft = null,
        zonePolygonDraftJson = null,
        zoneName = zoneName
    )

    private fun zoneEntity(id: String, name: String) = ZoneEntity(
        id = id,
        name = name,
        description = "",
        groupName = "",
        tagsCsv = "",
        polygonDraft = "",
        polygonJson = "",
        createdAt = 0L,
        updatedAt = 0L
    )
}
