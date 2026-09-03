package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeleteConfirmationStateTest {

    @Test
    fun `request opens dialog for target find`() {
        val state = DeleteConfirmationState()

        val requested = state.request("find-1")

        assertTrue(requested.isVisible)
        assertEquals("find-1", requested.pendingFindId)
    }

    @Test
    fun `cancel closes dialog and clears target`() {
        val state = DeleteConfirmationState(pendingFindId = "find-1")

        val cancelled = state.cancel()

        assertFalse(cancelled.isVisible)
        assertEquals(null, cancelled.pendingFindId)
    }

    @Test
    fun `consumeConfirmed returns pending id and resets state`() {
        val state = DeleteConfirmationState(pendingFindId = "find-1")

        val (confirmedId, cleared) = state.consumeConfirmed()

        assertEquals("find-1", confirmedId)
        assertFalse(cleared.isVisible)
        assertEquals(null, cleared.pendingFindId)
    }

    @Test
    fun `consumeConfirmed with no pending id returns null and keeps cleared state`() {
        val state = DeleteConfirmationState()

        val (confirmedId, cleared) = state.consumeConfirmed()

        assertEquals(null, confirmedId)
        assertFalse(cleared.isVisible)
        assertEquals(null, cleared.pendingFindId)
    }
}
