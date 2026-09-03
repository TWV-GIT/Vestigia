package be.wolf.metalfinds.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZoneCardTapPolicyTest {

    @Test
    fun `zone card tap opens detail when not in multi-select mode`() {
        assertTrue(ZoneCardTapPolicy.shouldOpenDetail(multiSelectMode = false))
    }

    @Test
    fun `zone card tap does not open detail during multi-select mode`() {
        assertFalse(ZoneCardTapPolicy.shouldOpenDetail(multiSelectMode = true))
    }

    @Test
    fun `zone selection toggle flips selection state`() {
        assertTrue(ZoneCardTapPolicy.toggledSelection(currentlySelected = false))
        assertFalse(ZoneCardTapPolicy.toggledSelection(currentlySelected = true))
    }
}
