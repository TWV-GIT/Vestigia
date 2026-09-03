package be.wolf.metalfinds.data

object FilterSuggestionPolicy {
    fun tagSuggestionsFromCsv(values: List<String>): List<String> {
        val frequencyByNormalized = linkedMapOf<String, Int>()
        val displayByNormalized = linkedMapOf<String, String>()

        values.asSequence()
            .flatMap { csv ->
                csv.split(',')
                    .asSequence()
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
            }
            .forEach { rawTag ->
                val normalized = rawTag.lowercase()
                displayByNormalized.putIfAbsent(normalized, rawTag)
                frequencyByNormalized[normalized] = (frequencyByNormalized[normalized] ?: 0) + 1
            }

        return frequencyByNormalized.entries
            .sortedWith(
                compareByDescending<Map.Entry<String, Int>> { it.value }
                    .thenBy { it.key }
            )
            .mapNotNull { entry -> displayByNormalized[entry.key] }
    }

    fun groupSuggestions(values: List<String?>): List<String> =
        values.asSequence()
            .map { it?.trim().orEmpty() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
            .toList()
}
