package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Test

class CaptureNavigationPolicyTest {

    @Test
    fun `nextFindId keeps existing find id for edit capture`() {
        val next = CaptureNavigationPolicy.nextFindId(
            requestedFindId = "find-123",
            persistedFindId = "new-find"
        )

        assertEquals("find-123", next)
    }

    @Test
    fun `nextFindId uses persisted id for new capture flow`() {
        val next = CaptureNavigationPolicy.nextFindId(
            requestedFindId = null,
            persistedFindId = "new-find"
        )

        assertEquals("new-find", next)
    }

    @Test
    fun `nextFindId treats blank requested id as new capture flow`() {
        val next = CaptureNavigationPolicy.nextFindId(
            requestedFindId = "   ",
            persistedFindId = "new-find"
        )

        assertEquals("new-find", next)
    }
}
