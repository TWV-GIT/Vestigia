package be.wolf.metalfinds

import be.wolf.metalfinds.data.MapBaseLayer
import org.junit.Assert.assertEquals
import org.junit.Test

class MapChromeAttributionPolicyTest {
    @Test
    fun `satellite overlay forces MapTiler chrome on auxiliary maps`() {
        assertEquals(
            MapBaseLayer.MAPTILER,
            effectiveMapChromeBaseLayer(
                baseLayer = MapBaseLayer.HISTCART,
                isSatelliteOverlayActive = true
            )
        )
    }

    @Test
    fun `base layer chrome stays unchanged when satellite overlay is inactive`() {
        assertEquals(
            MapBaseLayer.HISTCART,
            effectiveMapChromeBaseLayer(
                baseLayer = MapBaseLayer.HISTCART,
                isSatelliteOverlayActive = false
            )
        )
    }
}
