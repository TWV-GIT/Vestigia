package be.wolf.metalfinds.data

import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

object ImageExifService {
    private val exifDateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss")
        .withZone(ZoneOffset.UTC)

    data class ImportedMetadata(
        val timestampMillis: Long?,
        val latitude: Double?,
        val longitude: Double?
    )

    suspend fun readImportedMetadata(context: Context, imageUri: String): ImportedMetadata = withContext(Dispatchers.IO) {
        val exif = readableExifInterface(context, imageUri) ?: return@withContext ImportedMetadata(
            timestampMillis = null,
            latitude = null,
            longitude = null
        )
        val latLong = exif.latLong
        ImportedMetadata(
            timestampMillis = readTimestampMillis(exif),
            latitude = latLong?.getOrNull(0)?.takeIf { it in -90.0..90.0 },
            longitude = latLong?.getOrNull(1)?.takeIf { it in -180.0..180.0 }
        )
    }

    suspend fun writeGpsMetadataIfAvailable(
        context: Context,
        imageUri: String,
        latitude: Double?,
        longitude: Double?,
        timestampMillis: Long?,
        altitudeMeters: Double? = null
    ) = withContext(Dispatchers.IO) {
        if (!shouldWriteGpsMetadata(latitude, longitude)) return@withContext
        val target = writableExifTarget(context, imageUri) ?: return@withContext

        try {
            runCatching {
                val exif = when (target) {
                    is WritableExifTarget.FileTarget -> ExifInterface(target.file)
                    is WritableExifTarget.FileDescriptorTarget -> ExifInterface(target.fileDescriptor)
                }
                exif.setGpsInfo(android.location.Location("metal-finds").apply {
                    this.latitude = latitude ?: return@runCatching
                    this.longitude = longitude ?: return@runCatching
                    if (altitudeMeters != null) altitude = altitudeMeters
                    if (timestampMillis != null) time = timestampMillis
                })
                timestampMillis?.let {
                    exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, exifDateFormatter.format(Instant.ofEpochMilli(it)))
                    exif.setAttribute(ExifInterface.TAG_DATETIME_DIGITIZED, exifDateFormatter.format(Instant.ofEpochMilli(it)))
                }
                exif.saveAttributes()
            }
        } finally {
            target.close()
        }
    }

    internal fun shouldWriteGpsMetadata(latitude: Double?, longitude: Double?): Boolean =
        latitude != null && longitude != null && latitude in -90.0..90.0 && longitude in -180.0..180.0

    internal fun localExifWritableFile(rawUri: String): File? {
        val trimmed = rawUri.trim()
        if (trimmed.isBlank()) return null
        return when {
            trimmed.startsWith("file://", ignoreCase = true) -> {
                val path = trimmed.removePrefix("file://").removePrefix("FILE://")
                if (path.isBlank()) null else File(path)
            }
            "://" in trimmed -> null
            else -> File(trimmed)
        }
    }

    internal fun isTrustedAppContentUri(context: Context, uri: Uri): Boolean =
        isTrustedAppContentUri(context.packageName, uri.scheme, uri.authority)

    internal fun isTrustedAppContentUri(packageName: String, scheme: String?, authority: String?): Boolean {
        if (!scheme.equals("content", ignoreCase = true)) return false
        return authority == "$packageName.file_provider" || authority == "$packageName.fileprovider"
    }

    internal fun writableExifTarget(context: Context, rawUri: String): WritableExifTarget? {
        val parsed = runCatching { Uri.parse(rawUri) }.getOrNull()
        if (parsed != null && isTrustedAppContentUri(context, parsed)) {
            val descriptor = runCatching {
                context.contentResolver.openFileDescriptor(parsed, "rw")
            }.getOrNull()
            if (descriptor != null) return WritableExifTarget.FileDescriptorTarget(descriptor)
        }

        val storageRelativePath = ImageStorageService.relativePathFromReference(rawUri)
        if (storageRelativePath != null && ImageStoragePreferences.getTreeUri(context) == null) {
            val file = File(context.filesDir, "find-images/$storageRelativePath")
            if (file.exists() && file.isFile) {
                return WritableExifTarget.FileTarget(file)
            }
        }

        val file = localExifWritableFile(rawUri)
        return if (file != null && file.exists() && file.isFile) {
            WritableExifTarget.FileTarget(file)
        } else {
            null
        }
    }

    internal sealed interface WritableExifTarget {
        fun close()

        data class FileTarget(val file: File) : WritableExifTarget {
            override fun close() = Unit
        }

        data class FileDescriptorTarget(val descriptor: ParcelFileDescriptor) : WritableExifTarget {
            val fileDescriptor: java.io.FileDescriptor
                get() = descriptor.fileDescriptor

            override fun close() {
                descriptor.close()
            }
        }
    }

    private fun readableExifInterface(context: Context, rawUri: String): ExifInterface? {
        val parsed = runCatching { Uri.parse(rawUri) }.getOrNull()
        if (parsed != null && parsed.scheme.equals("content", ignoreCase = true)) {
            runCatching {
                context.contentResolver.openInputStream(parsed)?.use { input ->
                    ExifInterface(input)
                }
            }.getOrNull()?.let { return it }
        }

        runCatching {
            ImageStorageService.openInputStream(context, rawUri)?.use { input ->
                ExifInterface(input)
            }
        }.getOrNull()?.let { return it }

        val file = localExifWritableFile(rawUri)
        return if (file != null && file.exists() && file.isFile) {
            runCatching { ExifInterface(file) }.getOrNull()
        } else {
            null
        }
    }

    private fun readTimestampMillis(exif: ExifInterface): Long? {
        val candidates = listOf(
            ExifInterface.TAG_DATETIME_ORIGINAL,
            ExifInterface.TAG_DATETIME_DIGITIZED,
            ExifInterface.TAG_DATETIME
        )
        return candidates.firstNotNullOfOrNull { tag ->
            parseExifTimestampMillis(exif.getAttribute(tag))
        }
    }

    internal fun parseExifTimestampMillis(rawValue: String?): Long? {
        val value = rawValue?.trim().takeUnless { it.isNullOrBlank() } ?: return null
        val formatter = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss")
        return runCatching {
            LocalDateTime.parse(value, formatter)
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        }.getOrNull()
    }
}
