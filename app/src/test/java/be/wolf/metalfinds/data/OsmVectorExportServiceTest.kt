package be.wolf.metalfinds.data

import be.wolf.metalfinds.data.export.ManifestBounds
import be.wolf.metalfinds.data.export.ManifestCoordinate
import be.wolf.metalfinds.data.export.OsmVectorExportService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OsmVectorExportServiceTest {
    @Test
    fun expandedBounds_addsPaddingAndStaysOrdered() {
        val expanded = OsmVectorExportService.run {
            ManifestBounds(50.0, 50.001, 4.0, 4.001).expanded()
        }

        assertTrue(expanded.minLat < 50.0)
        assertTrue(expanded.maxLat > 50.001)
        assertTrue(expanded.minLng < 4.0)
        assertTrue(expanded.maxLng > 4.001)
    }

    @Test
    fun simplify_keepsEndpoints() {
        val points = (0..20).map { index -> ManifestCoordinate(lat = index.toDouble(), lng = index.toDouble()) }

        val simplified = OsmVectorExportService.simplify(points, stride = 3)

        assertEquals(points.first(), simplified.first())
        assertEquals(points.last(), simplified.last())
        assertTrue(simplified.size < points.size)
    }

    @Test
    fun query_containsExpectedOsmFilters() {
        val query = OsmVectorExportService.buildQuery(ManifestBounds(50.0, 50.1, 4.0, 4.1))

        assertTrue(query.contains("way[\"highway\"]"))
        assertTrue(query.contains("way[\"building\"]"))
        assertTrue(query.contains("node[\"place\"]"))
    }
}
