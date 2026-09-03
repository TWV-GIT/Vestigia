package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Test

class BatchSelectionPolicyTest {

    @Test
    fun `selectAll preserves off screen selections and adds visible ids`() {
        assertEquals(
            setOf("offscreen", "a", "b"),
            BatchSelectionPolicy.selectAll(
                currentSelection = setOf("offscreen", "a"),
                visibleIds = listOf("a", "b")
            )
        )
    }

    @Test
    fun `selectAll returns current selection unchanged for empty visible list`() {
        assertEquals(
            setOf("offscreen"),
            BatchSelectionPolicy.selectAll(
                currentSelection = setOf("offscreen"),
                visibleIds = emptyList()
            )
        )
    }

    @Test
    fun `selectAll de duplicates visible ids`() {
        assertEquals(
            setOf("existing", "a", "b", "c"),
            BatchSelectionPolicy.selectAll(
                currentSelection = setOf("existing", "a"),
                visibleIds = listOf("a", "b", "a", "c", "b")
            )
        )
    }

    @Test
    fun `deselectAll removes only visible selections`() {
        assertEquals(
            setOf("offscreen", "keep"),
            BatchSelectionPolicy.deselectAll(
                currentSelection = setOf("offscreen", "a", "b", "keep"),
                visibleIds = listOf("a", "b")
            )
        )
    }

    @Test
    fun `deselectAll returns current selection unchanged for empty visible list`() {
        assertEquals(
            setOf("offscreen", "a"),
            BatchSelectionPolicy.deselectAll(
                currentSelection = setOf("offscreen", "a"),
                visibleIds = emptyList()
            )
        )
    }

    @Test
    fun `deselectAll ignores duplicate visible ids`() {
        assertEquals(
            setOf("offscreen"),
            BatchSelectionPolicy.deselectAll(
                currentSelection = setOf("offscreen", "a", "b"),
                visibleIds = listOf("a", "a", "b", "b")
            )
        )
    }
}
