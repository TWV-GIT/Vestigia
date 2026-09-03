package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MapLayerFilterStateTest {

    @Test
    fun `saver restores layer state from saved booleans`() {
        val restored = MapLayerFilterState.Saver.restore(listOf(false, true))

        assertEquals(MapLayerFilterState(showFinds = false, showZones = true), restored)
    }

    @Test
    fun `default state shows both layers`() {
        val state = MapLayerFilterState()

        assertTrue(state.showFinds)
        assertTrue(state.showZones)
    }

    @Test
    fun `toggleFinds hides finds when zones remain visible`() {
        val state = MapLayerFilterState(showFinds = true, showZones = true)

        val toggled = state.toggleFinds()

        assertFalse(toggled.showFinds)
        assertTrue(toggled.showZones)
    }

    @Test
    fun `toggleZones hides zones when finds remain visible`() {
        val state = MapLayerFilterState(showFinds = true, showZones = true)

        val toggled = state.toggleZones()

        assertTrue(toggled.showFinds)
        assertFalse(toggled.showZones)
    }

    @Test
    fun `policy prevents hiding last visible layer`() {
        val onlyFinds = MapLayerFilterState(showFinds = true, showZones = false)
        val onlyZones = MapLayerFilterState(showFinds = false, showZones = true)

        assertEquals(onlyFinds, onlyFinds.toggleFinds())
        assertEquals(onlyZones, onlyZones.toggleZones())
    }
}
