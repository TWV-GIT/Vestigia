package be.wolf.metalfinds.data

enum class MapBaseLayer(val storageValue: String) {
    OSM("osm"),
    MAPTILER("maptiler"),
    HISTCART("histcart"),
    ORTHOPHOTO("orthophoto"),
    ORTHOPHOTO_PARCELS("orthophoto_parcels"),
    HILLSHADE("hillshade"),
    SKYVIEW("skyview"),
    PARCELS("parcels"),
    NL_ORTHOPHOTO("nl_orthophoto"),
    NL_BRT("nl_brt"),
    NL_HILLSHADE("nl_hillshade");

    companion object {
        fun fromStorageValue(value: String?): MapBaseLayer {
            return when (value) {
                PARCELS.storageValue -> ORTHOPHOTO_PARCELS
                else -> entries.firstOrNull { it.storageValue == value } ?: OSM
            }
        }
    }
}
