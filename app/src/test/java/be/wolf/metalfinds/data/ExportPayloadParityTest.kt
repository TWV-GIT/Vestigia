package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExportPayloadParityTest {

    @Test
    fun toPayload_containsAllExpectedFields_afterDataModelChanges() {
        val entity = FindEntity(
            id = "find-42",
            createdAt = 100L,
            updatedAt = 200L,
            photoUri = "content://example/photo.jpg",
            latitude = 50.8503,
            longitude = 4.3517,
            gpsAccuracyMeters = 3.5f,
            foundAt = 300L,
            tagsCsv = "coin, bronze, , test",
            notes = "near old tree",
            status = "ready",
            zonePolygonDraft = "50.0,4.0\n50.0,4.001\n50.001,4.0",
            zonePolygonDraftJson = "[{\"lat\":50.0,\"lng\":4.0},{\"lat\":50.0,\"lng\":4.001},{\"lat\":50.001,\"lng\":4.0}]",
            zoneName = "Home"
        )

        val payload = ExportService.toPayload(entity)

        assertEquals("find-42", payload.id)
        assertEquals("content://example/photo.jpg", payload.photoUri)
        assertEquals(50.8503, payload.latitude!!, 0.0)
        assertEquals(4.3517, payload.longitude!!, 0.0)
        assertEquals(3.5f, payload.gpsAccuracyMeters!!, 0f)
        assertEquals(300L, payload.foundAt)
        assertEquals(listOf("coin", "bronze", "test"), payload.tags)
        assertEquals("near old tree", payload.notes)
        assertEquals("ready", payload.status)
        assertEquals(true, payload.ready)
        assertEquals(emptyList<String>(), payload.readinessReasons)
        assertEquals("50.0,4.0\n50.0,4.001\n50.001,4.0", payload.zonePolygonDraft)
        assertEquals("[{\"lat\":50.0,\"lng\":4.0},{\"lat\":50.0,\"lng\":4.001},{\"lat\":50.001,\"lng\":4.0}]", payload.zonePolygonDraftJson)
    }

    @Test
    fun toPayload_preservesNullableFields() {
        val entity = FindEntity(
            id = "find-43",
            createdAt = 1L,
            updatedAt = 1L,
            photoUri = null,
            latitude = null,
            longitude = null,
            gpsAccuracyMeters = null,
            foundAt = 2L,
            tagsCsv = "",
            notes = "",
            status = "draft",
            zonePolygonDraft = null,
            zonePolygonDraftJson = null
        )

        val payload = ExportService.toPayload(entity)

        assertNull(payload.photoUri)
        assertNull(payload.latitude)
        assertNull(payload.longitude)
        assertNull(payload.gpsAccuracyMeters)
        assertEquals(emptyList<String>(), payload.tags)
        assertEquals(false, payload.ready)
        assertEquals(
            setOf("photo_required", "missing_zone_assignment"),
            payload.readinessReasons.toSet()
        )
        assertNull(payload.zonePolygonDraft)
        assertNull(payload.zonePolygonDraftJson)
    }
}
