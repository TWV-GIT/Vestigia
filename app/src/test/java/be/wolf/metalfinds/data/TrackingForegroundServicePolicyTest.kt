package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrackingForegroundServicePolicyTest {

    @Test
    fun `starting from idle persists active started state`() {
        assertEquals(
            TrackingForegroundServicePolicy.PersistenceSnapshot(
                trackingActive = true,
                status = TrackingForegroundServicePolicy.PersistedStatus.STARTED
            ),
            TrackingForegroundServicePolicy.persistenceOnStart(alreadyRunning = false)
        )
    }

    @Test
    fun `repeated start does not rewrite persisted start state`() {
        assertNull(TrackingForegroundServicePolicy.persistenceOnStart(alreadyRunning = true))
    }

    @Test
    fun `stop persists inactive stopped state`() {
        assertEquals(
            TrackingForegroundServicePolicy.PersistenceSnapshot(
                trackingActive = false,
                status = TrackingForegroundServicePolicy.PersistedStatus.STOPPED
            ),
            TrackingForegroundServicePolicy.persistenceOnStop()
        )
    }

    @Test
    fun `fix status preserves actionable messages and clears stale warnings after inside-zone save`() {
        assertEquals(
            TrackingForegroundServicePolicy.PersistedStatus.PERMISSION_DENIED,
            TrackingForegroundServicePolicy.statusForFix(
                state = LocationCaptureState.PERMISSION_DENIED,
                isInsideZone = false
            )
        )
        assertEquals(
            TrackingForegroundServicePolicy.PersistedStatus.WAITING_FIX,
            TrackingForegroundServicePolicy.statusForFix(
                state = LocationCaptureState.UNAVAILABLE,
                isInsideZone = false
            )
        )
        assertEquals(
            TrackingForegroundServicePolicy.PersistedStatus.OUTSIDE_ZONES,
            TrackingForegroundServicePolicy.statusForFix(
                state = LocationCaptureState.EXACT,
                isInsideZone = false
            )
        )
        assertEquals(
            TrackingForegroundServicePolicy.PersistedStatus.STARTED,
            TrackingForegroundServicePolicy.statusForFix(
                state = LocationCaptureState.EXACT,
                isInsideZone = true
            )
        )
    }
}
