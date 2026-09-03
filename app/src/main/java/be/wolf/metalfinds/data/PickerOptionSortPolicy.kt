package be.wolf.metalfinds.data

/** How the value picker orders its options. */
enum class PickerSortMode { Popular, Recent, Alphabetical }

/** One selectable value plus how often it occurs in the collection. */
data class PickerOption(val value: String, val count: Int)

/**
 * Merges the "most popular" and "most recent" views of the same values into a single ordered list.
 *
 * The two inputs come from different projections of the collection and can disagree on membership,
 * so options are unioned case-insensitively: counts come from the popular projection (0 when a value
 * only appears in the recent projection) and recency comes from the position in [recentValues].
 */
object PickerOptionSortPolicy {
    fun orderedOptions(
        popularValues: List<Pair<String, Int>>,
        recentValues: List<String>,
        mode: PickerSortMode,
        reversed: Boolean = false
    ): List<PickerOption> {
        val labels = LinkedHashMap<String, String>()
        val counts = LinkedHashMap<String, Int>()

        popularValues.forEach { (value, count) ->
            val key = value.lowercase()
            labels.putIfAbsent(key, value)
            counts[key] = maxOf(counts[key] ?: 0, count)
        }
        recentValues.forEach { value ->
            val key = value.lowercase()
            labels.putIfAbsent(key, value)
            counts.putIfAbsent(key, 0)
        }

        val recencyIndex = HashMap<String, Int>()
        recentValues.forEachIndexed { index, value ->
            recencyIndex.putIfAbsent(value.lowercase(), index)
        }

        val keyed = labels.map { (key, label) -> key to PickerOption(value = label, count = counts[key] ?: 0) }

        // Ties break on the lowercase key so the order never depends on map iteration quirks.
        val ordered = when (mode) {
            PickerSortMode.Popular -> keyed.sortedWith(
                compareByDescending<Pair<String, PickerOption>> { it.second.count }.thenBy { it.first }
            )
            PickerSortMode.Recent -> keyed.sortedWith(
                compareBy<Pair<String, PickerOption>> { recencyIndex[it.first] ?: Int.MAX_VALUE }.thenBy { it.first }
            )
            PickerSortMode.Alphabetical -> keyed.sortedBy { it.first }
        }.map { it.second }

        return if (reversed) ordered.reversed() else ordered
    }

    /** Case-insensitive substring match against the option label. */
    fun filterByQuery(options: List<PickerOption>, query: String): List<PickerOption> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return options
        return options.filter { it.value.contains(trimmed, ignoreCase = true) }
    }
}
