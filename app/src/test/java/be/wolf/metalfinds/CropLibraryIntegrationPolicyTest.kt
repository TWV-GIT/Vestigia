package be.wolf.metalfinds

import be.wolf.metalfinds.data.ImageCropPolicy
import be.wolf.metalfinds.data.NormalizedCropRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CropLibraryIntegrationPolicyTest {

    @Test
    fun `selected gps wins over fallback gps in save flow`() {
        val selected = CapturePreviewGps(latitude = 51.2345678, longitude = 4.1234567, accuracyMeters = 4f)
        val fallback = CapturePreviewGps(latitude = 50.0, longitude = 3.0, accuracyMeters = 40f)

        val resolved = resolveSavePhotoGps(selectedGps = selected, fallbackGps = fallback)

        assertEquals(selected, resolved)
    }

    @Test
    fun `fallback gps is used when no selected gps is available`() {
        val fallback = CapturePreviewGps(latitude = 50.0, longitude = 3.0, accuracyMeters = 40f)

        val resolved = resolveSavePhotoGps(selectedGps = null, fallbackGps = fallback)

        assertEquals(fallback, resolved)
    }

    @Test
    fun `rotation degrees normalize to quarter turns for crop restore`() {
        assertEquals(0, normalizeQuarterTurns(0))
        assertEquals(1, normalizeQuarterTurns(90))
        assertEquals(3, normalizeQuarterTurns(-90))
        assertEquals(1, normalizeQuarterTurns(450))
    }

    @Test
    fun `crop metadata round trips from editor snapshot into normalized rect`() {
        val normalized = NormalizedCropRect(left = 0.1f, top = 0.1f, width = 0.6f, height = 0.8f)

        val restored = normalizedCropFromResult(
            CropResultSnapshot(
                imageUri = "file:///tmp/crop.jpg",
                normalizedCrop = normalized,
                rotationDegrees = 90
            )
        )

        requireNotNull(restored)
        assertEquals(0.1f, restored.left, 0.0001f)
        assertEquals(0.1f, restored.top, 0.0001f)
        assertEquals(0.6f, restored.width, 0.0001f)
        assertEquals(0.8f, restored.height, 0.0001f)
    }

    @Test
    fun `crop metadata is absent when editor snapshot omits normalized crop`() {
        val restored = normalizedCropFromResult(
            CropResultSnapshot(
                imageUri = "file:///tmp/crop.jpg",
                normalizedCrop = null,
                rotationDegrees = 0
            )
        )

        assertNull(restored)
    }

    @Test
    fun `identity crop remains a no crop path`() {
        val crop = ImageCropPolicy.normalized(0f, 0f, 1f, 1f)

        assertTrue(ImageCropPolicy.isIdentity(crop))
    }

    @Test
    fun `location selection policy prefers manual selection when present`() {
        val auto = CapturePreviewGps(51.0, 4.0, 12f)
        val manual = CapturePreviewGps(51.1, 4.1, null)

        val selected = CaptureLocationSelectionPolicy.effectiveSelection(autoGps = auto, manualGps = manual)

        assertEquals(manual, selected)
    }

    @Test
    fun `manual location is required only for flows that opt in`() {
        assertTrue(requiresManualLocationForApply(automaticGps = null, requireLocationSelectionWhenMissingGps = true))
        assertEquals(false, requiresManualLocationForApply(automaticGps = null, requireLocationSelectionWhenMissingGps = false))
    }

    @Test
    fun `automatic gps clears manual location requirement even when opted in`() {
        val automaticGps = CapturePreviewGps(50.0, 4.0, 5f)

        assertEquals(false, requiresManualLocationForApply(automaticGps = automaticGps, requireLocationSelectionWhenMissingGps = true))
    }

    @Test
    fun `import review keeps inline map when exif gps is available`() {
        val automaticGps = CapturePreviewGps(50.0, 4.0, 5f)

        assertTrue(
            shouldUseInlineImportLocationMap(
                showMap = true,
                automaticGps = automaticGps,
                requireLocationSelectionWhenMissingGps = true
            )
        )
    }

    @Test
    fun `import review uses location picker launcher when exif gps is missing`() {
        assertEquals(
            false,
            shouldUseInlineImportLocationMap(
                showMap = true,
                automaticGps = null,
                requireLocationSelectionWhenMissingGps = true
            )
        )
    }

    @Test
    fun `import review hides map affordances when maps are disabled`() {
        val automaticGps = CapturePreviewGps(50.0, 4.0, 5f)

        assertEquals(
            false,
            shouldUseInlineImportLocationMap(
                showMap = false,
                automaticGps = automaticGps,
                requireLocationSelectionWhenMissingGps = true
            )
        )
    }

    @Test
    fun `shared crop flows keep inline map when manual location is not required`() {
        assertTrue(
            shouldUseInlineImportLocationMap(
                showMap = true,
                automaticGps = null,
                requireLocationSelectionWhenMissingGps = false
            )
        )
    }
}
