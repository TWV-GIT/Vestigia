package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadyGateTest {

    private fun baseFind() = FindEntity(
        id = "find-1",
        createdAt = 1L,
        updatedAt = 1L,
        photoUri = "content://photo",
        latitude = 50.0,
        longitude = 4.0,
        gpsAccuracyMeters = 5f,
        foundAt = 1L,
        tagsCsv = "coin,old",
        notes = "test",
        status = "draft",
        zonePolygonDraft = "50.0000,4.0000\n50.0000,4.0005\n50.0005,4.0000",
        zonePolygonDraftJson = null,
        zoneName = "Home"
    )

    @Test
    fun evaluate_successPath_whenAllCriteriaMet() {
        val result = ReadyGate.evaluate(baseFind())

        assertTrue(result.ok)
        assertTrue(result.failures.isEmpty())
    }

    @Test
    fun evaluate_failsMissingPhoto() {
        val result = ReadyGate.evaluate(baseFind().copy(photoUri = null))

        assertFalse(result.ok)
        assertTrue(result.failures.contains(ReadyGateFailure.MissingPhoto))
    }

    @Test
    fun evaluate_failsMissingLocation() {
        val result = ReadyGate.evaluate(baseFind().copy(latitude = null, longitude = null))

        assertFalse(result.ok)
        assertTrue(result.failures.contains(ReadyGateFailure.MissingLocation))
    }

    @Test
    fun evaluate_failsLowGpsAccuracy() {
        val result = ReadyGate.evaluate(baseFind().copy(gpsAccuracyMeters = 120f))

        assertFalse(result.ok)
        assertTrue(result.failures.contains(ReadyGateFailure.LowGpsAccuracy))
    }

    @Test
    fun evaluate_failsEmptyTags() {
        val result = ReadyGate.evaluate(baseFind().copy(tagsCsv = " ,  , "))

        assertFalse(result.ok)
        assertTrue(result.failures.contains(ReadyGateFailure.EmptyTags))
    }

    @Test
    fun evaluate_failsMissingZoneAssignment() {
        val result = ReadyGate.evaluate(baseFind().copy(zoneName = "undefined"))

        assertFalse(result.ok)
        assertTrue(result.failures.contains(ReadyGateFailure.MissingZoneAssignment))
    }

    @Test
    fun evaluate_acceptsMissingLegacyZonePolygon_whenZoneAssignmentExists() {
        val result = ReadyGate.evaluate(baseFind().copy(zonePolygonDraft = "", zonePolygonDraftJson = null, zoneName = "Home"))

        assertTrue(result.ok)
        assertTrue(result.failures.isEmpty())
    }

    @Test
    fun evaluate_collectsMultipleFailures() {
        val result = ReadyGate.evaluate(
            baseFind().copy(
                photoUri = null,
                tagsCsv = "",
                gpsAccuracyMeters = null,
                zonePolygonDraft = "",
                zonePolygonDraftJson = null,
                zoneName = "undefined"
            )
        )

        assertFalse(result.ok)
        assertEquals(
            setOf(
                ReadyGateFailure.MissingPhoto,
                ReadyGateFailure.LowGpsAccuracy,
                ReadyGateFailure.EmptyTags,
                ReadyGateFailure.MissingZoneAssignment
            ),
            result.failures.toSet()
        )
    }
}
