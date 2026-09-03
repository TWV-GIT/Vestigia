package be.wolf.metalfinds

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptureMapViewportPolicyTest {

    @Test
    fun `single automatic fix uses center on me zoom span`() {
        val autoGps = CapturePreviewGps(
            latitude = 51.0,
            longitude = 4.0,
            accuracyMeters = 6f
        )

        val span = CaptureMapViewportPolicy.spanMeters(autoGps = autoGps, manualGps = null)

        assertEquals(CAPTURE_MAP_SINGLE_POINT_SPAN_METERS, span, 0.0001)
    }

    @Test
    fun `single manual fix uses same default span`() {
        val manualGps = CapturePreviewGps(
            latitude = 51.0,
            longitude = 4.0,
            accuracyMeters = null
        )

        val span = CaptureMapViewportPolicy.spanMeters(autoGps = null, manualGps = manualGps)

        assertEquals(CAPTURE_MAP_SINGLE_POINT_SPAN_METERS, span, 0.0001)
    }

    @Test
    fun `separate auto and manual fixes still return a usable positive span`() {
        val autoGps = CapturePreviewGps(
            latitude = 51.0,
            longitude = 4.0,
            accuracyMeters = 6f
        )
        val manualGps = CapturePreviewGps(
            latitude = 51.002,
            longitude = 4.003,
            accuracyMeters = null
        )

        val span = CaptureMapViewportPolicy.spanMeters(autoGps = autoGps, manualGps = manualGps)

        assertTrue(span >= 30.0)
    }
}
