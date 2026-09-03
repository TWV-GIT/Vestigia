package be.wolf.metalfinds

internal const val FIND_ADD_LONG_PRESS_MILLIS = 2_000L
internal const val CAPTURE_MAP_SINGLE_POINT_SPAN_METERS = 500.0

internal data class CapturePreviewGps(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float?
)

internal fun requiresManualLocationForApply(
    automaticGps: CapturePreviewGps?,
    requireLocationSelectionWhenMissingGps: Boolean
): Boolean = requireLocationSelectionWhenMissingGps && automaticGps == null

internal fun shouldUseInlineImportLocationMap(
    showMap: Boolean,
    automaticGps: CapturePreviewGps?,
    requireLocationSelectionWhenMissingGps: Boolean
): Boolean = showMap && (!requireLocationSelectionWhenMissingGps || automaticGps != null)

internal object CaptureLocationSelectionPolicy {
    fun effectiveSelection(autoGps: CapturePreviewGps?, manualGps: CapturePreviewGps?): CapturePreviewGps? =
        manualGps ?: autoGps
}

internal fun resolveSavePhotoGps(selectedGps: CapturePreviewGps?, fallbackGps: CapturePreviewGps?): CapturePreviewGps? =
    selectedGps ?: fallbackGps

internal fun normalizeQuarterTurns(rotationDegrees: Int): Int = ((rotationDegrees / 90) % 4 + 4) % 4

internal object FindAddEntryPolicy {
    fun shouldOpenImportChooser(pressDurationMillis: Long, thresholdMillis: Long = FIND_ADD_LONG_PRESS_MILLIS): Boolean =
        pressDurationMillis >= thresholdMillis
}

internal data class ImportedFindQueueProgress(
    val currentUri: String?,
    val remainingUris: List<String>
)

internal data class ImportedReviewState(
    val currentUri: String,
    val remainingUris: List<String>
)

internal object ImportedFindQueuePolicy {
    fun start(importedUris: List<String>): ImportedFindQueueProgress =
        ImportedFindQueueProgress(importedUris.firstOrNull(), importedUris.drop(1))

    fun advance(remainingUris: List<String>): ImportedFindQueueProgress =
        ImportedFindQueueProgress(remainingUris.firstOrNull(), remainingUris.drop(1))
}

internal object ImportedFindPrefillPolicy {
    fun resolveInitialTimestamp(metadataTimestampMillis: Long?, nowMillis: Long): Long = metadataTimestampMillis ?: nowMillis
}

internal object CaptureMapViewportPolicy {
    fun spanMeters(autoGps: CapturePreviewGps?, manualGps: CapturePreviewGps?): Double {
        if (autoGps == null && manualGps == null) return CAPTURE_MAP_SINGLE_POINT_SPAN_METERS
        if (autoGps == null || manualGps == null) return CAPTURE_MAP_SINGLE_POINT_SPAN_METERS
        val earthRadiusMeters = 6_371_000.0
        val dLat = Math.toRadians(manualGps.latitude - autoGps.latitude)
        val dLon = Math.toRadians(manualGps.longitude - autoGps.longitude)
        val startLat = Math.toRadians(autoGps.latitude)
        val endLat = Math.toRadians(manualGps.latitude)
        val a = kotlin.math.sin(dLat / 2).let { it * it } +
            kotlin.math.sin(dLon / 2).let { it * it } * kotlin.math.cos(startLat) * kotlin.math.cos(endLat)
        val c = 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
        val distanceMeters = earthRadiusMeters * c
        return (distanceMeters * 1.6).coerceAtLeast(30.0)
    }

    fun center(autoGps: CapturePreviewGps?, manualGps: CapturePreviewGps?): Pair<Double, Double>? {
        return when {
            autoGps != null && manualGps != null -> ((autoGps.latitude + manualGps.latitude) / 2.0) to ((autoGps.longitude + manualGps.longitude) / 2.0)
            manualGps != null -> manualGps.latitude to manualGps.longitude
            autoGps != null -> autoGps.latitude to autoGps.longitude
            else -> null
        }
    }
}
