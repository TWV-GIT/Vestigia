package be.wolf.metalfinds.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

/** One thumbnail on disk, reduced to what pruning needs. */
internal data class ThumbnailFileInfo(
    val name: String,
    val sizeBytes: Long,
    val lastModifiedMillis: Long
)

/**
 * Small square marker thumbnails, generated once and cached on internal storage.
 *
 * The map used to decode every full-resolution photo on the main thread each time image
 * markers were switched on. Photos live under the user's configured storage root, which
 * may be a SAF tree where every read costs a directory listing per path segment, so the
 * cost scaled badly with both photo size and collection size.
 *
 * Thumbnails are written to [thumbnailDirectory] instead: plain files, direct I/O, no SAF
 * traversal, a few KB each. Generation happens once per photo (at capture/import time via
 * [warm], or lazily the first time the map needs it) and every later read is a cheap local
 * decode.
 */
internal object MarkerThumbnailStore {
    /** Edge length of a stored thumbnail, comfortably above the ~48dp drawn size. */
    const val THUMBNAIL_SIZE_PX = 144

    /** Disk budget for the cache; oldest thumbnails are evicted past this. */
    const val MAX_CACHE_BYTES = 48L * 1024L * 1024L

    private const val DIRECTORY_NAME = "marker-thumbs"
    private const val JPEG_QUALITY = 85

    fun thumbnailDirectory(context: Context): File =
        File(context.filesDir, DIRECTORY_NAME)

    /** Stable, filesystem-safe identity for a photo reference. */
    internal fun cacheKey(photoUri: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(photoUri.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    internal fun thumbnailFileName(photoUri: String, sizePx: Int): String =
        "${cacheKey(photoUri)}_$sizePx.jpg"

    fun thumbnailFile(context: Context, photoUri: String, sizePx: Int = THUMBNAIL_SIZE_PX): File =
        File(thumbnailDirectory(context), thumbnailFileName(photoUri, sizePx))

    /**
     * Reads an already-generated thumbnail. Cheap enough to call from the main thread, but
     * returns null rather than generating anything.
     */
    fun readCached(context: Context, photoUri: String, sizePx: Int = THUMBNAIL_SIZE_PX): Bitmap? {
        val file = thumbnailFile(context, photoUri, sizePx)
        if (!file.exists() || file.length() == 0L) return null
        val options = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 }
        return runCatching { BitmapFactory.decodeFile(file.absolutePath, options) }.getOrNull()
    }

    /** Returns the cached thumbnail, generating and persisting it first if needed. */
    suspend fun getOrCreate(
        context: Context,
        photoUri: String,
        sizePx: Int = THUMBNAIL_SIZE_PX
    ): Bitmap? = withContext(Dispatchers.IO) {
        readCached(context, photoUri, sizePx)?.let { return@withContext it }
        val generated = decodeSquareThumbnail(context, photoUri, sizePx) ?: return@withContext null
        persist(context, photoUri, sizePx, generated)
        generated
    }

    /** True when a thumbnail already exists on disk. A file check, no decoding. */
    fun hasThumbnail(context: Context, photoUri: String, sizePx: Int = THUMBNAIL_SIZE_PX): Boolean =
        thumbnailFile(context, photoUri, sizePx).let { it.exists() && it.length() > 0L }

    /**
     * Generates and stores the thumbnail for a photo so the map never has to do it, at
     * capture/import time or as background backfill for photos that predate the cache.
     *
     * Cheap to call for a photo that already has one: it checks for the file rather than
     * decoding it, so sweeping a whole collection costs one stat per photo.
     */
    suspend fun warm(
        context: Context,
        photoUri: String?,
        sizePx: Int = THUMBNAIL_SIZE_PX
    ) {
        val safeUri = photoUri?.takeIf { it.isNotBlank() } ?: return
        withContext(Dispatchers.IO) {
            if (hasThumbnail(context, safeUri, sizePx)) return@withContext
            runCatching {
                decodeSquareThumbnail(context, safeUri, sizePx)?.also {
                    persist(context, safeUri, sizePx, it)
                }
            }
        }
    }

    fun invalidate(context: Context, photoUri: String?) {
        val safeUri = photoUri?.takeIf { it.isNotBlank() } ?: return
        val prefix = cacheKey(safeUri)
        runCatching {
            thumbnailDirectory(context)
                .listFiles { file -> file.name.startsWith(prefix) }
                ?.forEach { it.delete() }
        }
    }

    /** Evicts least-recently-generated thumbnails until the cache fits [maxBytes]. */
    suspend fun prune(context: Context, maxBytes: Long = MAX_CACHE_BYTES) = withContext(Dispatchers.IO) {
        val directory = thumbnailDirectory(context)
        val files = directory.listFiles()?.filter { it.isFile } ?: return@withContext
        val victims = selectPruneVictims(
            entries = files.map { ThumbnailFileInfo(it.name, it.length(), it.lastModified()) },
            maxBytes = maxBytes
        ).toSet()
        if (victims.isEmpty()) return@withContext
        files.filter { it.name in victims }.forEach { runCatching { it.delete() } }
    }

    /** Oldest-first eviction plan. Pure, so the budget arithmetic is unit-testable. */
    internal fun selectPruneVictims(entries: List<ThumbnailFileInfo>, maxBytes: Long): List<String> {
        var total = entries.sumOf { it.sizeBytes }
        if (total <= maxBytes) return emptyList()
        val victims = mutableListOf<String>()
        entries
            .sortedWith(compareBy({ it.lastModifiedMillis }, { it.name }))
            .forEach { entry ->
                if (total <= maxBytes) return@forEach
                victims.add(entry.name)
                total -= entry.sizeBytes
            }
        return victims
    }

    private fun persist(context: Context, photoUri: String, sizePx: Int, bitmap: Bitmap) {
        runCatching {
            val directory = thumbnailDirectory(context).apply { mkdirs() }
            val target = File(directory, thumbnailFileName(photoUri, sizePx))
            val temporary = File(directory, "${target.name}.tmp")
            temporary.outputStream().use { output ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
            }
            if (!temporary.renameTo(target)) {
                temporary.copyTo(target, overwrite = true)
                temporary.delete()
            }
        }
    }

    /**
     * Decodes a centre-cropped square thumbnail from the source photo.
     *
     * Sub-sampled on the way in, then rotated, cropped and scaled in a single
     * [Bitmap.createBitmap] call: two allocations total instead of the four that a
     * decode-then-rotate-then-crop-then-scale chain needs, and the first of those two is
     * already a fraction of full resolution.
     *
     * Opens the source three times (bounds, EXIF, pixels) because SAF streams are not
     * rewindable. That is fine here: it happens once per photo, off the main thread, and
     * every subsequent read hits the local thumbnail instead.
     */
    internal fun decodeSquareThumbnail(context: Context, photoUri: String, sizePx: Int): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // decodeStream returns null in bounds mode by design, so the stream itself is what
        // gets null-checked here; whether the header was readable is answered by outWidth.
        val boundsStream = ImageStorageService.openInputStream(context, photoUri) ?: return null
        boundsStream.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val orientation = ImageStorageService.openInputStream(context, photoUri)?.use { input ->
            ExifInterface(input).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, sizePx)
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val sampled = ImageStorageService.openInputStream(context, photoUri)?.use { input ->
            BitmapFactory.decodeStream(input, null, decodeOptions)
        } ?: return null

        val side = minOf(sampled.width, sampled.height)
        if (side <= 0) return null
        val left = ((sampled.width - side) / 2).coerceAtLeast(0)
        val top = ((sampled.height - side) / 2).coerceAtLeast(0)

        // A centred square is invariant under the EXIF transforms, so cropping before
        // rotating gives the same pixels as the other order.
        val matrix = Matrix().apply {
            applyExifOrientation(this, orientation)
            val scale = sizePx.toFloat() / side.toFloat()
            postScale(scale, scale)
        }
        val thumbnail = Bitmap.createBitmap(sampled, left, top, side, side, matrix, true)
        if (thumbnail !== sampled) sampled.recycle()
        thumbnail
    }.getOrNull()

    /**
     * Largest power-of-two sub-sampling that still leaves the shorter edge at or above
     * [targetSize], since the shorter edge is what the centre-square crop consumes.
     */
    internal fun calculateInSampleSize(width: Int, height: Int, targetSize: Int): Int {
        if (width <= 0 || height <= 0 || targetSize <= 0) return 1
        val shortestEdge = minOf(width, height)
        var sampleSize = 1
        while (shortestEdge / (sampleSize * 2) >= targetSize) {
            sampleSize *= 2
        }
        return sampleSize
    }

    private fun applyExifOrientation(matrix: Matrix, orientation: Int) {
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.preScale(-1f, 1f)
                matrix.postRotate(270f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.preScale(-1f, 1f)
                matrix.postRotate(90f)
            }
        }
    }
}
