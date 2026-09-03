package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Test

class TrackingLocationRequestPolicyTest {
    @Test
    fun `five second interval configures five second collection attempt without extra batching delay`() {
        val timing = TrackingLocationRequestPolicy.timingForInterval(5_000L)

        assertEquals(5_000L, timing.intervalMillis)
        assertEquals(5_000L, timing.minUpdateIntervalMillis)
        assertEquals(5_000L, timing.maxUpdateDelayMillis)
    }

    @Test
    fun `location request timing uses same interval clamp as tracking settings`() {
        val timing = TrackingLocationRequestPolicy.timingForInterval(1_000L)

        assertEquals(2_000L, timing.intervalMillis)
        assertEquals(2_000L, timing.minUpdateIntervalMillis)
        assertEquals(2_000L, timing.maxUpdateDelayMillis)
    }
}
