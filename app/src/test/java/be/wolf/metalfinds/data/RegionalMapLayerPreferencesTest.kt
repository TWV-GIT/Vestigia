package be.wolf.metalfinds.data

import be.wolf.metalfinds.data.RegionalMapLayerPreferences.Selection
import org.junit.Assert.assertEquals
import org.junit.Test

class RegionalMapLayerPreferencesTest {

    @Test
    fun `resolution keeps none when both legacy booleans are false`() {
        val resolution = RegionalMapLayerPreferences.resolveSelection(
            flandersEnabled = false,
            netherlandsEnabled = false
        )

        assertEquals(Selection.NONE, resolution.selection)
        assertEquals(null, resolution.flandersToPersist)
        assertEquals(null, resolution.netherlandsToPersist)
    }

    @Test
    fun `resolution keeps flanders when only flanders legacy boolean is true`() {
        val resolution = RegionalMapLayerPreferences.resolveSelection(
            flandersEnabled = true,
            netherlandsEnabled = false
        )

        assertEquals(Selection.FLANDERS, resolution.selection)
        assertEquals(null, resolution.flandersToPersist)
        assertEquals(null, resolution.netherlandsToPersist)
    }

    @Test
    fun `resolution prefers netherlands and clears flanders when both legacy booleans are true`() {
        val resolution = RegionalMapLayerPreferences.resolveSelection(
            flandersEnabled = true,
            netherlandsEnabled = true
        )

        assertEquals(Selection.NETHERLANDS, resolution.selection)
        assertEquals(false, resolution.flandersToPersist)
        assertEquals(null, resolution.netherlandsToPersist)
    }

    @Test
    fun `resolution keeps netherlands when only netherlands legacy boolean is true`() {
        val resolution = RegionalMapLayerPreferences.resolveSelection(
            flandersEnabled = false,
            netherlandsEnabled = true
        )

        assertEquals(Selection.NETHERLANDS, resolution.selection)
        assertEquals(null, resolution.flandersToPersist)
        assertEquals(null, resolution.netherlandsToPersist)
    }
}
