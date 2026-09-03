package be.wolf.metalfinds.data

enum class PrimaryTab {
    FINDS,
    ZONES
}

object PrimaryNavPolicy {
    private const val ROUTE_FINDS = "finds"
    private const val ROUTE_ZONES = "zones"
    private const val ROUTE_MAP = "map"
    private const val ROUTE_FIND_DETAIL = "find-detail"
    private const val ROUTE_CAMERA_CAPTURE = "camera-capture"
    private const val ROUTE_ZONE_FORM = "zone-form"

    fun selectedTab(route: String?): PrimaryTab? {
        val normalized = route?.substringBefore("?") ?: return null
        return when {
            normalized == ROUTE_FINDS || normalized.startsWith("$ROUTE_FIND_DETAIL/") ||
                normalized.startsWith(ROUTE_CAMERA_CAPTURE) -> PrimaryTab.FINDS
            normalized == ROUTE_ZONES || normalized == ROUTE_MAP || normalized.startsWith("$ROUTE_ZONE_FORM/") -> PrimaryTab.ZONES
            else -> null
        }
    }

    fun shouldShowBottomTabs(route: String?): Boolean {
        val normalized = route?.substringBefore("?") ?: return false
        return normalized == ROUTE_FINDS || normalized == ROUTE_ZONES || normalized == ROUTE_MAP
    }
}
