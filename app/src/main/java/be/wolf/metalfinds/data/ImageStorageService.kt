package be.wolf.metalfinds.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream
import java.lang.SecurityException
import java.util.UUID

private const val STORAGE_SCHEME = "storage"
private const val DEFAULT_IMAGE_DIR = "find-images"

object ImageStorageService {
    const val INTERNAL_ROOT_ID = "internal"

    data class AssetAccessFailure(
        val reason: String,
        val detail: String
    )

    enum class AssetKind(val folderName: String) {
        ORIGINAL("originals"),
        DISPLAY("display")
    }

    fun displayLabel(context: Context): String =
        ImageStoragePreferences.getTreeUri(context)?.let { uri ->
            DocumentFile.fromTreeUri(context, uri)?.name ?: uri.toString()
        } ?: context.filesDir.resolve(DEFAULT_IMAGE_DIR).absolutePath

    fun storageRootDescription(context: Context): String =
        ImageStoragePreferences.getCurrentRootId(context)

    fun isStorageReference(raw: String?): Boolean = raw?.startsWith("$STORAGE_SCHEME://") == true

    fun createStorageReference(relativePath: String): String = createStorageReference(
        rootId = INTERNAL_ROOT_ID,
        relativePath = relativePath
    )

    fun createStorageReference(rootId: String, relativePath: String): String =
        "$STORAGE_SCHEME://${rootId.trim('/')}/${relativePath.trim('/')}"

    data class ParsedStorageReference(
        val rootId: String,
        val relativePath: String,
        val usesLegacyImplicitRoot: Boolean
    )

    fun parseStorageReference(raw: String?): ParsedStorageReference? {
        val payload = raw
            ?.takeIf(::isStorageReference)
            ?.removePrefix("$STORAGE_SCHEME://")
            ?.trim('/')
            ?.takeIf { it.isNotBlank() }
            ?: return null

        val slash = payload.indexOf('/')
        if (slash <= 0) {
            return ParsedStorageReference(
                rootId = INTERNAL_ROOT_ID,
                relativePath = payload,
                usesLegacyImplicitRoot = true
            )
        }

        val rootId = payload.substring(0, slash).takeIf { it.isNotBlank() } ?: return null
        val relativePath = payload.substring(slash + 1).trim('/').takeIf { it.isNotBlank() } ?: return null
        return ParsedStorageReference(rootId = rootId, relativePath = relativePath, usesLegacyImplicitRoot = false)
    }

    fun relativePathFromReference(raw: String?): String? = parseStorageReference(raw)?.relativePath

    fun importIntoStorage(
        context: Context,
        input: InputStream,
        preferredExtension: String = "jpg",
        assetKind: AssetKind = AssetKind.DISPLAY
    ): String {
        val relativePath = buildManagedRelativePath(assetKind, preferredExtension)
        val rootId = ImageStoragePreferences.getCurrentRootId(context)
        writeRelativePath(context, rootId, relativePath, input)
        return createStorageReference(rootId, relativePath)
    }

    fun copyFromUriIntoStorage(
        context: Context,
        uri: Uri,
        preferredExtension: String = inferExtension(uri.toString()),
        assetKind: AssetKind = AssetKind.DISPLAY
    ): String {
        val input = context.contentResolver.openInputStream(uri) ?: error("Cannot open image")
        return input.use { importIntoStorage(context, it, preferredExtension, assetKind) }
    }

    internal fun buildManagedRelativePath(assetKind: AssetKind, preferredExtension: String): String =
        "${assetKind.folderName}/${System.currentTimeMillis()}_${UUID.randomUUID()}.${preferredExtension.lowercase()}"

    fun writeRelativePath(context: Context, relativePath: String, input: InputStream) {
        writeRelativePath(context, ImageStoragePreferences.getCurrentRootId(context), relativePath, input)
    }

    fun writeRelativePath(context: Context, rootId: String, relativePath: String, input: InputStream) {
        val treeUri = treeUriForRoot(context, rootId)
        if (treeUri == null) {
            val dir = File(context.filesDir, DEFAULT_IMAGE_DIR).apply { mkdirs() }
            val outFile = File(dir, relativePath)
            outFile.parentFile?.mkdirs()
            outFile.outputStream().use { output -> input.copyTo(output) }
            return
        }

        val doc = ensureDocumentFile(context, treeUri, relativePath)
        context.contentResolver.openOutputStream(doc.uri, "w")?.use { output ->
            input.copyTo(output)
        } ?: error("Cannot open destination")
    }

    fun openInputStream(context: Context, raw: String?): InputStream? {
        val parsed = parseStorageReferenceCompat(context, raw)
        if (parsed != null) {
            val treeUri = treeUriForRoot(context, parsed.rootId)
            if (treeUri == null) {
                return File(context.filesDir, "$DEFAULT_IMAGE_DIR/${parsed.relativePath}")
                    .takeIf { it.exists() && it.isFile }
                    ?.inputStream()
            }
            val doc = findDocumentFile(context, treeUri, parsed.relativePath) ?: return null
            return context.contentResolver.openInputStream(doc.uri)
        }
        return openLegacyInputStream(context, raw)
    }

    fun resolveSharableUri(context: Context, raw: String?): Uri? {
        val parsed = parseStorageReferenceCompat(context, raw)
        if (parsed != null) {
            val treeUri = treeUriForRoot(context, parsed.rootId)
            if (treeUri != null) {
                return findDocumentFile(context, treeUri, parsed.relativePath)?.uri
            }
            return File(context.filesDir, "$DEFAULT_IMAGE_DIR/${parsed.relativePath}").takeIf { it.exists() }?.let(Uri::fromFile)
        }
        resolveLegacyLocalFile(context, raw)?.let(Uri::fromFile)?.let { return it }
        return raw?.let(Uri::parse)
    }

    fun copyToCacheFile(context: Context, raw: String?, prefix: String = "image_"): File? {
        val input = openInputStream(context, raw) ?: return null
        val extension = inferExtension(raw)
        val file = File.createTempFile(prefix, ".$extension", context.cacheDir)
        input.use { source -> file.outputStream().use { source.copyTo(it) } }
        return file
    }

    fun delete(context: Context, raw: String?) {
        MarkerThumbnailStore.invalidate(context, raw)
        MapMarkerIconLoader.evict(raw)
        val parsed = parseStorageReferenceCompat(context, raw)
        if (parsed != null) {
            val treeUri = treeUriForRoot(context, parsed.rootId)
            if (treeUri == null) {
                runCatching { File(context.filesDir, "$DEFAULT_IMAGE_DIR/${parsed.relativePath}").delete() }
            } else {
                runCatching { findDocumentFile(context, treeUri, parsed.relativePath)?.delete() }
            }
            return
        }
        val file = raw?.let(::localFileFromUriString) ?: return
        runCatching { file.delete() }
    }

    internal fun parseStorageReferenceCompat(context: Context, raw: String?): ParsedStorageReference? =
        parseStorageReferenceCompat(
            raw = raw,
            currentRootId = { ImageStoragePreferences.getCurrentRootId(context) },
            rememberedLegacyRootId = { relativePath -> ImageStoragePreferences.getLegacyImplicitRootId(context, relativePath) },
            candidateRootIds = { ImageStoragePreferences.getRoots(context).map { it.id } },
            rootHasRelativePath = { rootId, relativePath -> hasRelativePath(context, rootId, relativePath) },
            rememberLegacyRootId = { relativePath, rootId ->
                ImageStoragePreferences.rememberLegacyImplicitRootId(context, relativePath, rootId)
            }
        )

    internal fun parseStorageReferenceCompat(
        raw: String?,
        currentRootId: () -> String,
        rememberedLegacyRootId: (String) -> String?,
        candidateRootIds: () -> List<String>,
        rootHasRelativePath: (String, String) -> Boolean,
        rememberLegacyRootId: (String, String) -> Unit
    ): ParsedStorageReference? {
        val parsed = parseStorageReference(raw) ?: return null
        if (!parsed.usesLegacyImplicitRoot) return parsed

        val resolvedRootId = resolveLegacyImplicitRootId(
            relativePath = parsed.relativePath,
            currentRootId = currentRootId,
            rememberedLegacyRootId = rememberedLegacyRootId,
            candidateRootIds = candidateRootIds,
            rootHasRelativePath = rootHasRelativePath,
            rememberLegacyRootId = rememberLegacyRootId
        )

        return parsed.copy(rootId = resolvedRootId)
    }

    internal fun resolveLegacyImplicitRootId(
        relativePath: String,
        currentRootId: () -> String,
        rememberedLegacyRootId: (String) -> String?,
        candidateRootIds: () -> List<String>,
        rootHasRelativePath: (String, String) -> Boolean,
        rememberLegacyRootId: (String, String) -> Unit
    ): String {
        rememberedLegacyRootId(relativePath)
            ?.takeIf { it.isNotBlank() }
            ?.let { return it }

        val matchingRootIds = candidateRootIds()
            .filter { it.isNotBlank() }
            .distinct()
            .filter { rootId -> rootHasRelativePath(rootId, relativePath) }

        val resolvedRootId = when {
            matchingRootIds.size == 1 -> matchingRootIds.single()
            else -> currentRootId()
        }

        rememberLegacyRootId(relativePath, resolvedRootId)
        return resolvedRootId
    }

    internal fun hasRelativePath(context: Context, rootId: String, relativePath: String): Boolean {
        val treeUri = treeUriForRoot(context, rootId)
        if (treeUri == null) {
            return File(context.filesDir, "$DEFAULT_IMAGE_DIR/$relativePath").exists()
        }
        return findDocumentFile(context, treeUri, relativePath) != null
    }

    private fun treeUriForRoot(context: Context, rootId: String): Uri? =
        when (rootId) {
            INTERNAL_ROOT_ID -> null
            else -> ImageStoragePreferences.getRootById(context, rootId)?.treeUri?.let(Uri::parse)
        }

    private fun openLegacyInputStream(context: Context, raw: String?): InputStream? {
        val value = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val parsed = runCatching { Uri.parse(value) }.getOrNull()
        if (parsed != null && parsed.scheme.equals(ContentResolver.SCHEME_CONTENT, ignoreCase = true)) {
            return context.contentResolver.openInputStream(parsed)
        }
        return resolveLegacyLocalFile(context, value)?.takeIf { it.exists() && it.isFile }?.inputStream()
    }

    internal fun resolveLegacyLocalFile(context: Context, raw: String?): File? {
        val value = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val localFile = localFileFromUriString(value) ?: return null
        if (localFile.isAbsolute) return localFile

        return sequenceOf(
            File(context.filesDir, value),
            File(context.filesDir, "$DEFAULT_IMAGE_DIR/$value"),
            File(context.filesDir, "find-imports/$value"),
            File(context.filesDir, "zone-previews/$value")
        ).firstOrNull { it.exists() && it.isFile }
            ?: File(context.filesDir, value)
    }

    fun legacyAssetAccessFailure(context: Context, raw: String?): AssetAccessFailure {
        val value = raw?.trim()?.takeIf { it.isNotBlank() }
            ?: return AssetAccessFailure(reason = "missing", detail = "Empty asset reference")

        val parsed = runCatching { Uri.parse(value) }.getOrNull()
        if (parsed != null && parsed.scheme.equals(ContentResolver.SCHEME_CONTENT, ignoreCase = true)) {
            return try {
                context.contentResolver.openInputStream(parsed)?.use { }
                AssetAccessFailure(reason = "unknown", detail = "Content URI unexpectedly became readable while diagnosing")
            } catch (error: SecurityException) {
                AssetAccessFailure(reason = "permission_denied", detail = "Permission denied for content URI $value")
            } catch (error: FileNotFoundException) {
                AssetAccessFailure(reason = "missing", detail = "Missing content URI $value")
            } catch (error: Exception) {
                AssetAccessFailure(reason = "unreadable", detail = error.message ?: "Unable to open content URI $value")
            }
        }

        val candidate = resolveLegacyLocalFile(context, value)
        return when {
            candidate == null -> AssetAccessFailure(reason = "missing", detail = "Missing local file $value")
            !candidate.exists() -> AssetAccessFailure(reason = "missing", detail = "Missing local file ${candidate.absolutePath}")
            !candidate.isFile -> AssetAccessFailure(reason = "unreadable", detail = "Path is not a file: ${candidate.absolutePath}")
            !candidate.canRead() -> AssetAccessFailure(reason = "permission_denied", detail = "Permission denied for file ${candidate.absolutePath}")
            else -> AssetAccessFailure(reason = "unreadable", detail = "Unable to read asset at ${candidate.absolutePath}")
        }
    }

    private fun inferExtension(raw: String?): String {
        val candidate = raw?.substringAfterLast('/', "")?.substringAfterLast('.', "")?.lowercase().orEmpty()
        return candidate.takeIf { it in setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif") } ?: "jpg"
    }

    private fun ensureDocumentFile(context: Context, treeUri: Uri, relativePath: String): DocumentFile {
        var current = DocumentFile.fromTreeUri(context, treeUri) ?: error("Storage root unavailable")
        val parts = relativePath.split('/').filter { it.isNotBlank() }
        parts.dropLast(1).forEach { part ->
            current = current.findFile(part) ?: current.createDirectory(part) ?: error("Cannot create directory $part")
        }
        val fileName = parts.last()
        return current.findFile(fileName) ?: current.createFile(mimeTypeFor(fileName), fileName) ?: error("Cannot create file $fileName")
    }

    private fun findDocumentFile(context: Context, treeUri: Uri, relativePath: String): DocumentFile? {
        var current = DocumentFile.fromTreeUri(context, treeUri) ?: return null
        relativePath.split('/').filter { it.isNotBlank() }.forEach { part ->
            current = current.findFile(part) ?: return null
        }
        return current
    }

    private fun mimeTypeFor(fileName: String): String = when (fileName.substringAfterLast('.', "").lowercase()) {
        "png" -> "image/png"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "heic", "heif" -> "image/heic"
        else -> "image/jpeg"
    }
}
