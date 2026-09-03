package be.wolf.metalfinds.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FindCardTapPolicyTest {

    @Test
    fun `card tap opens detail when not in multi-select mode`() {
        assertTrue(FindCardTapPolicy.shouldOpenDetail(multiSelectMode = false))
    }

    @Test
    fun `card tap does not open detail during multi-select mode`() {
        assertFalse(FindCardTapPolicy.shouldOpenDetail(multiSelectMode = true))
    }

    @Test
    fun `toggledSelection flips selection state`() {
        assertTrue(FindCardTapPolicy.toggledSelection(currentlySelected = false))
        assertFalse(FindCardTapPolicy.toggledSelection(currentlySelected = true))
    }
}
