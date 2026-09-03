package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ZonePolygonResetStateTest {

    @Test
    fun `reset draft state keeps parsed points empty and invalid`() {
        val clearedDraft = ""

        val parsed = ZonePolygon.parseDraft(clearedDraft)
        val area = ZonePolygon.computeArea(parsed)
        val status = ZonePolygon.validate(parsed)

        assertTrue(parsed.isEmpty())
        assertEquals(0.0, area.squareMeters, 0.0)
        assertEquals(0.0, area.hectares, 0.0)
        assertEquals(ZoneValidationStatus.INVALID, status)
    }

    @Test
    fun `reset save format serializes to empty json array`() {
        val clearedDraft = "   \n  "

        val parsed = ZonePolygon.parseDraft(clearedDraft)
        val json = ZonePolygon.toJson(parsed)

        assertEquals("[]", json)
        assertTrue(ZonePolygon.fromJson(json).isEmpty())
    }
}
