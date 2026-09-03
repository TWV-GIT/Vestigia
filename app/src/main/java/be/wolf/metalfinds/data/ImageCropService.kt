package be.wolf.metalfinds.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URI

internal data class PixelCropRect(
    val left: Int,
    val top: Int,
    val width: Int,
    val height: Int
) {
    val right: Int get() = left + width
    val bottom: Int get() = top + height
}

object ImageCropService {
    private const val TransformedImageFilePrefix = "crop_"
    internal const val PreviewImageFilePrefix = "crop_preview_"

    suspend fun renderCroppedImage(
        context: Context,
        sourceUri: String,
        crop: NormalizedCropRect
    ): String = renderTransformedImage(
        context = context,
        sourceUri = sourceUri,
        crop = crop,
        quarterTurns = 0,
        applyCrop = true
    )

    suspend fun renderPreviewImage(
        context: Context,
        sourceUri: String,
        quarterTurns: Int
    ): String = renderTransformedImage(
        context = context,
        sourceUri = sourceUri,
        crop = ImageCropPolicy.normalized(0f, 0f, 1f, 1f),
        quarterTurns = quarterTurns,
        applyCrop = false,
        filePrefix = PreviewImageFilePrefix
    )

    suspend fun renderTransformedImage(
        context: Context,
        sourceUri: String,
        crop: NormalizedCropRect,
        quarterTurns: Int,
        applyCrop: Boolean,
        filePrefix: String = TransformedImageFilePrefix
    ): String = withContext(Dispatchers.IO) {
        val localSourceFile = ImageStorageService.copyToCacheFile(context, sourceUri, "crop_source_")
            ?: return@withContext sourceUri
        val source = ImageDecoder.createSource(localSourceFile)
        val decoded = ImageDecoder.decodeBitmap(source)
        if (decoded.width <= 0 || decoded.height <= 0) {
            return@withContext sourceUri
        }

        val turns = quarterTurns.mod(4)
        val rotated = if (turns == 0) {
            decoded
        } else {
            val matrix = Matrix().apply { postRotate((turns * 90).toFloat()) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        }

        val transformed = if (applyCrop) {
            val cropRect = transformedCropRect(rotated.width, rotated.height, crop)
            Bitmap.createBitmap(rotated, cropRect.left, cropRect.top, cropRect.width, cropRect.height)
        } else {
            rotated
        }

        val file = File.createTempFile("${filePrefix}${System.currentTimeMillis()}_", ".jpg", context.cacheDir)
        file.outputStream().use { out ->
            transformed.compress(Bitmap.CompressFormat.JPEG, 95, out)
        }
        Uri.fromFile(file).toString()
    }

    internal fun transformedCropRect(
        imageWidth: Int,
        imageHeight: Int,
        crop: NormalizedCropRect
    ): PixelCropRect {
        val leftPx = (imageWidth * crop.left).toInt().coerceIn(0, imageWidth - 1)
        val topPx = (imageHeight * crop.top).toInt().coerceIn(0, imageHeight - 1)
        val widthPx = (imageWidth * crop.width).toInt().coerceIn(1, imageWidth - leftPx)
        val heightPx = (imageHeight * crop.height).toInt().coerceIn(1, imageHeight - topPx)
        return PixelCropRect(left = leftPx, top = topPx, width = widthPx, height = heightPx)
    }

    internal fun isManagedPreviewUri(uriString: String?): Boolean {
        if (uriString.isNullOrBlank()) return false
        val path = previewFilePath(uriString) ?: return false
        return File(path).name.startsWith(PreviewImageFilePrefix)
    }

    internal fun deleteManagedPreviewUri(uriString: String?) {
        val path = uriString?.let(::previewFilePath) ?: return
        if (!File(path).name.startsWith(PreviewImageFilePrefix)) return
        runCatching { File(path).delete() }
    }

    private fun previewFilePath(uriString: String): String? {
        return runCatching { URI(uriString).path }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }
}
