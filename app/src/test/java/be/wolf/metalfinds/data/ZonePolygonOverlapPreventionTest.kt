package be.wolf.metalfinds.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZonePolygonOverlapPreventionTest {

    @Test
    fun `candidate segment is blocked when it crosses an existing zone boundary`() {
        val draftPoints = listOf(ZonePoint(50.0, 4.0))
        val candidate = ZonePoint(50.0, 4.03)
        val existingZone = listOf(
            ZonePoint(49.99, 4.015),
            ZonePoint(50.01, 4.015),
            ZonePoint(50.01, 4.025),
            ZonePoint(49.99, 4.025)
        )

        assertTrue(
            ZonePolygon.wouldSegmentOverlapExistingZone(
                existingDraftPoints = draftPoints,
                candidatePoint = candidate,
                otherZonePolygons = listOf(existingZone)
            )
        )
    }

    @Test
    fun `candidate segment is blocked when endpoint lands inside an existing zone`() {
        val draftPoints = listOf(ZonePoint(50.0, 4.0))
        val candidate = ZonePoint(50.0, 4.02)
        val existingZone = listOf(
            ZonePoint(49.99, 4.015),
            ZonePoint(50.01, 4.015),
            ZonePoint(50.01, 4.025),
            ZonePoint(49.99, 4.025)
        )

        assertTrue(
            ZonePolygon.wouldSegmentOverlapExistingZone(
                existingDraftPoints = draftPoints,
                candidatePoint = candidate,
                otherZonePolygons = listOf(existingZone)
            )
        )
    }

    @Test
    fun `candidate segment is allowed when it stays clear of existing zones`() {
        val draftPoints = listOf(ZonePoint(50.0, 4.0))
        val candidate = ZonePoint(50.0, 4.01)
        val existingZone = listOf(
            ZonePoint(49.99, 4.015),
            ZonePoint(50.01, 4.015),
            ZonePoint(50.01, 4.025),
            ZonePoint(49.99, 4.025)
        )

        assertFalse(
            ZonePolygon.wouldSegmentOverlapExistingZone(
                existingDraftPoints = draftPoints,
                candidatePoint = candidate,
                otherZonePolygons = listOf(existingZone)
            )
        )
    }
}
