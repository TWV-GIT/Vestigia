package be.wolf.metalfinds.data

object ExportImageProtectionPolicy {
    fun exportCutoff(find: FindEntity?): Long? {
        if (find == null) return null
        return if (find.status.trim().lowercase() == FindStatusPolicy.EXPORTED) {
            find.exportedAt ?: find.updatedAt
        } else {
            null
        }
    }

    fun protectedImageIds(find: FindEntity?, images: List<FindImageEntity>): Set<String> {
        val cutoff = exportCutoff(find) ?: return emptySet()
        return images.filter { image -> image.createdAt <= cutoff }.map { it.id }.toSet()
    }
}
