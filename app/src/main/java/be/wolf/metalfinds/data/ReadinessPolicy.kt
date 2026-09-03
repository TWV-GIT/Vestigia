package be.wolf.metalfinds.data

enum class ReadinessReason(val wireValue: String) {
    MISSING_FIND_TIMESTAMP("missing_find_timestamp"),
    PHOTO_REQUIRED("photo_required"),
    MISSING_ZONE_ASSIGNMENT("missing_zone_assignment")
}

data class ReadinessCheck(
    val isReady: Boolean,
    val reasons: List<ReadinessReason>
)

object ReadinessPolicy {
    private fun hasAssignedZone(find: FindEntity): Boolean {
        val zone = find.zoneName.trim()
        return zone.isNotBlank() && !zone.equals("undefined", ignoreCase = true)
    }

    fun evaluate(find: FindEntity): ReadinessCheck {
        val reasons = buildList {
            if (find.foundAt <= 0L) add(ReadinessReason.MISSING_FIND_TIMESTAMP)
            if (find.photoUri.isNullOrBlank()) add(ReadinessReason.PHOTO_REQUIRED)
            if (!hasAssignedZone(find)) add(ReadinessReason.MISSING_ZONE_ASSIGNMENT)
        }
        return ReadinessCheck(isReady = reasons.isEmpty(), reasons = reasons)
    }
}
