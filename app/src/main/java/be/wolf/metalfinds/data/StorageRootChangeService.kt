package be.wolf.metalfinds.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import java.io.ByteArrayInputStream

object StorageRootChangeService {
    data class RootTarget(
        val rootId: String,
        val treeUri: Uri?
    )

    data class MigrationCounts(
        val moved: Int,
        val skipped: Int,
        val failed: Int,
        val retainedForSafety: Int = 0
    )

    sealed interface ChangeResult {
        data class Success(
            val counts: MigrationCounts,
            val newRootLabel: String
        ) : ChangeResult

        data class Failure(
            val counts: MigrationCounts,
            val message: String
        ) : ChangeResult
    }

    suspend fun changeRoot(
        context: Context,
        db: AppDb,
        target: RootTarget
    ): ChangeResult {
        val currentRootId = ImageStoragePreferences.getCurrentRootId(context)
        if (currentRootId == target.rootId) {
            return ChangeResult.Success(
                counts = MigrationCounts(moved = 0, skipped = 0, failed = 0, retainedForSafety = 0),
                newRootLabel = target.treeUri?.toString() ?: context.filesDir.resolve("find-images").absolutePath
            )
        }

        val previousRootIds = ImageStoragePreferences.getRoots(context)
            .map { it.id }
            .filter { it != target.rootId }
            .toSet()

        ImageStoragePreferences.rememberRoot(
            context,
            ImageStoragePreferences.StoredRoot(target.rootId, target.treeUri?.toString())
        )

        val findDao = db.findDao()
        val imageDao = db.findImageDao()
        val finds = findDao.getAll()
        val images = imageDao.getAll()
        val now = System.currentTimeMillis()

        val requests = buildMigrationRequests(findings = finds, images = images)
        val migration = planAndCopyManagedReferences(
            context = context,
            requests = requests,
            targetRootId = target.rootId
        )

        if (migration.failedRefs.isNotEmpty()) {
            return ChangeResult.Failure(
                counts = MigrationCounts(
                    moved = migration.movedCount,
                    skipped = migration.skippedCount,
                    failed = migration.failedRefs.size,
                    retainedForSafety = 0
                ),
                message = "Could not migrate ${migration.failedRefs.size} referenced image(s). Storage location was not changed."
            )
        }

        db.withTransaction {
            images.forEach { image ->
                val nextDisplay = migration.refMap[image.imageUri] ?: image.imageUri
                val nextSource = image.sourceImageUri?.let { migration.refMap[it] ?: it }
                if (nextDisplay != image.imageUri || nextSource != image.sourceImageUri) {
                    imageDao.upsert(
                        image.copy(
                            imageUri = nextDisplay,
                            storagePath = ImageStorageService.relativePathFromReference(nextDisplay),
                            sourceImageUri = nextSource,
                            updatedAt = now
                        )
                    )
                }
            }

            finds.forEach { find ->
                val nextPhoto = find.photoUri?.let { migration.refMap[it] ?: it }
                if (nextPhoto != find.photoUri) {
                    findDao.upsert(
                        find.copy(
                            photoUri = nextPhoto,
                            photoStoragePath = ImageStorageService.relativePathFromReference(nextPhoto),
                            updatedAt = now
                        )
                    )
                }
            }
        }

        ImageStoragePreferences.setCurrentRoot(context, ImageStoragePreferences.StoredRoot(target.rootId, target.treeUri?.toString()))
        return ChangeResult.Success(
            counts = MigrationCounts(
                moved = migration.movedCount,
                skipped = migration.skippedCount,
                failed = 0,
                retainedForSafety = migration.retainedSourceCopyCount(previousRootIds)
            ),
            newRootLabel = ImageStorageService.displayLabel(context)
        )
    }

    internal data class RefRequest(
        val rawRef: String,
        val assetKind: ImageStorageService.AssetKind
    )

    internal data class CopyPlan(
        val refMap: Map<String, String>,
        val movedCount: Int,
        val skippedCount: Int,
        val failedRefs: List<String>,
        val sourceRootIdsByRef: Map<String, String>
    ) {
        fun retainedSourceCopyCount(previousRootIds: Set<String>): Int = sourceRootIdsByRef.values.count { it in previousRootIds }
    }

    internal fun buildMigrationRequests(
        findings: List<FindEntity>,
        images: List<FindImageEntity>
    ): List<RefRequest> = buildList {
        findings.forEach { find ->
            find.photoUri
                ?.takeIf(ImageStorageService::isStorageReference)
                ?.let { add(RefRequest(it, ImageStorageService.AssetKind.DISPLAY)) }
        }
        images.forEach { image ->
            image.imageUri
                .takeIf(ImageStorageService::isStorageReference)
                ?.let { add(RefRequest(it, ImageStorageService.AssetKind.DISPLAY)) }
            image.sourceImageUri
                ?.takeIf(ImageStorageService::isStorageReference)
                ?.let { add(RefRequest(it, ImageStorageService.AssetKind.ORIGINAL)) }
        }
    }

    internal fun planAndCopyManagedReferences(
        context: Context,
        requests: List<RefRequest>,
        targetRootId: String
    ): CopyPlan {
        val refMap = linkedMapOf<String, String>()
        val claimedRelativePaths = mutableSetOf<String>()
        val failedRefs = mutableListOf<String>()
        val sourceRootIdsByRef = linkedMapOf<String, String>()
        var movedCount = 0
        var skippedCount = 0

        requests.distinctBy { it.rawRef }.forEach { request ->
            val parsed = ImageStorageService.parseStorageReferenceCompat(context, request.rawRef)
            if (parsed == null) {
                failedRefs += request.rawRef
                return@forEach
            }

            sourceRootIdsByRef[request.rawRef] = parsed.rootId

            val targetRelativePath = when {
                parsed.rootId == targetRootId -> parsed.relativePath.also { claimedRelativePaths += it }
                parsed.relativePath !in claimedRelativePaths -> parsed.relativePath.also { claimedRelativePaths += it }
                else -> generateUniqueRelativePath(context, targetRootId, request.assetKind, request.rawRef, claimedRelativePaths)
            }
            val targetRef = ImageStorageService.createStorageReference(targetRootId, targetRelativePath)

            if (parsed.rootId == targetRootId && targetRelativePath == parsed.relativePath) {
                refMap[request.rawRef] = targetRef
                skippedCount += 1
                return@forEach
            }

            val copied = runCatching {
                val bytes = ImageStorageService.openInputStream(context, request.rawRef)?.use { it.readBytes() }
                    ?: error("Source unavailable")
                ImageStorageService.writeRelativePath(
                    context = context,
                    rootId = targetRootId,
                    relativePath = targetRelativePath,
                    input = ByteArrayInputStream(bytes)
                )
                val verified = ImageStorageService.openInputStream(context, targetRef)?.use { it.readBytes() }
                    ?: error("Verification failed")
                check(bytes.contentEquals(verified)) { "Verification mismatch" }
                refMap[request.rawRef] = targetRef
                movedCount += 1
            }
            if (copied.isFailure) {
                failedRefs += request.rawRef
            }
        }

        return CopyPlan(
            refMap = refMap,
            movedCount = movedCount,
            skippedCount = skippedCount,
            failedRefs = failedRefs,
            sourceRootIdsByRef = sourceRootIdsByRef
        )
    }

    private fun generateUniqueRelativePath(
        context: Context,
        targetRootId: String,
        assetKind: ImageStorageService.AssetKind,
        rawRef: String,
        claimedRelativePaths: MutableSet<String>
    ): String {
        while (true) {
            val candidate = ImageStorageService.buildManagedRelativePath(assetKind, extensionFor(rawRef))
            if (!claimedRelativePaths.add(candidate)) continue
            val exists = ImageStorageService.hasRelativePath(context, targetRootId, candidate)
            if (!exists) return candidate
        }
    }

    private fun extensionFor(rawRef: String): String = rawRef.substringAfterLast('.', "jpg").substringBefore('?').lowercase()
        .takeIf { it in setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "heif") } ?: "jpg"
}
