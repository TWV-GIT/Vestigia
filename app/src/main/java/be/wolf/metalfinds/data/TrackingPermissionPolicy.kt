package be.wolf.metalfinds.data

import android.annotation.SuppressLint
import android.Manifest

@SuppressLint("InlinedApi")
object TrackingPermissionPolicy {
    enum class BackgroundAccessRequestType {
        NONE,
        RUNTIME_PERMISSION,
        APP_SETTINGS
    }

    data class BackgroundAccessState(
        val hasFullBackgroundAccess: Boolean,
        val canTrackReliablyWhileLocked: Boolean,
        val shouldExplainUpgrade: Boolean,
        val requestType: BackgroundAccessRequestType
    )

    fun foregroundPermissions(sdkInt: Int): List<String> = buildList {
        add(Manifest.permission.ACCESS_FINE_LOCATION)
        if (sdkInt >= 33) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun backgroundLocationPermissionOrNull(sdkInt: Int): String? =
        Manifest.permission.ACCESS_BACKGROUND_LOCATION.takeIf { sdkInt >= 29 }

    fun backgroundAccessState(
        sdkInt: Int,
        hasFineLocation: Boolean,
        hasBackgroundLocation: Boolean
    ): BackgroundAccessState {
        if (sdkInt < 29) {
            return BackgroundAccessState(
                hasFullBackgroundAccess = hasFineLocation,
                canTrackReliablyWhileLocked = hasFineLocation,
                shouldExplainUpgrade = false,
                requestType = BackgroundAccessRequestType.NONE
            )
        }
        if (!hasFineLocation) {
            return BackgroundAccessState(
                hasFullBackgroundAccess = false,
                canTrackReliablyWhileLocked = false,
                shouldExplainUpgrade = false,
                requestType = BackgroundAccessRequestType.NONE
            )
        }
        if (hasBackgroundLocation) {
            return BackgroundAccessState(
                hasFullBackgroundAccess = true,
                canTrackReliablyWhileLocked = true,
                shouldExplainUpgrade = false,
                requestType = BackgroundAccessRequestType.NONE
            )
        }
        return BackgroundAccessState(
            hasFullBackgroundAccess = false,
            canTrackReliablyWhileLocked = false,
            shouldExplainUpgrade = true,
            requestType = if (sdkInt == 29) {
                BackgroundAccessRequestType.RUNTIME_PERMISSION
            } else {
                BackgroundAccessRequestType.APP_SETTINGS
            }
        )
    }

    fun shouldPromptForBackgroundLocation(sdkInt: Int, hasFineLocation: Boolean, hasBackgroundLocation: Boolean): Boolean =
        sdkInt >= 29 && hasFineLocation && !hasBackgroundLocation
}
