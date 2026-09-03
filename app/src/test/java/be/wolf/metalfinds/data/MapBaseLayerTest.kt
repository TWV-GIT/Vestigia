package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Test

class MapBaseLayerTest {

    @Test
    fun `fromStorageValue defaults to osm for unknown values`() {
        assertEquals(MapBaseLayer.OSM, MapBaseLayer.fromStorageValue(null))
        assertEquals(MapBaseLayer.OSM, MapBaseLayer.fromStorageValue("unknown"))
    }

    @Test
    fun `fromStorageValue restores known values`() {
        assertEquals(MapBaseLayer.OSM, MapBaseLayer.fromStorageValue("osm"))
        assertEquals(MapBaseLayer.MAPTILER, MapBaseLayer.fromStorageValue("maptiler"))
        assertEquals(MapBaseLayer.ORTHOPHOTO, MapBaseLayer.fromStorageValue("orthophoto"))
        assertEquals(MapBaseLayer.ORTHOPHOTO_PARCELS, MapBaseLayer.fromStorageValue("orthophoto_parcels"))
        assertEquals(MapBaseLayer.ORTHOPHOTO_PARCELS, MapBaseLayer.fromStorageValue("parcels"))
        assertEquals(MapBaseLayer.HILLSHADE, MapBaseLayer.fromStorageValue("hillshade"))
        assertEquals(MapBaseLayer.SKYVIEW, MapBaseLayer.fromStorageValue("skyview"))
        assertEquals(MapBaseLayer.NL_ORTHOPHOTO, MapBaseLayer.fromStorageValue("nl_orthophoto"))
        assertEquals(MapBaseLayer.NL_BRT, MapBaseLayer.fromStorageValue("nl_brt"))
        assertEquals(MapBaseLayer.NL_HILLSHADE, MapBaseLayer.fromStorageValue("nl_hillshade"))
    }
}
