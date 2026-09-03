package be.wolf.metalfinds.data

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportSerializationTest {

    @Test
    fun payload_serializesToJson_withoutMissingSerializerCrash() {
        val entity = FindEntity(
            id = "find-serializer",
            createdAt = 1L,
            updatedAt = 2L,
            photoUri = "content://photo",
            latitude = 50.0,
            longitude = 4.0,
            gpsAccuracyMeters = 2.0f,
            foundAt = 3L,
            tagsCsv = "coin,test",
            notes = "note",
            status = "draft",
            zonePolygonDraft = null,
            zonePolygonDraftJson = null
        )

        val payload = ExportService.toPayload(entity)
        val json = Json.encodeToString(payload)

        assertTrue(json.contains("\"id\":\"find-serializer\""))
        assertTrue(json.contains("\"tags\":[\"coin\",\"test\"]"))
    }
}
