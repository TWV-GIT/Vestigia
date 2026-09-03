package be.wolf.metalfinds

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Constraints
import be.wolf.metalfinds.data.NormalizedCropRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CropDialogLayoutSafetyTest {

    @Test
    fun `safe viewport uses bounded max dimensions when available`() {
        val viewport = safeViewportFromConstraints(
            Constraints(minWidth = 10, maxWidth = 320, minHeight = 20, maxHeight = 260)
        )

        assertEquals(320f, viewport.width)
        assertEquals(260f, viewport.height)
    }

    @Test
    fun `safe viewport falls back to minimum when max is unbounded`() {
        val viewport = safeViewportFromConstraints(
            Constraints(
                minWidth = 120,
                maxWidth = Constraints.Infinity,
                minHeight = 80,
                maxHeight = Constraints.Infinity
            )
        )

        assertEquals(120f, viewport.width)
        assertEquals(80f, viewport.height)
    }

    @Test
    fun `safe viewport never returns negative dimensions`() {
        val viewport = safeViewportFromConstraints(
            Constraints(minWidth = 0, maxWidth = 0, minHeight = 0, maxHeight = 0)
        )

        assertEquals(0f, viewport.width)
        assertEquals(0f, viewport.height)
    }

    @Test
    fun `safe viewport resolves infinite max and zero minimum to zero`() {
        val viewport = safeViewportFromConstraints(
            Constraints(
                minWidth = 0,
                maxWidth = Constraints.Infinity,
                minHeight = 0,
                maxHeight = Constraints.Infinity
            )
        )

        assertEquals(0f, viewport.width)
        assertEquals(0f, viewport.height)
    }

    @Test
    fun `landscape crop layout only activates when map is shown and width exceeds height budget`() {
        assertTrue(shouldUseLandscapeCropEditorLayout(Size(900f, 500f), showMap = true))
        assertTrue(shouldUseLandscapeCropEditorLayout(Size(512f, 500f), showMap = true))
        assertFalse(shouldUseLandscapeCropEditorLayout(Size(511f, 500f), showMap = true))
        assertFalse(shouldUseLandscapeCropEditorLayout(Size(500f, 900f), showMap = true))
        assertFalse(shouldUseLandscapeCropEditorLayout(Size(900f, 500f), showMap = false))
        assertFalse(shouldUseLandscapeCropEditorLayout(Size.Unspecified, showMap = true))
    }

    @Test
    fun `fit rect rejects unspecified intrinsic size without crashing`() {
        val viewport = Size(300f, 200f)

        assertFalse(canFitRectInViewport(viewport, Size.Unspecified))

        val rect = fitRectInViewport(viewport, Size.Unspecified)
        assertEquals(0f, rect.left)
        assertEquals(0f, rect.top)
        assertEquals(300f, rect.width)
        assertEquals(200f, rect.height)
    }

    @Test
    fun `project intrinsic keeps unspecified size during odd rotation`() {
        val projected = projectIntrinsicSizeForRotation(Size.Unspecified, quarterTurns = 1)

        assertEquals(Size.Unspecified, projected)
    }

    @Test
    fun `project intrinsic swaps finite dimensions for odd rotation`() {
        val projected = projectIntrinsicSizeForRotation(Size(300f, 120f), quarterTurns = 1)

        assertEquals(120f, projected.width)
        assertEquals(300f, projected.height)
    }

    @Test
    fun `fit rect rejects unspecified viewport size without crashing`() {
        assertFalse(canFitRectInViewport(Size.Unspecified, Size(1200f, 800f)))

        val rect = fitRectInViewport(Size.Unspecified, Size(1200f, 800f))
        assertEquals(0f, rect.width)
        assertEquals(0f, rect.height)
    }

    @Test
    fun `fit rect still works for finite viewport and intrinsic`() {
        val rect = fitRectInViewport(Size(300f, 200f), Size(1200f, 600f))

        assertTrue(canFitRectInViewport(Size(300f, 200f), Size(1200f, 600f)))
        assertEquals(300f, rect.width)
        assertEquals(150f, rect.height)
    }

    @Test
    fun `normalized to rect clamps invalid crop to image bounds`() {
        val bounds = Rect(left = 10f, top = 20f, right = 210f, bottom = 120f)
        val rect = normalizedToRect(
            crop = NormalizedCropRect(left = -0.5f, top = -1f, width = 2f, height = 2f),
            bounds = bounds
        )

        assertEquals(bounds.left, rect.left)
        assertEquals(bounds.top, rect.top)
        assertEquals(bounds.right, rect.right)
        assertEquals(bounds.bottom, rect.bottom)
    }

    @Test
    fun `normalized to rect returns bounds when image bounds are invalid`() {
        val bounds = Rect.Zero
        val rect = normalizedToRect(
            crop = NormalizedCropRect(left = 0.2f, top = 0.2f, width = 0.2f, height = 0.2f),
            bounds = bounds
        )

        assertEquals(bounds, rect)
    }
}
