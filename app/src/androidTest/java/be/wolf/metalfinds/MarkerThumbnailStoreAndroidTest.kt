package be.wolf.metalfinds

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import be.wolf.metalfinds.data.ImageStorageService
import be.wolf.metalfinds.data.MarkerThumbnailStore
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Covers the real image pipeline, which JVM unit tests cannot reach: BitmapFactory is
 * stubbed there, so a decode that always returned null passed every unit test while
 * silently leaving every map marker without a photo.
 */
@RunWith(AndroidJUnit4::class)
class MarkerThumbnailStoreAndroidTest {

    private fun writeSourcePhoto(context: Context, width: Int, height: Int): String {
        val relativePath = "display/marker_thumb_${System.currentTimeMillis()}_${width}x$height.jpg"
        val imageFile = File(context.filesDir, "find-images/$relativePath").apply {
            parentFile?.mkdirs()
        }
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.rgb(0x2E, 0x7D, 0x32))
            imageFile.outputStream().use { output -> compress(Bitmap.CompressFormat.JPEG, 90, output) }
            recycle()
        }
        return ImageStorageService.createStorageReference(ImageStorageService.INTERNAL_ROOT_ID, relativePath)
    }

    @Test
    fun decodeSquareThumbnail_producesASquareBitmapAtTheRequestedSize() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val photoUri = writeSourcePhoto(context, width = 1600, height = 1200)

        val thumbnail = MarkerThumbnailStore.decodeSquareThumbnail(context, photoUri, sizePx = 144)

        assertNotNull("decode returned null for a readable photo", thumbnail)
        assertEquals(144, thumbnail!!.width)
        assertEquals(144, thumbnail.height)
    }

    @Test
    fun decodeSquareThumbnail_handlesPortraitSources() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val photoUri = writeSourcePhoto(context, width = 900, height = 1600)

        val thumbnail = MarkerThumbnailStore.decodeSquareThumbnail(context, photoUri, sizePx = 144)

        assertNotNull(thumbnail)
        assertEquals(144, thumbnail!!.width)
        assertEquals(144, thumbnail.height)
    }

    @Test
    fun decodeSquareThumbnail_returnsNullForAMissingSource() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val missing = ImageStorageService.createStorageReference(
            ImageStorageService.INTERNAL_ROOT_ID,
            "display/does_not_exist_${System.currentTimeMillis()}.jpg"
        )

        assertEquals(null, MarkerThumbnailStore.decodeSquareThumbnail(context, missing, sizePx = 144))
    }

    @Test
    fun getOrCreate_persistsTheThumbnailAndServesItFromDiskAfterwards() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val photoUri = writeSourcePhoto(context, width = 1600, height = 1200)

        assertFalse(MarkerThumbnailStore.hasThumbnail(context, photoUri))

        val generated = MarkerThumbnailStore.getOrCreate(context, photoUri)
        assertNotNull("getOrCreate returned null for a readable photo", generated)
        assertTrue(MarkerThumbnailStore.hasThumbnail(context, photoUri))

        val fromDisk = MarkerThumbnailStore.readCached(context, photoUri)
        assertNotNull("thumbnail was not readable back from disk", fromDisk)
        assertEquals(144, fromDisk!!.width)
    }

    @Test
    fun warm_generatesTheThumbnailAndInvalidateRemovesIt() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val photoUri = writeSourcePhoto(context, width = 800, height = 800)

        MarkerThumbnailStore.warm(context, photoUri)
        assertTrue(MarkerThumbnailStore.hasThumbnail(context, photoUri))

        ImageStorageService.delete(context, photoUri)
        assertFalse(MarkerThumbnailStore.hasThumbnail(context, photoUri))
    }
}
