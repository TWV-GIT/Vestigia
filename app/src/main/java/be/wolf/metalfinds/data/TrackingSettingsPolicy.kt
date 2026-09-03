package be.wolf.metalfinds.data

object TrackingSettingsPolicy {
    const val MAX_DIGITS = 3
    const val HEATMAP_GRADIENT_MAX_DIGITS = 2

    data class HeatmapGradientThresholds(
        val threshold1Minutes: Int,
        val threshold2Minutes: Int,
        val threshold3Minutes: Int,
        val threshold4Minutes: Int
    ) {
        val asList: List<Int> = listOf(threshold1Minutes, threshold2Minutes, threshold3Minutes, threshold4Minutes)
    }

    val intervalSliderStops: List<Int> = listOf(2, 5, 10, 30)
    val intervalSecondsRange: IntRange = intervalSliderStops.first()..intervalSliderStops.last()
    val intervalSliderSecondsRange: IntRange = 0 until intervalSliderStops.size

    val heatmapTileMetersRange: IntRange = 1..999
    val heatmapTileSliderMetersRange: IntRange = 1..20
    val heatmapTileSliderStops: List<Int> = listOf(1, 2, 5, 10, 20)

    val transparencyPercentRange: IntRange = 0..100
    val transparencySliderStops: List<Int> = listOf(0, 25, 50, 75, 100)

    val heatmapAlphaPercentRange: IntRange = transparencyPercentRange
    val heatmapAlphaSliderStops: List<Int> = transparencySliderStops

    val trackAlphaPercentRange: IntRange = transparencyPercentRange
    val trackAlphaSliderStops: List<Int> = transparencySliderStops

    val heatmapGradientThresholdMinutesRange: IntRange = 0..99

    const val DEFAULT_INTERVAL_SECONDS = 10
    const val DEFAULT_HEATMAP_TILE_METERS = 20
    const val DEFAULT_HEATMAP_ALPHA_PERCENT = 50
    const val DEFAULT_TRACK_ALPHA_PERCENT = 100
    val DEFAULT_HEATMAP_GRADIENT_THRESHOLDS = HeatmapGradientThresholds(
        threshold1Minutes = 0,
        threshold2Minutes = 1,
        threshold3Minutes = 2,
        threshold4Minutes = 5
    )

    fun intervalMillisFromSeconds(seconds: Int): Long =
        clampIntervalSeconds(seconds).toLong() * 1_000L

    fun intervalSecondsFromMillis(intervalMillis: Long): Int =
        clampIntervalSeconds((intervalMillis / 1_000L).toInt())

    fun clampIntervalSeconds(seconds: Int): Int = seconds.coerceIn(intervalSecondsRange.first, intervalSecondsRange.last)

    fun clampHeatmapTileMeters(tileSize: Int): Int = tileSize.coerceIn(heatmapTileMetersRange.first, heatmapTileMetersRange.last)

    fun clampTransparencyPercent(alphaPercent: Int): Int = alphaPercent.coerceIn(transparencyPercentRange.first, transparencyPercentRange.last)

    fun clampHeatmapAlphaPercent(alphaPercent: Int): Int = clampTransparencyPercent(alphaPercent)

    fun clampTrackAlphaPercent(alphaPercent: Int): Int = clampTransparencyPercent(alphaPercent)

    fun normalizeHeatmapGradientThresholds(values: List<Int>): HeatmapGradientThresholds {
        val sorted = values
            .take(4)
            .map { it.coerceIn(heatmapGradientThresholdMinutesRange.first, heatmapGradientThresholdMinutesRange.last) }
            .sorted()
            .toMutableList()
            .apply {
                while (size < 4) {
                    add(DEFAULT_HEATMAP_GRADIENT_THRESHOLDS.asList[size])
                }
            }

        for (index in 1 until sorted.size) {
            sorted[index] = maxOf(sorted[index], sorted[index - 1] + 1)
        }
        val overflow = (sorted.last() - heatmapGradientThresholdMinutesRange.last).coerceAtLeast(0)
        if (overflow > 0) {
            for (index in sorted.indices) {
                sorted[index] -= overflow
            }
            sorted[0] = sorted[0].coerceAtLeast(heatmapGradientThresholdMinutesRange.first)
            for (index in 1 until sorted.size) {
                sorted[index] = maxOf(sorted[index], sorted[index - 1] + 1)
            }
        }

        return HeatmapGradientThresholds(
            threshold1Minutes = sorted[0],
            threshold2Minutes = sorted[1],
            threshold3Minutes = sorted[2],
            threshold4Minutes = sorted[3]
        )
    }

    fun sanitizeDigitsInput(input: String, maxDigits: Int = MAX_DIGITS): String =
        digitChars(input).take(maxDigits)

    fun parseClampedIntOrNull(
        input: String,
        range: IntRange,
        maxDigits: Int = MAX_DIGITS
    ): Int? {
        val digits = digitChars(input)
        if (digits.isEmpty()) return null

        val sanitized = digits.take(maxDigits)
        val parsed = digits.toIntOrNull()
            ?: sanitized.toIntOrNull()
            ?: return null

        return parsed.coerceIn(range.first, range.last)
    }

    private fun digitChars(input: String): String = input.filter(Char::isDigit)

    fun snapToAllowedValue(
        value: Int,
        stops: List<Int>,
        sliderRange: IntRange
    ): Int {
        val clamped = value.coerceIn(sliderRange.first, sliderRange.last)
        return nearestAllowedValue(clamped, stops.filter { it in sliderRange })
    }

    fun commitManualDraftInput(
        input: String,
        manualValueRange: IntRange,
        @Suppress("UNUSED_PARAMETER")
        sliderStops: List<Int>
    ): Int? = parseClampedIntOrNull(input, manualValueRange)

    fun sliderIndexForValue(value: Int, stops: List<Int>): Int {
        val allowed = allowedSliderStops(stops)
        if (allowed.isEmpty()) return 0
        val snapped = nearestAllowedValue(value, allowed)
        return allowed.indexOf(snapped).coerceAtLeast(0)
    }

    fun valueForSliderIndex(index: Int, stops: List<Int>): Int {
        val allowed = allowedSliderStops(stops)
        if (allowed.isEmpty()) return index
        return allowed[index.coerceIn(0, allowed.lastIndex)]
    }

    fun allowedSliderStops(stops: List<Int>): List<Int> = stops.distinct().sorted()

    private fun nearestAllowedValue(value: Int, stops: List<Int>): Int {
        val allowed = stops.distinct().sorted()
        if (allowed.isEmpty()) return value
        return allowed.minWithOrNull(compareBy<Int> { kotlin.math.abs(it - value) }.thenBy { it }) ?: value
    }
}
