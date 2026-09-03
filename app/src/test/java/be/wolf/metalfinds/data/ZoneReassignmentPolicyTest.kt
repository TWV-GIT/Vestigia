package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertSame
import org.junit.Test

class ZoneReassignmentPolicyTest {

    @Test
    fun `resolveZoneName returns undefined when point is outside all zones`() {
        val zoneName = ZoneReassignmentPolicy.resolveZoneName(
            latitude = 51.0,
            longitude = 5.0,
            zones = listOf(sampleZone(id = "zone-a", name = "North Field", updatedAt = 10L))
        )

        assertEquals(ZoneReassignmentPolicy.UNDEFINED_ZONE_NAME, zoneName)
    }

    @Test
    fun `reassignFindsToZones clears deleted zone assignments when no zone still contains the find`() {
        val deletedZoneFind = sampleFind(id = "find-deleted", latitude = 50.0005, longitude = 4.0005, zoneName = "North Field")

        val reassigned = ZoneReassignmentPolicy.reassignFindsToZones(
            finds = listOf(deletedZoneFind),
            zones = emptyList(),
            updatedAt = 55L
        )

        assertEquals(ZoneReassignmentPolicy.UNDEFINED_ZONE_NAME, reassigned.single().zoneName)
        assertEquals(55L, reassigned.single().updatedAt)
        assertEquals(FindStatusPolicy.DRAFT, reassigned.single().status)
        assertNotSame(deletedZoneFind, reassigned.single())
    }

    @Test
    fun `reassignFindsToZones resets ready finds to draft when delete flow clears their zone`() {
        val deletedZoneFind = sampleFind(
            id = "find-ready",
            latitude = 50.0005,
            longitude = 4.0005,
            zoneName = "North Field",
            status = FindStatusPolicy.READY
        )

        val reassigned = ZoneReassignmentPolicy.reassignFindsToZones(
            finds = listOf(deletedZoneFind),
            zones = emptyList(),
            updatedAt = 77L,
            options = ZoneReassignmentPolicy.ReassignmentOptions(
                resetReadyStatusWhenZoneBecomesUndefined = true
            )
        )

        assertEquals(ZoneReassignmentPolicy.UNDEFINED_ZONE_NAME, reassigned.single().zoneName)
        assertEquals(FindStatusPolicy.DRAFT, reassigned.single().status)
        assertEquals(77L, reassigned.single().updatedAt)
    }

    @Test
    fun `reassignFindsToZones preserves ready status outside delete flow`() {
        val deletedZoneFind = sampleFind(
            id = "find-ready",
            latitude = 50.0005,
            longitude = 4.0005,
            zoneName = "North Field",
            status = FindStatusPolicy.READY
        )

        val reassigned = ZoneReassignmentPolicy.reassignFindsToZones(
            finds = listOf(deletedZoneFind),
            zones = emptyList(),
            updatedAt = 88L
        )

        assertEquals(ZoneReassignmentPolicy.UNDEFINED_ZONE_NAME, reassigned.single().zoneName)
        assertEquals(FindStatusPolicy.READY, reassigned.single().status)
        assertEquals(88L, reassigned.single().updatedAt)
    }

    @Test
    fun `reassignFindsToZones updates matching finds and leaves unchanged finds untouched`() {
        val zones = listOf(
            sampleZone(id = "zone-a", name = "North Field", updatedAt = 10L),
            sampleZone(
                id = "zone-b",
                name = "South Field",
                updatedAt = 20L,
                polygon = listOf(
                    ZonePoint(50.002, 4.002),
                    ZonePoint(50.002, 4.003),
                    ZonePoint(50.003, 4.003),
                    ZonePoint(50.003, 4.002)
                )
            )
        )
        val findInsideNewZone = sampleFind(id = "find-a", latitude = 50.0005, longitude = 4.0005, zoneName = "undefined")
        val findAlreadyCorrect = sampleFind(id = "find-b", latitude = 50.0025, longitude = 4.0025, zoneName = "South Field")

        val reassigned = ZoneReassignmentPolicy.reassignFindsToZones(
            finds = listOf(findInsideNewZone, findAlreadyCorrect),
            zones = zones,
            updatedAt = 99L
        )

        assertEquals("North Field", reassigned[0].zoneName)
        assertEquals(99L, reassigned[0].updatedAt)
        assertNotSame(findInsideNewZone, reassigned[0])

        assertSame(findAlreadyCorrect, reassigned[1])
    }

    private fun sampleZone(
        id: String,
        name: String,
        updatedAt: Long,
        polygon: List<ZonePoint> = listOf(
            ZonePoint(50.0, 4.0),
            ZonePoint(50.0, 4.001),
            ZonePoint(50.001, 4.001),
            ZonePoint(50.001, 4.0)
        )
    ): ZoneEntity = ZoneEntity(
        id = id,
        name = name,
        description = "",
        groupName = "",
        tagsCsv = "",
        polygonDraft = ZonePolygon.toDraftText(polygon),
        polygonJson = ZonePolygon.toJson(polygon),
        previewImagePath = null,
        createdAt = 1L,
        updatedAt = updatedAt
    )

    private fun sampleFind(
        id: String,
        latitude: Double,
        longitude: Double,
        zoneName: String,
        status: String = FindStatusPolicy.DRAFT
    ): FindEntity = FindEntity(
        id = id,
        createdAt = 1L,
        updatedAt = 1L,
        photoUri = null,
        photoStoragePath = null,
        latitude = latitude,
        longitude = longitude,
        gpsAccuracyMeters = null,
        foundAt = 1L,
        tagsCsv = "",
        notes = "",
        status = status,
        zonePolygonDraft = null,
        zonePolygonDraftJson = null,
        groupName = "",
        acquiredAt = null,
        zoneName = zoneName
    )
}
