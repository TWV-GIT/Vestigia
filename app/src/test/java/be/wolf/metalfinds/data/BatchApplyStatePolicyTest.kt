package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BatchApplyStatePolicyTest {

    @Test
    fun `canApply requires selection and non-blank pending change`() {
        assertFalse(BatchApplyStatePolicy.canApply(0, "tag"))
        assertFalse(BatchApplyStatePolicy.canApply(2, "   "))
        assertTrue(BatchApplyStatePolicy.canApply(2, "tag"))
    }

    @Test
    fun `resetAfterApply clears pending draft until new edits arrive`() {
        assertEquals("", BatchApplyStatePolicy.resetAfterApply())
    }

    @Test
    fun `canApplyAny enables shared apply only when at least one draft pending`() {
        assertFalse(BatchApplyStatePolicy.canApplyAny(0, "tag", ""))
        assertFalse(BatchApplyStatePolicy.canApplyAny(2, " ", ""))
        assertTrue(BatchApplyStatePolicy.canApplyAny(2, "tag", ""))
        assertTrue(BatchApplyStatePolicy.canApplyAny(2, "", "ready"))
    }
}
