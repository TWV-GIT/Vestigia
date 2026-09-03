package be.wolf.metalfinds.data

import be.wolf.metalfinds.data.export.ManifestAreaCenter
import be.wolf.metalfinds.data.export.ManifestBounds
import be.wolf.metalfinds.data.export.ManifestCoordinate
import be.wolf.metalfinds.data.export.ManifestCoordinateSystem
import be.wolf.metalfinds.data.export.ManifestExportIdentity
import be.wolf.metalfinds.data.export.ManifestFind
import be.wolf.metalfinds.data.export.ManifestImageRef
import be.wolf.metalfinds.data.export.ManifestOsmBundle
import be.wolf.metalfinds.data.export.ManifestOverview
import be.wolf.metalfinds.data.export.ManifestOptions
import be.wolf.metalfinds.data.export.ManifestSummary
import be.wolf.metalfinds.data.export.ManifestZone
import be.wolf.metalfinds.data.export.ZipFindsExportService
import be.wolf.metalfinds.data.export.ZipManifest
import org.junit.Assert.assertTrue
import org.junit.Test

class ZipFindsExportHtmlTest {
    @Test
    fun interactiveHtml_containsOverviewAndRasterTileUi() {
        val manifest = ZipManifest(
            schemaVersion = "1.3",
            generatedAtEpochMs = 1L,
            exportIdentity = ManifestExportIdentity(
                appName = "Vestigia",
                artifactLabel = "Vestigia export",
                coordinateSystem = ManifestCoordinateSystem("wgs84", "WGS 84", "Lon", "Lat")
            ),
            options = ManifestOptions(false, false),
            summary = ManifestSummary(totalZones = 1, totalFinds = 1, totalImages = 1),
            warnings = emptyList(),
            overview = ManifestOverview(
                bounds = ManifestBounds(50.0, 50.1, 4.0, 4.1),
                mapImagePath = "overview/map.png",
                areaCenters = listOf(ManifestAreaCenter("zone-1", "Zone 1", 50.05, 4.05))
            ),
            zones = listOf(
                ManifestZone(
                    id = "zone-1",
                    name = "Zone 1",
                    description = "",
                    group = "",
                    tags = emptyList(),
                    mapImagePath = null,
                    polygon = listOf(
                        ManifestCoordinate(50.0, 4.0),
                        ManifestCoordinate(50.0, 4.1),
                        ManifestCoordinate(50.1, 4.1)
                    ),
                    displayPolygon = emptyList(),
                    bounds = ManifestBounds(50.0, 50.1, 4.0, 4.1),
                    surfaceAreaSquareMeters = 100.0,
                    osm = ManifestOsmBundle(
                        bounds = ManifestBounds(49.99, 50.11, 3.99, 4.11),
                        source = "OpenStreetMap via Overpass API",
                        fetchedAtEpochMs = 1L,
                        roads = emptyList(),
                        waterways = emptyList(),
                        landuse = emptyList(),
                        buildings = emptyList(),
                        placeLabels = emptyList()
                    ),
                    finds = listOf(
                        ManifestFind(
                            pinNumber = 1,
                            id = "find-1",
                            status = "ready",
                            foundAt = 1L,
                            acquiredAt = null,
                            latitude = 50.05,
                            longitude = 4.05,
                            displayCoordinate = null,
                            group = "",
                            tags = emptyList(),
                            notes = "note",
                            images = listOf(ManifestImageRef("finds/find-1/image-001.jpg", "file://x"))
                        )
                    )
                )
            ),
            unzonedFinds = emptyList()
        )

        val html = ZipFindsExportService.buildInteractiveHtml(manifest)

        assertTrue(html.contains("overviewMap"))
        assertTrue(html.contains("Bundled raster tile imagery"))
        assertTrue(html.contains("detailMap"))
        assertTrue(html.contains("overview/map.png"))
        assertTrue(html.contains("openFindDialog"))
    }
}
