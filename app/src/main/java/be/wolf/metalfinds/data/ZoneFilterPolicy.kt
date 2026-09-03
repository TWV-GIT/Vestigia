package be.wolf.metalfinds.data

object ZoneFilterPolicy {
    fun matches(
        tagsCsv: String,
        groupName: String?,
        tagFilter: String,
        excludeTagFilter: String = "",
        groupFilter: String,
        name: String? = null,
        nameFilter: String = ""
    ): Boolean {
        val baseMatch = FindFilterPolicy.matches(
            tagsCsv = tagsCsv,
            groupName = groupName,
            status = "draft",
            zoneName = null,
            tagFilter = tagFilter,
            excludeTagFilter = excludeTagFilter,
            groupFilter = groupFilter
        )

        val normalizedNameFilters = TagPickerPolicy.parseCsv(nameFilter).ifEmpty {
            nameFilter.trim().takeIf { it.isNotBlank() }?.let(::listOf) ?: emptyList()
        }
        val nameMatches = normalizedNameFilters.isEmpty() ||
            normalizedNameFilters.any { filter -> name.orEmpty().contains(filter, ignoreCase = true) }

        return baseMatch && nameMatches
    }
}
