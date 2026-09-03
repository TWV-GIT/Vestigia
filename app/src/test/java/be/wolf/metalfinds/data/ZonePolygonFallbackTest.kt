package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ZonePolygonFallbackTest {

    @Test
    fun `fromStored does not crash on malformed payloads and falls back to empty`() {
        val brokenJson = "[{\"lat\":50.0,\"lng\":4.0}, {\"lat\":NaN"
        val brokenDraft = "oops\n50.0;4.0\n{},[]"

        val points = ZonePolygon.fromStored(brokenDraft, brokenJson)

        assertTrue(points.isEmpty())
    }

    @Test
    fun `fromJson returns empty list for null blank and invalid payloads`() {
        assertTrue(ZonePolygon.fromJson(null).isEmpty())
        assertTrue(ZonePolygon.fromJson("").isEmpty())
        assertTrue(ZonePolygon.fromJson("not-json").isEmpty())
    }

    @Test
    fun `fromJson skips malformed entries but keeps valid points`() {
        val json = """
            [
              {"lat":50.0,"lng":4.0},
              {"lat":"bad","lng":4.2},
              {"lat":50.2,"lng":4.4}
            ]
        """.trimIndent().replace("\n", "")

        val points = ZonePolygon.fromJson(json)

        assertEquals(2, points.size)
        assertEquals(50.0, points[0].latitude, 0.0001)
        assertEquals(4.4, points[1].longitude, 0.0001)
    }

    @Test
    fun `fromJson accepts variant key aliases and quoted numbers without crashing`() {
        val variantJson = """
            {
              "points": [
                {"longitude": "4.100", "latitude": "50.100"},
                {"lon":4.200,"lat":50.200},
                {"lat":50.300,"lng":"4.300"},
                {"lat": "NaN", "lng": 4.4},
                {"lat":999,"lng":4.5}
              ]
            }
        """.trimIndent().replace("\n", "")

        val points = ZonePolygon.fromJson(variantJson)

        assertEquals(3, points.size)
        assertEquals(50.100, points[0].latitude, 0.0001)
        assertEquals(4.200, points[1].longitude, 0.0001)
        assertEquals(50.300, points[2].latitude, 0.0001)
    }
}
