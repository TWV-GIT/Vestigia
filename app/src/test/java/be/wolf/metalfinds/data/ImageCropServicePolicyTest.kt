package be.wolf.metalfinds.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ImageCropServicePolicyTest {

    @Test
    fun `transformed crop rect stays inside rotated image bounds`() {
        val rect = ImageCropService.transformedCropRect(
            imageWidth = 4032,
            imageHeight = 3024,
            crop = NormalizedCropRect(left = 0.18f, top = 0.22f, width = 0.54f, height = 0.48f)
        )

        assertTrue(rect.left >= 0)
        assertTrue(rect.top >= 0)
        assertTrue(rect.right <= 4032)
        assertTrue(rect.bottom <= 3024)
        assertTrue(rect.width > 0)
        assertTrue(rect.height > 0)
    }

    @Test
    fun `managed preview uri helpers only target preview temp files`() {
        val previewFile = File.createTempFile(ImageCropService.PreviewImageFilePrefix, ".jpg")
        val transformedFile = File.createTempFile("crop_", ".jpg")
        val previewUri = previewFile.toURI().toString()
        val transformedUri = transformedFile.toURI().toString()

        try {
            assertTrue(ImageCropService.isManagedPreviewUri(previewUri))
            assertFalse(ImageCropService.isManagedPreviewUri(transformedUri))

            ImageCropService.deleteManagedPreviewUri(previewUri)
            ImageCropService.deleteManagedPreviewUri(transformedUri)

            assertFalse(previewFile.exists())
            assertTrue(transformedFile.exists())
        } finally {
            previewFile.delete()
            transformedFile.delete()
        }
    }
}
