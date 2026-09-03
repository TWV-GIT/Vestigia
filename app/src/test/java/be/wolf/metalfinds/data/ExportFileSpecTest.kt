package be.wolf.metalfinds.data

import be.wolf.metalfinds.data.export.ExportFormat
import be.wolf.metalfinds.data.export.fileSpec
import org.junit.Assert.assertEquals
import org.junit.Test

class ExportFileSpecTest {
    @Test
    fun `kml export uses earth kml mime type and extension`() {
        val spec = ExportFormat.KML.fileSpec()

        assertEquals("application/vnd.google-earth.kml+xml", spec.mimeType)
        assertEquals("kml", spec.defaultExtension)
    }

    @Test
    fun `kmz export uses earth kmz mime type and extension`() {
        val spec = ExportFormat.KMZ.fileSpec()

        assertEquals("application/vnd.google-earth.kmz", spec.mimeType)
        assertEquals("kmz", spec.defaultExtension)
    }
}
