package be.wolf.metalfinds

import be.wolf.metalfinds.data.MapBaseLayer
import be.wolf.metalfinds.data.RasterMapSources
import be.wolf.metalfinds.data.TrackingLogEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class MapBaseSupportTest {

    @Test
    fun supportedMapBaseLayers_exposesOnlyOsm_whenRegionalLayersDisabled() {
        assertEquals(
            listOf(MapBaseLayer.OSM),
            supportedMapBaseLayers(flandersEnabled = false, netherlandsEnabled = false)
        )
    }

    @Test
    fun supportedMapBaseLayers_exposesVlaanderenLayers_whenEnabled() {
        assertEquals(
            listOf(
                MapBaseLayer.OSM,
                MapBaseLayer.ORTHOPHOTO,
                MapBaseLayer.HILLSHADE,
                MapBaseLayer.SKYVIEW,
                MapBaseLayer.HISTCART
            ),
            supportedMapBaseLayers(flandersEnabled = true)
        )
    }

    @Test
    fun supportedMapBaseLayers_exposesNetherlandsLayersIndependently() {
        assertEquals(
            listOf(MapBaseLayer.OSM, MapBaseLayer.NL_ORTHOPHOTO, MapBaseLayer.NL_HILLSHADE),
            supportedMapBaseLayers(flandersEnabled = false, netherlandsEnabled = true)
        )
    }


    @Test
    fun storedLegacyNetherlandsBrt_fallsBackToOsmWhenUnsupported() {
        val supportedBaseLayers = supportedMapBaseLayers(flandersEnabled = false, netherlandsEnabled = true)
        val activeBaseLayer = MapBaseLayer.NL_BRT.takeIf { it in supportedBaseLayers } ?: MapBaseLayer.OSM

        assertEquals(MapBaseLayer.OSM, activeBaseLayer)
    }

    @Test
    fun configuredMapChromeLayer_keepsMapTilerForSatelliteChrome() {
        assertEquals(
            MapBaseLayer.MAPTILER,
            configuredMapChromeLayer(MapBaseLayer.MAPTILER)
        )
    }

    @Test
    fun mapTextAttributionBaseLayer_usesOsmTextWhenMapTilerBadgeIsVisible() {
        assertEquals(
            MapBaseLayer.OSM,
            mapTextAttributionBaseLayer(MapBaseLayer.MAPTILER)
        )
    }

    @Test
    fun configuredMapBaseLayer_mapsLegacyParcelLayersToOrthophotoBase() {
        assertEquals(
            MapBaseLayer.ORTHOPHOTO,
            configuredMapBaseLayer(MapBaseLayer.PARCELS)
        )
        assertEquals(
            MapBaseLayer.ORTHOPHOTO,
            configuredMapBaseLayer(MapBaseLayer.ORTHOPHOTO_PARCELS)
        )
    }

    @Test
    fun supportedMapBaseLayers_doesNotExposeCombinedParcelBaseLayer() {
        assertEquals(false, supportedMapBaseLayers(flandersEnabled = true).contains(MapBaseLayer.ORTHOPHOTO_PARCELS))
    }

    @Test
    fun shouldShowTextAttribution_hidesTextForMapTilerChrome() {
        assertEquals(false, shouldShowTextAttribution(MapBaseLayer.MAPTILER))
    }

    @Test
    fun shouldShowTextAttribution_keepsTextForOsmChrome() {
        assertEquals(true, shouldShowTextAttribution(MapBaseLayer.OSM))
    }


    @Test
    fun parcelOverlaySourceId_isIndependentOfSelectedSupportedBaseLayer() {
        supportedMapBaseLayers(flandersEnabled = true).forEach { layer ->
            assertEquals("parcels", parcelOverlaySourceId(layer, parcelsEnabled = true))
        }
    }

    @Test
    fun parcelOverlaySourceId_isNullWhenParcelsDisabled() {
        supportedMapBaseLayers(flandersEnabled = true).forEach { layer ->
            assertEquals(null, parcelOverlaySourceId(layer, parcelsEnabled = false))
        }
    }

    @Test
    fun shouldRenderParcelOverlay_respectsPreferenceWithoutChangingIt() {
        assertEquals(false, shouldRenderParcelOverlay(parcelsEnabled = false, zoom = RasterMapSources.parcels.renderMinZoom.toDouble()))
        assertEquals(true, shouldRenderParcelOverlay(parcelsEnabled = true, zoom = RasterMapSources.parcels.renderMinZoom.toDouble()))
    }

    @Test
    fun shouldRenderParcelOverlay_hidesBelowParcelRenderMinimumZoom() {
        val minZoom = RasterMapSources.parcels.renderMinZoom.toDouble()

        assertEquals(false, shouldRenderParcelOverlay(parcelsEnabled = true, zoom = minZoom - 0.01))
        assertEquals(true, shouldRenderParcelOverlay(parcelsEnabled = true, zoom = minZoom))
        assertEquals(true, shouldRenderParcelOverlay(parcelsEnabled = true, zoom = minZoom + 1.0))
    }

    @Test
    fun parcelOverlaySourceId_isNullBelowParcelRenderMinimumZoom() {
        assertEquals(
            null,
            parcelOverlaySourceId(
                baseLayer = MapBaseLayer.ORTHOPHOTO,
                parcelsEnabled = true,
                zoom = RasterMapSources.parcels.renderMinZoom - 0.01
            )
        )
        assertEquals(
            "parcels",
            parcelOverlaySourceId(
                baseLayer = MapBaseLayer.ORTHOPHOTO,
                parcelsEnabled = true,
                zoom = RasterMapSources.parcels.renderMinZoom.toDouble()
            )
        )
    }

    @Test
    fun shouldReuseBaseLayerOverlay_onlyWhenSourceMatches() {
        assertEquals(
            true,
            shouldReuseBaseLayerOverlay(
                existingSourceId = "parcels",
                requestedSourceId = "parcels"
            )
        )
        assertEquals(
            false,
            shouldReuseBaseLayerOverlay(
                existingSourceId = "orthophoto",
                requestedSourceId = "parcels"
            )
        )
    }

    @Test
    fun configuredMapTileSource_usesStableCacheNamespaceForAlwaysOnHdTiles() {
        assertEquals("Mapnik", configuredMapTileSource(MapBaseLayer.OSM).name())
        assertEquals("Orthophoto", configuredMapTileSource(MapBaseLayer.ORTHOPHOTO).name())
    }

    @Test
    fun mapTilerLoadingPlaceholder_isTransparentToAvoidBlackFlicker() {
        assertEquals(0x00000000, MapTilerTileLoadingPolicy.TRANSPARENT_PLACEHOLDER_ARGB)
        assertNotEquals(0xFF000000.toInt(), MapTilerTileLoadingPolicy.TRANSPARENT_PLACEHOLDER_ARGB)
    }

    @Test
    fun shouldShowSatelliteToggle_hidesSatelliteWhenFlandersLayersAreEnabled() {
        assertEquals(
            false,
            shouldShowSatelliteToggle(
                flandersEnabled = true,
                hasSatelliteToggleHandler = true
            )
        )
    }

    @Test
    fun shouldShowSatelliteToggle_hidesSatelliteWhenNetherlandsLayersAreEnabled() {
        assertEquals(
            false,
            shouldShowSatelliteToggle(
                flandersEnabled = false,
                hasSatelliteToggleHandler = true,
                netherlandsEnabled = true
            )
        )
    }

    @Test
    fun visibleTrackingLogs_keepsLogsWhenTrackingDataIsVisible() {
        val logs = listOf(trackingLog(id = "a"), trackingLog(id = "b"))

        assertEquals(logs, visibleTrackingLogs(isTrackingDataVisible = true, trackingLogs = logs))
    }

    @Test
    fun visibleTrackingLogs_hidesLogsWhenTrackingDataIsHidden() {
        val logs = listOf(trackingLog(id = "a"), trackingLog(id = "b"))

        assertEquals(emptyList<TrackingLogEntity>(), visibleTrackingLogs(isTrackingDataVisible = false, trackingLogs = logs))
        assertEquals(2, logs.size)
    }

    private fun trackingLog(id: String) = TrackingLogEntity(
        id = id,
        zoneId = "zone-1",
        timestamp = id.first().code.toLong(),
        latitude = 50.0,
        longitude = 4.0
    )

}
