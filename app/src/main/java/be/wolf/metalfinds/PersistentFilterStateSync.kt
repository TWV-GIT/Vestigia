package be.wolf.metalfinds

internal class PersistentFilterStateSync<T>(
    private val defaultState: T,
    initialUiState: T = defaultState
) {
    var uiState: T = initialUiState
        private set

    var hasLoadedPersistedState: Boolean = false
        private set

    fun applyPersistedState(persistedState: T): T {
        if (!hasLoadedPersistedState) {
            if (uiState == defaultState) {
                uiState = persistedState
            }
            hasLoadedPersistedState = true
        }
        return uiState
    }

    fun updateUiState(newState: T): Boolean {
        val changed = uiState != newState
        uiState = newState
        return hasLoadedPersistedState && changed
    }
}
