package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackingPolicyTest {

    @Test
    fun `trackedDurationMillis uses timestamps not current interval setting`() {
        val logs = listOf(
            log(timestamp = 0L),
            log(timestamp = 60_000L),
            log(timestamp = 120_000L)
        )

        assertEquals(120_000L, TrackingPolicy.trackedDurationMillis(logs))
    }

    @Test
    fun `trackedDurationMillis sums separate tracking sessions`() {
        val logs = listOf(
            log(timestamp = 0L, trackingSessionId = "session-a"),
            log(timestamp = 10_000L, trackingSessionId = "session-a"),
            log(timestamp = 3_600_000L, trackingSessionId = "session-b"),
            log(timestamp = 3_610_000L, trackingSessionId = "session-b")
        )

        assertEquals(20_000L, TrackingPolicy.trackedDurationMillis(logs))
    }

    @Test
    fun `trackedDurationMillis does not bridge leave and re-enter gap in same session`() {
        val logs = listOf(
            log(timestamp = 0L, trackingSessionId = "session-a", captureIntervalMillis = 60_000L),
            log(timestamp = 10_000L, trackingSessionId = "session-a", captureIntervalMillis = 60_000L),
            log(timestamp = 1_200_000L, trackingSessionId = "session-a", captureIntervalMillis = 60_000L),
            log(timestamp = 1_210_000L, trackingSessionId = "session-a", captureIntervalMillis = 60_000L)
        )

        assertEquals(20_000L, TrackingPolicy.trackedDurationMillis(logs))
    }

    @Test
    fun `trackedDurationMillis gives zero for a single ping visit`() {
        assertEquals(0L, TrackingPolicy.trackedDurationMillis(listOf(log(timestamp = 0L))))
    }

    @Test
    fun `trackedDurationMillis keeps interval changes contiguous when capture intervals were persisted`() {
        val logs = listOf(
            log(timestamp = 0L, trackingSessionId = "session-a", captureIntervalMillis = 60_000L),
            log(timestamp = 60_000L, trackingSessionId = "session-a", captureIntervalMillis = 60_000L),
            log(timestamp = 360_000L, trackingSessionId = "session-a", captureIntervalMillis = 300_000L),
            log(timestamp = 660_000L, trackingSessionId = "session-a", captureIntervalMillis = 300_000L)
        )

        assertEquals(660_000L, TrackingPolicy.trackedDurationMillis(logs))
    }

    @Test
    fun `trackedDurationMillis keeps high-interval session contiguous from stored intervals`() {
        val logs = listOf(
            log(timestamp = 0L, trackingSessionId = "session-a", captureIntervalMillis = 1_000_000L),
            log(timestamp = 999_000L, trackingSessionId = "session-a", captureIntervalMillis = 1_000_000L),
            log(timestamp = 1_998_000L, trackingSessionId = "session-a", captureIntervalMillis = 1_000_000L),
            log(timestamp = 2_997_000L, trackingSessionId = "session-a", captureIntervalMillis = 1_000_000L)
        )

        assertEquals(2_997_000L, TrackingPolicy.trackedDurationMillis(logs))
        assertEquals(
            2_997_000L,
            TrackingPolicy.buildHeatmapTiles(zoneId = "zone-1", logs = logs, tileSizeMeters = 20).single().trackedMillis
        )
    }

    @Test
    fun `trackedDurationMillis splits same-session logs when stored interval threshold is exceeded`() {
        val logs = listOf(
            log(timestamp = 0L, trackingSessionId = "session-a", captureIntervalMillis = 10_000L),
            log(timestamp = 10_000L, trackingSessionId = "session-a", captureIntervalMillis = 10_000L),
            log(timestamp = 20_000L, trackingSessionId = "session-a", captureIntervalMillis = 10_000L),
            log(timestamp = 70_001L, trackingSessionId = "session-a", captureIntervalMillis = 10_000L),
            log(timestamp = 80_001L, trackingSessionId = "session-a", captureIntervalMillis = 10_000L),
            log(timestamp = 90_001L, trackingSessionId = "session-a", captureIntervalMillis = 10_000L)
        )

        assertEquals(40_000L, TrackingPolicy.trackedDurationMillis(logs))
    }

    @Test
    fun `buildDeletionWindow returns full range when select all is enabled`() {
        val logs = listOf(log(timestamp = 10L), log(timestamp = 40L), log(timestamp = 30L))

        val window = TrackingPolicy.buildDeletionWindow(
            selectAll = true,
            allLogs = logs,
            startInclusive = null,
            endInclusive = null
        )

        assertNotNull(window)
        assertEquals(10L, window?.startInclusive)
        assertEquals(40L, window?.endInclusive)
    }

    @Test
    fun `buildDeletionWindow returns null for invalid manual range`() {
        val window = TrackingPolicy.buildDeletionWindow(
            selectAll = false,
            allLogs = listOf(log(timestamp = 10L)),
            startInclusive = 100L,
            endInclusive = 50L
        )

        assertNull(window)
    }

    @Test
    fun `buildTrackSegments splits logs by tracking session and gap`() {
        val logs = listOf(
            log(timestamp = 0L, trackingSessionId = "session-a", captureIntervalMillis = 60_000L),
            log(timestamp = 1L, trackingSessionId = "session-a", captureIntervalMillis = 60_000L),
            log(timestamp = 500_000L, trackingSessionId = "session-a", captureIntervalMillis = 60_000L),
            log(timestamp = 2L, trackingSessionId = "session-b", captureIntervalMillis = 60_000L)
        )

        val segments = TrackingPolicy.buildTrackSegments(logs)

        assertEquals(3, segments.size)
        assertEquals(listOf("session-a", "session-a"), segments[0].map { it.trackingSessionId })
        assertEquals(listOf("session-a"), segments[1].map { it.trackingSessionId })
        assertEquals(listOf("session-b"), segments[2].map { it.trackingSessionId })
    }

    @Test
    fun `buildHeatmapTiles groups nearby pings into same bucket`() {
        val logs = listOf(
            log(timestamp = 0L, latitude = 50.0, longitude = 4.0),
            log(timestamp = 1L, latitude = 50.0, longitude = 4.00001),
            log(timestamp = 2L, latitude = 50.0, longitude = 4.0004)
        )

        val tiles = TrackingPolicy.buildHeatmapTiles(
            zoneId = "zone-1",
            logs = logs,
            tileSizeMeters = 20
        )

        assertTrue(tiles.isNotEmpty())
        assertTrue(tiles.any { it.visitCount >= 2 })
    }

    @Test
    fun `buildHeatmapTiles uses stable world anchored buckets`() {
        val firstLogs = listOf(
            log(timestamp = 0L, latitude = 50.0, longitude = 4.0),
            log(timestamp = 1L, latitude = 50.0, longitude = 4.00001)
        )
        val secondLogs = listOf(
            log(timestamp = 2L, latitude = 50.0, longitude = 4.0),
            log(timestamp = 3L, latitude = 50.0, longitude = 4.0008)
        )

        val firstTile = TrackingPolicy.buildHeatmapTiles("zone-1", firstLogs, tileSizeMeters = 20).first()
        val secondTile = TrackingPolicy.buildHeatmapTiles("zone-1", secondLogs, tileSizeMeters = 20).first()

        assertEquals(firstTile.bucketX, secondTile.bucketX)
        assertEquals(firstTile.bucketY, secondTile.bucketY)
    }

    @Test
    fun `buildHeatmapTiles clips rendered polygon to zone bounds`() {
        val logs = listOf(log(timestamp = 0L, latitude = 50.0003, longitude = 4.0003))
        val zone = listOf(
            ZonePoint(50.0002, 4.0002),
            ZonePoint(50.0002, 4.00035),
            ZonePoint(50.00035, 4.00035),
            ZonePoint(50.00035, 4.0002)
        )

        val tiles = TrackingPolicy.buildHeatmapTiles(
            zoneId = "zone-1",
            logs = logs,
            tileSizeMeters = 30,
            zonePolygon = zone
        )

        assertEquals(1, tiles.size)
        assertTrue(tiles.single().corners.all { corner ->
            corner.latitude in 50.0002..50.00035 && corner.longitude in 4.0002..4.00035
        })
    }

    @Test
    fun `buildHeatmapTiles assigns full delta when consecutive pings stay in same square`() {
        val tile = TrackingPolicy.buildHeatmapTiles(
            zoneId = "zone-1",
            logs = listOf(
                log(timestamp = 0L, longitude = 4.0),
                log(timestamp = 10_000L, longitude = 4.0),
                log(timestamp = 20_000L, longitude = 4.0)
            ),
            tileSizeMeters = 20
        ).single()

        assertEquals(20_000L, tile.trackedMillis)
    }

    @Test
    fun `buildHeatmapTiles splits delta proportionally when consecutive pings cross two squares`() {
        val tiles = TrackingPolicy.buildHeatmapTiles(
            zoneId = "zone-1",
            logs = listOf(
                log(timestamp = 0L, latitude = 0.0, longitude = longitudeForMeters(1.0)),
                log(timestamp = 30_000L, latitude = 0.0, longitude = longitudeForMeters(31.0))
            ),
            tileSizeMeters = 20
        ).sortedBy { it.bucketX }

        assertEquals(2, tiles.size)
        assertEquals(19_000L, tiles[0].trackedMillis)
        assertEquals(11_000L, tiles[1].trackedMillis)
    }

    @Test
    fun `buildHeatmapTiles allocates tracked time to intermediate crossed squares`() {
        val tiles = TrackingPolicy.buildHeatmapTiles(
            zoneId = "zone-1",
            logs = listOf(
                log(timestamp = 0L, latitude = 0.0, longitude = longitudeForMeters(5.0)),
                log(timestamp = 60_000L, latitude = 0.0, longitude = longitudeForMeters(65.0))
            ),
            tileSizeMeters = 20
        ).sortedBy { it.bucketX }

        assertEquals(4, tiles.size)
        assertEquals(listOf(15_000L, 20_000L, 20_000L, 5_000L), tiles.map { it.trackedMillis })
    }

    @Test
    fun `buildHeatmapTiles does not bridge across visit or session breaks`() {
        val tiles = TrackingPolicy.buildHeatmapTiles(
            zoneId = "zone-1",
            logs = listOf(
                log(timestamp = 0L, longitude = 4.0, trackingSessionId = "session-a", captureIntervalMillis = 60_000L),
                log(timestamp = 10_000L, longitude = 4.0, trackingSessionId = "session-a", captureIntervalMillis = 60_000L),
                log(timestamp = 1_200_000L, longitude = 4.0003, trackingSessionId = "session-a", captureIntervalMillis = 60_000L),
                log(timestamp = 1_210_000L, longitude = 4.0003, trackingSessionId = "session-a", captureIntervalMillis = 60_000L),
                log(timestamp = 2_000_000L, longitude = 4.0006, trackingSessionId = "session-b", captureIntervalMillis = 60_000L),
                log(timestamp = 2_010_000L, longitude = 4.0006, trackingSessionId = "session-b", captureIntervalMillis = 60_000L)
            ),
            tileSizeMeters = 20
        )

        assertEquals(listOf(10_000L, 10_000L, 10_000L), tiles.sortedBy { it.bucketX }.map { it.trackedMillis })
    }

    @Test
    fun `buildHeatmapTiles bases intensity on tracked time instead of visit count`() {
        val tiles = TrackingPolicy.buildHeatmapTiles(
            zoneId = "zone-1",
            logs = listOf(
                log(timestamp = 0L, latitude = 0.0, longitude = longitudeForMeters(5.0), trackingSessionId = "brief"),
                log(timestamp = 1_000L, latitude = 0.0, longitude = longitudeForMeters(5.0), trackingSessionId = "brief"),
                log(timestamp = 2_000L, latitude = 0.0, longitude = longitudeForMeters(5.0), trackingSessionId = "brief"),
                log(timestamp = 100_000L, latitude = 0.0, longitude = longitudeForMeters(25.0), trackingSessionId = "long"),
                log(timestamp = 110_000L, latitude = 0.0, longitude = longitudeForMeters(25.0), trackingSessionId = "long")
            ),
            tileSizeMeters = 20
        ).sortedBy { it.bucketX }

        assertEquals(listOf(3, 2), tiles.map { it.visitCount })
        assertEquals(listOf(2_000L, 10_000L), tiles.map { it.trackedMillis })
        assertEquals(0.2f, tiles[0].intensity)
        assertEquals(1f, tiles[1].intensity)
    }

    @Test
    fun `buildHeatmapTiles recomputes tracked time for current tile size`() {
        val logs = listOf(
            log(timestamp = 0L, longitude = 4.0),
            log(timestamp = 10_000L, longitude = 4.0003)
        )

        val smallTiles = TrackingPolicy.buildHeatmapTiles("zone-1", logs, tileSizeMeters = 20)
        val largeTiles = TrackingPolicy.buildHeatmapTiles("zone-1", logs, tileSizeMeters = 1_000)

        assertTrue(smallTiles.size > 1)
        assertEquals(10_000L, smallTiles.sumOf { it.trackedMillis })
        assertEquals(1, largeTiles.size)
        assertEquals(10_000L, largeTiles.single().trackedMillis)
    }

    @Test
    fun `resolveHeatmapColor reaches red at one hour in gradient mode`() {
        val tile = TrackingPolicy.HeatmapTile(
            zoneId = "zone-1",
            bucketX = 0,
            bucketY = 0,
            visitCount = 360,
            trackedMillis = 3_600_000L,
            intensity = 1f,
            corners = listOf(ZonePoint(0.0, 0.0), ZonePoint(0.0, 1.0), ZonePoint(1.0, 1.0))
        )

        assertEquals(
            TrackingPolicy.RgbColor(red = 0xF4, green = 0x43, blue = 0x36),
            TrackingPolicy.resolveHeatmapColor(
                tile,
                TrackingHeatmapColorMode.GRADIENT,
                TrackingSettingsPolicy.HeatmapGradientThresholds(1, 5, 30, 60)
            )
        )
    }

    @Test
    fun `resolveHeatmapColor honors custom gradient thresholds`() {
        val tile = TrackingPolicy.HeatmapTile(
            zoneId = "zone-1",
            bucketX = 0,
            bucketY = 0,
            visitCount = 6,
            trackedMillis = 10 * 60_000L,
            intensity = 1f,
            corners = listOf(ZonePoint(0.0, 0.0), ZonePoint(0.0, 1.0), ZonePoint(1.0, 1.0))
        )

        assertEquals(
            TrackingPolicy.RgbColor(red = 0x4C, green = 0xAF, blue = 0x50),
            TrackingPolicy.resolveHeatmapColor(
                tile,
                TrackingHeatmapColorMode.GRADIENT,
                TrackingSettingsPolicy.HeatmapGradientThresholds(1, 10, 20, 30)
            )
        )
    }

    @Test
    fun `trackAlpha maps percentage to color alpha`() {
        assertEquals(0, TrackingPolicy.trackAlpha(0))
        assertEquals(127, TrackingPolicy.trackAlpha(50))
        assertEquals(255, TrackingPolicy.trackAlpha(100))
    }

    @Test
    fun `resolveHeatmapTileAlpha stays uniform in gradient mode`() {
        val lowIntensityTile = TrackingPolicy.HeatmapTile(
            zoneId = "zone-1",
            bucketX = 0,
            bucketY = 0,
            visitCount = 1,
            trackedMillis = 60_000L,
            intensity = 0.15f,
            corners = listOf(ZonePoint(0.0, 0.0), ZonePoint(0.0, 1.0), ZonePoint(1.0, 1.0))
        )
        val highIntensityTile = lowIntensityTile.copy(visitCount = 12, trackedMillis = 12 * 60_000L, intensity = 1f)

        assertEquals(
            TrackingPolicy.resolveHeatmapTileAlpha(highIntensityTile, 40, TrackingHeatmapColorMode.GRADIENT),
            TrackingPolicy.resolveHeatmapTileAlpha(lowIntensityTile, 40, TrackingHeatmapColorMode.GRADIENT)
        )
    }

    @Test
    fun `resolveHeatmapTileAlpha still scales with intensity in single color mode`() {
        val lowIntensityTile = TrackingPolicy.HeatmapTile(
            zoneId = "zone-1",
            bucketX = 0,
            bucketY = 0,
            visitCount = 1,
            trackedMillis = 60_000L,
            intensity = 0.25f,
            corners = listOf(ZonePoint(0.0, 0.0), ZonePoint(0.0, 1.0), ZonePoint(1.0, 1.0))
        )
        val highIntensityTile = lowIntensityTile.copy(visitCount = 8, trackedMillis = 8 * 60_000L, intensity = 1f)

        val lowAlpha = TrackingPolicy.resolveHeatmapTileAlpha(lowIntensityTile, 40, TrackingHeatmapColorMode.SINGLE_COLOR)
        val highAlpha = TrackingPolicy.resolveHeatmapTileAlpha(highIntensityTile, 40, TrackingHeatmapColorMode.SINGLE_COLOR)

        assertTrue(lowAlpha < highAlpha)
    }

    @Test
    fun `buildOverlaySignature changes when tracking content changes without count change`() {
        val first = listOf(log(timestamp = 10L, latitude = 50.0, longitude = 4.0))
        val second = listOf(log(timestamp = 10L, latitude = 50.0, longitude = 4.0005))

        val firstSignature = TrackingPolicy.buildOverlaySignature(first, displayModeKey = "heatmap", tileSizeMeters = 20, heatmapAlphaPercent = 40, trackAlphaPercent = 100, heatmapColorModeKey = TrackingHeatmapColorMode.SINGLE_COLOR.storageValue, heatmapGradientThresholds = TrackingSettingsPolicy.DEFAULT_HEATMAP_GRADIENT_THRESHOLDS)
        val secondSignature = TrackingPolicy.buildOverlaySignature(second, displayModeKey = "heatmap", tileSizeMeters = 20, heatmapAlphaPercent = 40, trackAlphaPercent = 100, heatmapColorModeKey = TrackingHeatmapColorMode.SINGLE_COLOR.storageValue, heatmapGradientThresholds = TrackingSettingsPolicy.DEFAULT_HEATMAP_GRADIENT_THRESHOLDS)

        assertNotEquals(firstSignature, secondSignature)
    }

    @Test
    fun `buildOverlaySignature changes when heatmap color inputs change`() {
        val logs = listOf(log(timestamp = 10L, latitude = 50.0, longitude = 4.0))

        val firstSignature = TrackingPolicy.buildOverlaySignature(logs, displayModeKey = "heatmap", tileSizeMeters = 20, heatmapAlphaPercent = 40, trackAlphaPercent = 100, heatmapColorModeKey = TrackingHeatmapColorMode.SINGLE_COLOR.storageValue, heatmapGradientThresholds = TrackingSettingsPolicy.DEFAULT_HEATMAP_GRADIENT_THRESHOLDS)
        val secondSignature = TrackingPolicy.buildOverlaySignature(logs, displayModeKey = "heatmap", tileSizeMeters = 20, heatmapAlphaPercent = 40, trackAlphaPercent = 100, heatmapColorModeKey = TrackingHeatmapColorMode.GRADIENT.storageValue, heatmapGradientThresholds = TrackingSettingsPolicy.DEFAULT_HEATMAP_GRADIENT_THRESHOLDS)

        assertNotEquals(firstSignature, secondSignature)
    }

    @Test
    fun `buildOverlaySignature changes when track transparency changes`() {
        val logs = listOf(log(timestamp = 10L, latitude = 50.0, longitude = 4.0))

        val firstSignature = TrackingPolicy.buildOverlaySignature(logs, displayModeKey = "track", tileSizeMeters = 20, heatmapAlphaPercent = 40, trackAlphaPercent = 25, heatmapColorModeKey = TrackingHeatmapColorMode.SINGLE_COLOR.storageValue, heatmapGradientThresholds = TrackingSettingsPolicy.DEFAULT_HEATMAP_GRADIENT_THRESHOLDS)
        val secondSignature = TrackingPolicy.buildOverlaySignature(logs, displayModeKey = "track", tileSizeMeters = 20, heatmapAlphaPercent = 40, trackAlphaPercent = 75, heatmapColorModeKey = TrackingHeatmapColorMode.SINGLE_COLOR.storageValue, heatmapGradientThresholds = TrackingSettingsPolicy.DEFAULT_HEATMAP_GRADIENT_THRESHOLDS)

        assertNotEquals(firstSignature, secondSignature)
    }

    @Test
    fun `buildOverlaySignature changes when persisted capture interval changes`() {
        val first = listOf(log(timestamp = 10L, captureIntervalMillis = 60_000L))
        val second = listOf(log(timestamp = 10L, captureIntervalMillis = 300_000L))

        val firstSignature = TrackingPolicy.buildOverlaySignature(first, displayModeKey = "heatmap", tileSizeMeters = 20, heatmapAlphaPercent = 40, trackAlphaPercent = 100, heatmapColorModeKey = TrackingHeatmapColorMode.SINGLE_COLOR.storageValue, heatmapGradientThresholds = TrackingSettingsPolicy.DEFAULT_HEATMAP_GRADIENT_THRESHOLDS)
        val secondSignature = TrackingPolicy.buildOverlaySignature(second, displayModeKey = "heatmap", tileSizeMeters = 20, heatmapAlphaPercent = 40, trackAlphaPercent = 100, heatmapColorModeKey = TrackingHeatmapColorMode.SINGLE_COLOR.storageValue, heatmapGradientThresholds = TrackingSettingsPolicy.DEFAULT_HEATMAP_GRADIENT_THRESHOLDS)

        assertNotEquals(firstSignature, secondSignature)
    }

    private fun log(
        timestamp: Long,
        latitude: Double = 50.0,
        longitude: Double = 4.0,
        trackingSessionId: String = "",
        captureIntervalMillis: Long = 60_000L
    ) = TrackingLogEntity(
        id = "log-$timestamp-$latitude-$longitude-$trackingSessionId-$captureIntervalMillis",
        zoneId = "zone-1",
        timestamp = timestamp,
        latitude = latitude,
        longitude = longitude,
        accuracyMeters = 3f,
        trackingSessionId = trackingSessionId,
        captureIntervalMillis = captureIntervalMillis
    )

    private fun longitudeForMeters(xMeters: Double): Double {
        val earthRadiusMeters = 6_378_137.0
        return Math.toDegrees(xMeters / earthRadiusMeters)
    }
}
