package be.wolf.metalfinds.data

import android.content.Context
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

object MapBaseLayerPreferences {
    private const val PREFS_NAME = "metal_finds_prefs"
    private const val KEY_MAP_BASE_LAYER = "map_base_layer"

    fun get(context: Context): MapBaseLayer {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val storedLayer = MapBaseLayer.fromStorageValue(
            prefs.getString(KEY_MAP_BASE_LAYER, MapBaseLayer.OSM.storageValue)
        )
        return when (storedLayer) {
            MapBaseLayer.MAPTILER -> MapBaseLayer.OSM
            MapBaseLayer.ORTHOPHOTO_PARCELS, MapBaseLayer.PARCELS -> MapBaseLayer.ORTHOPHOTO
            else -> storedLayer
        }
    }


    fun observe(context: Context): Flow<MapBaseLayer> = callbackFlow {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KEY_MAP_BASE_LAYER) trySend(get(context))
        }
        trySend(get(context))
        prefs.registerOnSharedPreferenceChangeListener(listener)
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.distinctUntilChanged()

    fun set(context: Context, layer: MapBaseLayer) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_MAP_BASE_LAYER, layer.storageValue).apply()
    }
}
