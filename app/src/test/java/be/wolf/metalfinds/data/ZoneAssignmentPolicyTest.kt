package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ZoneAssignmentPolicyTest {

    @Test
    fun `assignZoneIdOrNull returns first matching zone for point in polygon`() {
        val inside = ZonePoint(50.0005, 4.0005)
        val zones = listOf(
            squareZone(id = "zone-a", originLat = 50.0, originLng = 4.0),
            squareZone(id = "zone-b", originLat = 50.01, originLng = 4.01)
        )

        val assigned = ZoneAssignmentPolicy.assignZoneIdOrNull(
            latitude = inside.latitude,
            longitude = inside.longitude,
            zones = zones
        )

        assertEquals("zone-a", assigned)
    }

    @Test
    fun `assignZoneIdOrNull returns null when point is outside all zones`() {
        val zones = listOf(squareZone(id = "zone-a", originLat = 50.0, originLng = 4.0))

        val assigned = ZoneAssignmentPolicy.assignZoneIdOrNull(
            latitude = 51.0,
            longitude = 5.0,
            zones = zones
        )

        assertNull(assigned)
    }

    @Test
    fun `assignZoneIdOrNull returns zone when point lies on polygon boundary`() {
        val zones = listOf(squareZone(id = "zone-a", originLat = 50.0, originLng = 4.0))

        val assigned = ZoneAssignmentPolicy.assignZoneIdOrNull(
            latitude = 50.0005,
            longitude = 4.0,
            zones = zones
        )

        assertEquals("zone-a", assigned)
    }

    @Test
    fun `assignZoneIdOrNull returns zone when point is exactly on polygon vertex`() {
        val zones = listOf(squareZone(id = "zone-a", originLat = 50.0, originLng = 4.0))

        val assigned = ZoneAssignmentPolicy.assignZoneIdOrNull(
            latitude = 50.0,
            longitude = 4.0,
            zones = zones
        )

        assertEquals("zone-a", assigned)
    }

    @Test
    fun `assignZoneIdOrNull returns null when coordinates are undefined`() {
        val zones = listOf(squareZone(id = "zone-a", originLat = 50.0, originLng = 4.0))

        assertNull(ZoneAssignmentPolicy.assignZoneIdOrNull(latitude = null, longitude = 4.0, zones = zones))
        assertNull(ZoneAssignmentPolicy.assignZoneIdOrNull(latitude = 50.0, longitude = null, zones = zones))
    }

    private fun squareZone(id: String, originLat: Double, originLng: Double): ZoneEntity {
        val points = listOf(
            ZonePoint(originLat, originLng),
            ZonePoint(originLat, originLng + 0.001),
            ZonePoint(originLat + 0.001, originLng + 0.001),
            ZonePoint(originLat + 0.001, originLng)
        )
        return ZoneEntity(
            id = id,
            name = "Zone $id",
            description = "",
            groupName = "",
            tagsCsv = "",
            polygonDraft = ZonePolygon.toDraftText(points),
            polygonJson = ZonePolygon.toJson(points),
            createdAt = 1L,
            updatedAt = 1L
        )
    }
}
