package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Test

class PhotoSizePreferencesTest {
    @Test
    fun `target dimensions keep original size when under cap`() {
        val target = ImageResizeService.targetDimensions(1200, 800, 1600)
        assertEquals(1200, target.width)
        assertEquals(800, target.height)
    }

    @Test
    fun `target dimensions scale landscape within long edge cap`() {
        val target = ImageResizeService.targetDimensions(4000, 3000, 1600)
        assertEquals(1600, target.width)
        assertEquals(1200, target.height)
    }

    @Test
    fun `target dimensions scale portrait within long edge cap`() {
        val target = ImageResizeService.targetDimensions(3000, 4000, 1600)
        assertEquals(1200, target.width)
        assertEquals(1600, target.height)
    }

    @Test
    fun `storage value falls back to original`() {
        assertEquals(PhotoSizeOption.ORIGINAL, PhotoSizeOption.fromStorageValue("unknown"))
    }

    @Test
    fun `resolved stored value prefers current photo size value`() {
        assertEquals(
            PhotoSizeOption.SMALL.storageValue,
            PhotoSizePreferences.resolveStoredValue(
                currentValue = PhotoSizeOption.SMALL.storageValue,
                legacyValue = PhotoSizeOption.LARGE.storageValue
            )
        )
    }

    @Test
    fun `resolved stored value migrates legacy photo size value when current is missing`() {
        assertEquals(
            PhotoSizeOption.MEDIUM.storageValue,
            PhotoSizePreferences.resolveStoredValue(
                currentValue = null,
                legacyValue = PhotoSizeOption.MEDIUM.storageValue
            )
        )
    }

    @Test
    fun `resolved stored value defaults to original when nothing was persisted`() {
        assertEquals(
            PhotoSizeOption.ORIGINAL.storageValue,
            PhotoSizePreferences.resolveStoredValue(currentValue = null, legacyValue = null)
        )
    }
}
