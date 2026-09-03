package be.wolf.metalfinds.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import be.wolf.metalfinds.FindTabFilterState
import be.wolf.metalfinds.ZoneTabFilterState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.tabFilterDataStore by preferencesDataStore(name = "tab_filter_preferences")

internal class TabFilterPreferencesRepository(
    private val context: Context,
    private val json: Json = Json { ignoreUnknownKeys = true }
) {
    val findTabFilterState: Flow<FindTabFilterState> = context.tabFilterDataStore.data.map { preferences ->
        preferences[KEY_FIND_FILTER_STATE]
            ?.let(::decodeFindTabFilterState)
            ?: FindTabFilterState()
    }

    val zoneTabFilterState: Flow<ZoneTabFilterState> = context.tabFilterDataStore.data.map { preferences ->
        preferences[KEY_ZONE_FILTER_STATE]
            ?.let(::decodeZoneTabFilterState)
            ?: ZoneTabFilterState()
    }

    suspend fun setFindTabFilterState(state: FindTabFilterState) {
        context.tabFilterDataStore.edit { preferences ->
            preferences[KEY_FIND_FILTER_STATE] = encodeFindTabFilterState(state)
        }
    }

    suspend fun setZoneTabFilterState(state: ZoneTabFilterState) {
        context.tabFilterDataStore.edit { preferences ->
            preferences[KEY_ZONE_FILTER_STATE] = encodeZoneTabFilterState(state)
        }
    }

    internal fun encodeFindTabFilterState(state: FindTabFilterState): String = json.encodeToString(state)

    internal fun decodeFindTabFilterState(value: String): FindTabFilterState =
        runCatching { json.decodeFromString<FindTabFilterState>(value) }.getOrDefault(FindTabFilterState())

    internal fun encodeZoneTabFilterState(state: ZoneTabFilterState): String = json.encodeToString(state)

    internal fun decodeZoneTabFilterState(value: String): ZoneTabFilterState =
        runCatching { json.decodeFromString<ZoneTabFilterState>(value) }.getOrDefault(ZoneTabFilterState())

    private companion object {
        val KEY_FIND_FILTER_STATE = stringPreferencesKey("find_tab_filter_state")
        val KEY_ZONE_FILTER_STATE = stringPreferencesKey("zone_tab_filter_state")
    }
}
