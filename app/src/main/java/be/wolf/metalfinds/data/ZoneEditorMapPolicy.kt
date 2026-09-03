package be.wolf.metalfinds.data

data class ZoneEditorCenter(
    val latitude: Double,
    val longitude: Double,
    val usedGpsFix: Boolean
)

object ZoneEditorMapPolicy {
    fun initialCenter(latitude: Double?, longitude: Double?): ZoneEditorCenter {
        return if (latitude != null && longitude != null) {
            ZoneEditorCenter(latitude = latitude, longitude = longitude, usedGpsFix = true)
        } else {
            ZoneEditorCenter(latitude = 50.0, longitude = 4.0, usedGpsFix = false)
        }
    }
}
