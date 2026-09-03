package be.wolf.metalfinds.data

object ZoneListPresentationPolicy {
    fun findCountsByZoneName(finds: List<FindEntity>): Map<String, Int> =
        finds.groupingBy { it.zoneName.trim().lowercase() }
            .eachCount()

    fun sortByFindCount(
        zones: List<ZoneEntity>,
        findCountsByZoneName: Map<String, Int>,
        descending: Boolean
    ): List<ZoneEntity> {
        val comparator = if (descending) {
            compareByDescending<ZoneEntity> { findCountsByZoneName[it.name.trim().lowercase()] ?: 0 }
                .thenBy { it.name.lowercase() }
        } else {
            compareBy<ZoneEntity> { findCountsByZoneName[it.name.trim().lowercase()] ?: 0 }
                .thenBy { it.name.lowercase() }
        }
        return zones.sortedWith(comparator)
    }
}
