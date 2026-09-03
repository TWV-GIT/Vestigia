package be.wolf.metalfinds

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PersistentFilterStateSyncTest {

    @Test
    fun `does not mark persisted state as loaded before first datastore emission`() {
        val sync = PersistentFilterStateSync(defaultState = FindTabFilterState())

        assertFalse(sync.hasLoadedPersistedState)
        assertEquals(FindTabFilterState(), sync.uiState)
    }

    @Test
    fun `applies first persisted state when ui still has default value`() {
        val persistedState = FindTabFilterState(tagFilter = "gold")
        val sync = PersistentFilterStateSync(defaultState = FindTabFilterState())

        val restoredUiState = sync.applyPersistedState(persistedState)

        assertTrue(sync.hasLoadedPersistedState)
        assertEquals(persistedState, restoredUiState)
        assertEquals(persistedState, sync.uiState)
    }

    @Test
    fun `keeps restored ui state when persisted state arrives after recreation`() {
        val restoredUiState = FindTabFilterState(tagFilter = "silver")
        val persistedState = FindTabFilterState(tagFilter = "gold")
        val sync = PersistentFilterStateSync(
            defaultState = FindTabFilterState(),
            initialUiState = restoredUiState
        )

        val appliedUiState = sync.applyPersistedState(persistedState)

        assertTrue(sync.hasLoadedPersistedState)
        assertEquals(restoredUiState, appliedUiState)
        assertEquals(restoredUiState, sync.uiState)
    }

    @Test
    fun `only requests persistence after initial load has completed`() {
        val sync = PersistentFilterStateSync(defaultState = ZoneTabFilterState())
        val updatedBeforeLoad = ZoneTabFilterState(zoneNameFilter = "north")
        val updatedAfterLoad = ZoneTabFilterState(zoneNameFilter = "south")

        assertFalse(sync.updateUiState(updatedBeforeLoad))

        sync.applyPersistedState(ZoneTabFilterState(tagFilter = "forest"))

        assertTrue(sync.updateUiState(updatedAfterLoad))
    }
}
