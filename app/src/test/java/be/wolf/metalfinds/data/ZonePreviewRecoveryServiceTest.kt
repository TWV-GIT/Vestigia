package be.wolf.metalfinds.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class ZonePreviewRecoveryServiceTest {

    @Test
    fun `preview recovery treats missing references as needing regeneration`() {
        assertTrue(ZonePreviewRecoveryService.previewNeedsMapRecovery(null))
        assertTrue(ZonePreviewRecoveryService.previewNeedsMapRecovery(""))
        assertTrue(ZonePreviewRecoveryService.previewNeedsMapRecovery("/path/that/does/not/exist.png"))
    }

    @Test
    fun `distinct sampled colors heuristic separates flat previews from map backed previews`() {
        val flatPreviewColors = listOf(0xFFF1EEE4.toInt(), 0xFF86B7EC.toInt(), 0xFF1565C0.toInt())
        val mapPreviewColors = (0 until 8).map { 0xFF000000.toInt() + it }

        assertFalse(ZonePreviewRecoveryService.hasEnoughDistinctSampledColors(flatPreviewColors))
        assertTrue(ZonePreviewRecoveryService.hasEnoughDistinctSampledColors(mapPreviewColors))
    }

    @Test
    fun `distinct color heuristic requires configured threshold`() {
        val almostMapPreviewColors = (0 until 7).map { 0xFF100000.toInt() + it }

        assertFalse(ZonePreviewRecoveryService.hasEnoughDistinctSampledColors(almostMapPreviewColors))
    }
}
