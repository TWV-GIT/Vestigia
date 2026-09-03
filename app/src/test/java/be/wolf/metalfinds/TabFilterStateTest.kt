package be.wolf.metalfinds

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TabFilterStateTest {

    @Test
    fun `find filter badge counts logical fields`() {
        val state = FindTabFilterState(
            tagFilter = "gold,silver",
            excludeTagFilter = "iron",
            zoneNameFilter = "field north",
            startDateFilter = "2026-03-01",
            endDateFilter = "2026-03-31"
        )

        assertEquals(4, state.activeFilterCount)
    }

    @Test
    fun `find filter status selection counts as one logical field`() {
        val state = FindTabFilterState(includeExportedStatus = false)

        assertEquals(1, state.activeFilterCount)
    }

    @Test
    fun `find filtered zones toggle counts as one logical field`() {
        val state = FindTabFilterState(limitToFilteredZones = true)

        assertEquals(1, state.activeFilterCount)
    }

    @Test
    fun `find filter saver restores current shape with exclude filter and limit to filtered zones`() {
        val restored = FindTabFilterState.Saver.restore(
            listOf("gold", "iron", "group", "zone", true, "", "", true, true, false)
        )

        assertEquals("gold", restored?.tagFilter)
        assertEquals("iron", restored?.excludeTagFilter)
        assertEquals("group", restored?.groupFilter)
        assertEquals("zone", restored?.zoneNameFilter)
        assertTrue(restored?.limitToFilteredZones == true)
        assertFalse(restored?.includeExportedStatus ?: true)
    }

    @Test
    fun `find filter saver restores legacy shape without exclude filter`() {
        val restored = FindTabFilterState.Saver.restore(
            listOf("gold", "group", "zone", true, "2026-03-01", "2026-03-31", false, true, false)
        )

        assertEquals("gold", restored?.tagFilter)
        assertEquals("", restored?.excludeTagFilter)
        assertEquals("group", restored?.groupFilter)
        assertEquals("zone", restored?.zoneNameFilter)
        assertTrue(restored?.limitToFilteredZones == true)
        assertEquals("2026-03-01", restored?.startDateFilter)
        assertEquals("2026-03-31", restored?.endDateFilter)
        assertFalse(restored?.includeDraftStatus ?: true)
        assertTrue(restored?.includeReadyStatus ?: false)
        assertFalse(restored?.includeExportedStatus ?: true)
    }

    @Test
    fun `zone filter badge counts non empty fields`() {
        val state = ZoneTabFilterState(
            tagFilter = "forest,river",
            excludeTagFilter = "modern",
            groupFilter = "group a",
            zoneNameFilter = "alpha"
        )

        assertEquals(4, state.activeFilterCount)
    }

    @Test
    fun `zone filter saver restores current shape with exclude filter`() {
        val restored = ZoneTabFilterState.Saver.restore(listOf("forest", "modern", "group a", "alpha"))

        assertEquals("forest", restored?.tagFilter)
        assertEquals("modern", restored?.excludeTagFilter)
        assertEquals("group a", restored?.groupFilter)
        assertEquals("alpha", restored?.zoneNameFilter)
    }

    @Test
    fun `zone filter saver restores legacy shape without exclude filter`() {
        val restored = ZoneTabFilterState.Saver.restore(listOf("forest", "group a", "alpha"))

        assertEquals("forest", restored?.tagFilter)
        assertEquals("", restored?.excludeTagFilter)
        assertEquals("group a", restored?.groupFilter)
        assertEquals("alpha", restored?.zoneNameFilter)
    }
}
