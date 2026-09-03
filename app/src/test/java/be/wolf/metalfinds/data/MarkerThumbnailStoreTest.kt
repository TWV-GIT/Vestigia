package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkerThumbnailStoreTest {

    @Test
    fun `cache key is stable for the same reference`() {
        val uri = "storage://internal/display/123_abc.jpg"
        assertEquals(MarkerThumbnailStore.cacheKey(uri), MarkerThumbnailStore.cacheKey(uri))
    }

    @Test
    fun `cache key differs between references`() {
        assertNotEquals(
            MarkerThumbnailStore.cacheKey("storage://internal/display/a.jpg"),
            MarkerThumbnailStore.cacheKey("storage://internal/display/b.jpg")
        )
    }

    @Test
    fun `cache key is filesystem safe`() {
        val key = MarkerThumbnailStore.cacheKey("content://com.example/tree/some path/with:colons?q=1")
        assertTrue(key.matches(Regex("[0-9a-f]{64}")))
    }

    @Test
    fun `thumbnail file name includes the size so variants do not collide`() {
        val uri = "storage://internal/display/a.jpg"
        assertNotEquals(
            MarkerThumbnailStore.thumbnailFileName(uri, 144),
            MarkerThumbnailStore.thumbnailFileName(uri, 96)
        )
        assertTrue(MarkerThumbnailStore.thumbnailFileName(uri, 144).endsWith("_144.jpg"))
    }

    @Test
    fun `sample size keeps the shorter edge at or above the target`() {
        assertEquals(1, MarkerThumbnailStore.calculateInSampleSize(200, 300, 144))
        assertEquals(2, MarkerThumbnailStore.calculateInSampleSize(300, 400, 144))
        assertEquals(16, MarkerThumbnailStore.calculateInSampleSize(4000, 3000, 144))
    }

    @Test
    fun `sample size never drops the shorter edge below the target`() {
        listOf(
            Triple(4032, 3024, 144),
            Triple(1920, 1080, 144),
            Triple(300, 300, 144),
            Triple(145, 145, 144)
        ).forEach { (width, height, target) ->
            val sample = MarkerThumbnailStore.calculateInSampleSize(width, height, target)
            assertTrue(
                "sample $sample too aggressive for ${width}x$height",
                minOf(width, height) / sample >= target
            )
        }
    }

    @Test
    fun `sample size is one for degenerate input`() {
        assertEquals(1, MarkerThumbnailStore.calculateInSampleSize(0, 100, 144))
        assertEquals(1, MarkerThumbnailStore.calculateInSampleSize(100, 0, 144))
        assertEquals(1, MarkerThumbnailStore.calculateInSampleSize(100, 100, 0))
        assertEquals(1, MarkerThumbnailStore.calculateInSampleSize(100, 100, 144))
    }

    @Test
    fun `prune keeps everything while under budget`() {
        val entries = listOf(
            ThumbnailFileInfo("a", 100, 1),
            ThumbnailFileInfo("b", 100, 2)
        )
        assertTrue(MarkerThumbnailStore.selectPruneVictims(entries, maxBytes = 500).isEmpty())
    }

    @Test
    fun `prune evicts oldest first until under budget`() {
        val entries = listOf(
            ThumbnailFileInfo("newest", 100, 30),
            ThumbnailFileInfo("oldest", 100, 10),
            ThumbnailFileInfo("middle", 100, 20)
        )

        val victims = MarkerThumbnailStore.selectPruneVictims(entries, maxBytes = 150)

        assertEquals(listOf("oldest", "middle"), victims)
    }

    @Test
    fun `prune breaks timestamp ties deterministically`() {
        val entries = listOf(
            ThumbnailFileInfo("b", 100, 10),
            ThumbnailFileInfo("a", 100, 10),
            ThumbnailFileInfo("c", 100, 10)
        )

        assertEquals(listOf("a"), MarkerThumbnailStore.selectPruneVictims(entries, maxBytes = 250))
    }
}
