package be.wolf.metalfinds.data

import android.content.Context
import kotlinx.coroutines.flow.Flow

object NetherlandsMapLayerPreferences {
    fun isEnabled(context: Context): Boolean = RegionalMapLayerPreferences.isNetherlandsEnabled(context)

    fun setEnabled(context: Context, enabled: Boolean) {
        RegionalMapLayerPreferences.setNetherlandsEnabled(context, enabled)
    }

    fun observeEnabled(context: Context): Flow<Boolean> = RegionalMapLayerPreferences.observeNetherlandsEnabled(context)
}
