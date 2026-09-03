package be.wolf.metalfinds.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

private const val BACKUP_MANIFEST_ENTRY = "manifest.json"
private const val BACKUP_IMAGES_DIR = "images/"
private const val BACKUP_FORMAT_VERSION = 2
private const val MAX_BACKUP_ENTRY_BYTES = 64L * 1024L * 1024L

enum class BackupRestoreMode { REPLACE, MERGE }
enum class BackupConflictPolicy { KEEP_EXISTING, USE_IMPORTED }

data class BackupRestoreOptions(
    val mode: BackupRestoreMode,
    val conflictPolicy: BackupConflictPolicy
)

data class BackupExportSummary(
    val findCount: Int,
    val zoneCount: Int,
    val imageCount: Int,
    val assetCount: Int
)

data class BackupRestoreSummary(
    val mode: BackupRestoreMode,
    val conflictPolicy: BackupConflictPolicy,
    val findsInserted: Int,
    val findsUpdated: Int,
    val findsSkipped: Int,
    val zonesInserted: Int,
    val zonesUpdated: Int,
    val zonesSkipped: Int,
    val imageRecordsInserted: Int,
    val imageRecordsUpdated: Int,
    val imageRecordsSkipped: Int,
    val trackingLogsInserted: Int,
    val trackingLogsUpdated: Int,
    val trackingLogsSkipped: Int,
    val previewRegeneratedCount: Int
)

enum class BackupRestorePhase {
    LOADING_BACKUP,
    CLEARING_EXISTING_DATA,
    RESTORING_ZONES,
    RESTORING_FINDS,
    RESTORING_IMAGES,
    REGENERATING_PREVIEWS,
    FINALIZING
}

@Serializable
private data class BackupManifest(
    val format: String = "metal-finds-backup",
    val version: Int,
    val exportedAt: Long,
    val finds: List<BackupFind>,
    val zones: List<BackupZone>,
    val images: List<BackupImage>,
    val trackingLogs: List<BackupTrackingLog> = emptyList()
)

@Serializable
private data class BackupFind(
    val entity: FindEntity,
    val photoAssetPath: String? = null
)

@Serializable
private data class BackupZone(
    val entity: ZoneEntity
)

@Serializable
private data class BackupImage(
    val entity: FindImageEntity,
    val imageAssetPath: String? = null,
    val sourceImageAssetPath: String? = null
)

@Serializable
private data class BackupTrackingLog(
    val entity: TrackingLogEntity
)

private data class PreparedAsset(
    val zipPath: String,
    val sourceUri: String,
    val extension: String
)

private data class LoadedBackup(
    val manifest: BackupManifest,
    val extractedAssets: Map<String, File>
)

private data class RestoreImagePayload(
    val entity: FindImageEntity,
    val imageAssetPath: String?,
    val sourceImageAssetPath: String?,
    val imageFile: File?,
    val sourceImageFile: File?
)

object ZipBackupService {
    internal fun imageAssetUris(image: FindImageEntity): Pair<String?, String?> {
        val imageUri = image.imageUri.takeIf { !it.isNullOrBlank() }
        val sourceImageUri = image.sourceImageUri?.takeIf { it.isNotBlank() && it != imageUri }
        return imageUri to sourceImageUri
    }

    internal fun canonicalImageAssetUri(image: FindImageEntity): String? =
        imageAssetUris(image).first ?: imageAssetUris(image).second

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    suspend fun exportToUri(
        context: Context,
        db: AppDb,
        destinationUri: Uri
    ): BackupExportSummary =
        exportBackup(context, db) { context.contentResolver.openOutputStream(destinationUri) }

    suspend fun exportToFile(
        context: Context,
        db: AppDb,
        destinationFile: File
    ): BackupExportSummary =
        exportBackup(context, db) {
            destinationFile.parentFile?.mkdirs()
            FileOutputStream(destinationFile)
        }

    private suspend fun exportBackup(
        context: Context,
        db: AppDb,
        openOutput: () -> OutputStream?
    ): BackupExportSummary = runBackupExport {
        val finds = db.findDao().getAll()
        val zones = db.zoneDao().getAll()
        val images = db.findImageDao().getAll()
        val trackingLogs = db.trackingLogDao().getAll()

        val assetByUri = linkedMapOf<String, PreparedAsset>()

        fun registerAsset(rawUri: String?): String? {
            val normalized = rawUri?.trim()?.takeIf { it.isNotBlank() } ?: return null
            return assetByUri.getOrPut(normalized) {
                val ext = inferExtension(normalized)
                PreparedAsset(
                    zipPath = "$BACKUP_IMAGES_DIR${UUID.randomUUID()}.$ext",
                    sourceUri = normalized,
                    extension = ext
                )
            }.zipPath
        }

        val manifest = BackupManifest(
            version = BACKUP_FORMAT_VERSION,
            exportedAt = System.currentTimeMillis(),
            finds = finds.map { find ->
                val photoAssetPath = registerAsset(find.photoUri)
                BackupFind(
                    entity = find.copy(photoUri = photoAssetPath, photoStoragePath = photoAssetPath?.removePrefix("images/")),
                    photoAssetPath = photoAssetPath
                )
            },
            zones = zones.map { BackupZone(entity = it.copy(previewImagePath = null)) },
            images = images.map { image ->
                val (displayImageUri, sourceImageUri) = imageAssetUris(image)
                val imageAssetPath = registerAsset(displayImageUri)
                val sourceImageAssetPath = registerAsset(sourceImageUri)
                BackupImage(
                    entity = image.copy(
                        imageUri = imageAssetPath ?: displayImageUri ?: image.imageUri,
                        storagePath = imageAssetPath?.removePrefix("images/") ?: image.storagePath,
                        sourceImageUri = sourceImageAssetPath ?: sourceImageUri
                    ),
                    imageAssetPath = imageAssetPath,
                    sourceImageAssetPath = sourceImageAssetPath
                )
            },
            trackingLogs = trackingLogs.map { BackupTrackingLog(entity = it) }
        )

        openOutput()?.use { output ->
            ZipOutputStream(output.buffered()).use { zip ->
                zip.putNextEntry(ZipEntry(BACKUP_MANIFEST_ENTRY))
                zip.write(json.encodeToString(manifest).toByteArray())
                zip.closeEntry()

                assetByUri.values.forEach { asset ->
                    val input = openAssetInputStream(context, asset.sourceUri)
                        ?: error("Missing backup asset for ${asset.sourceUri}")
                    zip.putNextEntry(ZipEntry(asset.zipPath))
                    input.use { it.copyTo(zip) }
                    zip.closeEntry()
                }
            }
        } ?: error("Unable to open backup destination")

        BackupExportSummary(
            findCount = finds.size,
            zoneCount = zones.size,
            imageCount = images.size,
            assetCount = assetByUri.size
        )
    }

    suspend fun importFromUri(
        context: Context,
        db: AppDb,
        sourceUri: Uri,
        options: BackupRestoreOptions,
        onProgress: suspend (BackupRestorePhase) -> Unit = {}
    ): BackupRestoreSummary = withContext(Dispatchers.IO) {
        onProgress(BackupRestorePhase.LOADING_BACKUP)
        val loaded = loadBackup(context, sourceUri)
        db.withTransaction {
            if (options.mode == BackupRestoreMode.REPLACE) {
                onProgress(BackupRestorePhase.CLEARING_EXISTING_DATA)
                AppDataResetService.clearUserContent(context, db)
            }

            val existingZones = db.zoneDao().getAll()
            val existingFinds = db.findDao().getAll()
            val existingImages = db.findImageDao().getAll()
            val existingTrackingLogs = db.trackingLogDao().getAll()

            val zoneMatchIndex = existingZones.associateBy { zoneIdentityKey(it) }.toMutableMap()
            val findMatchIndex = existingFinds.associateBy { findIdentityKey(it) }.toMutableMap()
            val imageDigestIndex = existingImages.associateBy { imageIdentityKey(it) }.toMutableMap()
            val trackingLogIdIndex = existingTrackingLogs.associateBy { it.id }.toMutableMap()
            val trackingLogIndex = existingTrackingLogs.associateBy { trackingLogIdentityKey(it) }.toMutableMap()
            val findIdRemap = mutableMapOf<String, String>()
            val zoneIdRemap = mutableMapOf<String, String>()

            var zonesInserted = 0
            var zonesUpdated = 0
            var zonesSkipped = 0
            var findsInserted = 0
            var findsUpdated = 0
            var findsSkipped = 0
            val restoredFindIdsToFinalize = mutableSetOf<String>()
            var imageRecordsInserted = 0
            var imageRecordsUpdated = 0
            var imageRecordsSkipped = 0
            var trackingLogsInserted = 0
            var trackingLogsUpdated = 0
            var trackingLogsSkipped = 0
            var previewRegeneratedCount = 0

            onProgress(BackupRestorePhase.RESTORING_ZONES)
            loaded.manifest.zones.forEach { backedUpZone ->
                val imported = backedUpZone.entity.copy(previewImagePath = null)
                val existing = db.zoneDao().getByIdOrNull(imported.id)
                    ?: zoneMatchIndex[zoneIdentityKey(imported)]
                val resolved = when {
                    options.mode == BackupRestoreMode.REPLACE || existing == null -> {
                        db.zoneDao().upsert(imported)
                        zonesInserted += 1
                        imported
                    }
                    zonesEquivalent(existing, imported) -> {
                        zonesSkipped += 1
                        existing
                    }
                    options.conflictPolicy == BackupConflictPolicy.USE_IMPORTED -> {
                        val merged = imported.copy(id = existing.id)
                        db.zoneDao().upsert(merged)
                        zonesUpdated += 1
                        merged
                    }
                    else -> {
                        zonesSkipped += 1
                        existing
                    }
                }
                zoneIdRemap[backedUpZone.entity.id] = resolved.id
                zoneMatchIndex[zoneIdentityKey(resolved)] = resolved
            }

            onProgress(BackupRestorePhase.RESTORING_FINDS)
            loaded.manifest.finds.forEach { backedUpFind ->
                val imported = restoreFindEntity(backedUpFind, loaded.extractedAssets)
                val existing = db.findDao().getById(imported.id)
                    ?: findMatchIndex[findIdentityKey(imported)]
                val resolved = when {
                    options.mode == BackupRestoreMode.REPLACE || existing == null -> {
                        db.findDao().upsert(imported)
                        findsInserted += 1
                        restoredFindIdsToFinalize += imported.id
                        imported
                    }
                    findsEquivalent(existing, imported) -> {
                        findsSkipped += 1
                        existing
                    }
                    options.conflictPolicy == BackupConflictPolicy.USE_IMPORTED -> {
                        val merged = imported.copy(id = existing.id)
                        db.findDao().upsert(merged)
                        findsUpdated += 1
                        restoredFindIdsToFinalize += merged.id
                        merged
                    }
                    else -> {
                        findsSkipped += 1
                        existing
                    }
                }
                findIdRemap[backedUpFind.entity.id] = resolved.id
                findMatchIndex[findIdentityKey(resolved)] = resolved
            }

            val copiedAssetUriByPath = mutableMapOf<String, String>()
            val managedStandalonePhotoUriByFindId = mutableMapOf<String, String?>()
            val restoredImages = loaded.manifest.images.map { restoreImagePayload(it, loaded.extractedAssets, findIdRemap) }
            onProgress(BackupRestorePhase.RESTORING_IMAGES)
            restoredImages.forEach { backedUpImage ->
                val imported = backedUpImage.entity
                val existing = db.findImageDao().getById(imported.id)
                    ?: imageDigestIndex[imageIdentityKey(imported)]
                    ?: existingImages.firstOrNull {
                        it.findId == imported.findId && imageFilesEquivalent(context, it.imageUri, backedUpImage.imageFile)
                    }

                val resolvedImageUri = backedUpImage.imageAssetPath?.let { assetPath ->
                    copiedAssetUriByPath.getOrPut(assetPath) {
                        copyAssetIntoManagedStorage(
                            context,
                            backedUpImage.imageFile,
                            ImageStorageService.AssetKind.DISPLAY
                        ) ?: imported.imageUri
                    }
                } ?: imported.imageUri
                val importedWithFiles = imported.copy(
                    imageUri = resolvedImageUri,
                    storagePath = ImageStorageService.relativePathFromReference(resolvedImageUri),
                    sourceImageUri = backedUpImage.sourceImageAssetPath?.let { assetPath ->
                        copiedAssetUriByPath[assetPath]
                            ?: copyAssetIntoManagedStorage(
                                context,
                                backedUpImage.sourceImageFile,
                                ImageStorageService.AssetKind.ORIGINAL
                            )
                            ?: imported.sourceImageUri
                    } ?: imported.sourceImageUri
                )

                val persistedImage = when {
                    options.mode == BackupRestoreMode.REPLACE || existing == null -> {
                        db.findImageDao().upsert(importedWithFiles)
                        imageRecordsInserted += 1
                        importedWithFiles
                    }
                    imageRecordsEquivalent(existing, importedWithFiles, context) -> {
                        imageRecordsSkipped += 1
                        existing
                    }
                    options.conflictPolicy == BackupConflictPolicy.USE_IMPORTED -> {
                        val merged = importedWithFiles.copy(id = existing.id, findId = existing.findId)
                        db.findImageDao().upsert(merged)
                        imageRecordsUpdated += 1
                        merged
                    }
                    else -> {
                        val existingAssetDigest = digestForUri(context, existing.imageUri)
                        val incomingAssetDigest = backedUpImage.imageFile?.let(::sha256)
                        if (incomingAssetDigest != null && incomingAssetDigest != existingAssetDigest) {
                            val inserted = importedWithFiles.copy(id = UUID.randomUUID().toString())
                            db.findImageDao().upsert(inserted)
                            imageRecordsInserted += 1
                            inserted
                        } else {
                            imageRecordsSkipped += 1
                            existing
                        }
                    }
                }
                imageDigestIndex[imageIdentityKey(persistedImage)] = persistedImage
                backedUpImage.imageAssetPath?.let { assetPath -> copiedAssetUriByPath[assetPath] = persistedImage.imageUri }
                backedUpImage.sourceImageAssetPath?.let { assetPath ->
                    persistedImage.sourceImageUri?.let { copiedAssetUriByPath[assetPath] = it }
                }
            }

            loaded.manifest.finds.forEach { backedUpFind ->
                val resolvedFindId = findIdRemap[backedUpFind.entity.id] ?: backedUpFind.entity.id
                if (resolvedFindId !in restoredFindIdsToFinalize) return@forEach
                val normalizedPhotoAssetPath = resolveManifestAssetPath(
                    explicitAssetPath = backedUpFind.photoAssetPath,
                    rawUri = backedUpFind.entity.photoUri,
                    assets = loaded.extractedAssets
                )
                val photoUri = resolveRestoredFindPhotoUri(
                    photoAssetPath = normalizedPhotoAssetPath,
                    copiedAssetUriByPath = copiedAssetUriByPath,
                    standalonePhotoUri = managedStandalonePhotoUriByFindId[resolvedFindId]
                ) ?: normalizedPhotoAssetPath?.let { assetPath ->
                    managedStandalonePhotoUriByFindId.getOrPut(resolvedFindId) {
                        copyAssetIntoManagedStorage(
                            context,
                            loaded.extractedAssets[assetPath],
                            ImageStorageService.AssetKind.DISPLAY
                        )
                    }
                }
                db.findDao().getById(resolvedFindId)?.let { find ->
                    if (find.photoUri != photoUri) {
                        db.findDao().setPhotoUri(
                            resolvedFindId,
                            photoUri,
                            ImageStorageService.relativePathFromReference(photoUri),
                            System.currentTimeMillis()
                        )
                    }
                }
            }

            loaded.manifest.trackingLogs.forEach { backedUpTrackingLog ->
                val remapped = backedUpTrackingLog.entity.copy(
                    zoneId = zoneIdRemap[backedUpTrackingLog.entity.zoneId] ?: backedUpTrackingLog.entity.zoneId
                )
                if (db.zoneDao().getByIdOrNull(remapped.zoneId) == null) {
                    trackingLogsSkipped += 1
                    return@forEach
                }
                val existing = trackingLogIdIndex[remapped.id] ?: trackingLogIndex[trackingLogIdentityKey(remapped)]
                when {
                    options.mode == BackupRestoreMode.REPLACE || existing == null -> {
                        db.trackingLogDao().insert(remapped)
                        trackingLogsInserted += 1
                        trackingLogIdIndex[remapped.id] = remapped
                        trackingLogIndex[trackingLogIdentityKey(remapped)] = remapped
                    }
                    existing == remapped -> {
                        trackingLogsSkipped += 1
                    }
                    options.conflictPolicy == BackupConflictPolicy.USE_IMPORTED -> {
                        val merged = remapped.copy(id = existing.id)
                        db.trackingLogDao().insert(merged)
                        trackingLogsUpdated += 1
                        trackingLogIdIndex[merged.id] = merged
                        trackingLogIndex[trackingLogIdentityKey(merged)] = merged
                    }
                    else -> {
                        trackingLogsSkipped += 1
                    }
                }
            }

            onProgress(BackupRestorePhase.REGENERATING_PREVIEWS)
            db.zoneDao().getAll().forEach { zone ->
                val polygon = ZonePolygon.fromStored(zone.polygonDraft, zone.polygonJson)
                val previewPath = ZonePreviewSnapshotService.generatePreview(context, zone.id, polygon)
                if (previewPath != null) {
                    db.zoneDao().upsert(zone.copy(previewImagePath = previewPath, updatedAt = System.currentTimeMillis()))
                    previewRegeneratedCount += 1
                }
            }

            onProgress(BackupRestorePhase.FINALIZING)
            BackupRestoreSummary(
                mode = options.mode,
                conflictPolicy = options.conflictPolicy,
                findsInserted = findsInserted,
                findsUpdated = findsUpdated,
                findsSkipped = findsSkipped,
                zonesInserted = zonesInserted,
                zonesUpdated = zonesUpdated,
                zonesSkipped = zonesSkipped,
                imageRecordsInserted = imageRecordsInserted,
                imageRecordsUpdated = imageRecordsUpdated,
                imageRecordsSkipped = imageRecordsSkipped,
                trackingLogsInserted = trackingLogsInserted,
                trackingLogsUpdated = trackingLogsUpdated,
                trackingLogsSkipped = trackingLogsSkipped,
                previewRegeneratedCount = previewRegeneratedCount
            )
        }.also {
            loaded.extractedAssets.values.forEach { runCatching { it.delete() } }
        }
    }

    internal fun zoneIdentityKey(zone: ZoneEntity): String = listOf(
        zone.name.trim().lowercase(),
        zone.groupName.trim().lowercase(),
        zone.polygonJson.trim()
    ).joinToString("|")

    internal fun findIdentityKey(find: FindEntity): String = listOf(
        find.foundAt.toString(),
        (find.latitude ?: Double.NaN).toString(),
        (find.longitude ?: Double.NaN).toString(),
        find.zoneName.trim().lowercase(),
        find.notes.trim().lowercase(),
        normalizeCsv(find.tagsCsv)
    ).joinToString("|")

    internal fun imageIdentityKey(image: FindImageEntity): String = listOf(
        image.findId,
        image.rotationDegrees.toString(),
        image.cropLeft?.toString().orEmpty(),
        image.cropTop?.toString().orEmpty(),
        image.cropWidth?.toString().orEmpty(),
        image.cropHeight?.toString().orEmpty(),
        image.imageUri.substringAfterLast('/').substringAfterLast(':')
    ).joinToString("|")

    internal fun trackingLogIdentityKey(log: TrackingLogEntity): String = listOf(
        log.zoneId,
        log.timestamp.toString(),
        log.latitude.toString(),
        log.longitude.toString(),
        log.accuracyMeters?.toString().orEmpty(),
        log.trackingSessionId,
        log.captureIntervalMillis.toString()
    ).joinToString("|")

    private fun zonesEquivalent(existing: ZoneEntity, incoming: ZoneEntity): Boolean =
        existing.name == incoming.name &&
            existing.description == incoming.description &&
            existing.groupName == incoming.groupName &&
            existing.tagsCsv == incoming.tagsCsv &&
            existing.polygonDraft == incoming.polygonDraft &&
            existing.polygonJson == incoming.polygonJson

    private fun findsEquivalent(existing: FindEntity, incoming: FindEntity): Boolean = existing.copy(id = incoming.id) == incoming

    private fun imageRecordsEquivalent(existing: FindImageEntity, incoming: FindImageEntity, context: Context): Boolean {
        if (existing.copy(id = incoming.id, imageUri = incoming.imageUri, sourceImageUri = incoming.sourceImageUri) != incoming) {
            return false
        }
        val existingDisplayDigest = digestForUri(context, existing.imageUri)
        val incomingDisplayDigest = digestForUri(context, incoming.imageUri)
        if (existingDisplayDigest == null || existingDisplayDigest != incomingDisplayDigest) {
            return false
        }

        val existingSourceDigest = digestForUri(context, existing.sourceImageUri)
        val incomingSourceDigest = digestForUri(context, incoming.sourceImageUri)
        return existingSourceDigest == incomingSourceDigest
    }

    private fun restoreFindEntity(backedUpFind: BackupFind, assets: Map<String, File>): FindEntity {
        val photoAssetPath = resolveManifestAssetPath(
            explicitAssetPath = backedUpFind.photoAssetPath,
            rawUri = backedUpFind.entity.photoUri,
            assets = assets
        )
        val restoredPhoto = photoAssetPath?.let { assets[it]?.toURI()?.toString() }
        return backedUpFind.entity.copy(photoUri = restoredPhoto)
    }

    private fun restoreImagePayload(
        backedUpImage: BackupImage,
        assets: Map<String, File>,
        findIdRemap: Map<String, String>
    ): RestoreImagePayload {
        val remappedFindId = findIdRemap[backedUpImage.entity.findId] ?: backedUpImage.entity.findId
        val imageAssetPath = resolveManifestAssetPath(
            explicitAssetPath = backedUpImage.imageAssetPath,
            rawUri = backedUpImage.entity.imageUri,
            assets = assets
        )
        val sourceImageAssetPath = resolveManifestAssetPath(
            explicitAssetPath = backedUpImage.sourceImageAssetPath,
            rawUri = backedUpImage.entity.sourceImageUri,
            assets = assets
        )
        return RestoreImagePayload(
            entity = backedUpImage.entity.copy(
                findId = remappedFindId,
                imageUri = imageAssetPath ?: backedUpImage.entity.imageUri,
                sourceImageUri = sourceImageAssetPath ?: backedUpImage.entity.sourceImageUri
            ),
            imageAssetPath = imageAssetPath,
            sourceImageAssetPath = sourceImageAssetPath,
            imageFile = imageAssetPath?.let(assets::get),
            sourceImageFile = sourceImageAssetPath?.let(assets::get)
        )
    }

    private fun loadBackup(context: Context, sourceUri: Uri): LoadedBackup {
        val extractedDir = File(context.cacheDir, "backup-import-${System.currentTimeMillis()}-${UUID.randomUUID()}").apply { mkdirs() }
        val extractedAssets = mutableMapOf<String, File>()
        var manifestText: String? = null

        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            ZipInputStream(BufferedInputStream(input)).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    validateZipEntry(entry)
                    when (entry.name) {
                        BACKUP_MANIFEST_ENTRY -> {
                            manifestText = zip.readUpToLimit(MAX_BACKUP_ENTRY_BYTES).decodeToString()
                        }
                        else -> if (entry.name.startsWith(BACKUP_IMAGES_DIR) && !entry.isDirectory) {
                            val normalizedEntryName = normalizeBackupAssetPath(entry.name)
                                ?: error("Unsafe backup asset path ${entry.name}")
                            val output = File(extractedDir, normalizedEntryName.removePrefix(BACKUP_IMAGES_DIR).substringAfterLast('/'))
                            FileOutputStream(output).use { out ->
                                zip.copyToLimited(out, MAX_BACKUP_ENTRY_BYTES)
                            }
                            extractedAssets[normalizedEntryName] = output
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        } ?: error("Unable to open backup source")

        val manifest = json.decodeFromString<BackupManifest>(manifestText ?: error("Backup manifest missing"))
        require(manifest.format == "metal-finds-backup") { "Unsupported backup format" }
        require(manifest.version in 1..BACKUP_FORMAT_VERSION) { "Unsupported backup version ${manifest.version}" }
        val missingAssets = missingAssetPaths(
            expectedAssetPaths = buildList {
                manifest.finds.mapNotNullTo(this) {
                    normalizeBackupAssetPath(it.photoAssetPath)
                        ?: normalizeBackupAssetPath(it.entity.photoUri)
                }
                manifest.images.mapNotNullTo(this) {
                    normalizeBackupAssetPath(it.imageAssetPath)
                        ?: normalizeBackupAssetPath(it.entity.imageUri)
                }
                manifest.images.mapNotNullTo(this) {
                    normalizeBackupAssetPath(it.sourceImageAssetPath)
                        ?: normalizeBackupAssetPath(it.entity.sourceImageUri)
                }
            },
            extractedAssets = extractedAssets
        )
        require(missingAssets.isEmpty()) { "Backup is missing asset files: ${missingAssets.joinToString()}" }
        return LoadedBackup(manifest = manifest, extractedAssets = extractedAssets)
    }

    private fun copyAssetIntoManagedStorage(
        context: Context,
        assetFile: File?,
        assetKind: ImageStorageService.AssetKind
    ): String? {
        assetFile ?: return null
        return assetFile.inputStream().use { input ->
            ImageStorageService.importIntoStorage(
                context = context,
                input = input,
                preferredExtension = assetFile.extension.takeIf { it.isNotBlank() } ?: "jpg",
                assetKind = assetKind
            )
        }
    }

    private fun openAssetInputStream(context: Context, rawUri: String): InputStream? =
        ImageStorageService.openInputStream(context, rawUri)

    private fun inferExtension(rawUri: String): String {
        val candidate = rawUri.substringAfterLast('/', "").substringAfterLast('.', "").lowercase()
        return candidate.takeIf { it in setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif") } ?: "jpg"
    }

    private fun validateZipEntry(entry: ZipEntry) {
        require(!entry.name.startsWith("/")) { "Unsafe backup entry path" }
        require(!entry.name.contains("..")) { "Unsafe backup entry path" }
        require(entry.size <= MAX_BACKUP_ENTRY_BYTES || entry.size == -1L) { "Backup entry too large" }
    }

    internal fun normalizeCsv(csv: String): String = csv.split(',').map { it.trim().lowercase() }.filter { it.isNotBlank() }.sorted().joinToString(",")

    internal fun missingAssetPaths(
        expectedAssetPaths: Collection<String>,
        extractedAssets: Map<String, File>
    ): List<String> = expectedAssetPaths
        .filter { it.isNotBlank() }
        .distinct()
        .filter { path -> extractedAssets[path]?.exists() != true }

    internal fun resolveRestoredFindPhotoUri(
        photoAssetPath: String?,
        copiedAssetUriByPath: Map<String, String>,
        standalonePhotoUri: String? = null
    ): String? = normalizeBackupAssetPath(photoAssetPath)?.let(copiedAssetUriByPath::get) ?: standalonePhotoUri

    internal fun normalizeBackupAssetPath(rawPath: String?): String? {
        val trimmed = rawPath?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val normalized = trimmed.replace('\\', '/').removePrefix("./").removePrefix("/")
        return normalized.takeIf { it.startsWith(BACKUP_IMAGES_DIR) && !it.contains("../") }
    }

    internal suspend fun <T> runBackupExport(
        dispatcher: CoroutineDispatcher = Dispatchers.IO,
        block: suspend () -> T
    ): T = withContext(dispatcher) { block() }

    internal fun resolveManifestAssetPath(
        explicitAssetPath: String?,
        rawUri: String?,
        assets: Map<String, File>
    ): String? {
        val candidates = listOfNotNull(
            normalizeBackupAssetPath(explicitAssetPath),
            normalizeBackupAssetPath(rawUri)
        )
        return candidates.firstOrNull { assets[it]?.exists() == true }
    }

    private fun digestForUri(context: Context, rawUri: String?): String? {
        val value = rawUri?.trim()?.takeIf { it.isNotBlank() } ?: return null
        val stream = openAssetInputStream(context, value) ?: return null
        return stream.use { sha256(it) }
    }

    private fun imageFilesEquivalent(context: Context, rawUri: String?, candidate: File?): Boolean {
        candidate ?: return false
        return digestForUri(context, rawUri) == sha256(candidate)
    }

    internal fun sha256(file: File): String = file.inputStream().use { sha256(it) }

    private fun sha256(input: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            digest.update(buffer, 0, read)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

private fun InputStream.readUpToLimit(limitBytes: Long): ByteArray {
    val output = java.io.ByteArrayOutputStream()
    copyToLimited(output, limitBytes)
    return output.toByteArray()
}

private fun InputStream.copyToLimited(output: java.io.OutputStream, limitBytes: Long) {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var total = 0L
    while (true) {
        val read = read(buffer)
        if (read <= 0) break
        total += read
        require(total <= limitBytes) { "Backup entry exceeds allowed size" }
        output.write(buffer, 0, read)
    }
}

internal fun localFileFromUriString(rawUri: String): File? {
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

internal fun isManagedImageFile(file: File, importsDir: File, cacheDir: File): Boolean {
    val canonical = runCatching { file.canonicalFile }.getOrNull() ?: return false
    if (!canonical.exists() || !canonical.isFile) return false
    val ext = canonical.name.substringAfterLast('.', "").lowercase()
    if (ext !in setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif")) return false

    val importsRoot = runCatching { importsDir.canonicalFile }.getOrNull() ?: return false
    val cacheRoot = runCatching { cacheDir.canonicalFile }.getOrNull() ?: return false
    val path = canonical.path
    if (path == importsRoot.path || path.startsWith(importsRoot.path + File.separator)) return true
    return (path == cacheRoot.path || path.startsWith(cacheRoot.path + File.separator)) && (
        canonical.name.startsWith("crop_") ||
            canonical.name.startsWith("find_") ||
            canonical.name.startsWith("share_")
        )
}
