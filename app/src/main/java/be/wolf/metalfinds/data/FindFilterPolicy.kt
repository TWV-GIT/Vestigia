package be.wolf.metalfinds.data

object FindFilterPolicy {
    fun matches(
        tagsCsv: String,
        groupName: String?,
        tagFilter: String,
        excludeTagFilter: String = "",
        groupFilter: String,
        zoneName: String? = null,
        zoneNameFilter: String = "",
        status: String = "",
        includeDraft: Boolean = true,
        includeReady: Boolean = true,
        includeExported: Boolean = true
    ): Boolean {
        val normalizedTagFilters = TagPickerPolicy.parseCsv(tagFilter).ifEmpty {
            tagFilter.trim().takeIf { it.isNotBlank() }?.let(::listOf) ?: emptyList()
        }
        val normalizedExcludeTagFilters = TagPickerPolicy.parseCsv(excludeTagFilter).ifEmpty {
            excludeTagFilter.trim().takeIf { it.isNotBlank() }?.let(::listOf) ?: emptyList()
        }
        val normalizedGroupFilters = TagPickerPolicy.parseCsv(groupFilter).ifEmpty {
            groupFilter.trim().takeIf { it.isNotBlank() }?.let(::listOf) ?: emptyList()
        }
        val normalizedZoneFilters = TagPickerPolicy.parseCsv(zoneNameFilter).ifEmpty {
            zoneNameFilter.trim().takeIf { it.isNotBlank() }?.let(::listOf) ?: emptyList()
        }
        val availableTags = TagPickerPolicy.parseCsv(tagsCsv)

        val tagMatches = normalizedTagFilters.isEmpty() ||
            availableTags.any { candidate ->
                normalizedTagFilters.any { filter -> candidate.contains(filter, ignoreCase = true) }
            }

        val excludeTagMatches = normalizedExcludeTagFilters.isEmpty() ||
            availableTags.none { candidate ->
                normalizedExcludeTagFilters.any { filter -> candidate.contains(filter, ignoreCase = true) }
            }

        val groupMatches = normalizedGroupFilters.isEmpty() ||
            normalizedGroupFilters.any { filter -> (groupName ?: "").contains(filter, ignoreCase = true) }

        val zoneMatches = normalizedZoneFilters.isEmpty() ||
            normalizedZoneFilters.any { filter -> (zoneName ?: "").contains(filter, ignoreCase = true) }

        val statusMatches = when (status.trim().lowercase()) {
            "draft" -> includeDraft
            "ready" -> includeReady
            "exported" -> includeExported
            else -> true
        }

        return tagMatches && excludeTagMatches && groupMatches && zoneMatches && statusMatches
    }
}
