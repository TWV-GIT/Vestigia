package be.wolf.metalfinds.data

import kotlin.math.PI
import kotlin.math.pow

internal enum class RasterMapSourceType {
    XYZ,
    WMTS,
    WMS
}

internal data class RasterSourceConfig(
    val tileSizePx: Int = 256,
    val pixelRatio: Int = 1,
    val supportsHiDpi: Boolean = false
)

internal data class RasterMapSource(
    val id: String,
    val name: String,
    val type: RasterMapSourceType,
    val urlTemplate: String,
    val minZoom: Int,
    val maxZoom: Int,
    val isBaseLayer: Boolean,
    val isOverlay: Boolean,
    val defaultOpacity: Float = 1f,
    val tileSize: Int = 256,
    val imageFilenameEnding: String = ".png",
    val rasterConfig: RasterSourceConfig = RasterSourceConfig(),
    val cacheNamespace: String = name,
    val renderMinZoom: Int = minZoom
) {
    fun tileUrl(z: Int, x: Int, y: Int): String {
        return when (type) {
            RasterMapSourceType.XYZ, RasterMapSourceType.WMTS -> urlTemplate
                .replace("{z}", requestZoom(z).toString())
                .replace("{x}", requestX(x).toString())
                .replace("{y}", requestY(y).toString())
                .replace("{scale}", scaleSuffix())

            RasterMapSourceType.WMS -> {
                val requestTileSize = requestTileSize(z)
                urlTemplate
                    .replace("{bbox}", tileBBox3857(z, x, y))
                    .replace("{width}", requestTileSize.toString())
                    .replace("{height}", requestTileSize.toString())
            }
        }
    }

    internal fun configuredTileSize(): Int = rasterConfig.tileSizePx

    internal fun requestTileSize(z: Int): Int {
        if (type != RasterMapSourceType.WMS) {
            return configuredTileSize()
        }

        val baseTileSize = tileSize
        if (id != RasterMapSources.parcels.id) return baseTileSize

        val extraDetailLevels = (PARCELS_REFERENCE_DETAIL_ZOOM - z).coerceIn(0, PARCELS_MAX_REQUEST_DETAIL_LEVELS)
        return baseTileSize * (1 shl extraDetailLevels)
    }

    internal fun requestZoom(z: Int): Int = z

    internal fun requestX(x: Int): Int = x

    internal fun requestY(y: Int): Int = y

    internal fun scaleSuffix(): String = ""

    internal fun tileCacheIdentity(): String = cacheNamespace

    companion object {
        private const val PARCELS_REFERENCE_DETAIL_ZOOM = 15
        private const val PARCELS_MAX_REQUEST_DETAIL_LEVELS = 2
        internal const val PARCELS_RENDER_MIN_ZOOM = 13

        internal fun tileBBox3857(z: Int, x: Int, y: Int): String {
            val world = 2.0 * PI * 6_378_137.0
            val tiles = 2.0.pow(z.toDouble())
            val tileSpan = world / tiles
            val minX = -world / 2.0 + (x * tileSpan)
            val maxX = minX + tileSpan
            val maxY = world / 2.0 - (y * tileSpan)
            val minY = maxY - tileSpan
            return "${minX.format3857()},${minY.format3857()},${maxX.format3857()},${maxY.format3857()}"
        }

        private fun Double.format3857(): String = String.format(java.util.Locale.US, "%.2f", this)
    }
}

internal object RasterMapSources {
    private const val HISTCART_URL = "https://geo.api.vlaanderen.be/HISTCART/wmts?SERVICE=WMTS&REQUEST=GetTile&VERSION=1.0.0&LAYER=ferraris&STYLE=&FORMAT=image/png&TILEMATRIXSET=GoogleMapsVL&TILEMATRIX={z}&TILEROW={y}&TILECOL={x}"
    private const val ORTHO_URL = "https://geo.api.vlaanderen.be/OMWRGBMRVL/wmts/1.0.0/omwrgbmrvl/default/GoogleMapsVL/{z}/{y}/{x}.png"
    private const val HILLSHADE_URL = "https://geo.api.vlaanderen.be/DHMV/wmts?SERVICE=WMTS&REQUEST=GetTile&VERSION=1.0.0&LAYER=DHMV_II_HILL_25cm&STYLE=&FORMAT=image/png&TILEMATRIXSET=GoogleMapsVL&TILEMATRIX={z}&TILEROW={y}&TILECOL={x}"
    private const val SKYVIEW_URL = "https://geo.api.vlaanderen.be/DHMV/wmts?SERVICE=WMTS&REQUEST=GetTile&VERSION=1.0.0&LAYER=DHMV_II_SVF_25cm&STYLE=&FORMAT=image/png&TILEMATRIXSET=GoogleMapsVL&TILEMATRIX={z}&TILEROW={y}&TILECOL={x}"
    private const val PARCELS_URL = "https://geo.api.vlaanderen.be/GRB/wms?SERVICE=WMS&VERSION=1.3.0&REQUEST=GetMap&LAYERS=GRB_ADP_GRENS&STYLES=&CRS=EPSG:3857&BBOX={bbox}&WIDTH={width}&HEIGHT={height}&FORMAT=image/png&TRANSPARENT=TRUE"
    private const val NL_ORTHO_URL = "https://service.pdok.nl/hwh/luchtfotorgb/wmts/v1_0/Actueel_ortho25/EPSG:3857/{z}/{x}/{y}.jpeg"
    private const val NL_BRT_URL = "https://service.pdok.nl/brt/achtergrondkaart/wmts/v2_0/standaard/EPSG:3857/{z}/{x}/{y}.png"
    private const val NL_HILLSHADE_RENDERING_RULE = "%7B%22rasterFunction%22%3A%22Hillshade%22%2C%22rasterFunctionArguments%22%3A%7B%22Azimuth%22%3A315%2C%22Altitude%22%3A45%2C%22ZFactor%22%3A3%7D%2C%22variableName%22%3A%22Raster%22%7D"
    private const val NL_HILLSHADE_URL = "https://ahn.arcgisonline.nl/arcgis/rest/services/Hoogtebestand/AHN4_DTM_50cm/ImageServer/exportImage?bbox={bbox}&bboxSR=3857&imageSR=3857&size={width},{height}&format=png&transparent=false&f=image&renderingRule=$NL_HILLSHADE_RENDERING_RULE"
    private const val NL_PARCELS_URL = "https://service.pdok.nl/kadaster/kadastralekaart/wmts/v5_0/Kadastralekaart/EPSG:3857/{z}/{x}/{y}.png"

    val osm = RasterMapSource(
        id = "osm",
        name = "OpenStreetMap",
        type = RasterMapSourceType.XYZ,
        urlTemplate = "https://tile.openstreetmap.org/{z}/{x}/{y}.png",
        minZoom = 0,
        maxZoom = 19,
        isBaseLayer = true,
        isOverlay = false,
        imageFilenameEnding = ".png",
        rasterConfig = RasterSourceConfig(tileSizePx = 512, pixelRatio = 2, supportsHiDpi = false),
        cacheNamespace = "Mapnik"
    )

    val ferraris = RasterMapSource(
        id = "histcart",
        name = "Ferraris 1777",
        type = RasterMapSourceType.WMTS,
        urlTemplate = HISTCART_URL,
        minZoom = 0,
        maxZoom = 21,
        isBaseLayer = true,
        isOverlay = false,
        rasterConfig = RasterSourceConfig(tileSizePx = 512, pixelRatio = 2, supportsHiDpi = false)
    )

    val orthophoto = RasterMapSource(
        id = "orthophoto",
        name = "Orthophoto",
        type = RasterMapSourceType.WMTS,
        urlTemplate = ORTHO_URL,
        minZoom = 0,
        maxZoom = 21,
        isBaseLayer = true,
        isOverlay = false,
        rasterConfig = RasterSourceConfig(tileSizePx = 512, pixelRatio = 2, supportsHiDpi = false)
    )

    val hillshade = RasterMapSource(
        id = "hillshade",
        name = "Hillshade",
        type = RasterMapSourceType.WMTS,
        urlTemplate = HILLSHADE_URL,
        minZoom = 0,
        maxZoom = 21,
        isBaseLayer = true,
        isOverlay = false,
        rasterConfig = RasterSourceConfig(tileSizePx = 512, pixelRatio = 2, supportsHiDpi = false)
    )

    val skyview = RasterMapSource(
        id = "skyview",
        name = "Skyview",
        type = RasterMapSourceType.WMTS,
        urlTemplate = SKYVIEW_URL,
        minZoom = 0,
        maxZoom = 21,
        isBaseLayer = true,
        isOverlay = false,
        rasterConfig = RasterSourceConfig(tileSizePx = 512, pixelRatio = 2, supportsHiDpi = false)
    )

    val parcels = RasterMapSource(
        id = "parcels",
        name = "Parcels",
        type = RasterMapSourceType.WMS,
        urlTemplate = PARCELS_URL,
        minZoom = RasterMapSource.PARCELS_RENDER_MIN_ZOOM,
        maxZoom = 21,
        isBaseLayer = false,
        isOverlay = true,
        rasterConfig = RasterSourceConfig(tileSizePx = 512, pixelRatio = 2, supportsHiDpi = false)
    )

    val netherlandsOrthophoto = RasterMapSource(
        id = "nl_orthophoto",
        name = "PDOK Orthophoto",
        type = RasterMapSourceType.WMTS,
        urlTemplate = NL_ORTHO_URL,
        minZoom = 0,
        maxZoom = 19,
        isBaseLayer = true,
        isOverlay = false,
        imageFilenameEnding = ".jpeg",
        rasterConfig = RasterSourceConfig(tileSizePx = 512, pixelRatio = 2, supportsHiDpi = false)
    )

    val netherlandsBrt = RasterMapSource(
        id = "nl_brt",
        name = "PDOK BRT",
        type = RasterMapSourceType.WMTS,
        urlTemplate = NL_BRT_URL,
        minZoom = 0,
        maxZoom = 19,
        isBaseLayer = true,
        isOverlay = false,
        rasterConfig = RasterSourceConfig(tileSizePx = 512, pixelRatio = 2, supportsHiDpi = false)
    )

    val netherlandsHillshade = RasterMapSource(
        id = "nl_hillshade",
        name = "AHN4 Hillshade",
        type = RasterMapSourceType.WMS,
        urlTemplate = NL_HILLSHADE_URL,
        minZoom = 0,
        maxZoom = 19,
        isBaseLayer = true,
        isOverlay = false,
        tileSize = 512,
        rasterConfig = RasterSourceConfig(tileSizePx = 512, pixelRatio = 1, supportsHiDpi = false)
    )

    val netherlandsParcels = RasterMapSource(
        id = "nl_parcels",
        name = "PDOK Kadastralekaart",
        type = RasterMapSourceType.WMTS,
        urlTemplate = NL_PARCELS_URL,
        minZoom = RasterMapSource.PARCELS_RENDER_MIN_ZOOM,
        maxZoom = 19,
        isBaseLayer = false,
        isOverlay = true,
        rasterConfig = RasterSourceConfig(tileSizePx = 512, pixelRatio = 2, supportsHiDpi = false)
    )

    fun baseLayers(flandersEnabled: Boolean, netherlandsEnabled: Boolean = false): List<MapBaseLayer> = buildList {
        add(MapBaseLayer.OSM)
        if (flandersEnabled) {
            add(MapBaseLayer.ORTHOPHOTO)
            add(MapBaseLayer.HILLSHADE)
            add(MapBaseLayer.SKYVIEW)
            add(MapBaseLayer.HISTCART)
        }
        if (netherlandsEnabled) {
            add(MapBaseLayer.NL_ORTHOPHOTO)
            add(MapBaseLayer.NL_HILLSHADE)
        }
    }

    fun sourceFor(layer: MapBaseLayer): RasterMapSource = when (layer) {
        MapBaseLayer.OSM, MapBaseLayer.MAPTILER -> osm
        MapBaseLayer.HISTCART -> ferraris
        MapBaseLayer.ORTHOPHOTO, MapBaseLayer.ORTHOPHOTO_PARCELS, MapBaseLayer.PARCELS -> orthophoto
        MapBaseLayer.HILLSHADE -> hillshade
        MapBaseLayer.SKYVIEW -> skyview
        MapBaseLayer.NL_ORTHOPHOTO -> netherlandsOrthophoto
        MapBaseLayer.NL_BRT -> osm
        MapBaseLayer.NL_HILLSHADE -> netherlandsHillshade
    }
}
