package be.wolf.metalfinds.data

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ImageExifImportPrefillTest {

    @Test
    fun `parseExifTimestampMillis parses supported exif datetime`() {
        val parsed = ImageExifService.parseExifTimestampMillis("2026:04:07 08:15:30")
        assertNotNull(parsed)
    }

    @Test
    fun `parseExifTimestampMillis returns null for missing or invalid values`() {
        assertNull(ImageExifService.parseExifTimestampMillis(null))
        assertNull(ImageExifService.parseExifTimestampMillis(""))
        assertNull(ImageExifService.parseExifTimestampMillis("2026-04-07T08:15:30"))
    }
}
