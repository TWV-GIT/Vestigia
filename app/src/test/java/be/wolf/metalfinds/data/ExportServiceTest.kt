package be.wolf.metalfinds.data

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportServiceTest {
    @Test
    fun payload_serializes_with_kotlinx_serialization() {
        val find = FindEntity(
            id = "find-1",
            createdAt = 1L,
            updatedAt = 1L,
            photoUri = "file://photo.jpg",
            latitude = 50.0,
            longitude = 4.0,
            gpsAccuracyMeters = 3.5f,
            foundAt = 2L,
            tagsCsv = "coin,silver",
            notes = "test note",
            status = "draft",
            zonePolygonDraft = null,
            zonePolygonDraftJson = null,
            groupName = "group-a",
            acquiredAt = 3L,
            zoneName = "zone-a"
        )

        val payload = ExportService.toPayload(find)
        val json = Json.encodeToString(payload)

        assertTrue(json.contains("\"id\":\"find-1\""))
        assertTrue(json.contains("\"tags\":[\"coin\",\"silver\"]"))
    }
}
