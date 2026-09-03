package be.wolf.metalfinds

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.SatelliteAlt
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import be.wolf.metalfinds.data.GpsFix
import be.wolf.metalfinds.data.LocationService
import be.wolf.metalfinds.data.MapBaseLayer
import be.wolf.metalfinds.data.RasterMapSource
import be.wolf.metalfinds.data.RasterMapSourceType
import be.wolf.metalfinds.data.RasterSourceConfig
import be.wolf.metalfinds.data.RasterMapSources
import be.wolf.metalfinds.data.TrackingLogEntity
import org.osmdroid.views.overlay.Overlay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.MapTileProviderBasic
import org.osmdroid.tileprovider.tilesource.ITileSource
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.TilesOverlay
import kotlin.math.cos

internal fun configuredMapBaseLayer(preferredLayer: MapBaseLayer): MapBaseLayer {
    return when (preferredLayer) {
        MapBaseLayer.PARCELS, MapBaseLayer.ORTHOPHOTO_PARCELS -> MapBaseLayer.ORTHOPHOTO
        else -> preferredLayer
    }
}

internal fun configuredMapChromeLayer(preferredLayer: MapBaseLayer): MapBaseLayer {
    return when (preferredLayer) {
        MapBaseLayer.PARCELS, MapBaseLayer.ORTHOPHOTO_PARCELS -> MapBaseLayer.ORTHOPHOTO
        else -> preferredLayer
    }
}

internal fun supportedMapBaseLayers(
    flandersEnabled: Boolean,
    netherlandsEnabled: Boolean = false
): List<MapBaseLayer> = RasterMapSources.baseLayers(flandersEnabled, netherlandsEnabled)

internal fun shouldShowSatelliteToggle(
    flandersEnabled: Boolean,
    hasSatelliteToggleHandler: Boolean,
    netherlandsEnabled: Boolean = false
): Boolean = !flandersEnabled && !netherlandsEnabled && hasSatelliteToggleHandler

internal fun mapBaseLayerLabel(context: Context, baseLayer: MapBaseLayer = MapBaseLayer.OSM): String {
    return when (configuredMapChromeLayer(baseLayer)) {
        MapBaseLayer.OSM, MapBaseLayer.MAPTILER -> context.getString(R.string.map_base_layer_osm)
        MapBaseLayer.HISTCART -> context.getString(R.string.map_base_layer_histcart)
        MapBaseLayer.ORTHOPHOTO -> context.getString(R.string.map_base_layer_orthophoto)
        MapBaseLayer.ORTHOPHOTO_PARCELS -> context.getString(R.string.map_base_layer_orthophoto)
        MapBaseLayer.HILLSHADE -> context.getString(R.string.map_base_layer_hillshade)
        MapBaseLayer.SKYVIEW -> context.getString(R.string.map_base_layer_skyview)
        MapBaseLayer.PARCELS -> context.getString(R.string.map_base_layer_orthophoto)
        MapBaseLayer.NL_ORTHOPHOTO -> context.getString(R.string.map_base_layer_nl_orthophoto)
        MapBaseLayer.NL_BRT -> context.getString(R.string.map_base_layer_nl_brt)
        MapBaseLayer.NL_HILLSHADE -> context.getString(R.string.map_base_layer_nl_hillshade)
    }
}

internal object RasterTileDensityPolicy {
    fun tileScaleFactor(): Float = 1f

    fun scaledTileSize(tileSizePixels: Int, density: Float): Int {
        return (tileSizePixels * density.coerceAtLeast(1f) * tileScaleFactor()).toInt()
    }

    fun apply(mapView: MapView) {
        mapView.isTilesScaledToDpi = false
        mapView.setTilesScaleFactor(tileScaleFactor())
    }
}

@Composable
internal fun rememberMapViewWithLifecycle(
    configure: MapView.() -> Unit = {}
): MapView {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    initializeMapProvider(context.applicationContext)
    val mapView = remember(context) {
        MapView(context).apply {
            id = View.generateViewId()
            setMultiTouchControls(true)
            setUseDataConnection(true)
            configure()
        }
    }

    SideEffect {
        RasterTileDensityPolicy.apply(mapView)
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    return mapView
}

private data class RasterTileSourceCacheKey(
    val cacheIdentity: String,
    val configuredTileSize: Int
)

private val rasterTileSourceCache = mutableMapOf<RasterTileSourceCacheKey, ITileSource>()

private fun RasterMapSource.asTileSource(): ITileSource {
    val configuredTileSize = configuredTileSize()
    val tileCacheIdentity = tileCacheIdentity()
    return rasterTileSourceCache.getOrPut(
        RasterTileSourceCacheKey(
            cacheIdentity = tileCacheIdentity,
            configuredTileSize = configuredTileSize
        )
    ) {
        object : OnlineTileSourceBase(
            tileCacheIdentity,
            minZoom,
            maxZoom,
            configuredTileSize,
            imageFilenameEnding,
            arrayOf(urlTemplate),
            "$type raster source"
        ) {
            override fun getTileURLString(pMapTileIndex: Long): String {
                val zoom = org.osmdroid.util.MapTileIndex.getZoom(pMapTileIndex)
                val x = org.osmdroid.util.MapTileIndex.getX(pMapTileIndex)
                val y = org.osmdroid.util.MapTileIndex.getY(pMapTileIndex)
                return tileUrl(zoom, x, y)
            }
        }
    }
}

internal fun configuredMapTileSource(
    baseLayer: MapBaseLayer = MapBaseLayer.OSM
): ITileSource =
    RasterMapSources.sourceFor(configuredMapBaseLayer(baseLayer)).asTileSource()

internal fun effectiveMapChromeBaseLayer(
    baseLayer: MapBaseLayer,
    isSatelliteOverlayActive: Boolean
): MapBaseLayer = if (isSatelliteOverlayActive) MapBaseLayer.MAPTILER else baseLayer

internal fun mapTextAttributionBaseLayer(baseLayer: MapBaseLayer): MapBaseLayer {
    return when (configuredMapChromeLayer(baseLayer)) {
        MapBaseLayer.MAPTILER -> MapBaseLayer.OSM
        else -> configuredMapChromeLayer(baseLayer)
    }
}

internal fun mapAttributionText(context: Context, baseLayer: MapBaseLayer = MapBaseLayer.OSM): String {
    return when (mapTextAttributionBaseLayer(baseLayer)) {
        MapBaseLayer.OSM -> context.getString(R.string.map_attribution_osm)
        MapBaseLayer.MAPTILER -> context.getString(R.string.map_attribution_maptiler)
        MapBaseLayer.HISTCART -> context.getString(R.string.map_attribution_histcart)
        MapBaseLayer.ORTHOPHOTO,
        MapBaseLayer.ORTHOPHOTO_PARCELS,
        MapBaseLayer.HILLSHADE,
        MapBaseLayer.SKYVIEW,
        MapBaseLayer.PARCELS -> context.getString(R.string.map_attribution_vlaanderen)
        MapBaseLayer.NL_ORTHOPHOTO,
        MapBaseLayer.NL_BRT,
        MapBaseLayer.NL_HILLSHADE -> context.getString(R.string.map_attribution_pdok)
    }
}

internal fun mapBaseLayerStatusText(context: Context, baseLayer: MapBaseLayer = MapBaseLayer.OSM): String? = null

internal fun shouldShowTextAttribution(baseLayer: MapBaseLayer): Boolean =
    configuredMapChromeLayer(baseLayer) != MapBaseLayer.MAPTILER

internal fun refreshMapTiles(mapView: MapView) {
    mapView.invalidate()
    mapView.post {
        mapView.invalidate()
        mapView.postDelayed({ mapView.invalidate() }, 150L)
        mapView.postDelayed({ mapView.invalidate() }, 400L)
    }
}

private fun openMapProviderWebsite(context: Context, baseLayer: MapBaseLayer) {
    val url = when (baseLayer) {
        MapBaseLayer.HISTCART -> "https://geo.api.vlaanderen.be/HISTCART/wmts?SERVICE=WMTS&REQUEST=GetCapabilities"
        MapBaseLayer.ORTHOPHOTO, MapBaseLayer.ORTHOPHOTO_PARCELS, MapBaseLayer.HILLSHADE, MapBaseLayer.SKYVIEW, MapBaseLayer.PARCELS -> "https://www.vlaanderen.be/digitaal-vlaanderen/onze-oplossingen-en-platformen/geo-vlaanderen"
        MapBaseLayer.NL_ORTHOPHOTO -> "https://service.pdok.nl/hwh/luchtfotorgb/wmts/v1_0?request=getcapabilities&service=wmts"
        MapBaseLayer.NL_BRT -> "https://service.pdok.nl/brt/achtergrondkaart/wmts/v2_0?request=getcapabilities&service=wmts"
        MapBaseLayer.NL_HILLSHADE -> "https://ahn.arcgisonline.nl/arcgis/rest/services/Hoogtebestand/AHN4_DTM_50cm/ImageServer"
        MapBaseLayer.MAPTILER -> "https://maptiler.com/"
        MapBaseLayer.OSM -> return
    }
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    context.startActivity(intent)
}

internal fun applyConfiguredTileSource(
    mapView: MapView,
    baseLayer: MapBaseLayer = MapBaseLayer.OSM,
    parcelsEnabled: Boolean = false,
    parcelSource: RasterMapSource = RasterMapSources.parcels
) {
    val configuredBaseLayer = configuredMapBaseLayer(baseLayer)
    val tileSource = configuredMapTileSource(
        baseLayer = configuredBaseLayer
    )
    if (mapView.tileProvider.tileSource != tileSource) {
        mapView.setTileSource(tileSource)
        logMapDiagnostics(
            "Applied tile source name=${tileSource.name()} base=${configuredBaseLayer.storageValue} ua=${Configuration.getInstance().userAgentValue}"
        )
    }

    installParcelOverlayZoomGate(mapView)
    syncParcelOverlay(mapView, parcelsEnabled, parcelSource)
}

private class BaseLayerTilesOverlay(
    provider: MapTileProviderBasic,
    context: Context,
    val sourceId: String
) : TilesOverlay(provider, context)

private fun createBaseLayerOverlay(mapView: MapView, source: RasterMapSource): TilesOverlay {
    val provider = MapTileProviderBasic(mapView.context.applicationContext, source.asTileSource())
    provider.clearTileCache()
    return BaseLayerTilesOverlay(
        provider = provider,
        context = mapView.context,
        sourceId = source.id
    ).apply {
        loadingBackgroundColor = android.graphics.Color.TRANSPARENT
        loadingLineColor = android.graphics.Color.TRANSPARENT
    }
}

internal fun shouldReuseBaseLayerOverlay(
    existingSourceId: String?,
    requestedSourceId: String
): Boolean {
    return existingSourceId == requestedSourceId
}

internal fun shouldRenderParcelOverlay(
    parcelsEnabled: Boolean,
    zoom: Double,
    parcelSource: RasterMapSource = RasterMapSources.parcels
): Boolean = parcelsEnabled && zoom >= parcelSource.renderMinZoom

internal fun parcelOverlaySourceId(
    baseLayer: MapBaseLayer,
    parcelsEnabled: Boolean,
    zoom: Double? = null,
    parcelSource: RasterMapSource = RasterMapSources.parcels
): String? {
    if (!shouldRenderParcelOverlay(parcelsEnabled, zoom ?: parcelSource.renderMinZoom.toDouble(), parcelSource)) return null
    return when (configuredMapBaseLayer(baseLayer)) {
        MapBaseLayer.OSM,
        MapBaseLayer.MAPTILER,
        MapBaseLayer.HISTCART,
        MapBaseLayer.ORTHOPHOTO,
        MapBaseLayer.ORTHOPHOTO_PARCELS,
        MapBaseLayer.HILLSHADE,
        MapBaseLayer.SKYVIEW,
        MapBaseLayer.PARCELS,
        MapBaseLayer.NL_ORTHOPHOTO,
        MapBaseLayer.NL_BRT,
        MapBaseLayer.NL_HILLSHADE -> parcelSource.id
    }
}

internal fun isConfiguredBaseLayerOverlay(overlay: Overlay): Boolean = overlay is BaseLayerTilesOverlay

private class ParcelOverlayZoomGateListener(
    private val mapView: MapView
) : MapListener {
    var parcelsEnabled: Boolean = false
    var parcelSource: RasterMapSource = RasterMapSources.parcels

    override fun onScroll(event: ScrollEvent?): Boolean = false

    override fun onZoom(event: ZoomEvent?): Boolean {
        syncParcelOverlay(mapView, parcelsEnabled, parcelSource)
        return false
    }
}

private fun installParcelOverlayZoomGate(mapView: MapView) {
    if (mapView.getTag(R.id.tag_parcel_overlay_zoom_listener) != null) return
    val listener = ParcelOverlayZoomGateListener(mapView)
    mapView.addMapListener(listener)
    mapView.setTag(R.id.tag_parcel_overlay_zoom_listener, listener)
}

private fun parcelOverlayZoomGateListener(mapView: MapView): ParcelOverlayZoomGateListener? =
    mapView.getTag(R.id.tag_parcel_overlay_zoom_listener) as? ParcelOverlayZoomGateListener

private fun syncParcelOverlay(
    mapView: MapView,
    parcelsEnabled: Boolean,
    parcelSource: RasterMapSource = RasterMapSources.parcels
) {
    val existingOverlayIndex = mapView.overlays.indexOfFirst { it is BaseLayerTilesOverlay }
    val existingOverlay = mapView.overlays.getOrNull(existingOverlayIndex) as? BaseLayerTilesOverlay
    parcelOverlayZoomGateListener(mapView)?.let { listener ->
        listener.parcelsEnabled = parcelsEnabled
        listener.parcelSource = parcelSource
    }
    val requestedParcelOverlaySourceId = parcelOverlaySourceId(
        baseLayer = MapBaseLayer.OSM,
        parcelsEnabled = parcelsEnabled,
        zoom = mapView.zoomLevelDouble,
        parcelSource = parcelSource
    )

    if (requestedParcelOverlaySourceId == null) {
        if (existingOverlayIndex >= 0) {
            mapView.overlays.removeAt(existingOverlayIndex)
            refreshMapTiles(mapView)
        }
        return
    }

    if (shouldReuseBaseLayerOverlay(
            existingSourceId = existingOverlay?.sourceId,
            requestedSourceId = requestedParcelOverlaySourceId
        )) return

    if (existingOverlayIndex >= 0) {
        mapView.overlays.removeAt(existingOverlayIndex)
    }
    mapView.overlays.add(0, createBaseLayerOverlay(mapView, parcelSource))
    refreshMapTiles(mapView)
}

internal data class MainMapSatelliteViewportSnapshot(
    val centerLatitude: Double,
    val centerLongitude: Double,
    val zoom: Double
)

internal object MainMapSatelliteSessionPolicy {
    private const val ZOOM_EPSILON = 0.01

    fun snapshot(mapView: MapView): MainMapSatelliteViewportSnapshot {
        val center = mapView.mapCenter as? GeoPoint ?: GeoPoint(0.0, 0.0)
        return MainMapSatelliteViewportSnapshot(
            centerLatitude = center.latitude,
            centerLongitude = center.longitude,
            zoom = mapView.zoomLevelDouble
        )
    }

    fun shouldClearOverlay(
        initialViewport: MainMapSatelliteViewportSnapshot,
        currentViewport: MainMapSatelliteViewportSnapshot
    ): Boolean {
        return kotlin.math.abs(initialViewport.zoom - currentViewport.zoom) > ZOOM_EPSILON
    }

    fun consumeOneShotRequestAfterViewportChange(
        requestNonce: Int,
        initialViewport: MainMapSatelliteViewportSnapshot,
        currentViewport: MainMapSatelliteViewportSnapshot
    ): Int {
        return if (requestNonce > 0 && shouldClearOverlay(initialViewport, currentViewport)) 0 else requestNonce
    }
}

private class SatelliteTilesOverlay(
    provider: MapTileProviderBasic,
    context: Context
) : TilesOverlay(provider, context)

internal object MapTilerTileLoadingPolicy {
    const val TRANSPARENT_PLACEHOLDER_ARGB: Int = 0x00000000
}

private fun createSatelliteTilesOverlay(context: Context): TilesOverlay? {
    if (BuildConfig.MAPTILER_API_KEY.isBlank()) return null
    val rasterSource = RasterMapSource(
        id = "maptiler_hybrid",
        name = "MapTilerHybrid",
        type = RasterMapSourceType.XYZ,
        urlTemplate = "https://api.maptiler.com/maps/hybrid/256/{z}/{x}/{y}{scale}.jpg?key=${BuildConfig.MAPTILER_API_KEY}",
        minZoom = 0,
        maxZoom = 20,
        isBaseLayer = false,
        isOverlay = true,
        tileSize = 256,
        imageFilenameEnding = ".jpg",
        rasterConfig = RasterSourceConfig(tileSizePx = 512, pixelRatio = 2, supportsHiDpi = true)
    )
    val provider = MapTileProviderBasic(
        context.applicationContext,
        rasterSource.asTileSource()
    )
    provider.clearTileCache()
    return SatelliteTilesOverlay(provider, context).apply {
        loadingBackgroundColor = MapTilerTileLoadingPolicy.TRANSPARENT_PLACEHOLDER_ARGB
        loadingLineColor = MapTilerTileLoadingPolicy.TRANSPARENT_PLACEHOLDER_ARGB
    }
}

internal fun clearSatelliteOverlay(
    mapView: MapView,
    satelliteOverlay: TilesOverlay?,
    satelliteMapListener: MapListener?
) {
    satelliteOverlay?.let(mapView.overlays::remove)
    satelliteMapListener?.let(mapView::removeMapListener)
    refreshMapTiles(mapView)
}

internal fun deferSatelliteOverlayCleanup(
    isCleanupScheduled: () -> Boolean,
    cleanupGeneration: Int,
    currentCleanupGeneration: () -> Int,
    postCleanup: (Runnable) -> Unit,
    clearOverlay: () -> Unit,
    onSatelliteCleanupScheduledChange: (Boolean) -> Unit,
    onSatelliteRequestNonceChange: (Int) -> Unit,
    onSatelliteOverlayChange: (TilesOverlay?) -> Unit,
    onSatelliteViewportSnapshotChange: (MainMapSatelliteViewportSnapshot?) -> Unit,
    onSatelliteMapListenerChange: (MapListener?) -> Unit
) {
    if (isCleanupScheduled()) return

    onSatelliteCleanupScheduledChange(true)
    postCleanup(
        Runnable {
            if (!isCleanupScheduled()) return@Runnable
            if (cleanupGeneration != currentCleanupGeneration()) return@Runnable

            onSatelliteRequestNonceChange(0)
            clearOverlay()
            onSatelliteOverlayChange(null)
            onSatelliteViewportSnapshotChange(null)
            onSatelliteMapListenerChange(null)
            onSatelliteCleanupScheduledChange(false)
        }
    )
}

internal fun clearSatelliteOverlayDeferred(
    mapView: MapView,
    satelliteOverlay: TilesOverlay?,
    satelliteMapListener: MapListener?,
    isCleanupScheduled: () -> Boolean,
    cleanupGeneration: Int,
    currentCleanupGeneration: () -> Int,
    onSatelliteCleanupScheduledChange: (Boolean) -> Unit,
    onSatelliteRequestNonceChange: (Int) -> Unit,
    onSatelliteOverlayChange: (TilesOverlay?) -> Unit,
    onSatelliteViewportSnapshotChange: (MainMapSatelliteViewportSnapshot?) -> Unit,
    onSatelliteMapListenerChange: (MapListener?) -> Unit
) {
    deferSatelliteOverlayCleanup(
        isCleanupScheduled = isCleanupScheduled,
        cleanupGeneration = cleanupGeneration,
        currentCleanupGeneration = currentCleanupGeneration,
        postCleanup = mapView::post,
        clearOverlay = {
            clearSatelliteOverlay(
                mapView,
                satelliteOverlay = satelliteOverlay,
                satelliteMapListener = satelliteMapListener
            )
        },
        onSatelliteCleanupScheduledChange = onSatelliteCleanupScheduledChange,
        onSatelliteRequestNonceChange = onSatelliteRequestNonceChange,
        onSatelliteOverlayChange = onSatelliteOverlayChange,
        onSatelliteViewportSnapshotChange = onSatelliteViewportSnapshotChange,
        onSatelliteMapListenerChange = onSatelliteMapListenerChange
    )
}

private const val SATELLITE_OVERLAY_ZOOM_AUTO_CLEAR_ENABLED = false

internal fun handleSatelliteOverlayZoomChange(
    currentViewport: MainMapSatelliteViewportSnapshot,
    initialViewportSnapshot: MainMapSatelliteViewportSnapshot,
    satelliteRequestNonce: Int,
    isCleanupScheduled: () -> Boolean,
    deferCleanup: () -> Unit
): Boolean {
    if (!SATELLITE_OVERLAY_ZOOM_AUTO_CLEAR_ENABLED) return false

    val nextRequestNonce = MainMapSatelliteSessionPolicy.consumeOneShotRequestAfterViewportChange(
        requestNonce = satelliteRequestNonce,
        initialViewport = initialViewportSnapshot,
        currentViewport = currentViewport
    )
    if (nextRequestNonce == 0 && satelliteRequestNonce != 0 && !isCleanupScheduled()) {
        deferCleanup()
    }
    return false
}

internal fun ensureSatelliteOverlay(
    context: Context,
    mapView: MapView,
    satelliteRequestNonce: Int,
    satelliteOverlay: TilesOverlay?,
    satelliteMapListener: MapListener?,
    isSatelliteCleanupScheduled: () -> Boolean,
    onSatelliteCleanupScheduledChange: (Boolean) -> Unit,
    onSatelliteRequestNonceChange: (Int) -> Unit,
    onSatelliteOverlayChange: (TilesOverlay?) -> Unit,
    onSatelliteViewportSnapshotChange: (MainMapSatelliteViewportSnapshot?) -> Unit,
    onSatelliteMapListenerChange: (MapListener?) -> Unit,
    currentSatelliteCleanupGeneration: () -> Int,
    onSatelliteCleanupGenerationChange: (Int) -> Unit,
    diagnosticsLabel: String
) {
    if (satelliteRequestNonce > 0 && satelliteOverlay == null) {
        createSatelliteTilesOverlay(context)?.let { overlay ->
            val initialViewportSnapshot = MainMapSatelliteSessionPolicy.snapshot(mapView)
            onSatelliteViewportSnapshotChange(initialViewportSnapshot)
            val listener = object : MapListener {
                override fun onScroll(event: ScrollEvent?): Boolean = false

                override fun onZoom(event: ZoomEvent?): Boolean {
                    val currentViewport = MainMapSatelliteSessionPolicy.snapshot(mapView)
                    return handleSatelliteOverlayZoomChange(
                        currentViewport = currentViewport,
                        initialViewportSnapshot = initialViewportSnapshot,
                        satelliteRequestNonce = satelliteRequestNonce,
                        isCleanupScheduled = isSatelliteCleanupScheduled,
                        deferCleanup = {
                            val nextCleanupGeneration = currentSatelliteCleanupGeneration() + 1
                            onSatelliteCleanupGenerationChange(nextCleanupGeneration)
                            clearSatelliteOverlayDeferred(
                                mapView = mapView,
                                satelliteOverlay = overlay,
                                satelliteMapListener = this,
                                isCleanupScheduled = isSatelliteCleanupScheduled,
                                cleanupGeneration = nextCleanupGeneration,
                                currentCleanupGeneration = currentSatelliteCleanupGeneration,
                                onSatelliteCleanupScheduledChange = onSatelliteCleanupScheduledChange,
                                onSatelliteRequestNonceChange = onSatelliteRequestNonceChange,
                                onSatelliteOverlayChange = onSatelliteOverlayChange,
                                onSatelliteViewportSnapshotChange = onSatelliteViewportSnapshotChange,
                                onSatelliteMapListenerChange = onSatelliteMapListenerChange
                            )
                        }
                    )
                }
            }
            mapView.addMapListener(listener)
            onSatelliteMapListenerChange(listener)
            onSatelliteOverlayChange(overlay)
            mapView.overlays.add(0, overlay)
            overlay.setEnabled(true)
            refreshMapTiles(mapView)
            mapView.post { refreshMapTiles(mapView) }
            logMapDiagnostics("$diagnosticsLabel satellite overlay enabled for current viewport only")
        }
    }

    if (satelliteRequestNonce == 0 && satelliteOverlay != null) {
        val nextCleanupGeneration = currentSatelliteCleanupGeneration() + 1
        onSatelliteCleanupGenerationChange(nextCleanupGeneration)
        clearSatelliteOverlay(mapView, satelliteOverlay, satelliteMapListener)
        onSatelliteOverlayChange(null)
        onSatelliteViewportSnapshotChange(null)
        onSatelliteMapListenerChange(null)
        onSatelliteCleanupScheduledChange(false)
    }
}


@Composable
internal fun rememberCurrentUserFix(): GpsFix? {
    val context = LocalContext.current
    var fix by remember { mutableStateOf<GpsFix?>(null) }

    LaunchedEffect(context) {
        LocationService.observeHighAccuracyFixes(context)
            .distinctUntilChanged()
            .collectLatest { fix = it }
    }

    return fix
}


internal fun visibleTrackingLogs(
    isTrackingDataVisible: Boolean,
    trackingLogs: List<TrackingLogEntity>
): List<TrackingLogEntity> = trackingLogs.takeIf { isTrackingDataVisible }.orEmpty()

internal fun addCurrentLocationOverlay(mapView: MapView, fix: GpsFix?) {
    val latitude = fix?.latitude ?: return
    val longitude = fix.longitude ?: return
    val center = GeoPoint(latitude, longitude)
    fix.accuracyMeters?.takeIf { it > 0f }?.let { accuracyMeters ->
        mapView.overlays.add(
            Polygon().apply {
                title = CURRENT_LOCATION_OVERLAY_TITLE
                points = Polygon.pointsAsCircle(center, accuracyMeters.toDouble())
                fillPaint.color = android.graphics.Color.argb(0x33, 0x1E, 0x88, 0xE5)
                outlinePaint.color = android.graphics.Color.argb(0x88, 0x1E, 0x88, 0xE5)
                outlinePaint.strokeWidth = 2f
                setOnClickListener { _, _, _ -> false }
            }
        )
    }
    mapView.overlays.add(
        Marker(mapView).apply {
            id = CURRENT_LOCATION_OVERLAY_ID
            position = center
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            icon = createCenteredDotMarkerDrawable(mapView.context, android.graphics.Color.rgb(0x1E, 0x88, 0xE5))
        }
    )
}

internal fun removeCurrentLocationOverlay(mapView: MapView) {
    mapView.overlays.removeAll { overlay ->
        when (overlay) {
            is Marker -> overlay.id == CURRENT_LOCATION_OVERLAY_ID
            is Polygon -> overlay.title == CURRENT_LOCATION_OVERLAY_TITLE
            else -> false
        }
    }
}

internal fun syncCurrentLocationOverlay(mapView: MapView, fix: GpsFix?) {
    removeCurrentLocationOverlay(mapView)
    addCurrentLocationOverlay(mapView, fix)
}

private const val CURRENT_LOCATION_OVERLAY_ID = "current-location-marker"
private const val CURRENT_LOCATION_OVERLAY_TITLE = "current-location-accuracy"

@Composable
private fun MapProviderBadge(
    baseLayer: MapBaseLayer = MapBaseLayer.OSM,
    modifier: Modifier = Modifier,
    context: Context = LocalContext.current
) {
    when (configuredMapChromeLayer(baseLayer)) {
        MapBaseLayer.HISTCART,
        MapBaseLayer.ORTHOPHOTO,
        MapBaseLayer.ORTHOPHOTO_PARCELS,
        MapBaseLayer.HILLSHADE,
        MapBaseLayer.SKYVIEW,
        MapBaseLayer.PARCELS,
        MapBaseLayer.NL_ORTHOPHOTO,
        MapBaseLayer.NL_BRT,
        MapBaseLayer.NL_HILLSHADE -> {
            Surface(
                modifier = modifier.clickable { openMapProviderWebsite(context, baseLayer) },
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                tonalElevation = 2.dp,
                shadowElevation = 2.dp
            ) {
                Text(
                    text = mapBaseLayerLabel(context, baseLayer),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }

        MapBaseLayer.MAPTILER -> {
            Surface(
                modifier = modifier.clickable { openMapProviderWebsite(context, MapBaseLayer.MAPTILER) },
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                tonalElevation = 2.dp,
                shadowElevation = 2.dp
            ) {
                Image(
                    painter = painterResource(R.drawable.maptiler_logo),
                    contentDescription = stringResource(R.string.maptiler_logo_label),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp).height(20.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }

        MapBaseLayer.OSM -> Unit
    }
}

@Composable
internal fun BoxScope.MapSharedChrome(
    currentUserFix: GpsFix?,
    baseLayer: MapBaseLayer,
    flandersEnabled: Boolean = false,
    netherlandsEnabled: Boolean = false,
    parcelsEnabled: Boolean = false,
    modifier: Modifier = Modifier,
    accuracyMeters: Float? = null,
    compactControls: Boolean = false,
    isSatelliteOverlayActive: Boolean = false,
    bottomOverlayInset: Dp = 0.dp,
    showCenterOnMeControl: Boolean = true,
    onBaseLayerSelected: ((MapBaseLayer) -> Unit)? = null,
    onParcelsEnabledChange: ((Boolean) -> Unit)? = null,
    onSatelliteToggle: (() -> Unit)? = null,
    topStartControls: (@Composable ColumnScope.() -> Unit)? = null,
    onCenterOnMe: () -> Unit
) {
    val context = LocalContext.current
    val edgeInset = if (compactControls) 8.dp else 12.dp
    val controlSize = if (compactControls) 32.dp else 48.dp
    val controlShape = RoundedCornerShape(if (compactControls) 8.dp else 12.dp)
    val iconSize = if (compactControls) 18.dp else 24.dp
    val hasUserFix = currentUserFix?.latitude != null && currentUserFix.longitude != null
    val supportedBaseLayers = remember(flandersEnabled, netherlandsEnabled) { supportedMapBaseLayers(flandersEnabled, netherlandsEnabled) }
    val selectedBaseLayer = baseLayer.takeIf { it in supportedBaseLayers } ?: MapBaseLayer.OSM
    val attributionBaseLayer = effectiveMapChromeBaseLayer(
        baseLayer = selectedBaseLayer,
        isSatelliteOverlayActive = isSatelliteOverlayActive
    )
    var showBaseLayerPicker by rememberSaveable { mutableStateOf(false) }
    val showBaseLayerControl = (flandersEnabled || netherlandsEnabled) && onBaseLayerSelected != null
    val showSatelliteControl = shouldShowSatelliteToggle(
        flandersEnabled = flandersEnabled,
        hasSatelliteToggleHandler = onSatelliteToggle != null,
        netherlandsEnabled = netherlandsEnabled
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(edgeInset)
    ) {
        Column(
            modifier = Modifier.align(Alignment.TopStart),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.Start
        ) {
            accuracyMeters?.let {
                Text(
                    text = "±${it.toInt()}m",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            topStartControls?.invoke(this)
        }

        Box(
            modifier = Modifier.align(Alignment.TopEnd),
            contentAlignment = Alignment.TopEnd
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.End) {
                if (showBaseLayerControl || showSatelliteControl) {
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            if (showBaseLayerControl) {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    MapChromeButton(
                                        onClick = { showBaseLayerPicker = true },
                                        size = controlSize,
                                        shape = controlShape
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Layers,
                                            contentDescription = stringResource(R.string.map_switch_base_layer),
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(iconSize)
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = showBaseLayerPicker,
                                        onDismissRequest = { showBaseLayerPicker = false },
                                        properties = PopupProperties(focusable = false),
                                        modifier = Modifier.background(
                                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                    ) {
                                        supportedBaseLayers.forEach { layer ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = mapBaseLayerLabel(context, layer),
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = if (layer == selectedBaseLayer) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                    )
                                                },
                                                onClick = {
                                                    onBaseLayerSelected?.invoke(layer)
                                                    showBaseLayerPicker = false
                                                }
                                            )
                                        }
                                        if (onParcelsEnabledChange != null) {
                                            HorizontalDivider()
                                            DropdownMenuItem(
                                                text = {
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Checkbox(
                                                            checked = parcelsEnabled,
                                                            onCheckedChange = null
                                                        )
                                                        Text(
                                                            text = stringResource(R.string.map_enable_parcels),
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                },
                                                onClick = { onParcelsEnabledChange(!parcelsEnabled) }
                                            )
                                        }
                                    }
                                }
                            }

                            if (showSatelliteControl) {
                                MapChromeButton(
                                    onClick = { onSatelliteToggle?.invoke() },
                                    size = controlSize,
                                    shape = controlShape
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SatelliteAlt,
                                        contentDescription = if (isSatelliteOverlayActive) stringResource(R.string.map_switch_to_standard) else stringResource(R.string.map_switch_to_satellite),
                                        tint = if (isSatelliteOverlayActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(iconSize)
                                    )
                                }
                            }
                        }

                        if (showBaseLayerControl) {
                            Text(
                                text = mapBaseLayerLabel(context, selectedBaseLayer),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = bottomOverlayInset),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.Start
        ) {
            if (showCenterOnMeControl) {
                MapChromeButton(
                    onClick = onCenterOnMe,
                    enabled = hasUserFix,
                    size = controlSize,
                    shape = controlShape
                ) {
                    Icon(
                        imageVector = Icons.Filled.MyLocation,
                        contentDescription = stringResource(R.string.cd_center_on_me),
                        tint = if (hasUserFix) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(iconSize)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = bottomOverlayInset)
        ) {
            Column(horizontalAlignment = Alignment.End) {
                if (configuredMapChromeLayer(attributionBaseLayer) == MapBaseLayer.MAPTILER) {
                    MapProviderBadge(baseLayer = attributionBaseLayer, context = context)
                }
                if (shouldShowTextAttribution(attributionBaseLayer)) {
                    Text(
                        text = mapAttributionText(context, attributionBaseLayer),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
internal fun MapChromeButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp,
    shape: RoundedCornerShape,
    color: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
    contentColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    content: @Composable BoxScope.() -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.size(size),
        shape = shape,
        color = color,
        contentColor = contentColor,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

internal fun applyMapHorizontalSpan(
    mapView: MapView,
    latitude: Double,
    longitude: Double,
    horizontalSpanMeters: Double
) {
    val safeSpan = horizontalSpanMeters.coerceAtLeast(10.0)
    val widthPx = mapView.width.takeIf { it > 0 } ?: mapView.measuredWidth.takeIf { it > 0 }

    if (widthPx == null) {
        mapView.post {
            applyMapHorizontalSpan(mapView, latitude, longitude, horizontalSpanMeters)
        }
        return
    }

    val center = GeoPoint(latitude, longitude)
    val metersPerPixel = safeSpan / widthPx.toDouble()
    val latitudeCos = cos(Math.toRadians(latitude)).coerceAtLeast(1e-6)
    val zoom = kotlin.math.log2((latitudeCos * 2.0 * Math.PI * 6_378_137.0) / (256.0 * metersPerPixel))
        .coerceIn(3.0, 20.0)

    mapView.controller.setZoom(zoom)
    mapView.controller.setCenter(center)
}
