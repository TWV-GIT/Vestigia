package be.wolf.metalfinds.data

import android.content.Context
import java.util.UUID
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

enum class TrackingDisplayMode(val storageValue: String) {
    HEATMAP("heatmap"),
    TRACK("track");

    companion object {
        fun fromStorageValue(value: String?): TrackingDisplayMode =
            entries.firstOrNull { it.storageValue == value } ?: HEATMAP
    }
}

enum class TrackingHeatmapColorMode(val storageValue: String) {
    SINGLE_COLOR("single_color"),
    GRADIENT("gradient");

    companion object {
        fun fromStorageValue(value: String?): TrackingHeatmapColorMode =
            entries.firstOrNull { it.storageValue == value } ?: GRADIENT
    }
}

object TrackingPreferences {
    private const val PREFS_NAME = "metal_finds_prefs"
    private const val KEY_INTERVAL_MILLIS = "tracking_interval_millis"
    private const val KEY_DISPLAY_MODE = "tracking_display_mode"
    private const val KEY_HEATMAP_TILE_METERS = "tracking_heatmap_tile_meters"
    private const val KEY_HEATMAP_ALPHA_PERCENT = "tracking_heatmap_alpha_percent"
    private const val KEY_TRANSPARENCY_PERCENT = "tracking_transparency_percent"
    private const val KEY_HEATMAP_COLOR_MODE = "tracking_heatmap_color_mode"
    private const val KEY_HEATMAP_GRADIENT_THRESHOLDS = "tracking_heatmap_gradient_thresholds"
    private const val KEY_TRACK_ALPHA_PERCENT = "tracking_track_alpha_percent"
    private const val KEY_TRACKING_ACTIVE = "tracking_active"
    private const val KEY_TRACKING_STATUS = "tracking_status"
    private const val KEY_TRACKING_SESSION_ID = "tracking_session_id"

    const val DEFAULT_INTERVAL_MILLIS = TrackingSettingsPolicy.DEFAULT_INTERVAL_SECONDS * 1_000L
    const val DEFAULT_HEATMAP_TILE_METERS = TrackingSettingsPolicy.DEFAULT_HEATMAP_TILE_METERS
    const val DEFAULT_HEATMAP_ALPHA_PERCENT = TrackingSettingsPolicy.DEFAULT_HEATMAP_ALPHA_PERCENT
    const val DEFAULT_TRACK_ALPHA_PERCENT = TrackingSettingsPolicy.DEFAULT_TRACK_ALPHA_PERCENT
    const val DEFAULT_TRANSPARENCY_PERCENT = TrackingSettingsPolicy.DEFAULT_HEATMAP_ALPHA_PERCENT
    val DEFAULT_HEATMAP_COLOR_MODE = TrackingHeatmapColorMode.GRADIENT
    val DEFAULT_HEATMAP_GRADIENT_THRESHOLDS = TrackingSettingsPolicy.DEFAULT_HEATMAP_GRADIENT_THRESHOLDS

    fun getIntervalMillis(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stored = prefs.getLong(KEY_INTERVAL_MILLIS, DEFAULT_INTERVAL_MILLIS)
        return TrackingSettingsPolicy.intervalMillisFromSeconds(
            TrackingSettingsPolicy.intervalSecondsFromMillis(stored)
        )
    }

    fun setIntervalMillis(context: Context, value: Long) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(
                KEY_INTERVAL_MILLIS,
                TrackingSettingsPolicy.intervalMillisFromSeconds(
                    TrackingSettingsPolicy.intervalSecondsFromMillis(value)
                )
            )
            .apply()
    }

    fun getDisplayMode(context: Context): TrackingDisplayMode =
        TrackingDisplayMode.fromStorageValue(
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_DISPLAY_MODE, TrackingDisplayMode.HEATMAP.storageValue)
        )

    fun setDisplayMode(context: Context, value: TrackingDisplayMode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_DISPLAY_MODE, value.storageValue)
            .apply()
    }

    fun getHeatmapTileMeters(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val stored = prefs.getInt(KEY_HEATMAP_TILE_METERS, DEFAULT_HEATMAP_TILE_METERS)
        return TrackingSettingsPolicy.clampHeatmapTileMeters(stored)
    }

    fun setHeatmapTileMeters(context: Context, value: Int) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_HEATMAP_TILE_METERS, TrackingSettingsPolicy.clampHeatmapTileMeters(value))
            .apply()
    }

    fun getTransparencyPercent(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return resolveTransparencyPercent(
            hasSharedTransparency = prefs.contains(KEY_TRANSPARENCY_PERCENT),
            sharedTransparencyPercent = prefs.getInt(KEY_TRANSPARENCY_PERCENT, DEFAULT_TRANSPARENCY_PERCENT),
            hasLegacyHeatmapAlpha = prefs.contains(KEY_HEATMAP_ALPHA_PERCENT),
            legacyHeatmapAlphaPercent = prefs.getInt(KEY_HEATMAP_ALPHA_PERCENT, DEFAULT_HEATMAP_ALPHA_PERCENT),
            hasLegacyTrackAlpha = prefs.contains(KEY_TRACK_ALPHA_PERCENT),
            legacyTrackAlphaPercent = prefs.getInt(KEY_TRACK_ALPHA_PERCENT, DEFAULT_TRACK_ALPHA_PERCENT),
            displayMode = getDisplayMode(context)
        )
    }

    fun resolveTransparencyPercent(
        hasSharedTransparency: Boolean,
        sharedTransparencyPercent: Int,
        hasLegacyHeatmapAlpha: Boolean,
        legacyHeatmapAlphaPercent: Int,
        hasLegacyTrackAlpha: Boolean,
        legacyTrackAlphaPercent: Int,
        displayMode: TrackingDisplayMode
    ): Int {
        val stored = when {
            hasSharedTransparency -> sharedTransparencyPercent
            hasLegacyHeatmapAlpha && hasLegacyTrackAlpha -> when (displayMode) {
                TrackingDisplayMode.TRACK -> legacyTrackAlphaPercent
                TrackingDisplayMode.HEATMAP -> legacyHeatmapAlphaPercent
            }
            hasLegacyHeatmapAlpha -> legacyHeatmapAlphaPercent
            hasLegacyTrackAlpha -> legacyTrackAlphaPercent
            else -> DEFAULT_TRANSPARENCY_PERCENT
        }
        return TrackingSettingsPolicy.clampTransparencyPercent(stored)
    }

    fun setTransparencyPercent(context: Context, value: Int) {
        val clamped = TrackingSettingsPolicy.clampTransparencyPercent(value)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_TRANSPARENCY_PERCENT, clamped)
            .putInt(KEY_HEATMAP_ALPHA_PERCENT, clamped)
            .putInt(KEY_TRACK_ALPHA_PERCENT, clamped)
            .apply()
    }

    fun getHeatmapAlphaPercent(context: Context): Int = getTransparencyPercent(context)

    fun setHeatmapAlphaPercent(context: Context, value: Int) {
        setTransparencyPercent(context, value)
    }

    fun getHeatmapColorMode(context: Context): TrackingHeatmapColorMode =
        TrackingHeatmapColorMode.fromStorageValue(
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_HEATMAP_COLOR_MODE, DEFAULT_HEATMAP_COLOR_MODE.storageValue)
        )

    fun setHeatmapColorMode(context: Context, value: TrackingHeatmapColorMode) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_HEATMAP_COLOR_MODE, value.storageValue)
            .apply()
    }

    fun getHeatmapGradientThresholds(context: Context): TrackingSettingsPolicy.HeatmapGradientThresholds {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_HEATMAP_GRADIENT_THRESHOLDS, null)
            .orEmpty()
        val parsed = raw.split(',')
            .mapNotNull { it.trim().toIntOrNull() }
        return TrackingSettingsPolicy.normalizeHeatmapGradientThresholds(
            if (parsed.size == 4) parsed else DEFAULT_HEATMAP_GRADIENT_THRESHOLDS.asList
        )
    }

    fun setHeatmapGradientThresholds(context: Context, value: TrackingSettingsPolicy.HeatmapGradientThresholds) {
        val normalized = TrackingSettingsPolicy.normalizeHeatmapGradientThresholds(value.asList)
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_HEATMAP_GRADIENT_THRESHOLDS, normalized.asList.joinToString(separator = ","))
            .apply()
    }

    fun getTrackAlphaPercent(context: Context): Int = getTransparencyPercent(context)

    fun setTrackAlphaPercent(context: Context, value: Int) {
        setTransparencyPercent(context, value)
    }

    fun isTrackingActive(context: Context): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_TRACKING_ACTIVE, false)

    fun setTrackingActive(context: Context, active: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_TRACKING_ACTIVE, active)
            .apply()
    }

    fun getTrackingStatus(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TRACKING_STATUS, "")
            .orEmpty()

    fun setTrackingStatus(context: Context, value: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TRACKING_STATUS, value)
            .apply()
    }

    fun getTrackingSessionId(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TRACKING_SESSION_ID, "")
            .orEmpty()

    fun ensureTrackingSessionId(context: Context): String {
        val existing = getTrackingSessionId(context)
        if (existing.isNotBlank()) return existing
        val created = UUID.randomUUID().toString()
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TRACKING_SESSION_ID, created)
            .apply()
        return created
    }

    fun clearTrackingSessionId(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_TRACKING_SESSION_ID)
            .apply()
    }

    fun observeIntervalMillis(context: Context): Flow<Long> = observe(context, setOf(KEY_INTERVAL_MILLIS)) { getIntervalMillis(context) }
    fun observeDisplayMode(context: Context): Flow<TrackingDisplayMode> = observe(context, setOf(KEY_DISPLAY_MODE)) { getDisplayMode(context) }
    fun observeHeatmapTileMeters(context: Context): Flow<Int> = observe(context, setOf(KEY_HEATMAP_TILE_METERS)) { getHeatmapTileMeters(context) }
    fun observeTransparencyPercent(context: Context): Flow<Int> = observe(context, setOf(KEY_TRANSPARENCY_PERCENT, KEY_HEATMAP_ALPHA_PERCENT, KEY_TRACK_ALPHA_PERCENT)) { getTransparencyPercent(context) }
    fun observeHeatmapAlphaPercent(context: Context): Flow<Int> = observeTransparencyPercent(context)
    fun observeHeatmapColorMode(context: Context): Flow<TrackingHeatmapColorMode> = observe(context, setOf(KEY_HEATMAP_COLOR_MODE)) { getHeatmapColorMode(context) }
    fun observeHeatmapGradientThresholds(context: Context): Flow<TrackingSettingsPolicy.HeatmapGradientThresholds> = observe(context, setOf(KEY_HEATMAP_GRADIENT_THRESHOLDS)) { getHeatmapGradientThresholds(context) }
    fun observeTrackAlphaPercent(context: Context): Flow<Int> = observeTransparencyPercent(context)
    fun observeTrackingActive(context: Context): Flow<Boolean> = observe(context, setOf(KEY_TRACKING_ACTIVE)) { isTrackingActive(context) }
    fun observeTrackingStatus(context: Context): Flow<String> = observe(context, setOf(KEY_TRACKING_STATUS)) { getTrackingStatus(context) }

    private fun <T> observe(context: Context, keys: Set<String>, block: () -> T): Flow<T> = callbackFlow {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key in keys) {
                trySend(block())
            }
        }
        trySend(block())
        prefs.registerOnSharedPreferenceChangeListener(listener)
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.distinctUntilChanged()
}
