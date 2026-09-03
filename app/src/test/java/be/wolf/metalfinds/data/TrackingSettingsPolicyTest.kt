package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrackingSettingsPolicyTest {

    @Test
    fun `interval millis conversion clamps while preserving custom values`() {
        assertEquals(2_000L, TrackingSettingsPolicy.intervalMillisFromSeconds(0))
        assertEquals(4_000L, TrackingSettingsPolicy.intervalMillisFromSeconds(4))
        assertEquals(7_000L, TrackingSettingsPolicy.intervalMillisFromSeconds(7))
        assertEquals(30_000L, TrackingSettingsPolicy.intervalMillisFromSeconds(2_000))
    }

    @Test
    fun `interval allowed values are exactly requested stops`() {
        assertEquals(listOf(2, 5, 10, 30), TrackingSettingsPolicy.intervalSliderStops)
        assertEquals(listOf(1, 2, 5, 10, 20), TrackingSettingsPolicy.heatmapTileSliderStops)
        assertEquals(2, TrackingSettingsPolicy.intervalSecondsFromMillis(1_000L))
        assertEquals(6, TrackingSettingsPolicy.intervalSecondsFromMillis(6_000L))
        assertEquals(28, TrackingSettingsPolicy.intervalSecondsFromMillis(28_000L))
    }

    @Test
    fun `parse clamped int sanitizes digits and applies bounds`() {
        assertEquals(30, TrackingSettingsPolicy.parseClampedIntOrNull("30m", 1..30))
        assertEquals(100, TrackingSettingsPolicy.parseClampedIntOrNull("9999", 0..100))
        assertNull(TrackingSettingsPolicy.parseClampedIntOrNull("", 0..100))
    }

    @Test
    fun `sanitize digits input keeps only first three digits`() {
        assertEquals("123", TrackingSettingsPolicy.sanitizeDigitsInput("a1b2c3d4"))
    }

    @Test
    fun `snapToAllowedValue uses requested discrete stops`() {
        assertEquals(10, TrackingSettingsPolicy.snapToAllowedValue(12, TrackingSettingsPolicy.intervalSliderStops, TrackingSettingsPolicy.intervalSecondsRange))
        assertEquals(30, TrackingSettingsPolicy.snapToAllowedValue(28, TrackingSettingsPolicy.intervalSliderStops, TrackingSettingsPolicy.intervalSecondsRange))
        assertEquals(20, TrackingSettingsPolicy.snapToAllowedValue(37, TrackingSettingsPolicy.heatmapTileSliderStops, TrackingSettingsPolicy.heatmapTileMetersRange))
    }

    @Test
    fun `manual draft input stays unsnapped until commit and can commit thirty seconds`() {
        assertEquals("3", TrackingSettingsPolicy.sanitizeDigitsInput("3"))
        assertEquals("30", TrackingSettingsPolicy.sanitizeDigitsInput("30"))
        assertEquals(
            30,
            TrackingSettingsPolicy.commitManualDraftInput(
                input = "30",
                manualValueRange = TrackingSettingsPolicy.intervalSecondsRange,
                sliderStops = TrackingSettingsPolicy.intervalSliderStops
            )
        )
    }

    @Test
    fun `manual draft input commits exact clamped values without snapping`() {
        assertEquals(
            3,
            TrackingSettingsPolicy.commitManualDraftInput(
                input = "3",
                manualValueRange = TrackingSettingsPolicy.intervalSecondsRange,
                sliderStops = TrackingSettingsPolicy.intervalSliderStops
            )
        )
        assertEquals(
            37,
            TrackingSettingsPolicy.commitManualDraftInput(
                input = "37",
                manualValueRange = TrackingSettingsPolicy.heatmapTileMetersRange,
                sliderStops = TrackingSettingsPolicy.heatmapTileSliderStops
            )
        )
        assertNull(
            TrackingSettingsPolicy.commitManualDraftInput(
                input = "",
                manualValueRange = TrackingSettingsPolicy.intervalSecondsRange,
                sliderStops = TrackingSettingsPolicy.intervalSliderStops
            )
        )
    }

    @Test
    fun `slider mapping uses equal index spacing independent of numeric gaps`() {
        assertEquals(0, TrackingSettingsPolicy.sliderIndexForValue(2, TrackingSettingsPolicy.intervalSliderStops))
        assertEquals(1, TrackingSettingsPolicy.sliderIndexForValue(5, TrackingSettingsPolicy.intervalSliderStops))
        assertEquals(2, TrackingSettingsPolicy.sliderIndexForValue(10, TrackingSettingsPolicy.intervalSliderStops))
        assertEquals(3, TrackingSettingsPolicy.sliderIndexForValue(30, TrackingSettingsPolicy.intervalSliderStops))
        assertEquals(30, TrackingSettingsPolicy.valueForSliderIndex(3, TrackingSettingsPolicy.intervalSliderStops))
        assertEquals(20, TrackingSettingsPolicy.valueForSliderIndex(4, TrackingSettingsPolicy.heatmapTileSliderStops))
        assertEquals(75, TrackingSettingsPolicy.valueForSliderIndex(3, TrackingSettingsPolicy.transparencySliderStops))
    }

    @Test
    fun `normalizeHeatmapGradientThresholds sorts clamps and separates values`() {
        assertEquals(
            TrackingSettingsPolicy.HeatmapGradientThresholds(0, 1, 2, 3),
            TrackingSettingsPolicy.normalizeHeatmapGradientThresholds(listOf(-5, 0, 0, 2))
        )
        assertEquals(
            TrackingSettingsPolicy.HeatmapGradientThresholds(96, 97, 98, 99),
            TrackingSettingsPolicy.normalizeHeatmapGradientThresholds(listOf(99, 99, 99, 99))
        )
    }

    @Test
    fun `heatmap gradient inputs clamp to two digits`() {
        assertEquals(
            "12",
            TrackingSettingsPolicy.sanitizeDigitsInput(
                input = "1a2b3c",
                maxDigits = TrackingSettingsPolicy.HEATMAP_GRADIENT_MAX_DIGITS
            )
        )
        assertEquals(
            99,
            TrackingSettingsPolicy.parseClampedIntOrNull(
                input = "123",
                range = TrackingSettingsPolicy.heatmapGradientThresholdMinutesRange,
                maxDigits = TrackingSettingsPolicy.HEATMAP_GRADIENT_MAX_DIGITS
            )
        )
    }

    @Test
    fun `tracking defaults match requested heatmap configuration`() {
        assertEquals(10, TrackingSettingsPolicy.DEFAULT_INTERVAL_SECONDS)
        assertEquals(20, TrackingSettingsPolicy.DEFAULT_HEATMAP_TILE_METERS)
        assertEquals(50, TrackingSettingsPolicy.DEFAULT_HEATMAP_ALPHA_PERCENT)
        assertEquals(
            TrackingSettingsPolicy.HeatmapGradientThresholds(0, 1, 2, 5),
            TrackingSettingsPolicy.DEFAULT_HEATMAP_GRADIENT_THRESHOLDS
        )
    }

    @Test
    fun `unknown heatmap color mode falls back to gradient`() {
        assertEquals(
            TrackingHeatmapColorMode.GRADIENT,
            TrackingHeatmapColorMode.fromStorageValue("unknown")
        )
    }
}
