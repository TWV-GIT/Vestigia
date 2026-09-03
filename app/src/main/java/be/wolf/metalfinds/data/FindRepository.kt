package be.wolf.metalfinds.data

import java.util.UUID

class FindRepository(
    private val dao: FindDao,
    private val imageDao: FindImageDao
) {
    suspend fun updateEditableFields(
        id: String,
        tagsCsv: String,
        notes: String,
        groupName: String,
        acquiredAt: Long?,
        currentStatus: String,
        nextStatus: String,
        updatedAt: Long
    ) {
        val normalizedStatus = nextStatus.trim().lowercase()
        FindStatusPolicy.requireAllowed(currentStatus, normalizedStatus)

        if (normalizedStatus == FindStatusPolicy.READY) {
            val entity = requireNotNull(dao.getById(id)) { "Find not found: $id" }
            val readiness = ReadinessPolicy.evaluate(
                entity.copy(
                    tagsCsv = tagsCsv,
                    notes = notes,
                    groupName = groupName,
                    acquiredAt = acquiredAt,
                    status = normalizedStatus
                )
            )
            require(readiness.isReady) {
                "Cannot set Ready: ${readiness.reasons.joinToString("; ") { it.wireValue }}"
            }
        }

        dao.updateEditableFields(
            id = id,
            tagsCsv = tagsCsv,
            notes = notes,
            status = normalizedStatus,
            groupName = groupName,
            acquiredAt = acquiredAt,
            updatedAt = updatedAt
        )
    }

    suspend fun deleteFind(id: String, deleteAsset: (String) -> Unit = {}) {
        deleteFinds(listOf(id), deleteAsset)
    }

    suspend fun deleteFinds(ids: Collection<String>, deleteAsset: (String) -> Unit = {}) {
        ids.distinct().forEach { id ->
            val find = dao.getById(id)
            val images = imageDao.getByFindId(id)
            val managedRefsToDelete = safeManagedAssetRefsForDeletedFind(
                find = find,
                images = images,
                otherFinds = dao.getAll().filterNot { it.id == id },
                otherImages = imageDao.getAll().filterNot { it.findId == id }
            )

            imageDao.deleteByFindId(id)
            dao.deleteById(id)

            managedRefsToDelete.forEach(deleteAsset)
        }
    }

    private fun safeManagedAssetRefsForDeletedFind(
        find: FindEntity?,
        images: List<FindImageEntity>,
        otherFinds: List<FindEntity>,
        otherImages: List<FindImageEntity>
    ): List<String> {
        val referencedElsewhere = buildSet {
            otherFinds.mapNotNullTo(this) { managedStorageRefIdentity(it.photoUri) }
            otherImages.forEach { image ->
                managedStorageRefIdentity(image.imageUri)?.let(this::add)
                managedStorageRefIdentity(image.sourceImageUri)?.let(this::add)
            }
        }

        return buildList {
            managedStorageRefCandidate(find?.photoUri)?.let(this::add)
            images.forEach { image ->
                managedStorageRefCandidate(image.imageUri)?.let(this::add)
                managedStorageRefCandidate(image.sourceImageUri)?.let(this::add)
            }
        }
            .distinctBy(ManagedStorageRefCandidate::identity)
            .filterNot { it.identity in referencedElsewhere }
            .map(ManagedStorageRefCandidate::raw)
    }

    private fun safeManagedAssetRefsForDeletedImage(
        deletedImage: FindImageEntity?,
        currentFindPhotoUri: String?,
        fallbackPhotoUri: String?,
        otherFinds: List<FindEntity>,
        otherImages: List<FindImageEntity>
    ): List<String> {
        if (deletedImage == null) return emptyList()

        val referencedElsewhere = buildSet {
            otherFinds.mapNotNullTo(this) { managedStorageRefIdentity(it.photoUri) }
            otherImages.forEach { image ->
                managedStorageRefIdentity(image.imageUri)?.let(this::add)
                managedStorageRefIdentity(image.sourceImageUri)?.let(this::add)
            }
            managedStorageRefIdentity(fallbackPhotoUri)?.let(this::add)
        }

        return buildList {
            managedStorageRefCandidate(deletedImage.imageUri)?.let(this::add)
            managedStorageRefCandidate(deletedImage.sourceImageUri)?.let(this::add)
            if (currentFindPhotoUri == deletedImage.imageUri) {
                managedStorageRefCandidate(currentFindPhotoUri)?.let(this::add)
            }
        }
            .distinctBy(ManagedStorageRefCandidate::identity)
            .filterNot { it.identity in referencedElsewhere }
            .map(ManagedStorageRefCandidate::raw)
    }

    private fun managedStorageRefCandidate(raw: String?): ManagedStorageRefCandidate? {
        val identity = managedStorageRefIdentity(raw) ?: return null
        return ManagedStorageRefCandidate(raw = requireNotNull(raw), identity = identity)
    }

    private fun managedStorageRefIdentity(raw: String?): String? =
        ImageStorageService.parseStorageReference(raw)?.let { parsed ->
            if (parsed.usesLegacyImplicitRoot) {
                "storage://legacy-implicit/${parsed.relativePath}"
            } else {
                ImageStorageService.createStorageReference(parsed.rootId, parsed.relativePath)
            }
        }

    private data class ManagedStorageRefCandidate(
        val raw: String,
        val identity: String
    )

    suspend fun updateAcquisitionTime(id: String, acquiredAt: Long, updatedAt: Long) {
        require(acquiredAt > 0L) { "Acquisition time must be a positive epoch value" }
        dao.updateAcquisitionTime(id = id, acquiredAt = acquiredAt, updatedAt = updatedAt)
    }

    suspend fun deleteImageRecord(findId: String, imageId: String, deleteAsset: (String) -> Unit = {}) {
        val now = System.currentTimeMillis()
        val currentFind = dao.getById(findId)
        val deletedImage = imageDao.getById(imageId)
        val fallback = if (currentFind?.photoUri == deletedImage?.imageUri) {
            imageDao.getLatestByFindIdExcluding(findId, imageId)
        } else {
            null
        }
        val managedRefsToDelete = safeManagedAssetRefsForDeletedImage(
            deletedImage = deletedImage,
            currentFindPhotoUri = currentFind?.photoUri,
            fallbackPhotoUri = fallback?.imageUri,
            otherFinds = dao.getAll().filterNot { it.id == findId },
            otherImages = imageDao.getAll().filterNot { it.id == imageId }
        )

        imageDao.deleteById(imageId)

        if (currentFind?.photoUri == deletedImage?.imageUri) {
            dao.setPhotoUri(findId, fallback?.imageUri, fallback?.storagePath, now)
        }

        managedRefsToDelete.forEach(deleteAsset)
    }

    suspend fun attachImageRecord(findId: String, imageUri: String, sourceImageUri: String? = null) {
        val now = System.currentTimeMillis()
        val entity = requireNotNull(dao.getById(findId)) { "Find not found: $findId" }
        imageDao.upsert(
            FindImageEntity(
                id = UUID.randomUUID().toString(),
                findId = findId,
                imageUri = imageUri,
                storagePath = ImageStorageService.relativePathFromReference(imageUri),
                sourceImageUri = sourceImageUri,
                createdAt = now,
                updatedAt = now
            )
        )
        if (entity.photoUri.isNullOrBlank()) {
            dao.upsert(entity.copy(photoUri = imageUri, photoStoragePath = ImageStorageService.relativePathFromReference(imageUri), updatedAt = now))
        }
    }

}
