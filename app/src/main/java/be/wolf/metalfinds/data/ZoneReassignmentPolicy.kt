package be.wolf.metalfinds.data

object ZoneReassignmentPolicy {

    data class ReassignmentOptions(
        val resetReadyStatusWhenZoneBecomesUndefined: Boolean = false
    )

    fun resolveZoneName(
        latitude: Double?,
        longitude: Double?,
        zones: List<ZoneEntity>
    ): String {
        if (latitude == null || longitude == null) return UNDEFINED_ZONE_NAME
        val point = ZonePoint(latitude = latitude, longitude = longitude)

        val selected = zones.mapNotNull { zone ->
            val polygon = ZonePolygon.fromStored(zone.polygonDraft, zone.polygonJson)
            if (!ZonePolygon.containsPoint(point, polygon)) return@mapNotNull null
            Triple(zone, zone.updatedAt, ZonePolygon.computeArea(polygon).squareMeters)
        }.sortedWith(
            compareByDescending<Triple<ZoneEntity, Long, Double>> { it.second }
                .thenBy { it.third }
                .thenBy { it.first.id }
        ).firstOrNull()?.first

        return selected?.name?.takeIf { it.isNotBlank() } ?: UNDEFINED_ZONE_NAME
    }

    fun reassignFindsToZones(
        finds: List<FindEntity>,
        zones: List<ZoneEntity>,
        updatedAt: Long,
        options: ReassignmentOptions = ReassignmentOptions()
    ): List<FindEntity> {
        return finds.map { find ->
            val resolvedZoneName = resolveZoneName(find.latitude, find.longitude, zones)
            if (find.zoneName == resolvedZoneName) {
                find
            } else {
                val shouldResetReadyStatus =
                    options.resetReadyStatusWhenZoneBecomesUndefined &&
                        resolvedZoneName == UNDEFINED_ZONE_NAME &&
                        find.zoneName != UNDEFINED_ZONE_NAME &&
                        find.status.trim().lowercase() == FindStatusPolicy.READY

                find.copy(
                    zoneName = resolvedZoneName,
                    status = if (shouldResetReadyStatus) FindStatusPolicy.DRAFT else find.status,
                    updatedAt = updatedAt
                )
            }
        }
    }

    const val UNDEFINED_ZONE_NAME = "undefined"
}
