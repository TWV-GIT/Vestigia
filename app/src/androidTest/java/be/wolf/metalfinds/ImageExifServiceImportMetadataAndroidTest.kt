package be.wolf.metalfinds

import android.graphics.Bitmap
import androidx.exifinterface.media.ExifInterface
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import be.wolf.metalfinds.data.ImageExifService
import be.wolf.metalfinds.data.ImageStorageService
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ImageExifServiceImportMetadataAndroidTest {

    @Test
    fun readImportedMetadata_readsGpsFromManagedStorageReference() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val relativePath = "originals/exif_import_metadata_${System.currentTimeMillis()}.jpg"
        val imageFile = File(context.filesDir, "find-images/$relativePath").apply {
            parentFile?.mkdirs()
        }

        Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888).apply {
            imageFile.outputStream().use { output ->
                compress(Bitmap.CompressFormat.JPEG, 95, output)
            }
            recycle()
        }

        ExifInterface(imageFile).apply {
            setLatLong(50.8503, 4.3517)
            saveAttributes()
        }

        val storageRef = ImageStorageService.createStorageReference(ImageStorageService.INTERNAL_ROOT_ID, relativePath)
        val metadata = ImageExifService.readImportedMetadata(context, storageRef)

        assertNotNull(metadata.latitude)
        assertNotNull(metadata.longitude)
        assertEquals(50.8503, metadata.latitude!!, 0.0001)
        assertEquals(4.3517, metadata.longitude!!, 0.0001)

        imageFile.delete()
    }
}
