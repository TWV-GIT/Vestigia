package be.wolf.metalfinds.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FindStatusPolicyTest {

    @Test
    fun `allows expected forward transitions`() {
        assertTrue(FindStatusPolicy.isAllowed("draft", "review"))
        assertTrue(FindStatusPolicy.isAllowed("review", "confirmed"))
        assertTrue(FindStatusPolicy.isAllowed("confirmed", "archived"))
    }

    @Test
    fun `allows expected fallback transitions`() {
        assertTrue(FindStatusPolicy.isAllowed("review", "draft"))
        assertTrue(FindStatusPolicy.isAllowed("review", "archived"))
        assertTrue(FindStatusPolicy.isAllowed("ready", "exported"))
        assertTrue(FindStatusPolicy.isAllowed("exported", "draft"))
    }

    @Test
    fun `blocks illegal transitions`() {
        assertFalse(FindStatusPolicy.isAllowed("draft", "confirmed"))
        assertFalse(FindStatusPolicy.isAllowed("archived", "draft"))
        assertFalse(FindStatusPolicy.isAllowed("exported", "ready"))
        assertFalse(FindStatusPolicy.isAllowed("unknown", "draft"))
    }
}
