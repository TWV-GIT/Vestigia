package be.wolf.metalfinds.data

object ZoneAssignmentPolicy {

    fun assignZoneIdOrNull(
        latitude: Double?,
        longitude: Double?,
        zones: List<ZoneEntity>
    ): String? {
        if (latitude == null || longitude == null) return null
        val target = ZonePoint(latitude = latitude, longitude = longitude)

        return zones.firstOrNull { zone ->
            val polygon = ZonePolygon.fromStored(zone.polygonDraft, zone.polygonJson)
            ZonePolygon.containsPoint(target, polygon)
        }?.id
    }
}
