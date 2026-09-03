package be.wolf.metalfinds.data

import android.content.Context
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

object RegionalMapLayerPreferences {
    private const val PREFS_NAME = "metal_finds_prefs"
    private const val KEY_FLANDERS_ENABLED = "flanders_layers_enabled"
    private const val KEY_NETHERLANDS_ENABLED = "netherlands_layers_enabled"

    enum class Selection {
        NONE,
        FLANDERS,
        NETHERLANDS
    }

    internal data class Resolution(
        val selection: Selection,
        val flandersToPersist: Boolean? = null,
        val netherlandsToPersist: Boolean? = null
    )

    fun getSelection(context: Context): Selection {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val resolution = resolveSelection(
            flandersEnabled = prefs.getBoolean(KEY_FLANDERS_ENABLED, false),
            netherlandsEnabled = prefs.getBoolean(KEY_NETHERLANDS_ENABLED, false)
        )
        if (resolution.flandersToPersist != null || resolution.netherlandsToPersist != null) {
            prefs.edit().apply {
                resolution.flandersToPersist?.let { putBoolean(KEY_FLANDERS_ENABLED, it) }
                resolution.netherlandsToPersist?.let { putBoolean(KEY_NETHERLANDS_ENABLED, it) }
            }.apply()
        }
        return resolution.selection
    }

    internal fun resolveSelection(
        flandersEnabled: Boolean,
        netherlandsEnabled: Boolean
    ): Resolution = when {
        netherlandsEnabled -> Resolution(
            selection = Selection.NETHERLANDS,
            flandersToPersist = if (flandersEnabled) false else null
        )
        flandersEnabled -> Resolution(selection = Selection.FLANDERS)
        else -> Resolution(selection = Selection.NONE)
    }

    fun setSelection(context: Context, selection: Selection) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_FLANDERS_ENABLED, selection == Selection.FLANDERS)
            .putBoolean(KEY_NETHERLANDS_ENABLED, selection == Selection.NETHERLANDS)
            .apply()
    }

    fun isFlandersEnabled(context: Context): Boolean = getSelection(context) == Selection.FLANDERS

    fun isNetherlandsEnabled(context: Context): Boolean = getSelection(context) == Selection.NETHERLANDS

    fun setFlandersEnabled(context: Context, enabled: Boolean) {
        setSelection(context, if (enabled) Selection.FLANDERS else Selection.NONE)
    }

    fun setNetherlandsEnabled(context: Context, enabled: Boolean) {
        setSelection(context, if (enabled) Selection.NETHERLANDS else Selection.NONE)
    }

    fun observeSelection(context: Context): Flow<Selection> = callbackFlow {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KEY_FLANDERS_ENABLED || key == KEY_NETHERLANDS_ENABLED) trySend(getSelection(context))
        }
        trySend(getSelection(context))
        prefs.registerOnSharedPreferenceChangeListener(listener)
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.distinctUntilChanged()

    fun observeFlandersEnabled(context: Context): Flow<Boolean> = callbackFlow {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KEY_FLANDERS_ENABLED || key == KEY_NETHERLANDS_ENABLED) trySend(isFlandersEnabled(context))
        }
        trySend(isFlandersEnabled(context))
        prefs.registerOnSharedPreferenceChangeListener(listener)
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.distinctUntilChanged()

    fun observeNetherlandsEnabled(context: Context): Flow<Boolean> = callbackFlow {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KEY_FLANDERS_ENABLED || key == KEY_NETHERLANDS_ENABLED) trySend(isNetherlandsEnabled(context))
        }
        trySend(isNetherlandsEnabled(context))
        prefs.registerOnSharedPreferenceChangeListener(listener)
        awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }.distinctUntilChanged()
}

object FlandersMapLayerPreferences {
    fun isEnabled(context: Context): Boolean = RegionalMapLayerPreferences.isFlandersEnabled(context)

    fun setEnabled(context: Context, enabled: Boolean) {
        RegionalMapLayerPreferences.setFlandersEnabled(context, enabled)
    }

    fun observeEnabled(context: Context): Flow<Boolean> = RegionalMapLayerPreferences.observeFlandersEnabled(context)
}
