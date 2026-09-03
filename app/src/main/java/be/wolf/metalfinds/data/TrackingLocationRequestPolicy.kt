package be.wolf.metalfinds.data

object TrackingLocationRequestPolicy {
    data class Timing(
        val intervalMillis: Long,
        val minUpdateIntervalMillis: Long,
        val maxUpdateDelayMillis: Long
    )

    fun timingForInterval(intervalMillis: Long): Timing {
        val normalizedIntervalMillis = TrackingSettingsPolicy.intervalMillisFromSeconds(
            TrackingSettingsPolicy.intervalSecondsFromMillis(intervalMillis)
        )
        return Timing(
            intervalMillis = normalizedIntervalMillis,
            minUpdateIntervalMillis = normalizedIntervalMillis,
            maxUpdateDelayMillis = normalizedIntervalMillis
        )
    }
}
