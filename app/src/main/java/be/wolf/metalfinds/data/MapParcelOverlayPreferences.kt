package be.wolf.metalfinds.data

import android.content.Context
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

object MapParcelOverlayPreferences {
    private const val PREFS_NAME = "metal_finds_prefs"
    private const val KEY_ENABLED = "map_parcel_overlay_enabled"
    private const val KEY_MAP_BASE_LAYER = "map_base_layer"

    internal data class MigrationResult(
        val enabled: Boolean,
        val enabledToPersist: Boolean? = null,
        val baseLayerToPersist: String? = null
    )

    fun isEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val migration = resolveMigration(
            hasExplicitEnabled = prefs.contains(KEY_ENABLED),
            explicitEnabled = prefs.getBoolean(KEY_ENABLED, false),
            storedBaseLayer = prefs.getString(KEY_MAP_BASE_LAYER, null)
        )
        if (migration.enabledToPersist != null || migration.baseLayerToPersist != null) {
            prefs.edit().apply {
                migration.enabledToPersist?.let { putBoolean(KEY_ENABLED, it) }
                migration.baseLayerToPersist?.let { putString(KEY_MAP_BASE_LAYER, it) }
            }.apply()
        }
        return migration.enabled
    }

    internal fun resolveMigration(
        hasExplicitEnabled: Boolean,
        explicitEnabled: Boolean,
        storedBaseLayer: String?
    ): MigrationResult {
        if (hasExplicitEnabled) return MigrationResult(enabled = explicitEnabled)
        val hasLegacyParcelBase = storedBaseLayer == MapBaseLayer.ORTHOPHOTO_PARCELS.storageValue ||
            storedBaseLayer == MapBaseLayer.PARCELS.storageValue
        return if (hasLegacyParcelBase) {
            MigrationResult(
                enabled = true,
                enabledToPersist = true,
                baseLayerToPersist = MapBaseLayer.ORTHOPHOTO.storageValue
            )
        } else {
            MigrationResult(enabled = false)
        }
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ENABLED, enabled)
            .apply()
    }

    fun observeEnabled(context: Context): Flow<Boolean> = callbackFlow {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KEY_ENABLED || key == KEY_MAP_BASE_LAYER) trySend(isEnabled(context))
        }
        trySend(isEnabled(context))
        prefs.registerOnSharedPreferenceChangeListener(listener)
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.distinctUntilChanged()
}
