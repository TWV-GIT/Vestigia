package be.wolf.metalfinds.data

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver

/**
 * State policy for map layer visibility chips.
 * Keeps at least one layer visible to avoid a fully blank/discoverability-hostile map state.
 */
data class MapLayerFilterState(
    val showFinds: Boolean = true,
    val showZones: Boolean = true
) {
    companion object {
        val Saver: Saver<MapLayerFilterState, Any> = listSaver(
            save = { listOf(it.showFinds, it.showZones) },
            restore = { restored ->
                val showFinds = restored.getOrNull(0) as? Boolean ?: true
                val showZones = restored.getOrNull(1) as? Boolean ?: true
                MapLayerFilterState(showFinds = showFinds, showZones = showZones)
            }
        )
    }

    fun toggleFinds(): MapLayerFilterState {
        if (showFinds && !showZones) return this
        return copy(showFinds = !showFinds)
    }

    fun toggleZones(): MapLayerFilterState {
        if (showZones && !showFinds) return this
        return copy(showZones = !showZones)
    }
}
