package be.wolf.metalfinds.data

sealed class ReadyGateFailure(val reason: String) {
    data object MissingPhoto : ReadyGateFailure("missing_photo")
    data object MissingLocation : ReadyGateFailure("missing_location")
    data object LowGpsAccuracy : ReadyGateFailure("low_gps_accuracy")
    data object EmptyTags : ReadyGateFailure("empty_tags")
    data object MissingZoneAssignment : ReadyGateFailure("missing_zone_assignment")
}

data class ReadyGateResult(
    val ok: Boolean,
    val failures: List<ReadyGateFailure>
)

object ReadyGate {
    private const val MAX_ACCURACY_METERS = 25f

    fun evaluate(find: FindEntity): ReadyGateResult {
        val failures = mutableListOf<ReadyGateFailure>()

        if (find.photoUri.isNullOrBlank()) failures += ReadyGateFailure.MissingPhoto

        val hasLocation = find.latitude != null && find.longitude != null
        if (!hasLocation) failures += ReadyGateFailure.MissingLocation

        val accuracy = find.gpsAccuracyMeters
        if (accuracy == null || accuracy > MAX_ACCURACY_METERS) {
            failures += ReadyGateFailure.LowGpsAccuracy
        }

        val tags = find.tagsCsv.split(',').map { it.trim() }.filter { it.isNotBlank() }
        if (tags.isEmpty()) failures += ReadyGateFailure.EmptyTags

        val zoneName = find.zoneName.trim()
        if (zoneName.isBlank() || zoneName.equals("undefined", ignoreCase = true)) {
            failures += ReadyGateFailure.MissingZoneAssignment
        }

        return ReadyGateResult(ok = failures.isEmpty(), failures = failures)
    }
}
