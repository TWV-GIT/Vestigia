package be.wolf.metalfinds.data

data class PopularTag(val tag: String, val count: Int)

object TagPickerPolicy {
    fun sanitize(raw: String): String =
        raw
            .replace(',', ' ')
            .trim()
            .replace(Regex("\\s+"), " ")

    fun parseCsv(csv: String): List<String> =
        csv.split(',')
            .map(::sanitize)
            .filter { it.isNotBlank() }

    fun addTag(existingCsv: String, candidateTag: String): String {
        val normalized = sanitize(candidateTag)
        if (normalized.isBlank()) return parseCsv(existingCsv).joinToString(",")

        val merged = LinkedHashMap<String, String>()
        parseCsv(existingCsv).forEach { merged.putIfAbsent(it.lowercase(), it) }
        merged.putIfAbsent(normalized.lowercase(), normalized)
        return merged.values.joinToString(",")
    }

    fun removeTag(existingCsv: String, candidateTag: String): String {
        val normalized = sanitize(candidateTag)
        if (normalized.isBlank()) return parseCsv(existingCsv).joinToString(",")
        return parseCsv(existingCsv)
            .filterNot { it.equals(normalized, ignoreCase = true) }
            .joinToString(",")
    }

    fun toggleTag(existingCsv: String, candidateTag: String): String {
        val normalized = sanitize(candidateTag)
        if (normalized.isBlank()) return parseCsv(existingCsv).joinToString(",")
        val exists = parseCsv(existingCsv).any { it.equals(normalized, ignoreCase = true) }
        return if (exists) removeTag(existingCsv, normalized) else addTag(existingCsv, normalized)
    }

    fun availableTagsForRemoval(tagCsvValues: List<String>): List<PopularTag> = popularTags(tagCsvValues)

    fun subtractTags(sourceCsv: String, blockedCsv: String): String {
        val blocked = parseCsv(blockedCsv)
        return parseCsv(sourceCsv)
            .filterNot { source -> blocked.any { candidate -> candidate.equals(source, ignoreCase = true) } }
            .joinToString(",")
    }

    fun popularTags(tagCsvValues: List<String>): List<PopularTag> {
        val counts = linkedMapOf<String, Pair<String, Int>>()
        tagCsvValues.forEach { csv ->
            parseCsv(csv).forEach { tag ->
                val key = tag.lowercase()
                val prior = counts[key]
                counts[key] = (prior?.first ?: tag) to ((prior?.second ?: 0) + 1)
            }
        }

        return counts.values
            .map { PopularTag(tag = it.first, count = it.second) }
            .sortedWith(compareByDescending<PopularTag> { it.count }.thenBy { it.tag.lowercase() })
    }

    fun recentTags(tagCsvValuesOrderedByRecency: List<String>): List<String> {
        val seen = LinkedHashSet<String>()
        val ordered = mutableListOf<String>()

        tagCsvValuesOrderedByRecency.forEach { csv ->
            parseCsv(csv).forEach { tag ->
                val key = tag.lowercase()
                if (seen.add(key)) ordered += tag
            }
        }

        return ordered
    }

    fun popularValues(values: List<String>): List<PopularTag> {
        val counts = linkedMapOf<String, Pair<String, Int>>()
        values.forEach { raw ->
            val value = sanitize(raw)
            if (value.isBlank()) return@forEach
            val key = value.lowercase()
            val prior = counts[key]
            counts[key] = (prior?.first ?: value) to ((prior?.second ?: 0) + 1)
        }
        return counts.values
            .map { PopularTag(tag = it.first, count = it.second) }
            .sortedWith(compareByDescending<PopularTag> { it.count }.thenBy { it.tag.lowercase() })
    }

    fun recentValues(valuesOrderedByRecency: List<String>): List<String> {
        val seen = LinkedHashSet<String>()
        val ordered = mutableListOf<String>()
        valuesOrderedByRecency.forEach { raw ->
            val value = sanitize(raw)
            if (value.isBlank()) return@forEach
            val key = value.lowercase()
            if (seen.add(key)) ordered += value
        }
        return ordered
    }

    fun setSingleValue(candidate: String?): String = candidate?.let(::sanitize).orEmpty()
}
