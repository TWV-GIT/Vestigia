package be.wolf.metalfinds.data

import be.wolf.metalfinds.data.export.PdfFindsExportService
import org.junit.Assert.assertEquals
import org.junit.Test

class PdfFindsExportServiceTest {
    @Test
    fun `calculateInSampleSize keeps small images at full resolution`() {
        assertEquals(1, PdfFindsExportService.calculateInSampleSize(width = 480, height = 320, maxDimension = 512))
    }

    @Test
    fun `calculateInSampleSize downsamples large images by powers of two`() {
        assertEquals(8, PdfFindsExportService.calculateInSampleSize(width = 4032, height = 3024, maxDimension = 512))
        assertEquals(4, PdfFindsExportService.calculateInSampleSize(width = 2048, height = 1536, maxDimension = 512))
    }

    @Test
    fun `calculateInSampleSize handles invalid dimensions safely`() {
        assertEquals(1, PdfFindsExportService.calculateInSampleSize(width = 0, height = 1080, maxDimension = 512))
        assertEquals(1, PdfFindsExportService.calculateInSampleSize(width = 1920, height = 1080, maxDimension = 0))
    }
}
