package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ZoneBatchEditPolicyTest {

    @Test
    fun `addTag updates selected zones only with normalized tag semantics`() {
        val zones = sampleZones()

        val updated = ZoneBatchEditPolicy.addTag(
            zones = zones,
            selectedZoneIds = setOf("zone-a", "zone-c"),
            tagToAdd = " Coin "
        )

        assertEquals("coin,roman", updated.first { it.id == "zone-a" }.tagsCsv)
        assertEquals("lead,roman", updated.first { it.id == "zone-b" }.tagsCsv)
        assertEquals("coin", updated.first { it.id == "zone-c" }.tagsCsv)
    }

    @Test
    fun `removeTag updates selected zones only`() {
        val zones = sampleZones()

        val updated = ZoneBatchEditPolicy.removeTag(
            zones = zones,
            selectedZoneIds = setOf("zone-a", "zone-b"),
            tagToRemove = "ROMAN"
        )

        assertEquals("", updated.first { it.id == "zone-a" }.tagsCsv)
        assertEquals("lead", updated.first { it.id == "zone-b" }.tagsCsv)
        assertEquals("", updated.first { it.id == "zone-c" }.tagsCsv)
    }

    @Test
    fun `applyGroup updates selected zones only and ignores blank group edits`() {
        val zones = sampleZones()

        val updated = ZoneBatchEditPolicy.applyGroup(
            zones = zones,
            selectedZoneIds = setOf("zone-b"),
            groupName = "  north-sector "
        )

        assertEquals("north-sector", updated.first { it.id == "zone-b" }.groupName)
        assertEquals("south", updated.first { it.id == "zone-a" }.groupName)
        assertEquals("", updated.first { it.id == "zone-c" }.groupName)

        val unchanged = ZoneBatchEditPolicy.applyGroup(updated, setOf("zone-a"), "   ")
        assertEquals(updated, unchanged)
    }

    private fun sampleZones(): List<ZoneEntity> = listOf(
        zone(id = "zone-a", group = "south", tags = "roman"),
        zone(id = "zone-b", group = "west", tags = "lead,roman"),
        zone(id = "zone-c", group = "", tags = "")
    )

    private fun zone(id: String, group: String, tags: String): ZoneEntity = ZoneEntity(
        id = id,
        name = id,
        description = "",
        groupName = group,
        tagsCsv = tags,
        polygonDraft = "[]",
        polygonJson = "[]",
        createdAt = 0L,
        updatedAt = 0L
    )
}
