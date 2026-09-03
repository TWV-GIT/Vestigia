package be.wolf.metalfinds.data

import android.Manifest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackingPermissionPolicyTest {

    @Test
    fun `foreground permissions require notifications on android 13 and newer`() {
        assertEquals(
            listOf(Manifest.permission.ACCESS_FINE_LOCATION),
            TrackingPermissionPolicy.foregroundPermissions(sdkInt = 32)
        )
        assertEquals(
            listOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.POST_NOTIFICATIONS
            ),
            TrackingPermissionPolicy.foregroundPermissions(sdkInt = 33)
        )
    }

    @Test
    fun `background location permission is only exposed on android 10 and newer`() {
        assertNull(TrackingPermissionPolicy.backgroundLocationPermissionOrNull(sdkInt = 28))
        assertEquals(
            Manifest.permission.ACCESS_BACKGROUND_LOCATION,
            TrackingPermissionPolicy.backgroundLocationPermissionOrNull(sdkInt = 29)
        )
    }

    @Test
    fun `background access state uses runtime prompt on android 10`() {
        val state = TrackingPermissionPolicy.backgroundAccessState(
            sdkInt = 29,
            hasFineLocation = true,
            hasBackgroundLocation = false
        )

        assertFalse(state.hasFullBackgroundAccess)
        assertFalse(state.canTrackReliablyWhileLocked)
        assertTrue(state.shouldExplainUpgrade)
        assertEquals(TrackingPermissionPolicy.BackgroundAccessRequestType.RUNTIME_PERMISSION, state.requestType)
    }

    @Test
    fun `background access state uses app settings handoff on android 11 and newer`() {
        val state = TrackingPermissionPolicy.backgroundAccessState(
            sdkInt = 35,
            hasFineLocation = true,
            hasBackgroundLocation = false
        )

        assertFalse(state.hasFullBackgroundAccess)
        assertFalse(state.canTrackReliablyWhileLocked)
        assertTrue(state.shouldExplainUpgrade)
        assertEquals(TrackingPermissionPolicy.BackgroundAccessRequestType.APP_SETTINGS, state.requestType)
    }

    @Test
    fun `background access state is fully capable below android 10 when foreground location exists`() {
        val state = TrackingPermissionPolicy.backgroundAccessState(
            sdkInt = 28,
            hasFineLocation = true,
            hasBackgroundLocation = false
        )

        assertTrue(state.hasFullBackgroundAccess)
        assertTrue(state.canTrackReliablyWhileLocked)
        assertFalse(state.shouldExplainUpgrade)
        assertEquals(TrackingPermissionPolicy.BackgroundAccessRequestType.NONE, state.requestType)
    }

    @Test
    fun `background location prompt only shows when fine location exists and background access is missing`() {
        assertFalse(
            TrackingPermissionPolicy.shouldPromptForBackgroundLocation(
                sdkInt = 28,
                hasFineLocation = true,
                hasBackgroundLocation = false
            )
        )
        assertFalse(
            TrackingPermissionPolicy.shouldPromptForBackgroundLocation(
                sdkInt = 33,
                hasFineLocation = false,
                hasBackgroundLocation = false
            )
        )
        assertFalse(
            TrackingPermissionPolicy.shouldPromptForBackgroundLocation(
                sdkInt = 33,
                hasFineLocation = true,
                hasBackgroundLocation = true
            )
        )
        assertTrue(
            TrackingPermissionPolicy.shouldPromptForBackgroundLocation(
                sdkInt = 33,
                hasFineLocation = true,
                hasBackgroundLocation = false
            )
        )
    }
}
