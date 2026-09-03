package be.wolf.metalfinds

import org.junit.Assert.assertEquals
import org.junit.Test

class RasterTileDensityPolicyTest {

    @Test
    fun `256px raster tiles scale once to screen density`() {
        assertEquals(1f, RasterTileDensityPolicy.tileScaleFactor())
        assertEquals(768, RasterTileDensityPolicy.scaledTileSize(tileSizePixels = 256, density = 3f))
    }

    @Test
    fun `non 256px tile sources are not overscaled either`() {
        assertEquals(1024, RasterTileDensityPolicy.scaledTileSize(tileSizePixels = 512, density = 2f))
    }
}
