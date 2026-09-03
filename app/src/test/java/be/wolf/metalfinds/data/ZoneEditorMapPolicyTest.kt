package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZoneEditorMapPolicyTest {

    @Test
    fun `initialCenter uses gps fix when coordinates exist`() {
        val center = ZoneEditorMapPolicy.initialCenter(51.1, 4.2)

        assertEquals(51.1, center.latitude, 0.0)
        assertEquals(4.2, center.longitude, 0.0)
        assertTrue(center.usedGpsFix)
    }

    @Test
    fun `initialCenter falls back to default when gps is missing`() {
        val center = ZoneEditorMapPolicy.initialCenter(null, null)

        assertEquals(50.0, center.latitude, 0.0)
        assertEquals(4.0, center.longitude, 0.0)
        assertFalse(center.usedGpsFix)
    }

    @Test
    fun `initialCenter falls back when latitude is missing`() {
        val center = ZoneEditorMapPolicy.initialCenter(null, 4.2)

        assertEquals(50.0, center.latitude, 0.0)
        assertEquals(4.0, center.longitude, 0.0)
        assertFalse(center.usedGpsFix)
    }

    @Test
    fun `initialCenter falls back when longitude is missing`() {
        val center = ZoneEditorMapPolicy.initialCenter(51.1, null)

        assertEquals(50.0, center.latitude, 0.0)
        assertEquals(4.0, center.longitude, 0.0)
        assertFalse(center.usedGpsFix)
    }
}
