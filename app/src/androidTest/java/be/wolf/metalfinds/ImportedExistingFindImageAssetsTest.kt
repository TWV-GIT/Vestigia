package be.wolf.metalfinds

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import be.wolf.metalfinds.data.ImageStorageService
import be.wolf.metalfinds.data.PhotoSizeOption
import be.wolf.metalfinds.data.PhotoSizePreferences
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ImportedExistingFindImageAssetsTest {

    @Test
    fun existingFindImportCapsBothStoredAssetsForCappedPhotoSize() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val previousOption = PhotoSizePreferences.get(context)
        val sourceFile = createJpegFile(context.cacheDir, width = 5200, height = 3100)
        val sourceUri = Uri.fromFile(sourceFile)

        try {
            PhotoSizePreferences.set(context, PhotoSizeOption.MEDIUM)

            val imported = importExistingFindImageAssets(context, sourceUri)
            assertNotNull(imported)

            assertNotNull(imported!!.sourceUri)
            val displaySize = decodeSize(context, imported.displayUri)
            val sourceSize = decodeSize(context, imported.sourceUri)

            val mediumCap = requireNotNull(PhotoSizeOption.MEDIUM.maxLongEdgePx)
            assertTrue(maxOf(displaySize.first, displaySize.second) <= mediumCap)
            assertTrue(maxOf(sourceSize.first, sourceSize.second) <= mediumCap)
            assertEquals(2560, maxOf(displaySize.first, displaySize.second))
            assertEquals(2560, maxOf(sourceSize.first, sourceSize.second))
            assertTrue(ImageStorageService.isStorageReference(imported.displayUri))
            assertTrue(ImageStorageService.isStorageReference(imported.sourceUri))
            assertTrue(imported.displayUri != imported.sourceUri)
        } finally {
            PhotoSizePreferences.set(context, previousOption)
            sourceFile.delete()
        }
    }

    private fun createJpegFile(dir: File, width: Int, height: Int): File {
        val file = File(dir, "existing_find_import_${System.currentTimeMillis()}.jpg")
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        file.outputStream().use { output ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, output)
        }
        bitmap.recycle()
        return file
    }

    private fun decodeSize(context: android.content.Context, uri: String?): Pair<Int, Int> {
        require(!uri.isNullOrBlank())
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ImageStorageService.openInputStream(context, uri).use { input ->
            requireNotNull(input)
            BitmapFactory.decodeStream(input, null, options)
        }
        return options.outWidth to options.outHeight
    }
}
