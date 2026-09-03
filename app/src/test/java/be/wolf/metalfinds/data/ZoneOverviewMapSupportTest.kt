package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ZoneOverviewMapSupportTest {

    @Test
    fun `centroids ignores zones with malformed or empty polygon json`() {
        val now = System.currentTimeMillis()
        val zones = listOf(
            ZoneEntity("z1", "A", "", "", "", "[]", "[]", null, now, now),
            ZoneEntity("z2", "B", "", "", "", "not-json", "not-json", null, now, now),
            ZoneEntity(
                "z3",
                "C",
                "",
                "",
                "",
                "[{\"lat\":50.0,\"lng\":4.0},{\"lat\":50.2,\"lng\":4.2}]",
                "[{\"lat\":50.0,\"lng\":4.0},{\"lat\":50.2,\"lng\":4.2}]",
                null,
                now,
                now
            )
        )

        val centroids = ZoneOverviewMapSupport.centroids(zones)

        assertEquals(1, centroids.size)
        assertEquals(50.1, centroids.first().latitude, 0.0001)
        assertEquals(4.1, centroids.first().longitude, 0.0001)
    }

    @Test
    fun `project keeps points bounded when all centroids are identical`() {
        val identical = listOf(
            ZonePoint(50.0, 4.0),
            ZonePoint(50.0, 4.0)
        )

        val projected = ZoneOverviewMapSupport.project(identical)

        assertEquals(2, projected.size)
        assertTrue(projected.all { it.x in 0f..1f && it.y in 0f..1f })
    }

    @Test
    fun `project returns empty list for empty input`() {
        assertTrue(ZoneOverviewMapSupport.project(emptyList()).isEmpty())
    }

    @Test
    fun `project maps min and max corners to normalized bounds`() {
        val projected = ZoneOverviewMapSupport.project(
            listOf(
                ZonePoint(51.0, 3.0),
                ZonePoint(49.0, 5.0)
            )
        )

        assertEquals(2, projected.size)
        assertEquals(0f, projected[0].x, 0.0001f)
        assertEquals(0f, projected[0].y, 0.0001f)
        assertEquals(1f, projected[1].x, 0.0001f)
        assertEquals(1f, projected[1].y, 0.0001f)
    }
}
