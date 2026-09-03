package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MapFilterStateTest {

    @Test
    fun `layer toggles still prevent hiding the last visible map layer`() {
        val onlyFinds = MapLayerFilterState(showFinds = true, showZones = false)
        val onlyZones = MapLayerFilterState(showFinds = false, showZones = true)

        assertEquals(onlyFinds, onlyFinds.toggleFinds())
        assertEquals(onlyZones, onlyZones.toggleZones())
        assertFalse(MapLayerFilterState(showFinds = true, showZones = true).toggleFinds().showFinds)
        assertFalse(MapLayerFilterState(showFinds = true, showZones = true).toggleZones().showZones)
    }

    @Test
    fun `default layer state keeps both layers visible`() {
        val state = MapLayerFilterState()

        assertTrue(state.showFinds)
        assertTrue(state.showZones)
    }
}
