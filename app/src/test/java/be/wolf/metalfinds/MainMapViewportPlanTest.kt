package be.wolf.metalfinds

import be.wolf.metalfinds.data.ZonePoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MainMapViewportPlanTest {

    @Test
    fun `single point uses fixed center and zoom`() {
        val plan = mainMapViewportPlan(listOf(ZonePoint(50.1, 4.2)))

        assertNotNull(plan)
        assertNull(plan?.bounds)
        assertEquals(50.1, plan?.center?.latitude ?: 0.0, 0.0)
        assertEquals(4.2, plan?.center?.longitude ?: 0.0, 0.0)
        assertEquals(15.0, plan?.zoom ?: 0.0, 0.0)
    }

    @Test
    fun `very tight clusters use fixed center and zoom instead of bounds`() {
        val plan = mainMapViewportPlan(
            listOf(
                ZonePoint(50.1000, 4.2000),
                ZonePoint(50.1008, 4.2007)
            )
        )

        assertNotNull(plan)
        assertNull(plan?.bounds)
        assertEquals(50.1004, plan?.center?.latitude ?: 0.0, 0.000001)
        assertEquals(4.20035, plan?.center?.longitude ?: 0.0, 0.000001)
        assertEquals(15.0, plan?.zoom ?: 0.0, 0.0)
    }

    @Test
    fun `separated points use bounding box fit`() {
        val plan = mainMapViewportPlan(
            listOf(
                ZonePoint(50.0, 4.0),
                ZonePoint(50.05, 4.06)
            )
        )

        assertNotNull(plan)
        assertNotNull(plan?.bounds)
        assertNull(plan?.center)
        assertNull(plan?.zoom)
        assertEquals(50.05, plan?.bounds?.latNorth ?: 0.0, 0.0)
        assertEquals(4.06, plan?.bounds?.lonEast ?: 0.0, 0.0)
        assertEquals(50.0, plan?.bounds?.latSouth ?: 0.0, 0.0)
        assertEquals(4.0, plan?.bounds?.lonWest ?: 0.0, 0.0)
    }
}
