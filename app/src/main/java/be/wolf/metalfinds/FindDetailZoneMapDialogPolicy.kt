package be.wolf.metalfinds

import androidx.compose.runtime.Composable

internal object FindDetailZoneMapDialogPolicy {
    @Composable
    fun topBarInsets() = FullScreenMapOverlayPolicy.topBarInsets()

    @Composable
    fun contentInsets() = FullScreenMapOverlayPolicy.contentInsets()

    const val showTrackingRecordingControl: Boolean = false
    const val showTrackingDataVisibilityControl: Boolean = true
}
