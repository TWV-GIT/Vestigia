package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.tan

class RasterMapSourceTest {

    @Test
    fun `wms parcels URL includes EPSG3857 bbox and transparent tile params`() {
        val url = RasterMapSources.parcels.tileUrl(z = 15, x = 1, y = 1)

        assertTrue(url.contains("SERVICE=WMS"))
        assertTrue(url.contains("CRS=EPSG:3857"))
        assertTrue(url.contains("TRANSPARENT=TRUE"))
        assertTrue(url.contains("BBOX="))
        assertTrue(url.contains("WIDTH=256"))
        assertTrue(url.contains("HEIGHT=256"))
    }

    @Test
    fun `wms parcels cap zoomed out request size to avoid huge getmap images`() {
        assertEquals(256, RasterMapSources.parcels.requestTileSize(z = 15))
        assertEquals(512, RasterMapSources.parcels.requestTileSize(z = 14))
        assertEquals(1024, RasterMapSources.parcels.requestTileSize(z = 13))
        assertEquals(1024, RasterMapSources.parcels.requestTileSize(z = 12))
        assertEquals(1024, RasterMapSources.parcels.requestTileSize(z = 11))
        assertEquals(1024, RasterMapSources.parcels.requestTileSize(z = 10))
    }

    @Test
    fun `wms parcels only render from zoom level where capped detail is useful`() {
        assertEquals(RasterMapSource.PARCELS_RENDER_MIN_ZOOM, RasterMapSources.parcels.minZoom)
        assertEquals(13, RasterMapSources.parcels.minZoom)
    }

    @Test
    fun `always on hd parcels keep the same request size and bbox`() {
        val url = RasterMapSources.parcels.tileUrl(z = 15, x = 17231, y = 11483)

        assertTrue(url.contains("WIDTH=256"))
        assertTrue(url.contains("HEIGHT=256"))
        assertEquals("256", url.substringAfter("WIDTH=").substringBefore("&"))
        assertEquals("256", url.substringAfter("HEIGHT=").substringBefore("&"))
    }

    @Test
    fun `osm always uses standard tile geometry with hd display sizing`() {
        val url = RasterMapSources.osm.tileUrl(z = 10, x = 12, y = 34)

        assertEquals("https://tile.openstreetmap.org/10/12/34.png", url)
        assertEquals(512, RasterMapSources.osm.configuredTileSize())
    }

    @Test
    fun `always on hd mode keeps provider fetch behavior unchanged`() {
        val source = RasterMapSource(
            id = "maptiler_hybrid",
            name = "MapTilerHybrid",
            type = RasterMapSourceType.XYZ,
            urlTemplate = "https://example.com/{z}/{x}/{y}{scale}.jpg",
            minZoom = 0,
            maxZoom = 20,
            isBaseLayer = false,
            isOverlay = true,
            tileSize = 256,
            imageFilenameEnding = ".jpg",
            rasterConfig = RasterSourceConfig(tileSizePx = 512, pixelRatio = 2, supportsHiDpi = true)
        )

        assertEquals("https://example.com/10/12/34.jpg", source.tileUrl(z = 10, x = 12, y = 34))
        assertEquals(512, source.configuredTileSize())
    }

    @Test
    fun `sources reuse the same tile cache identity in always on hd mode`() {
        val source = RasterMapSource(
            id = "maptiler_hybrid",
            name = "MapTilerHybrid",
            type = RasterMapSourceType.XYZ,
            urlTemplate = "https://example.com/{z}/{x}/{y}{scale}.jpg",
            minZoom = 0,
            maxZoom = 20,
            isBaseLayer = false,
            isOverlay = true,
            tileSize = 256,
            imageFilenameEnding = ".jpg",
            rasterConfig = RasterSourceConfig(tileSizePx = 512, pixelRatio = 2, supportsHiDpi = true)
        )

        assertEquals("MapTilerHybrid", source.tileCacheIdentity())
        assertEquals("Mapnik", RasterMapSources.osm.tileCacheIdentity())
        assertEquals("Parcels", RasterMapSources.parcels.tileCacheIdentity())
    }

    @Test
    fun `flanders base layers stay hidden until enabled`() {
        assertEquals(
            listOf(MapBaseLayer.OSM),
            RasterMapSources.baseLayers(flandersEnabled = false)
        )
        assertEquals(
            listOf(
                MapBaseLayer.OSM,
                MapBaseLayer.ORTHOPHOTO,
                MapBaseLayer.HILLSHADE,
                MapBaseLayer.SKYVIEW,
                MapBaseLayer.HISTCART
            ),
            RasterMapSources.baseLayers(flandersEnabled = true)
        )
    }

    @Test
    fun `netherlands base layers stay independent from flanders toggle`() {
        assertEquals(
            listOf(MapBaseLayer.OSM, MapBaseLayer.NL_ORTHOPHOTO, MapBaseLayer.NL_HILLSHADE),
            RasterMapSources.baseLayers(flandersEnabled = false, netherlandsEnabled = true)
        )
        assertEquals(
            listOf(
                MapBaseLayer.OSM,
                MapBaseLayer.ORTHOPHOTO,
                MapBaseLayer.HILLSHADE,
                MapBaseLayer.SKYVIEW,
                MapBaseLayer.HISTCART,
                MapBaseLayer.NL_ORTHOPHOTO,
                MapBaseLayer.NL_HILLSHADE
            ),
            RasterMapSources.baseLayers(flandersEnabled = true, netherlandsEnabled = true)
        )
    }

    @Test
    fun `pdok netherlands wmts sources use EPSG3857 official tile templates`() {
        assertEquals(
            "https://service.pdok.nl/hwh/luchtfotorgb/wmts/v1_0/Actueel_ortho25/EPSG:3857/10/12/34.jpeg",
            RasterMapSources.netherlandsOrthophoto.tileUrl(z = 10, x = 12, y = 34)
        )
        assertEquals(
            "https://service.pdok.nl/kadaster/kadastralekaart/wmts/v5_0/Kadastralekaart/EPSG:3857/15/17231/11483.png",
            RasterMapSources.netherlandsParcels.tileUrl(z = 15, x = 17231, y = 11483)
        )
    }

    @Test
    fun `ahn netherlands hillshade uses stable nationwide AHN4 EPSG3857 exportImage rendering rule`() {
        val url = RasterMapSources.netherlandsHillshade.tileUrl(z = 15, x = 17231, y = 11483)

        assertTrue(url.startsWith("https://ahn.arcgisonline.nl/arcgis/rest/services/Hoogtebestand/AHN4_DTM_50cm/ImageServer/exportImage?"))
        assertTrue(url.contains("bboxSR=3857"))
        assertTrue(url.contains("imageSR=3857"))
        assertTrue(url.contains("size=512,512"))
        assertTrue(url.contains("format=png"))
        assertTrue(url.contains("transparent=false"))
        assertTrue(url.contains("renderingRule=%7B%22rasterFunction%22%3A%22Hillshade%22%2C%22rasterFunctionArguments%22%3A%7B%22Azimuth%22%3A315%2C%22Altitude%22%3A45%2C%22ZFactor%22%3A3%7D%2C%22variableName%22%3A%22Raster%22%7D"))
        assertEquals("1035874.61,5992663.02,1037097.60,5993886.01", url.substringAfter("bbox=").substringBefore("&"))
        assertEquals("AHN4 Hillshade", RasterMapSources.netherlandsHillshade.tileCacheIdentity())
    }

    @Test
    fun `eastern and northern netherlands hillshade tiles use stable AHN4 source`() {
        val representativeTiles = listOf(
            "Gelderland" to webMercatorTile(z = 12, latitude = 51.9851, longitude = 5.8987),
            "Overijssel" to webMercatorTile(z = 12, latitude = 52.5168, longitude = 6.0830),
            "Drenthe" to webMercatorTile(z = 12, latitude = 52.9928, longitude = 6.5642),
            "Groningen" to webMercatorTile(z = 12, latitude = 53.2194, longitude = 6.5665)
        )

        representativeTiles.forEach { (province, tile) ->
            val url = RasterMapSources.netherlandsHillshade.tileUrl(z = tile.z, x = tile.x, y = tile.y)

            assertTrue("$province should use the AHN4 DTM ImageServer", url.contains("/AHN4_DTM_50cm/"))
            assertFalse("$province should not use the incomplete AHN5 DTM ImageServer", url.contains("/AHN5_DTM_50cm/"))
            assertTrue("$province should request a projected export image", url.contains("exportImage?bbox="))
        }
    }

    @Test
    fun `source routing keeps flanders orthophoto and pdok orthophoto distinct and falls back legacy brt`() {
        assertEquals(RasterMapSources.orthophoto, RasterMapSources.sourceFor(MapBaseLayer.ORTHOPHOTO))
        assertEquals(RasterMapSources.netherlandsOrthophoto, RasterMapSources.sourceFor(MapBaseLayer.NL_ORTHOPHOTO))
        assertEquals(RasterMapSources.osm, RasterMapSources.sourceFor(MapBaseLayer.NL_BRT))
        assertEquals(RasterMapSources.netherlandsHillshade, RasterMapSources.sourceFor(MapBaseLayer.NL_HILLSHADE))
    }

    private data class TileCoordinate(val z: Int, val x: Int, val y: Int)

    private fun webMercatorTile(z: Int, latitude: Double, longitude: Double): TileCoordinate {
        val latitudeRadians = latitude * PI / 180.0
        val tileCount = 1 shl z
        val x = floor((longitude + 180.0) / 360.0 * tileCount).toInt()
        val y = floor((1.0 - ln(tan(latitudeRadians) + 1.0 / cos(latitudeRadians)) / PI) / 2.0 * tileCount).toInt()
        return TileCoordinate(z, x, y)
    }
}
