package be.wolf.metalfinds

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CropEditorTransformTest {

    @Test
    fun `normalized crop from bounds round trips within tolerance`() {
        val normalized = normalizedCropFromBounds(
            cropLeft = 400,
            cropTop = 600,
            cropWidth = 2000,
            cropHeight = 1200,
            wholeWidth = 4000,
            wholeHeight = 3000
        )

        requireNotNull(normalized)
        assertEquals(0.1f, normalized.left, 0.0001f)
        assertEquals(0.2f, normalized.top, 0.0001f)
        assertEquals(0.5f, normalized.width, 0.0001f)
        assertEquals(0.4f, normalized.height, 0.0001f)
    }

    @Test
    fun `normalized crop from bounds stays inside image`() {
        val normalized = normalizedCropFromBounds(
            cropLeft = 10,
            cropTop = 20,
            cropWidth = 90,
            cropHeight = 80,
            wholeWidth = 100,
            wholeHeight = 100
        )

        requireNotNull(normalized)
        assertTrue(normalized.left in 0f..1f)
        assertTrue(normalized.top in 0f..1f)
        assertTrue(normalized.left + normalized.width <= 1f)
        assertTrue(normalized.top + normalized.height <= 1f)
    }
}
