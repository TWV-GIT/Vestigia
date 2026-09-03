package be.wolf.metalfinds.data

object FindCardTapPolicy {
    fun shouldOpenDetail(multiSelectMode: Boolean): Boolean = !multiSelectMode

    fun toggledSelection(currentlySelected: Boolean): Boolean = !currentlySelected
}
