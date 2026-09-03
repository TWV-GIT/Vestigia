package be.wolf.metalfinds.data

object TrackingForegroundServicePolicy {
    enum class PersistedStatus {
        STARTED,
        STOPPED,
        OUTSIDE_ZONES,
        PERMISSION_DENIED,
        WAITING_FIX
    }

    data class PersistenceSnapshot(
        val trackingActive: Boolean,
        val status: PersistedStatus
    )

    fun persistenceOnStart(alreadyRunning: Boolean): PersistenceSnapshot? =
        if (alreadyRunning) {
            null
        } else {
            PersistenceSnapshot(
                trackingActive = true,
                status = PersistedStatus.STARTED
            )
        }

    fun persistenceOnStop(): PersistenceSnapshot =
        PersistenceSnapshot(
            trackingActive = false,
            status = PersistedStatus.STOPPED
        )

    fun statusForFix(state: LocationCaptureState, isInsideZone: Boolean): PersistedStatus = when (state) {
        LocationCaptureState.PERMISSION_DENIED -> PersistedStatus.PERMISSION_DENIED
        LocationCaptureState.UNAVAILABLE -> PersistedStatus.WAITING_FIX
        LocationCaptureState.EXACT -> if (isInsideZone) PersistedStatus.STARTED else PersistedStatus.OUTSIDE_ZONES
    }
}
