package be.wolf.metalfinds

import java.io.File

internal fun parseLocalFileFromUriString(rawUri: String): File? {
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

internal fun isImageMimeType(mimeType: String?): Boolean =
    mimeType?.lowercase()?.startsWith("image/") == true

internal fun isTrustedShareContentUri(packageName: String, scheme: String?, authority: String?): Boolean {
    if (!scheme.equals("content", ignoreCase = true)) return false
    return authority == "$packageName.file_provider" || authority == "$packageName.fileprovider"
}

internal fun isSupportedImageExtension(fileName: String): Boolean {
    val ext = fileName.substringAfterLast('.', "").lowercase()
    return ext in setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif")
}

internal fun isTrustedShareImageFile(file: File, importsDir: File, cacheDir: File): Boolean {
    val canonical = runCatching { file.canonicalFile }.getOrNull() ?: return false
    if (!canonical.exists() || !canonical.isFile) return false
    if (!isSupportedImageExtension(canonical.name)) return false

    val importsRoot = runCatching { importsDir.canonicalFile }.getOrNull() ?: return false
    val cacheRoot = runCatching { cacheDir.canonicalFile }.getOrNull() ?: return false

    val path = canonical.path
    val inImports = path == importsRoot.path || path.startsWith(importsRoot.path + File.separator)
    if (inImports) return true

    val inCache = path == cacheRoot.path || path.startsWith(cacheRoot.path + File.separator)
    if (!inCache) return false

    return canonical.name.startsWith("crop_") ||
        canonical.name.startsWith("find_") ||
        canonical.name.startsWith("share_")
}
