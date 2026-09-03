package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeleteButtonUxPolicyTest {

    @Test
    fun `detail delete constraints expose expected defaults`() {
        assertEquals(56, DeleteButtonUxPolicy.DETAIL_MIN_HEIGHT_DP)
        assertEquals(0.75f, DeleteButtonUxPolicy.DETAIL_MAX_WIDTH_FRACTION)
    }

    @Test
    fun `detail width fraction is constrained to action-area safe band`() {
        assertTrue(DeleteButtonUxPolicy.isDetailWidthFractionAllowed(0.50f))
        assertTrue(DeleteButtonUxPolicy.isDetailWidthFractionAllowed(DeleteButtonUxPolicy.DETAIL_MAX_WIDTH_FRACTION))
        assertFalse(DeleteButtonUxPolicy.isDetailWidthFractionAllowed(0.39f))
        assertFalse(DeleteButtonUxPolicy.isDetailWidthFractionAllowed(0.90f))
    }

    @Test
    fun `detail delete height must satisfy minimum touch target`() {
        assertTrue(DeleteButtonUxPolicy.isDetailHeightAllowed(56))
        assertTrue(DeleteButtonUxPolicy.isDetailHeightAllowed(96))
        assertFalse(DeleteButtonUxPolicy.isDetailHeightAllowed(40))
    }
}
