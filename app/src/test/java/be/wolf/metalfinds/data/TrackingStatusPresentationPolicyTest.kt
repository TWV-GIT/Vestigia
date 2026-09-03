package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrackingStatusPresentationPolicyTest {

    @Test
    fun `map inline status only shows outside zones while tracking is active`() {
        assertEquals(
            "Outside saved zones; nothing logged",
            TrackingStatusPresentationPolicy.mapInlineStatusMessage(
                trackingActive = true,
                serviceStatusMessage = "Outside saved zones; nothing logged",
                outsideZonesMessage = "Outside saved zones; nothing logged"
            )
        )
        assertNull(
            TrackingStatusPresentationPolicy.mapInlineStatusMessage(
                trackingActive = false,
                serviceStatusMessage = "Tracking off",
                outsideZonesMessage = "Outside saved zones; nothing logged"
            )
        )
        assertNull(
            TrackingStatusPresentationPolicy.mapInlineStatusMessage(
                trackingActive = true,
                serviceStatusMessage = "Waiting for a usable GPS fix",
                outsideZonesMessage = "Outside saved zones; nothing logged"
            )
        )
    }
}
