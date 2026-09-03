package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Test

class BatchTagEditPolicyTest {

    @Test
    fun `addTag appends normalized tag once`() {
        val updated = BatchTagEditPolicy.addTag("roman,coin", " Coin ")
        assertEquals("coin,roman", updated)
    }

    @Test
    fun `addTag handles blank source and blank incoming`() {
        assertEquals("", BatchTagEditPolicy.addTag("", "   "))
        assertEquals("lead", BatchTagEditPolicy.addTag("", "lead"))
    }

    @Test
    fun `removeTag removes normalized tag from csv`() {
        val updated = BatchTagEditPolicy.removeTag("roman,coin,lead", " COIN ")
        assertEquals("lead,roman", updated)
    }
}
