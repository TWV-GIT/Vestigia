package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrimaryNavPolicyTest {

    @Test
    fun `selectedTab maps finds route to finds tab`() {
        assertEquals(PrimaryTab.FINDS, PrimaryNavPolicy.selectedTab("finds"))
    }

    @Test
    fun `selectedTab maps zones and map routes to zones tab`() {
        assertEquals(PrimaryTab.ZONES, PrimaryNavPolicy.selectedTab("zones"))
        assertEquals(PrimaryTab.ZONES, PrimaryNavPolicy.selectedTab("map"))
        assertEquals(PrimaryTab.ZONES, PrimaryNavPolicy.selectedTab("map?viewport=local"))
    }

    @Test
    fun `selectedTab keeps finds tab selected for find detail and camera flows`() {
        assertEquals(PrimaryTab.FINDS, PrimaryNavPolicy.selectedTab("find-detail/abc"))
        assertEquals(PrimaryTab.FINDS, PrimaryNavPolicy.selectedTab("camera-capture?findId=abc"))
    }

    @Test
    fun `selectedTab keeps zones tab selected for zone form flows`() {
        assertEquals(PrimaryTab.ZONES, PrimaryNavPolicy.selectedTab("zone-form/new"))
        assertEquals(PrimaryTab.ZONES, PrimaryNavPolicy.selectedTab("zone-form/zone-1"))
    }

    @Test
    fun `selectedTab returns null for unknown routes`() {
        assertNull(PrimaryNavPolicy.selectedTab("settings"))
    }

    @Test
    fun `shouldShowBottomTabs only for top-level routes`() {
        assertTrue(PrimaryNavPolicy.shouldShowBottomTabs("finds"))
        assertTrue(PrimaryNavPolicy.shouldShowBottomTabs("zones"))
        assertTrue(PrimaryNavPolicy.shouldShowBottomTabs("map"))

        assertFalse(PrimaryNavPolicy.shouldShowBottomTabs("find-detail/abc"))
        assertFalse(PrimaryNavPolicy.shouldShowBottomTabs("zone-form/new"))
        assertFalse(PrimaryNavPolicy.shouldShowBottomTabs("camera-capture?findId=abc"))
    }
}
