package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Test

class TrackingPreferencesTest {

    @Test
    fun `shared transparency value wins over legacy values`() {
        assertEquals(
            33,
            TrackingPreferences.resolveTransparencyPercent(
                hasSharedTransparency = true,
                sharedTransparencyPercent = 33,
                hasLegacyHeatmapAlpha = true,
                legacyHeatmapAlphaPercent = 44,
                hasLegacyTrackAlpha = true,
                legacyTrackAlphaPercent = 55,
                displayMode = TrackingDisplayMode.TRACK
            )
        )
    }

    @Test
    fun `legacy transparency migration follows current display mode when both old values exist`() {
        assertEquals(
            80,
            TrackingPreferences.resolveTransparencyPercent(
                hasSharedTransparency = false,
                sharedTransparencyPercent = 0,
                hasLegacyHeatmapAlpha = true,
                legacyHeatmapAlphaPercent = 40,
                hasLegacyTrackAlpha = true,
                legacyTrackAlphaPercent = 80,
                displayMode = TrackingDisplayMode.TRACK
            )
        )
        assertEquals(
            40,
            TrackingPreferences.resolveTransparencyPercent(
                hasSharedTransparency = false,
                sharedTransparencyPercent = 0,
                hasLegacyHeatmapAlpha = true,
                legacyHeatmapAlphaPercent = 40,
                hasLegacyTrackAlpha = true,
                legacyTrackAlphaPercent = 80,
                displayMode = TrackingDisplayMode.HEATMAP
            )
        )
    }

    @Test
    fun `legacy transparency migration uses single available old value`() {
        assertEquals(
            60,
            TrackingPreferences.resolveTransparencyPercent(
                hasSharedTransparency = false,
                sharedTransparencyPercent = 0,
                hasLegacyHeatmapAlpha = false,
                legacyHeatmapAlphaPercent = 0,
                hasLegacyTrackAlpha = true,
                legacyTrackAlphaPercent = 60,
                displayMode = TrackingDisplayMode.HEATMAP
            )
        )
        assertEquals(
            70,
            TrackingPreferences.resolveTransparencyPercent(
                hasSharedTransparency = false,
                sharedTransparencyPercent = 0,
                hasLegacyHeatmapAlpha = true,
                legacyHeatmapAlphaPercent = 70,
                hasLegacyTrackAlpha = false,
                legacyTrackAlphaPercent = 0,
                displayMode = TrackingDisplayMode.TRACK
            )
        )
    }

    @Test
    fun `legacy transparency migration clamps and defaults safely`() {
        assertEquals(
            100,
            TrackingPreferences.resolveTransparencyPercent(
                hasSharedTransparency = false,
                sharedTransparencyPercent = 0,
                hasLegacyHeatmapAlpha = true,
                legacyHeatmapAlphaPercent = 130,
                hasLegacyTrackAlpha = false,
                legacyTrackAlphaPercent = 0,
                displayMode = TrackingDisplayMode.HEATMAP
            )
        )
        assertEquals(
            TrackingPreferences.DEFAULT_TRANSPARENCY_PERCENT,
            TrackingPreferences.resolveTransparencyPercent(
                hasSharedTransparency = false,
                sharedTransparencyPercent = 0,
                hasLegacyHeatmapAlpha = false,
                legacyHeatmapAlphaPercent = 0,
                hasLegacyTrackAlpha = false,
                legacyTrackAlphaPercent = 0,
                displayMode = TrackingDisplayMode.TRACK
            )
        )
    }
}
