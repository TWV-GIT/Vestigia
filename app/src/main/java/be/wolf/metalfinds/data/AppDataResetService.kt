package be.wolf.metalfinds.data

import android.content.Context
import androidx.room.withTransaction
import be.wolf.metalfinds.clearMapTileCache
import java.io.File

object AppDataResetService {
    suspend fun estimateUserContentBytes(
        context: Context,
        db: AppDb
    ): Long {
        val imageBytes = db.findImageDao().getAll().sumOf { image ->
            managedUriSizeBytes(context, image.imageUri) + managedUriSizeBytes(context, image.sourceImageUri)
        }
        val zonePreviewBytes = db.zoneDao().getAll().sumOf { zone ->
            zone.previewImagePath?.let { path -> File(path).takeIf(File::exists)?.length() ?: 0L } ?: 0L
        }
        val managedDirectoryBytes = listOf(
            File(context.filesDir, "find-imports"),
            File(context.filesDir, "find-images"),
            File(context.filesDir, "zone-previews")
        ).sumOf(::directorySizeBytes)
        return maxOf(imageBytes + zonePreviewBytes, managedDirectoryBytes)
    }

    suspend fun clearUserContent(
        context: Context,
        db: AppDb
    ) {
        db.withTransaction {
            db.findImageDao().getAll().forEach { image ->
                ImageStorageService.delete(context, image.imageUri)
                deleteManagedUri(context, image.sourceImageUri)
            }
            db.zoneDao().getAll().forEach { zone ->
                zone.previewImagePath?.let { runCatching { File(it).delete() } }
            }
            db.findImageDao().deleteAll()
            db.findDao().deleteAll()
            db.trackingLogDao().deleteAll()
            db.zoneDao().deleteAll()
        }

        deleteDirectoryContents(File(context.filesDir, "find-imports"))
        deleteDirectoryContents(File(context.filesDir, "find-images"))
        deleteDirectoryContents(File(context.filesDir, "zone-previews"))
        clearMapTileCache(context)
    }

    private fun deleteManagedUri(context: Context, rawUri: String?) {
        val file = rawUri?.let(::localFileFromUriString) ?: return
        val importsDir = File(context.filesDir, "find-imports")
        if (isManagedImageFile(file, importsDir, context.cacheDir)) {
            runCatching { file.delete() }
        }
    }

    private fun managedUriSizeBytes(context: Context, rawUri: String?): Long {
        if (ImageStorageService.relativePathFromReference(rawUri) != null) {
            return ImageStorageService.openInputStream(context, rawUri)?.use { input ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var total = 0L
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                }
                total
            } ?: 0L
        }

        val file = rawUri?.let(::localFileFromUriString) ?: return 0L
        val importsDir = File(context.filesDir, "find-imports")
        return if (isManagedImageFile(file, importsDir, context.cacheDir) && file.exists()) file.length() else 0L
    }

    private fun deleteDirectoryContents(directory: File) {
        if (!directory.exists()) return
        directory.listFiles()?.forEach { child ->
            runCatching {
                if (child.isDirectory) {
                    child.deleteRecursively()
                } else {
                    child.delete()
                }
            }
        }
    }

    private fun directorySizeBytes(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf(::directorySizeBytes) ?: 0L
    }
}
