package be.wolf.metalfinds.data

object BatchTagEditPolicy {
    fun addTag(tagsCsv: String, tagToAdd: String): String {
        val base = parse(tagsCsv).toMutableSet()
        val normalized = tagToAdd.trim().lowercase()
        if (normalized.isNotBlank()) base += normalized
        return base.sorted().joinToString(",")
    }

    fun removeTag(tagsCsv: String, tagToRemove: String): String {
        val base = parse(tagsCsv).toMutableSet()
        base.remove(tagToRemove.trim().lowercase())
        return base.sorted().joinToString(",")
    }

    private fun parse(tagsCsv: String): List<String> =
        tagsCsv.split(',').map { it.trim().lowercase() }.filter { it.isNotBlank() }
}
