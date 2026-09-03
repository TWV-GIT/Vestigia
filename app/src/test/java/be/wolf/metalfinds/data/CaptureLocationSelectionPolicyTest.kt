package be.wolf.metalfinds

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CaptureLocationSelectionPolicyTest {

    @Test
    fun `manual gps overrides automatic gps`() {
        val auto = CapturePreviewGps(50.0, 4.0, 8f)
        val manual = CapturePreviewGps(51.0, 5.0, null)

        assertEquals(manual, CaptureLocationSelectionPolicy.effectiveSelection(auto, manual))
    }

    @Test
    fun `automatic gps is used when manual selection absent`() {
        val auto = CapturePreviewGps(50.0, 4.0, 8f)

        assertEquals(auto, CaptureLocationSelectionPolicy.effectiveSelection(auto, null))
        assertNull(CaptureLocationSelectionPolicy.effectiveSelection(null, null))
    }
}
