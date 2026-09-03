package be.wolf.metalfinds.data

import android.content.Context
import android.util.Log
import java.io.File
import java.io.InputStream

object ImageStorageMigrationService {
    private const val TAG = "ImageStorageMigration"

    data class MigrationSummary(
        val issues: List<LegacyDatabaseUpgradeService.LegacyAssetIssue> = emptyList(),
        val prunedRowCount: Int = 0,
        val clearedReferenceCount: Int = 0
    )

    internal fun needsManagedMigration(rawUri: String?): Boolean {
        val value = rawUri?.trim()?.takeIf { it.isNotBlank() } ?: return false
        val parsedStorageRef = ImageStorageService.parseStorageReference(value)
        return when {
            parsedStorageRef == null -> true
            parsedStorageRef.usesLegacyImplicitRoot -> true
            else -> false
        }
    }

    internal fun displayLegacyUri(image: FindImageEntity): String? =
        image.imageUri.takeIf(::needsManagedMigration)

    internal fun sourceLegacyUri(image: FindImageEntity): String? =
        image.sourceImageUri?.takeIf(::needsManagedMigration)

    internal fun normalizedMigratedImage(
        image: FindImageEntity,
        resolvedDisplayRef: String,
        legacySourceUri: String?,
        updatedAt: Long
    ): FindImageEntity = image.copy(
        imageUri = resolvedDisplayRef,
        storagePath = ImageStorageService.relativePathFromReference(resolvedDisplayRef),
        sourceImageUri = if (legacySourceUri != null) null else image.sourceImageUri,
        updatedAt = updatedAt
    )

    internal fun canonicalLegacyUri(image: FindImageEntity): String? =
        displayLegacyUri(image) ?: sourceLegacyUri(image)

    internal fun migratedPrimaryForFind(
        find: FindEntity,
        originalImages: List<FindImageEntity>,
        migratedImages: List<FindImageEntity>
    ): String? {
        val matchedImage = migratedImages.firstOrNull { candidate ->
            val original = originalImages.firstOrNull { it.id == candidate.id }
            val photo = find.photoUri
            !photo.isNullOrBlank() && (photo == original?.imageUri || photo == original?.sourceImageUri)
        }
        return matchedImage?.imageUri
    }

    suspend fun migrateIfNeeded(context: Context, db: AppDb) {
        runCatching { migrateLegacyRowsOrPrune(context, db) }
            .onFailure { throwable -> logError("Image storage migration failed", throwable) }
    }

    suspend fun migrateLegacyRowsOrPrune(context: Context, db: AppDb): MigrationSummary {
        val imageDao = db.findImageDao()
        val findDao = db.findDao()
        val images = imageDao.getAll()
        val finds = findDao.getAll()
        val now = System.currentTimeMillis()
        val migratedImageById = mutableMapOf<String, FindImageEntity>()
        val migratedRefByLegacyUri = mutableMapOf<String, String>()
        val issues = mutableListOf<LegacyDatabaseUpgradeService.LegacyAssetIssue>()
        val reportedIssueKeys = mutableSetOf<String>()
        var prunedRowCount = 0
        var clearedReferenceCount = 0

        fun reportIssueOnce(issue: LegacyDatabaseUpgradeService.LegacyAssetIssue) {
            if (reportedIssueKeys.add(issueDedupKey(issue.ownerId, issue.rawReference))) {
                issues += issue
            }
        }

        fun migrateLegacyUri(
            ownerScope: String,
            ownerId: String,
            rawUri: String?,
            assetKind: ImageStorageService.AssetKind,
            action: String
        ): String? {
            val legacyUri = rawUri?.takeIf(::needsManagedMigration) ?: return rawUri
            if (ImageStorageService.isStorageReference(legacyUri)) return pinLegacyStorageReference(context, legacyUri)
            migratedRefByLegacyUri[legacyUri]?.let { return it }

            val migrated = migrateOne(context, legacyUri, assetKind)
            if (migrated != null) {
                migratedRefByLegacyUri[legacyUri] = migrated
                return migrated
            }

            val failure = ImageStorageService.legacyAssetAccessFailure(context, legacyUri)
            reportIssueOnce(LegacyDatabaseUpgradeService.LegacyAssetIssue(
                scope = ownerScope,
                ownerId = ownerId,
                rawReference = legacyUri,
                reason = failure.reason,
                detail = failure.detail,
                action = action
            ))
            return null
        }

        images.forEach { image ->
            runCatching imageMigration@{
                val legacyDisplayUri = displayLegacyUri(image)
                val legacySourceUri = sourceLegacyUri(image)
                if (legacyDisplayUri == null && legacySourceUri == null) return@imageMigration

                val migratedDisplayRef = migrateLegacyUri(
                    ownerScope = "find_image",
                    ownerId = image.id,
                    rawUri = legacyDisplayUri,
                    assetKind = ImageStorageService.AssetKind.DISPLAY,
                    action = "pruned image row when no usable display asset remained"
                )
                val migratedSourceRef = migrateLegacyUri(
                    ownerScope = "find_image_source",
                    ownerId = image.id,
                    rawUri = legacySourceUri,
                    assetKind = ImageStorageService.AssetKind.ORIGINAL,
                    action = "cleared stale source reference"
                )
                val fallbackCanonicalUri = canonicalLegacyUri(image)
                val resolvedDisplayRef = migratedDisplayRef
                    ?: migratedSourceRef
                    ?: fallbackCanonicalUri?.let { migratedRefByLegacyUri[it] }
                    ?: fallbackCanonicalUri?.let {
                        migrateLegacyUri(
                            ownerScope = "find_image",
                            ownerId = image.id,
                            rawUri = it,
                            assetKind = ImageStorageService.AssetKind.DISPLAY,
                            action = "pruned image row when no usable display asset remained"
                        )
                    }

                if (resolvedDisplayRef == null) {
                    imageDao.deleteById(image.id)
                    prunedRowCount += 1
                    return@imageMigration
                }

                val clearedLegacySource = legacySourceUri != null && migratedSourceRef == null
                val nextSourceUri = when {
                    clearedLegacySource -> null
                    legacySourceUri != null -> migratedSourceRef
                    else -> image.sourceImageUri
                }
                if (clearedLegacySource) clearedReferenceCount += 1

                val migrated = image.copy(
                    imageUri = resolvedDisplayRef,
                    storagePath = ImageStorageService.relativePathFromReference(resolvedDisplayRef),
                    sourceImageUri = nextSourceUri,
                    updatedAt = now
                )
                imageDao.upsert(migrated)
                migratedImageById[image.id] = migrated
            }.onFailure { throwable ->
                logWarn("Skipping image storage migration for image ${image.id}", throwable)
            }
        }

        val migratedImagesByFind = migratedImageById.values.groupBy { it.findId }
        finds.forEach { find ->
            runCatching {
                val matchedPrimary = migratedPrimaryForFind(find, images, migratedImagesByFind[find.id].orEmpty())
                val migratedPrimaryRef = matchedPrimary ?: migrateLegacyUri(
                    ownerScope = "find_photo",
                    ownerId = find.id,
                    rawUri = find.photoUri,
                    assetKind = ImageStorageService.AssetKind.DISPLAY,
                    action = "cleared primary photo reference"
                )
                val finalPrimaryRef = migratedPrimaryRef?.takeUnless(::needsManagedMigration)
                if (finalPrimaryRef != find.photoUri || find.photoStoragePath != ImageStorageService.relativePathFromReference(finalPrimaryRef)) {
                    if (!find.photoUri.isNullOrBlank() && finalPrimaryRef == null) clearedReferenceCount += 1
                    findDao.upsert(
                        find.copy(
                            photoUri = finalPrimaryRef,
                            photoStoragePath = ImageStorageService.relativePathFromReference(finalPrimaryRef),
                            updatedAt = now
                        )
                    )
                }
            }.onFailure { throwable ->
                logWarn("Skipping primary photo migration for find ${find.id}", throwable)
            }
        }

        return MigrationSummary(
            issues = issues,
            prunedRowCount = prunedRowCount,
            clearedReferenceCount = clearedReferenceCount
        )
    }

    internal fun issueDedupKey(ownerId: String, rawReference: String): String =
        listOf(ownerId, rawReference).joinToString(separator = "\u0000")

    internal fun pinLegacyStorageReference(context: Context, rawUri: String?): String? =
        pinLegacyStorageReference(rawUri) { relativePath ->
            ImageStorageService.resolveLegacyImplicitRootId(
                relativePath = relativePath,
                currentRootId = { ImageStoragePreferences.getCurrentRootId(context) },
                rememberedLegacyRootId = { candidate -> ImageStoragePreferences.getLegacyImplicitRootId(context, candidate) },
                candidateRootIds = { ImageStoragePreferences.getRoots(context).map { it.id } },
                rootHasRelativePath = { rootId, candidate -> ImageStorageService.hasRelativePath(context, rootId, candidate) },
                rememberLegacyRootId = { candidate, rootId ->
                    ImageStoragePreferences.rememberLegacyImplicitRootId(context, candidate, rootId)
                }
            )
        }

    internal fun pinLegacyStorageReference(
        rawUri: String?,
        resolveLegacyRootId: (String) -> String
    ): String? {
        val parsed = ImageStorageService.parseStorageReference(rawUri) ?: return rawUri
        return if (parsed.usesLegacyImplicitRoot) {
            ImageStorageService.createStorageReference(resolveLegacyRootId(parsed.relativePath), parsed.relativePath)
        } else {
            rawUri
        }
    }

    private fun migrateOne(
        context: Context,
        rawUri: String,
        assetKind: ImageStorageService.AssetKind
    ): String? =
        migrateOne(
            rawUri = rawUri,
            assetKind = assetKind,
            isStorageReference = ImageStorageService::isStorageReference,
            pinLegacyStorageReference = { candidate -> pinLegacyStorageReference(context, candidate) },
            openInputStream = { candidate -> ImageStorageService.openInputStream(context, candidate) },
            importIntoStorage = { input, extension, kind -> ImageStorageService.importIntoStorage(context, input, extension, kind) },
            deleteLegacyIfManaged = { candidate -> deleteLegacyIfManaged(context, candidate) }
        )

    internal fun migrateOne(
        rawUri: String,
        assetKind: ImageStorageService.AssetKind,
        isStorageReference: (String) -> Boolean,
        pinLegacyStorageReference: (String) -> String?,
        openInputStream: (String) -> InputStream?,
        importIntoStorage: (InputStream, String, ImageStorageService.AssetKind) -> String,
        deleteLegacyIfManaged: (String) -> Unit
    ): String? {
        return runCatching {
            if (isStorageReference(rawUri)) {
                return pinLegacyStorageReference(rawUri)
            }
            val input = openInputStream(rawUri) ?: return null
            val migrated = input.use { importIntoStorage(it, extensionFor(rawUri), assetKind) }
            deleteLegacyIfManaged(rawUri)
            migrated
        }.getOrElse { throwable ->
            logWarn("Unable to migrate legacy image $rawUri", throwable)
            null
        }
    }

    private fun extensionFor(rawUri: String): String = rawUri.substringAfterLast('.', "jpg").substringBefore('?').lowercase()
        .takeIf { it in setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif") } ?: "jpg"

    private fun logWarn(message: String, throwable: Throwable) {
        runCatching { Log.w(TAG, message, throwable) }
    }

    private fun logError(message: String, throwable: Throwable) {
        runCatching { Log.e(TAG, message, throwable) }
    }

    private fun deleteLegacyIfManaged(context: Context, rawUri: String) {
        val file = localFileFromUriString(rawUri) ?: return
        if (isManagedImageFile(file, File(context.filesDir, "find-imports"), context.cacheDir)) {
            runCatching { file.delete() }
        }
    }
}
