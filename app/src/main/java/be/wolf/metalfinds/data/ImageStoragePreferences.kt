package be.wolf.metalfinds.data

import android.content.Context
import android.net.Uri
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

object ImageStoragePreferences {
    private const val PREFS_NAME = "image_storage"
    private const val KEY_TREE_URI = "tree_uri"
    private const val KEY_CURRENT_ROOT_ID = "current_root_id"
    private const val KEY_ROOTS_JSON = "roots_json"
    private const val KEY_LEGACY_REF_ROOTS_JSON = "legacy_ref_roots_json"

    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    data class StoredRoot(
        val id: String,
        val treeUri: String? = null
    )

    fun getTreeUri(context: Context): Uri? =
        getRootById(context, getCurrentRootId(context))?.treeUri?.let(Uri::parse)
            ?: context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_TREE_URI, null)
                ?.takeIf { it.isNotBlank() }
                ?.let(Uri::parse)

    fun setTreeUri(context: Context, uri: Uri?) {
        val rootId = if (uri == null) ImageStorageService.INTERNAL_ROOT_ID else UUID.randomUUID().toString()
        setCurrentRoot(context, StoredRoot(id = rootId, treeUri = uri?.toString()))
    }

    fun getCurrentRootId(context: Context): String =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_CURRENT_ROOT_ID, null)
            ?.takeIf { it.isNotBlank() }
            ?: run {
                val legacyTreeUri = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .getString(KEY_TREE_URI, null)
                    ?.takeIf { it.isNotBlank() }
                val root = StoredRoot(
                    id = if (legacyTreeUri == null) ImageStorageService.INTERNAL_ROOT_ID else UUID.randomUUID().toString(),
                    treeUri = legacyTreeUri
                )
                setCurrentRoot(context, root)
                root.id
            }

    fun getRootById(context: Context, rootId: String?): StoredRoot? {
        val id = rootId?.takeIf { it.isNotBlank() } ?: return null
        return getRoots(context).firstOrNull { it.id == id }
    }

    fun getRoots(context: Context): List<StoredRoot> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val encoded = prefs.getString(KEY_ROOTS_JSON, null)
        val decoded = encoded?.let { runCatching { json.decodeFromString<List<StoredRoot>>(it) }.getOrNull() }.orEmpty()
        if (decoded.isNotEmpty()) return decoded

        val legacyTreeUri = prefs.getString(KEY_TREE_URI, null)?.takeIf { it.isNotBlank() }
        val currentRootId = prefs.getString(KEY_CURRENT_ROOT_ID, null)
        val bootstrap = listOf(
            StoredRoot(
                id = currentRootId?.takeIf { it.isNotBlank() }
                    ?: if (legacyTreeUri == null) ImageStorageService.INTERNAL_ROOT_ID else UUID.randomUUID().toString(),
                treeUri = legacyTreeUri
            )
        )
        persistRoots(context, bootstrap, bootstrap.first().id)
        return bootstrap
    }

    fun getLegacyImplicitRootId(context: Context, relativePath: String): String? =
        getLegacyImplicitRootIds(context)[relativePath]

    fun rememberLegacyImplicitRootId(context: Context, relativePath: String, rootId: String) {
        if (relativePath.isBlank() || rootId.isBlank()) return
        val stored = getLegacyImplicitRootIds(context)
        if (stored[relativePath] == rootId) return
        persistLegacyImplicitRootIds(context, stored + (relativePath to rootId))
    }

    internal fun getLegacyImplicitRootIds(context: Context): Map<String, String> {
        val encoded = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LEGACY_REF_ROOTS_JSON, null)
        return encoded?.let { runCatching { json.decodeFromString<Map<String, String>>(it) }.getOrNull() }.orEmpty()
    }

    fun rememberRoot(context: Context, root: StoredRoot) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val currentRootId = prefs.getString(KEY_CURRENT_ROOT_ID, null)?.takeIf { it.isNotBlank() }
            ?: getRoots(context).firstOrNull()?.id
            ?: ImageStorageService.INTERNAL_ROOT_ID
        val roots = getRoots(context).filterNot { it.id == root.id } + root
        persistRoots(context, roots, currentRootId)
    }

    fun setCurrentRoot(context: Context, root: StoredRoot) {
        val roots = getRoots(context).filterNot { it.id == root.id } + root
        persistRoots(context, roots, root.id)
    }

    private fun persistRoots(context: Context, roots: List<StoredRoot>, currentRootId: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_ROOTS_JSON, json.encodeToString(roots))
            .putString(KEY_CURRENT_ROOT_ID, currentRootId)
            .putString(KEY_TREE_URI, roots.firstOrNull { it.id == currentRootId }?.treeUri)
            .apply()
    }

    private fun persistLegacyImplicitRootIds(context: Context, legacyRootIds: Map<String, String>) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LEGACY_REF_ROOTS_JSON, json.encodeToString(legacyRootIds))
            .apply()
    }
}
