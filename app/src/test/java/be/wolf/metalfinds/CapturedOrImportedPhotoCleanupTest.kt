package be.wolf.metalfinds

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CapturedOrImportedPhotoCleanupTest {
    @Test
    fun `delete helper returns false for blank or retained uri`() {
        assertFalse(shouldDeleteUnusedCapturedOrImportedSource(null, "storage://internal/display/kept.jpg"))
        assertFalse(shouldDeleteUnusedCapturedOrImportedSource("", "storage://internal/display/kept.jpg"))
        assertFalse(shouldDeleteUnusedCapturedOrImportedSource("storage://internal/display/kept.jpg", "storage://internal/display/kept.jpg"))
    }

    @Test
    fun `delete helper returns true for distinct temporary source`() {
        assertTrue(
            shouldDeleteUnusedCapturedOrImportedSource(
                "file:///tmp/crop_123.jpg",
                "storage://internal/display/kept.jpg"
            )
        )
    }
}
