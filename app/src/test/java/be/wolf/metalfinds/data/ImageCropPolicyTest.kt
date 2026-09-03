package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageCropPolicyTest {

    @Test
    fun `normalized clamps into safe bounds`() {
        val crop = ImageCropPolicy.normalized(
            left = -1f,
            top = 2f,
            width = 5f,
            height = 0.001f
        )

        assertEquals(0f, crop.left)
        assertEquals(0.95f, crop.top)
        assertTrue(crop.width in 0.05f..1f)
        assertTrue(crop.height >= 0.05f)
    }

    @Test
    fun `normalization keeps crop rectangle inside image bounds`() {
        val crop = ImageCropPolicy.normalized(
            left = 0.9f,
            top = 0.92f,
            width = 1f,
            height = 1f
        )

        assertTrue(crop.left + crop.width <= 1.0001f)
        assertTrue(crop.top + crop.height <= 1.0001f)
        assertTrue(crop.width >= 0.05f)
        assertTrue(crop.height >= 0.05f)
    }

    @Test
    fun `identity detection works`() {
        assertTrue(ImageCropPolicy.isIdentity(ImageCropPolicy.normalized(0f, 0f, 1f, 1f)))
        assertFalse(ImageCropPolicy.isIdentity(ImageCropPolicy.normalized(0.1f, 0f, 0.9f, 1f)))
    }
}
