package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MapParcelOverlayPreferencesTest {

    @Test
    fun `legacy orthophoto parcels starts parcels enabled and normalizes base layer`() {
        val migration = MapParcelOverlayPreferences.resolveMigration(
            hasExplicitEnabled = false,
            explicitEnabled = false,
            storedBaseLayer = MapBaseLayer.ORTHOPHOTO_PARCELS.storageValue
        )

        assertTrue(migration.enabled)
        assertEquals(true, migration.enabledToPersist)
        assertEquals(MapBaseLayer.ORTHOPHOTO.storageValue, migration.baseLayerToPersist)
    }

    @Test
    fun `migrated legacy parcels stays enabled after changing base layer`() {
        val migration = MapParcelOverlayPreferences.resolveMigration(
            hasExplicitEnabled = false,
            explicitEnabled = false,
            storedBaseLayer = MapBaseLayer.PARCELS.storageValue
        )
        val afterSkyviewChange = MapParcelOverlayPreferences.resolveMigration(
            hasExplicitEnabled = true,
            explicitEnabled = migration.enabledToPersist == true,
            storedBaseLayer = MapBaseLayer.SKYVIEW.storageValue
        )
        val afterHistcartChange = MapParcelOverlayPreferences.resolveMigration(
            hasExplicitEnabled = true,
            explicitEnabled = migration.enabledToPersist == true,
            storedBaseLayer = MapBaseLayer.HISTCART.storageValue
        )

        assertTrue(afterSkyviewChange.enabled)
        assertEquals(null, afterSkyviewChange.enabledToPersist)
        assertEquals(null, afterSkyviewChange.baseLayerToPersist)
        assertTrue(afterHistcartChange.enabled)
        assertEquals(null, afterHistcartChange.enabledToPersist)
        assertEquals(null, afterHistcartChange.baseLayerToPersist)
    }

    @Test
    fun `explicit toggle off stays off even when legacy base layer exists`() {
        val migration = MapParcelOverlayPreferences.resolveMigration(
            hasExplicitEnabled = true,
            explicitEnabled = false,
            storedBaseLayer = MapBaseLayer.ORTHOPHOTO_PARCELS.storageValue
        )

        assertFalse(migration.enabled)
        assertEquals(null, migration.enabledToPersist)
        assertEquals(null, migration.baseLayerToPersist)
    }
}
