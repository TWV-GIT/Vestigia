package be.wolf.metalfinds

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import be.wolf.metalfinds.data.ImageCropService
import be.wolf.metalfinds.data.NormalizedCropRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CropViewportMathTest {

    @Test
    fun `centered crop area stays centered for requested aspect`() {
        val crop = centeredCropArea(
            viewSize = Size(1000f, 800f),
            aspectOption = CropAspectOption.SixteenNine
        )

        requireNotNull(crop)
        assertEquals(500f, crop.center.x, 0.001f)
        assertEquals(400f, crop.center.y, 0.001f)
        assertEquals(16f / 9f, crop.width / crop.height, 0.001f)
    }

    @Test
    fun `crop viewport reset covers crop area at minimum scale`() {
        val cropArea = Rect(100f, 200f, 900f, 650f)
        val fittedImageRect = Rect(0f, 0f, 1200f, 1600f)

        val state = cropViewportStateForCropArea(cropArea, fittedImageRect)

        assertTrue(state.scale >= cropMinimumScale(cropArea, fittedImageRect))
        val normalized = cropStateToNormalizedCrop(state, cropArea, fittedImageRect)
        assertTrue(normalized.left >= 0f)
        assertTrue(normalized.top >= 0f)
        assertTrue(normalized.left + normalized.width <= 1f)
        assertTrue(normalized.top + normalized.height <= 1f)
    }

    @Test
    fun `zooming out cannot expose empty space inside crop area`() {
        val cropArea = Rect(100f, 100f, 900f, 900f)
        val fittedImageRect = Rect(0f, 0f, 1000f, 1500f)
        val start = cropViewportStateForCropArea(cropArea, fittedImageRect)

        val zoomedOut = transformCropViewport(
            state = start,
            cropArea = cropArea,
            fittedImageRect = fittedImageRect,
            centroid = cropArea.center,
            pan = Offset.Zero,
            zoomChange = 0.2f
        )

        assertEquals(cropMinimumScale(cropArea, fittedImageRect), zoomedOut.scale, 0.0001f)
        assertTrue(zoomedOut.offset.x <= cropArea.left)
        assertTrue(zoomedOut.offset.x + fittedImageRect.width * zoomedOut.scale >= cropArea.right)
        assertTrue(zoomedOut.offset.y <= cropArea.top)
        assertTrue(zoomedOut.offset.y + fittedImageRect.height * zoomedOut.scale >= cropArea.bottom)
    }

    @Test
    fun `clamp crop viewport tolerates near equal bounds without crashing`() {
        val cropArea = Rect(0f, 0f, 50.80002f, 50.80002f)
        val fittedImageRect = Rect(0f, 0f, 1f, 1f)
        val state = CropViewportState(
            scale = 50.80002f,
            offset = Offset(25f, 25f)
        )

        val clamped = clampCropViewport(state, cropArea, fittedImageRect)

        assertTrue(clamped.scale >= cropMinimumScale(cropArea, fittedImageRect))
        assertTrue(clamped.offset.x <= cropArea.left)
        assertTrue(clamped.offset.x + fittedImageRect.width * clamped.scale >= cropArea.right)
        assertTrue(clamped.offset.y <= cropArea.top)
        assertTrue(clamped.offset.y + fittedImageRect.height * clamped.scale >= cropArea.bottom)
    }

    @Test
    fun `initial crop near floating point edge remains inside image bounds`() {
        val cropArea = Rect(0f, 0f, 50.80002f, 50.80002f)
        val fittedImageRect = Rect(0f, 0f, 1000f, 1000f)
        val initialCrop = NormalizedCropRect(
            left = 0.94919995f,
            top = 0.94919995f,
            width = 0.05080002f,
            height = 0.05080002f
        )

        val state = cropViewportStateForCropArea(cropArea, fittedImageRect, initialCrop)
        val normalized = cropStateToNormalizedCrop(state, cropArea, fittedImageRect)

        assertTrue(normalized.left >= 0f)
        assertTrue(normalized.top >= 0f)
        assertTrue(normalized.left + normalized.width <= 1f)
        assertTrue(normalized.top + normalized.height <= 1f)
    }

    @Test
    fun `full view render translation keeps fitted image origin stable`() {
        val fittedImageRect = Rect(120f, 40f, 920f, 640f)
        val state = cropViewportStateForFullView(fittedImageRect)

        assertEquals(Offset.Zero, renderTranslationForViewport(state, fittedImageRect))
    }

    @Test
    fun `render translation is relative to fitted image rect rather than viewport origin`() {
        val fittedImageRect = Rect(120f, 40f, 920f, 640f)
        val cropArea = Rect(200f, 100f, 840f, 460f)
        val state = cropViewportStateForCropArea(cropArea, fittedImageRect)

        val renderTranslation = renderTranslationForViewport(state, fittedImageRect)

        assertEquals(state.offset.x - fittedImageRect.left, renderTranslation.x, 0.0001f)
        assertEquals(state.offset.y - fittedImageRect.top, renderTranslation.y, 0.0001f)
    }

    @Test
    fun `rebuilding viewport from current crop preserves selection across view resize`() {
        val currentCrop = NormalizedCropRect(
            left = 0.12f,
            top = 0.10f,
            width = 0.80f,
            height = 0.80f
        )
        val imageRect = Rect(0f, 75f, 1000f, 825f)
        val originalCropArea = Rect(50f, 50f, 450f, 450f)
        val resizedCropArea = Rect(100f, 80f, 900f, 680f)

        val rebuilt = cropViewportStateForCropArea(
            cropArea = resizedCropArea,
            fittedImageRect = imageRect,
            initialCrop = currentCrop
        )
        val normalized = cropStateToNormalizedCrop(rebuilt, resizedCropArea, imageRect)

        assertEquals(currentCrop.left, normalized.left, 0.0001f)
        assertEquals(currentCrop.top, normalized.top, 0.0001f)
        assertEquals(currentCrop.width, normalized.width, 0.0001f)
        assertEquals(currentCrop.height, normalized.height, 0.0001f)
        assertTrue(originalCropArea != resizedCropArea)
    }

    @Test
    fun `rotated preview crop matches exported crop geometry`() {
        val rotatedImageSize = projectIntrinsicSizeForRotation(Size(3024f, 4032f), quarterTurns = 1)
        val viewSize = Size(1080f, 720f)
        val cropArea = centeredCropArea(viewSize, CropAspectOption.SixteenNine)
        val fittedImageRect = fitRectInViewport(viewSize, rotatedImageSize)
        val selectedCrop = NormalizedCropRect(
            left = 0.18f,
            top = 0.22f,
            width = 0.54f,
            height = 0.30375f
        )

        requireNotNull(cropArea)
        val viewportState = cropViewportStateForCropArea(
            cropArea = cropArea,
            fittedImageRect = fittedImageRect,
            initialCrop = selectedCrop
        )
        val previewNormalized = cropStateToNormalizedCrop(viewportState, cropArea, fittedImageRect)
        val previewRect = normalizedToRect(previewNormalized, fittedImageRect)
        val exportedRect = ImageCropService.transformedCropRect(
            imageWidth = rotatedImageSize.width.toInt(),
            imageHeight = rotatedImageSize.height.toInt(),
            crop = previewNormalized
        )

        assertEquals(selectedCrop.left, previewNormalized.left, 0.0001f)
        assertEquals(selectedCrop.top, previewNormalized.top, 0.0001f)
        assertTrue(previewNormalized.width > 0f)
        assertTrue(previewNormalized.height > 0f)
        assertTrue(previewNormalized.left + previewNormalized.width <= 1f)
        assertTrue(previewNormalized.top + previewNormalized.height <= 1f)
        assertEquals(
            previewRect.width / fittedImageRect.width,
            exportedRect.width.toFloat() / rotatedImageSize.width,
            0.001f
        )
        assertEquals(
            previewRect.height / fittedImageRect.height,
            exportedRect.height.toFloat() / rotatedImageSize.height,
            0.001f
        )
        assertEquals(
            (previewRect.left - fittedImageRect.left) / fittedImageRect.width,
            exportedRect.left.toFloat() / rotatedImageSize.width,
            0.001f
        )
        assertEquals(
            (previewRect.top - fittedImageRect.top) / fittedImageRect.height,
            exportedRect.top.toFloat() / rotatedImageSize.height,
            0.001f
        )
    }
}
