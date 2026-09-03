package be.wolf.metalfinds.data

object ZoneBatchEditPolicy {

    fun addTag(zones: List<ZoneEntity>, selectedZoneIds: Set<String>, tagToAdd: String): List<ZoneEntity> {
        return zones.map { zone ->
            if (zone.id !in selectedZoneIds) return@map zone
            zone.copy(tagsCsv = BatchTagEditPolicy.addTag(zone.tagsCsv, tagToAdd))
        }
    }

    fun removeTag(zones: List<ZoneEntity>, selectedZoneIds: Set<String>, tagToRemove: String): List<ZoneEntity> {
        return zones.map { zone ->
            if (zone.id !in selectedZoneIds) return@map zone
            zone.copy(tagsCsv = BatchTagEditPolicy.removeTag(zone.tagsCsv, tagToRemove))
        }
    }

    fun applyGroup(zones: List<ZoneEntity>, selectedZoneIds: Set<String>, groupName: String): List<ZoneEntity> {
        val normalizedGroup = groupName.trim()
        if (normalizedGroup.isBlank()) return zones
        return zones.map { zone ->
            if (zone.id !in selectedZoneIds) return@map zone
            zone.copy(groupName = normalizedGroup)
        }
    }
}
