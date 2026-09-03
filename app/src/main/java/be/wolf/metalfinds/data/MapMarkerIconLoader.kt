package be.wolf.metalfinds.data

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * In-memory cache in front of [MarkerThumbnailStore], so toggling image markers on and off
 * (which rebuilds every overlay) does not re-read anything from disk.
 */
internal object MapMarkerIconLoader {
    /** Share of the heap the marker icons may occupy, capped so large heaps stay modest. */
    private const val HEAP_FRACTION = 8
    private const val MAX_CACHE_BYTES = 24L * 1024L * 1024L

    private val cache: LruCache<String, Bitmap> by lazy {
        val budget = minOf(Runtime.getRuntime().maxMemory() / HEAP_FRACTION, MAX_CACHE_BYTES)
        object : LruCache<String, Bitmap>(budget.coerceAtLeast(2L * 1024 * 1024).toInt()) {
            override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount.coerceAtLeast(1)
        }
    }

    internal fun cacheKey(photoUri: String, sizePx: Int): String = "$photoUri@$sizePx"

    /** Returns an already-loaded icon, or null. Never touches disk. */
    fun cached(photoUri: String?, sizePx: Int = MarkerThumbnailStore.THUMBNAIL_SIZE_PX): Bitmap? {
        val safeUri = photoUri?.takeIf { it.isNotBlank() } ?: return null
        return cache.get(cacheKey(safeUri, sizePx))?.takeIf { !it.isRecycled }
    }

    /**
     * Returns the marker icon, reading (and if necessary generating) the on-disk thumbnail.
     * Always suspends onto IO; safe to cancel.
     */
    suspend fun load(
        context: Context,
        photoUri: String?,
        sizePx: Int = MarkerThumbnailStore.THUMBNAIL_SIZE_PX
    ): Bitmap? {
        val safeUri = photoUri?.takeIf { it.isNotBlank() } ?: return null
        cached(safeUri, sizePx)?.let { return it }
        return withContext(Dispatchers.IO) {
            val bitmap = MarkerThumbnailStore.getOrCreate(context, safeUri, sizePx) ?: return@withContext null
            cache.put(cacheKey(safeUri, sizePx), bitmap)
            bitmap
        }
    }

    fun evict(photoUri: String?, sizePx: Int = MarkerThumbnailStore.THUMBNAIL_SIZE_PX) {
        val safeUri = photoUri?.takeIf { it.isNotBlank() } ?: return
        cache.remove(cacheKey(safeUri, sizePx))
    }

    fun clear() {
        cache.evictAll()
    }
}
