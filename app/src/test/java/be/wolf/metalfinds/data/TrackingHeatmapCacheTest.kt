package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class TrackingHeatmapCacheTest {

    private fun log(
        id: String = "log-1",
        zoneId: String = "zone-1",
        timestamp: Long = 1_000L,
        latitude: Double = 50.85,
        longitude: Double = 4.35,
        accuracyMeters: Float? = 5f,
        trackingSessionId: String = "session-1",
        captureIntervalMillis: Long = 10_000L
    ) = TrackingLogEntity(
        id = id,
        zoneId = zoneId,
        timestamp = timestamp,
        latitude = latitude,
        longitude = longitude,
        accuracyMeters = accuracyMeters,
        trackingSessionId = trackingSessionId,
        captureIntervalMillis = captureIntervalMillis
    )

    @Test
    fun `fingerprint is stable for the same logs`() {
        val logs = listOf(log(id = "a"), log(id = "b", timestamp = 2_000L))
        assertEquals(TrackingPolicy.fingerprint(logs), TrackingPolicy.fingerprint(logs))
    }

    @Test
    fun `fingerprint ignores ordering`() {
        val first = listOf(log(id = "a"), log(id = "b", timestamp = 2_000L))
        assertEquals(TrackingPolicy.fingerprint(first), TrackingPolicy.fingerprint(first.reversed()))
    }

    @Test
    fun `fingerprint changes when a log is added`() {
        val first = listOf(log(id = "a"))
        val second = first + log(id = "b", timestamp = 2_000L)
        assertNotEquals(TrackingPolicy.fingerprint(first), TrackingPolicy.fingerprint(second))
    }

    @Test
    fun `fingerprint changes when a log is removed`() {
        val full = listOf(log(id = "a"), log(id = "b", timestamp = 2_000L))
        assertNotEquals(TrackingPolicy.fingerprint(full), TrackingPolicy.fingerprint(full.drop(1)))
    }

    @Test
    fun `fingerprint reacts to every field that affects rendering`() {
        val base = listOf(log())
        listOf(
            listOf(log(id = "other")),
            listOf(log(zoneId = "zone-2")),
            listOf(log(timestamp = 9_999L)),
            listOf(log(latitude = 50.8501)),
            listOf(log(longitude = 4.3501)),
            listOf(log(accuracyMeters = 9f)),
            listOf(log(accuracyMeters = null)),
            listOf(log(trackingSessionId = "session-2")),
            listOf(log(captureIntervalMillis = 60_000L))
        ).forEach { changed ->
            assertNotEquals(
                "fingerprint did not react to ${changed.single()}",
                TrackingPolicy.fingerprint(base),
                TrackingPolicy.fingerprint(changed)
            )
        }
    }

    @Test
    fun `fingerprint distinguishes a swapped pair of values`() {
        // Sum alone would collide here; the XOR term and the mixing step break the tie.
        val first = listOf(log(id = "a", timestamp = 10L), log(id = "b", timestamp = 20L))
        val second = listOf(log(id = "a", timestamp = 20L), log(id = "b", timestamp = 10L))
        assertNotEquals(TrackingPolicy.fingerprint(first), TrackingPolicy.fingerprint(second))
    }

    @Test
    fun `fingerprint of no logs is stable`() {
        assertEquals(TrackingPolicy.fingerprint(emptyList()), TrackingPolicy.fingerprint(emptyList()))
        assertNotEquals(TrackingPolicy.fingerprint(emptyList()), TrackingPolicy.fingerprint(listOf(log())))
    }

    @Test
    fun `cache key separates zones tile sizes logs and outlines`() {
        val base = TrackingHeatmapCache.cacheKey("zone-1", 20, "fp-a", "poly-a")

        assertNotEquals(base, TrackingHeatmapCache.cacheKey("zone-2", 20, "fp-a", "poly-a"))
        assertNotEquals(base, TrackingHeatmapCache.cacheKey("zone-1", 40, "fp-a", "poly-a"))
        assertNotEquals(base, TrackingHeatmapCache.cacheKey("zone-1", 20, "fp-b", "poly-a"))
        assertNotEquals(base, TrackingHeatmapCache.cacheKey("zone-1", 20, "fp-a", "poly-b"))
        assertEquals(base, TrackingHeatmapCache.cacheKey("zone-1", 20, "fp-a", "poly-a"))
    }

    @Test
    fun `polygon fingerprint reacts to shape changes`() {
        val square = listOf(
            ZonePoint(50.0, 4.0),
            ZonePoint(50.0, 4.001),
            ZonePoint(50.001, 4.001),
            ZonePoint(50.001, 4.0)
        )
        val moved = square.dropLast(1) + ZonePoint(50.002, 4.0)

        assertEquals(
            TrackingHeatmapCache.polygonFingerprint(square),
            TrackingHeatmapCache.polygonFingerprint(square)
        )
        assertNotEquals(
            TrackingHeatmapCache.polygonFingerprint(square),
            TrackingHeatmapCache.polygonFingerprint(moved)
        )
        assertNotEquals(
            TrackingHeatmapCache.polygonFingerprint(square),
            TrackingHeatmapCache.polygonFingerprint(square.dropLast(1))
        )
        assertEquals("0", TrackingHeatmapCache.polygonFingerprint(emptyList()))
    }

    @Test
    fun `polygon fingerprint distinguishes reordered points`() {
        val square = listOf(
            ZonePoint(50.0, 4.0),
            ZonePoint(50.0, 4.001),
            ZonePoint(50.001, 4.001)
        )
        assertNotEquals(
            TrackingHeatmapCache.polygonFingerprint(square),
            TrackingHeatmapCache.polygonFingerprint(square.reversed())
        )
    }
}
