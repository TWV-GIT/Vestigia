package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocationServiceTest {

    @Test
    fun `deriveGpsFix returns permission denied when location permission is missing`() {
        val fix = LocationService.deriveGpsFix(
            hasFinePermission = false,
            latitude = 51.2,
            longitude = 4.4,
            accuracyMeters = 7f
        )

        assertEquals(LocationCaptureState.PERMISSION_DENIED, fix.state)
        assertNull(fix.latitude)
        assertNull(fix.longitude)
        assertNull(fix.accuracyMeters)
    }

    @Test
    fun `deriveGpsFix returns unavailable when permission is granted but no fix exists`() {
        val fix = LocationService.deriveGpsFix(
            hasFinePermission = true,
            latitude = null,
            longitude = null,
            accuracyMeters = null
        )

        assertEquals(LocationCaptureState.UNAVAILABLE, fix.state)
        assertNull(fix.latitude)
        assertNull(fix.longitude)
        assertNull(fix.accuracyMeters)
    }

    @Test
    fun `deriveGpsFix returns exact when permission and coordinates are available`() {
        val fix = LocationService.deriveGpsFix(
            hasFinePermission = true,
            latitude = 51.2,
            longitude = 4.4,
            accuracyMeters = 7f
        )

        assertEquals(LocationCaptureState.EXACT, fix.state)
        assertEquals(51.2, fix.latitude!!, 0.0)
        assertEquals(4.4, fix.longitude!!, 0.0)
        assertEquals(7f, fix.accuracyMeters!!)
    }
}
