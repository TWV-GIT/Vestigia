package be.wolf.metalfinds.data

object BatchSelectionPolicy {
    fun selectAll(currentSelection: Set<String>, visibleIds: List<String>): Set<String> =
        currentSelection + visibleIds

    fun deselectAll(currentSelection: Set<String>, visibleIds: List<String>): Set<String> =
        currentSelection - visibleIds.toSet()
}
