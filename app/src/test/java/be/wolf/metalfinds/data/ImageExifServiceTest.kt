package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ImageExifServiceTest {

    @Test
    fun `shouldWriteGpsMetadata accepts valid coordinates only`() {
        assertTrue(ImageExifService.shouldWriteGpsMetadata(50.1, 4.2))
        assertFalse(ImageExifService.shouldWriteGpsMetadata(null, 4.2))
        assertFalse(ImageExifService.shouldWriteGpsMetadata(91.0, 4.2))
        assertFalse(ImageExifService.shouldWriteGpsMetadata(50.1, -181.0))
    }

    @Test
    fun `localExifWritableFile resolves file uri and plain path`() {
        assertEquals(File("/tmp/photo.jpg").path, ImageExifService.localExifWritableFile("file:///tmp/photo.jpg")?.path)
        assertEquals(File("/tmp/plain.jpg").path, ImageExifService.localExifWritableFile("/tmp/plain.jpg")?.path)
    }

    @Test
    fun `localExifWritableFile rejects content uri`() {
        assertNull(ImageExifService.localExifWritableFile("content://media/external/images/media/12"))
    }

    @Test
    fun `isTrustedAppContentUri accepts only app file provider authority`() {
        assertTrue(ImageExifService.isTrustedAppContentUri("be.wolf.metalfinds", "content", "be.wolf.metalfinds.file_provider"))
        assertTrue(ImageExifService.isTrustedAppContentUri("be.wolf.metalfinds", "content", "be.wolf.metalfinds.fileprovider"))
        assertFalse(ImageExifService.isTrustedAppContentUri("be.wolf.metalfinds", "content", "other.provider"))
        assertFalse(ImageExifService.isTrustedAppContentUri("be.wolf.metalfinds", "file", null))
    }

    @Test
    fun `writableExifTarget trusted content authority policy matches expected authorities`() {
        assertTrue(ImageExifService.isTrustedAppContentUri("be.wolf.metalfinds", "content", "be.wolf.metalfinds.file_provider"))
        assertFalse(ImageExifService.isTrustedAppContentUri("be.wolf.metalfinds", "content", "media"))
    }
}
