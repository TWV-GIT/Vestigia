package be.wolf.metalfinds.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

internal data class ResizeDimensions(
    val width: Int,
    val height: Int
)

internal data class ResizeResult(
    val wasResized: Boolean,
    val outputUri: String
)

internal object ImageResizeService {
    suspend fun persistDisplayVariant(
        context: Context,
        rawUri: String,
        preferredExtension: String = "jpg"
    ): String = persistVariant(
        context = context,
        rawUri = rawUri,
        preferredExtension = preferredExtension,
        assetKind = ImageStorageService.AssetKind.DISPLAY
    )

    suspend fun persistOriginalVariant(
        context: Context,
        rawUri: String,
        preferredExtension: String = "jpg"
    ): String = persistVariant(
        context = context,
        rawUri = rawUri,
        preferredExtension = preferredExtension,
        assetKind = ImageStorageService.AssetKind.ORIGINAL
    )

    private suspend fun persistVariant(
        context: Context,
        rawUri: String,
        preferredExtension: String,
        assetKind: ImageStorageService.AssetKind
    ): String = withContext(Dispatchers.IO) {
        if (ImageStorageService.isStorageReference(rawUri) && PhotoSizePreferences.get(context) == PhotoSizeOption.ORIGINAL) {
            return@withContext rawUri
        }

        val option = PhotoSizePreferences.get(context)
        val resized = resizeForConfiguredCap(context, rawUri, option, preferredExtension, assetKind)
        return@withContext when {
            ImageStorageService.isStorageReference(rawUri) && !resized.wasResized -> rawUri
            else -> resized.outputUri
        }
    }

    suspend fun resizeForConfiguredCap(
        context: Context,
        rawUri: String,
        option: PhotoSizeOption = PhotoSizePreferences.get(context),
        preferredExtension: String = "jpg",
        assetKind: ImageStorageService.AssetKind = ImageStorageService.AssetKind.DISPLAY
    ): ResizeResult = withContext(Dispatchers.IO) {
        if (option == PhotoSizeOption.ORIGINAL) {
            return@withContext if (ImageStorageService.isStorageReference(rawUri)) {
                ResizeResult(false, rawUri)
            } else {
                val input = ImageStorageService.openInputStream(context, rawUri) ?: return@withContext ResizeResult(false, rawUri)
                val stored = input.use {
                    ImageStorageService.importIntoStorage(context, it, preferredExtension, assetKind)
                }
                ResizeResult(false, stored)
            }
        }

        val localSourceFile = ImageStorageService.copyToCacheFile(context, rawUri, "resize_source_")
            ?: return@withContext ResizeResult(false, rawUri)
        val decoded = ImageDecoder.decodeBitmap(ImageDecoder.createSource(localSourceFile))
        if (decoded.width <= 0 || decoded.height <= 0) {
            return@withContext ResizeResult(false, rawUri)
        }

        val target = targetDimensions(decoded.width, decoded.height, option.maxLongEdgePx)
        val finalBitmap = if (target.width == decoded.width && target.height == decoded.height) {
            decoded
        } else {
            Bitmap.createScaledBitmap(decoded, target.width, target.height, true)
        }
        val out = ByteArrayOutputStream()
        finalBitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        val stored = ByteArrayInputStream(out.toByteArray()).use { input ->
            ImageStorageService.importIntoStorage(context, input, preferredExtension, assetKind)
        }
        ResizeResult(target.width != decoded.width || target.height != decoded.height, stored)
    }

    suspend fun resizeManagedDisplayImage(
        context: Context,
        imageUri: String,
        option: PhotoSizeOption
    ): ResizeResult = resizeForConfiguredCap(
        context = context,
        rawUri = imageUri,
        option = option,
        preferredExtension = "jpg"
    )

    internal fun targetDimensions(width: Int, height: Int, maxLongEdgePx: Int?): ResizeDimensions {
        require(width > 0)
        require(height > 0)
        val maxEdge = maxLongEdgePx ?: return ResizeDimensions(width, height)
        val longEdge = maxOf(width, height)
        if (longEdge <= maxEdge) return ResizeDimensions(width, height)
        val scale = maxEdge.toDouble() / longEdge.toDouble()
        val targetWidth = (width * scale).toInt().coerceAtLeast(1)
        val targetHeight = (height * scale).toInt().coerceAtLeast(1)
        return ResizeDimensions(targetWidth, targetHeight)
    }
}

internal data class ExistingImageResizeSummary(
    val scannedCount: Int,
    val resizedCount: Int,
    val failedCount: Int
)

internal data class ResizedImageAssets(
    val displayUri: String,
    val sourceUri: String?
)

internal object ExistingImageResizeService {
    suspend fun resizeAllDisplayImages(
        context: Context,
        db: AppDb,
        option: PhotoSizeOption
    ): ExistingImageResizeSummary = withContext(Dispatchers.IO) {
        if (option == PhotoSizeOption.ORIGINAL) return@withContext ExistingImageResizeSummary(0, 0, 0)

        val findDao = db.findDao()
        val imageDao = db.findImageDao()
        val findsById = findDao.getAll().associateBy { it.id }.toMutableMap()
        var resizedCount = 0
        var failedCount = 0
        val images = imageDao.getAll()

        images.forEach { image ->
            runCatching {
                val resized = resizeStoredAssets(context, image, option)
                if (resized != null) {
                    imageDao.upsert(
                        image.copy(
                            imageUri = resized.displayUri,
                            storagePath = ImageStorageService.relativePathFromReference(resized.displayUri),
                            sourceImageUri = resized.sourceUri,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                    val owner = findsById[image.findId]
                    if (owner?.photoUri == image.imageUri) {
                        val updated = owner.copy(
                            photoUri = resized.displayUri,
                            photoStoragePath = ImageStorageService.relativePathFromReference(resized.displayUri),
                            updatedAt = System.currentTimeMillis()
                        )
                        findDao.upsert(updated)
                        findsById[image.findId] = updated
                    }
                    if (resized.displayUri != image.imageUri) {
                        ImageStorageService.delete(context, image.imageUri)
                    }
                    if (image.sourceImageUri != null && resized.sourceUri != image.sourceImageUri) {
                        ImageStorageService.delete(context, image.sourceImageUri)
                    }
                    resizedCount += 1
                }
            }.onFailure {
                failedCount += 1
            }
        }

        ExistingImageResizeSummary(images.size, resizedCount, failedCount)
    }

    internal suspend fun resizeStoredAssets(
        context: Context,
        image: FindImageEntity,
        option: PhotoSizeOption
    ): ResizedImageAssets? {
        val resizedDisplay = ImageResizeService.resizeManagedDisplayImage(context, image.imageUri, option)
        val existingSource = image.sourceImageUri
        val resizedSource = existingSource?.let { sourceUri ->
            ImageResizeService.resizeForConfiguredCap(
                context = context,
                rawUri = sourceUri,
                option = option,
                preferredExtension = "jpg",
                assetKind = ImageStorageService.AssetKind.ORIGINAL
            )
        }

        val displayUri = resizedDisplay.outputUri
        val sourceUri = resizedSource?.outputUri ?: existingSource
        val changed = resizedDisplay.wasResized || displayUri != image.imageUri ||
            resizedSource?.wasResized == true || sourceUri != existingSource

        return if (changed) ResizedImageAssets(displayUri = displayUri, sourceUri = sourceUri) else null
    }
}
