package be.wolf.metalfinds.data

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackingPreviewSamplePolicyTest {

    @Test
    fun `parse logs reads variable length KML trajectory with one second spacing`() {
        val logs = TrackingPreviewSamplePolicy.parseLogs(
            """
            <kml>
              <Placemark>
                <LineString>
                  <coordinates>
                    3.175050,51.331560,0
                    3.175090,51.331585,0
                    3.175135,51.331610,0
                    3.175180,51.331635,0
                    3.175225,51.331660,0
                  </coordinates>
                </LineString>
              </Placemark>
            </kml>
            """.trimIndent()
        )

        assertEquals(5, logs.size)
        assertEquals("tracking-preview-zone", logs.first().zoneId)
        assertEquals("tracking-preview-session", logs.first().trackingSessionId)
        assertEquals(0L, logs[0].timestamp)
        assertEquals(1_000L, logs[1].timestamp)
        assertEquals(4_000L, logs.last().timestamp)
        assertEquals(1_000L, logs.last().captureIntervalMillis)
        assertEquals(51.331560, logs.first().latitude, 0.0)
        assertEquals(3.175050, logs.first().longitude, 0.0)
    }

    @Test
    fun `parse coordinates rejects missing or too short LineString`() {
        val missingLineString = runCatching {
            TrackingPreviewSamplePolicy.parseCoordinates("<kml><Placemark /></kml>")
        }.exceptionOrNull()
        requireNotNull(missingLineString)
        assertTrue(missingLineString.message.orEmpty().contains("LineString coordinates block"))

        val tooShort = runCatching {
            TrackingPreviewSamplePolicy.parseCoordinates(
                """
                <kml><Placemark><LineString><coordinates>3.175050,51.331560,0</coordinates></LineString></Placemark></kml>
                """.trimIndent()
            )
        }.exceptionOrNull()
        requireNotNull(tooShort)
        assertTrue(tooShort.message.orEmpty().contains("at least 2 coordinates"))
    }

    @Test
    fun `parse coordinates rejects invalid numeric values`() {
        val error = runCatching {
            TrackingPreviewSamplePolicy.parseCoordinates(
                """
                <kml>
                  <Placemark>
                    <LineString>
                      <coordinates>
                        3.175050,51.331560,0
                        nope,51.331585,0
                      </coordinates>
                    </LineString>
                  </Placemark>
                </kml>
                """.trimIndent()
            )
        }.exceptionOrNull()

        requireNotNull(error)
        assertTrue(error.message.orEmpty().contains("invalid longitude"))
    }

    @Test
    fun `logs for interval keeps first ping final ping and subsamples by interval seconds`() {
        val source = TrackingPreviewSamplePolicy.parseLogs(
            """
            <kml>
              <Placemark>
                <LineString>
                  <coordinates>
                    3.175000,51.331500,0
                    3.175010,51.331510,0
                    3.175020,51.331520,0
                    3.175030,51.331530,0
                    3.175040,51.331540,0
                    3.175050,51.331550,0
                    3.175060,51.331560,0
                    3.175070,51.331570,0
                    3.175080,51.331580,0
                    3.175090,51.331590,0
                    3.175100,51.331600,0
                  </coordinates>
                </LineString>
              </Placemark>
            </kml>
            """.trimIndent()
        )

        val everyFiveSeconds = TrackingPreviewSamplePolicy.logsForInterval(source, 5_000L)

        assertEquals(listOf(0L, 5_000L, 10_000L), everyFiveSeconds.map { it.timestamp })
        assertEquals(listOf("preview-0", "preview-5", "preview-10"), everyFiveSeconds.map { it.id })
        assertEquals(listOf(5_000L, 5_000L, 5_000L), everyFiveSeconds.map { it.captureIntervalMillis })

        val requestedOneSecondSnapsToTwo = TrackingPreviewSamplePolicy.logsForInterval(source, 1_000L)
        assertEquals(listOf("preview-0", "preview-2", "preview-4", "preview-6", "preview-8", "preview-10"), requestedOneSecondSnapsToTwo.map { it.id })
        assertEquals(requestedOneSecondSnapsToTwo.map { 2_000L }, requestedOneSecondSnapsToTwo.map { it.captureIntervalMillis })
    }

    @Test
    fun `logs for interval includes final ping when final index is not aligned`() {
        val source = (0..12).map { index -> previewLog(index) }

        val everyFiveSeconds = TrackingPreviewSamplePolicy.logsForInterval(source, 5_000L)

        assertEquals(listOf(0L, 5_000L, 10_000L, 12_000L), everyFiveSeconds.map { it.timestamp })
        assertEquals(listOf("preview-0", "preview-5", "preview-10", "preview-12"), everyFiveSeconds.map { it.id })
        assertEquals(listOf(5_000L, 5_000L, 5_000L, 5_000L), everyFiveSeconds.map { it.captureIntervalMillis })
    }

    @Test
    fun `five second sampled logs keep heatmap continuity`() {
        val source = (0..10).map { index -> previewLog(index) }

        val everyFiveSeconds = TrackingPreviewSamplePolicy.logsForInterval(source, 5_000L)
        val segments = TrackingPolicy.buildTrackSegments(everyFiveSeconds)

        assertEquals(listOf(5_000L, 5_000L, 5_000L), everyFiveSeconds.map { it.captureIntervalMillis })
        assertEquals(1, segments.size)
        assertEquals(everyFiveSeconds.map { it.id }, segments.single().map { it.id })
    }

    @Test
    fun `sampled preview heatmap tracked time remains comparable across intervals`() {
        val source = (0..12).map { index ->
            previewLog(
                index = index,
                latitude = 0.0,
                longitude = longitudeForMeters(index.toDouble())
            )
        }

        val oneSecondMillis = trackedHeatmapMillis(source, 1_000L)
        val twoSecondMillis = trackedHeatmapMillis(source, 2_000L)
        val fiveSecondMillis = trackedHeatmapMillis(source, 5_000L)

        assertEquals(12_000L, oneSecondMillis)
        assertEquals(oneSecondMillis, twoSecondMillis)
        assertEquals(oneSecondMillis, fiveSecondMillis)
    }

    @Test
    fun `sampled preview heatmap still allocates time to intermediate crossed tiles`() {
        val source = (0..5).map { index ->
            previewLog(
                index = index,
                latitude = 0.0,
                longitude = longitudeForMeters(index * 13.0)
            )
        }

        val sampled = TrackingPreviewSamplePolicy.logsForInterval(source, 5_000L)
        val tiles = TrackingPolicy.buildHeatmapTiles(
            zoneId = "tracking-preview-zone",
            logs = sampled,
            tileSizeMeters = 20
        ).sortedBy { it.bucketX }

        assertEquals(listOf(0L, 5_000L), sampled.map { it.timestamp })
        assertEquals(4, tiles.size)
        assertTrue(tiles.drop(1).dropLast(1).all { it.trackedMillis > 0L })
        assertEquals(5_000L, tiles.sumOf { it.trackedMillis })
    }

    @Test
    fun `render logs preserves interval ratios for the bundled preview sized route`() {
        val source = (0..412).map { index ->
            TrackingLogEntity(
                id = "preview-$index",
                zoneId = "tracking-preview-zone",
                timestamp = index * 1_000L,
                latitude = 51.0 + (index / 10_000.0),
                longitude = 3.0 + (index / 10_000.0),
                trackingSessionId = "tracking-preview-session",
                captureIntervalMillis = 1_000L
            )
        }

        val requestedOneSecond = TrackingPreviewSamplePolicy.renderLogsForInterval(source, 1_000L)
        val twoSeconds = TrackingPreviewSamplePolicy.renderLogsForInterval(source, 2_000L)
        val fiveSeconds = TrackingPreviewSamplePolicy.renderLogsForInterval(source, 5_000L)

        assertEquals(207, requestedOneSecond.size)
        assertEquals(207, twoSeconds.size)
        assertEquals(84, fiveSeconds.size)
        assertEquals(twoSeconds.map { it.id }, requestedOneSecond.map { it.id })
        assertTrue(fiveSeconds.size < twoSeconds.size)
    }


    @Test
    fun `project logs maps route into padded unit preview coordinates without stretching meters`() {
        val source = TrackingPreviewSamplePolicy.parseLogs(
            """
            <kml>
              <Placemark>
                <LineString>
                  <coordinates>
                    3.0,51.0,0
                    3.5,51.5,0
                    4.0,52.0,0
                  </coordinates>
                </LineString>
              </Placemark>
            </kml>
            """.trimIndent()
        )

        val points = TrackingPreviewSamplePolicy.projectLogsToUnitPoints(source, paddingFraction = 0.1f)

        assertEquals(3, points.size)
        assertEquals(0.2510f, points.first().x, 0.001f)
        assertEquals(0.9f, points.first().y, 0.0001f)
        assertEquals(0.5f, points[1].x, 0.0001f)
        assertEquals(0.5022f, points[1].y, 0.001f)
        assertEquals(0.7490f, points.last().x, 0.001f)
        assertEquals(0.1f, points.last().y, 0.0001f)
    }

    @Test
    fun `project logs can use unsampled bounds so interval changes density not viewport`() {
        val fullRoute = (0..10).map { index ->
            TrackingLogEntity(
                id = "preview-$index",
                zoneId = "tracking-preview-zone",
                timestamp = index * 1_000L,
                latitude = 51.0 + index,
                longitude = 3.0 + index,
                trackingSessionId = "tracking-preview-session",
                captureIntervalMillis = 1_000L
            )
        }
        val sampled = listOf(fullRoute[2], fullRoute[5], fullRoute[8])

        val points = TrackingPreviewSamplePolicy.projectLogsToUnitPoints(
            logs = sampled,
            boundsLogs = fullRoute,
            paddingFraction = 0.1f
        )

        assertEquals(3, points.size)
        assertEquals(0.3667f, points.first().x, 0.001f)
        assertEquals(0.7556f, points.first().y, 0.001f)
        assertEquals(0.5f, points[1].x, 0.0001f)
        assertEquals(0.5260f, points[1].y, 0.001f)
        assertEquals(0.6333f, points.last().x, 0.001f)
        assertEquals(0.2778f, points.last().y, 0.001f)
    }

    @Test
    fun `preview scale reports full square viewport meters`() {
        val source = TrackingPreviewSamplePolicy.parseLogs(
            """
            <kml>
              <Placemark>
                <LineString>
                  <coordinates>
                    3.0,51.0,0
                    3.0,51.001,0
                  </coordinates>
                </LineString>
              </Placemark>
            </kml>
            """.trimIndent()
        )

        val scaleMeters = TrackingPreviewSamplePolicy.previewScaleMeters(source, paddingFraction = 0.1f)

        assertEquals(221.11, scaleMeters, 0.5)
    }

    @Test
    fun `render logs caps explicitly constrained previews while preserving endpoints`() {
        val source = (0..412).map { index ->
            TrackingLogEntity(
                id = "preview-$index",
                zoneId = "tracking-preview-zone",
                timestamp = index * 1_000L,
                latitude = 51.0 + (index / 10_000.0),
                longitude = 3.0 + (index / 10_000.0),
                trackingSessionId = "tracking-preview-session",
                captureIntervalMillis = 1_000L
            )
        }

        val rendered = TrackingPreviewSamplePolicy.renderLogsForInterval(
            logs = source,
            trackingIntervalMillis = 1_000L,
            maxRenderPingCount = 160
        )

        assertEquals(160, rendered.size)
        assertEquals(source.first().id, rendered.first().id)
        assertEquals(source.last().id, rendered.last().id)
    }

    @Test
    fun `projected ten meter heatmap tile matches ten meter preview scale`() {
        val tile = TrackingPolicy.buildHeatmapTiles(
            zoneId = "tracking-preview-zone",
            logs = listOf(previewLog(index = 0, latitude = 51.331674, longitude = 3.175204)),
            tileSizeMeters = 10
        ).single()
        val tileCornerLogs = tile.corners.mapIndexed { index, corner ->
            previewLog(index = index, latitude = corner.latitude, longitude = corner.longitude)
        }

        val projectedCorners = TrackingPreviewSamplePolicy.projectLogsToUnitPoints(
            logs = tileCornerLogs,
            boundsLogs = tileCornerLogs,
            paddingFraction = 0.1f
        )
        val previewScaleMeters = TrackingPreviewSamplePolicy.previewScaleMeters(tileCornerLogs, paddingFraction = 0.1f)
        val projectedTileWidthMeters = (projectedCorners.maxOf { it.x } - projectedCorners.minOf { it.x }) * previewScaleMeters

        assertEquals(10.0, projectedTileWidthMeters, 0.05)
    }

    @Test
    fun `checked in preview asset parses as a usable smoke test sample`() {
        val assetFile = sequenceOf(
            File("src/main/assets/tracking_preview_trajectory.kml"),
            File("app/src/main/assets/tracking_preview_trajectory.kml")
        ).firstOrNull(File::exists)
            ?: error("tracking preview asset not found from test working directory")

        val logs = TrackingPreviewSamplePolicy.parseLogs(assetFile.readText())

        assertTrue(logs.size > 100)
        assertEquals("preview-0", logs.first().id)
        assertEquals((logs.size - 1).toLong(), logs.last().timestamp / 1_000L)
    }

    private fun trackedHeatmapMillis(
        source: List<TrackingLogEntity>,
        trackingIntervalMillis: Long
    ): Long = TrackingPolicy.buildHeatmapTiles(
        zoneId = "tracking-preview-zone",
        logs = TrackingPreviewSamplePolicy.logsForInterval(source, trackingIntervalMillis),
        tileSizeMeters = 20
    ).sumOf { it.trackedMillis }

    private fun previewLog(
        index: Int,
        latitude: Double = 51.0 + (index / 10_000.0),
        longitude: Double = 3.0 + (index / 10_000.0)
    ) = TrackingLogEntity(
        id = "preview-$index",
        zoneId = "tracking-preview-zone",
        timestamp = index * 1_000L,
        latitude = latitude,
        longitude = longitude,
        trackingSessionId = "tracking-preview-session",
        captureIntervalMillis = 1_000L
    )

    private fun longitudeForMeters(xMeters: Double): Double {
        val earthRadiusMeters = 6_378_137.0
        return Math.toDegrees(xMeters / earthRadiusMeters)
    }
}
