package be.wolf.metalfinds.data

object ZoneCardTapPolicy {
    fun shouldOpenDetail(multiSelectMode: Boolean): Boolean = !multiSelectMode

    fun toggledSelection(currentlySelected: Boolean): Boolean = !currentlySelected
}
