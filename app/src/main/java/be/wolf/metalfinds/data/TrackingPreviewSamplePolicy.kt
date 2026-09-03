package be.wolf.metalfinds.data

import android.content.Context
import kotlin.math.PI
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.tan

object TrackingPreviewSamplePolicy {
    const val CENTER_LATITUDE: Double = 51.331674
    const val CENTER_LONGITUDE: Double = 3.175204
    private const val ASSET_PATH = "tracking_preview_trajectory.kml"
    private const val PREVIEW_ZONE_ID = "tracking-preview-zone"
    private const val PREVIEW_SESSION_ID = "tracking-preview-session"
    private const val PREVIEW_INTERVAL_MILLIS = 1_000L
    private const val MINIMUM_PING_COUNT = 2
    private const val DEFAULT_MAX_RENDER_PING_COUNT = 2_000
    @Volatile
    private var cachedLogs: List<TrackingLogEntity>? = null
    private val lineStringRegex = Regex(
        pattern = "<LineString\\b[^>]*>.*?<coordinates\\b[^>]*>(.*?)</coordinates>.*?</LineString>",
        options = setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
    )

    data class PreviewCoordinate(
        val latitude: Double,
        val longitude: Double
    )

    data class PreviewPoint(
        val x: Float,
        val y: Float
    )

    fun loadLogs(context: Context): List<TrackingLogEntity> =
        cachedLogs ?: synchronized(this) {
            cachedLogs ?: context.applicationContext.assets.open(ASSET_PATH).bufferedReader().use { reader ->
                parseLogs(reader.readText())
            }.also { cachedLogs = it }
        }

    internal fun parseCoordinates(rawKml: String): List<PreviewCoordinate> {
        val coordinatesBlock = lineStringRegex.find(rawKml)?.groupValues?.getOrNull(1)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: throw IllegalArgumentException("Tracking preview asset must contain a non-empty LineString coordinates block")

        val coordinates = coordinatesBlock
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .mapIndexed { index, coordinateText ->
                val parts = coordinateText.split(',')
                require(parts.size >= 2) {
                    "Tracking preview coordinate ${index + 1} must include longitude and latitude"
                }
                val longitude = parts[0].trim().toDoubleOrNull()
                    ?: throw IllegalArgumentException("Tracking preview coordinate ${index + 1} has an invalid longitude")
                val latitude = parts[1].trim().toDoubleOrNull()
                    ?: throw IllegalArgumentException("Tracking preview coordinate ${index + 1} has an invalid latitude")
                require(latitude in -90.0..90.0) {
                    "Tracking preview coordinate ${index + 1} latitude is out of range"
                }
                require(longitude in -180.0..180.0) {
                    "Tracking preview coordinate ${index + 1} longitude is out of range"
                }
                PreviewCoordinate(latitude = latitude, longitude = longitude)
            }

        require(coordinates.size >= MINIMUM_PING_COUNT) {
            "Tracking preview asset must contain at least $MINIMUM_PING_COUNT coordinates"
        }
        return coordinates
    }

    internal fun parseLogs(rawKml: String): List<TrackingLogEntity> =
        parseCoordinates(rawKml).mapIndexed { index, coordinate ->
            TrackingLogEntity(
                id = "preview-$index",
                zoneId = PREVIEW_ZONE_ID,
                timestamp = index * PREVIEW_INTERVAL_MILLIS,
                latitude = coordinate.latitude,
                longitude = coordinate.longitude,
                trackingSessionId = PREVIEW_SESSION_ID,
                captureIntervalMillis = PREVIEW_INTERVAL_MILLIS
            )
        }

    internal fun logsForInterval(
        logs: List<TrackingLogEntity>,
        trackingIntervalMillis: Long
    ): List<TrackingLogEntity> {
        val intervalSeconds = TrackingSettingsPolicy.intervalSecondsFromMillis(trackingIntervalMillis)
        val step = max(1, intervalSeconds)
        val effectiveIntervalMillis = intervalSeconds * 1_000L
        if (logs.size <= 1) return logs.map { it.copy(captureIntervalMillis = effectiveIntervalMillis) }

        val targetLastIndex = logs.lastIndex
        return buildList {
            logs.forEachIndexed { index, log ->
                if (index == 0 || index % step == 0) {
                    add(log.copy(captureIntervalMillis = effectiveIntervalMillis))
                }
            }
            val lastLog = logs[targetLastIndex]
            if (lastOrNull()?.id != lastLog.id) {
                add(lastLog.copy(captureIntervalMillis = effectiveIntervalMillis))
            }
        }
    }

    internal fun renderLogsForInterval(
        logs: List<TrackingLogEntity>,
        trackingIntervalMillis: Long,
        maxRenderPingCount: Int = DEFAULT_MAX_RENDER_PING_COUNT
    ): List<TrackingLogEntity> = capRenderLogs(
        logs = logsForInterval(logs, trackingIntervalMillis),
        maxRenderPingCount = maxRenderPingCount
    )


    internal fun projectLogsToUnitPoints(
        logs: List<TrackingLogEntity>,
        boundsLogs: List<TrackingLogEntity> = logs,
        paddingFraction: Float = 0.08f
    ): List<PreviewPoint> {
        if (logs.isEmpty()) return emptyList()
        val metrics = previewProjectionMetrics(boundsLogs.takeIf { it.isNotEmpty() } ?: logs, paddingFraction)

        return logs.map { log ->
            val point = latLonToPreviewMeters(log.latitude, log.longitude)
            val xMeters = point.xMeters - metrics.centerX
            val yMeters = point.yMeters - metrics.centerY
            PreviewPoint(
                x = (0.5f + (xMeters / metrics.fullViewportMeters).toFloat()).coerceIn(0f, 1f),
                y = (0.5f - (yMeters / metrics.fullViewportMeters).toFloat()).coerceIn(0f, 1f)
            )
        }
    }

    internal fun previewScaleMeters(
        boundsLogs: List<TrackingLogEntity>,
        paddingFraction: Float = 0.08f
    ): Double = previewProjectionMetrics(boundsLogs, paddingFraction).fullViewportMeters

    private data class ProjectionMetrics(
        val centerX: Double,
        val centerY: Double,
        val fullViewportMeters: Double
    )

    private fun previewProjectionMetrics(
        boundsLogs: List<TrackingLogEntity>,
        paddingFraction: Float
    ): ProjectionMetrics {
        val sourceBounds = boundsLogs.takeIf { it.isNotEmpty() }
        val minLatitude = sourceBounds?.minOf { it.latitude } ?: CENTER_LATITUDE
        val maxLatitude = sourceBounds?.maxOf { it.latitude } ?: CENTER_LATITUDE
        val minLongitude = sourceBounds?.minOf { it.longitude } ?: CENTER_LONGITUDE
        val maxLongitude = sourceBounds?.maxOf { it.longitude } ?: CENTER_LONGITUDE
        val minProjected = latLonToPreviewMeters(minLatitude, minLongitude)
        val maxProjected = latLonToPreviewMeters(maxLatitude, maxLongitude)
        val centerX = (minProjected.xMeters + maxProjected.xMeters) / 2.0
        val centerY = (minProjected.yMeters + maxProjected.yMeters) / 2.0
        val widthMeters = (maxProjected.xMeters - minProjected.xMeters).coerceAtLeast(0.0)
        val heightMeters = (maxProjected.yMeters - minProjected.yMeters).coerceAtLeast(0.0)
        val drawableFraction = (1f - (paddingFraction.coerceIn(0f, 0.45f) * 2f)).coerceAtLeast(0.01f)
        val fullViewportMeters = (max(widthMeters, heightMeters) / drawableFraction).coerceAtLeast(1.0)
        return ProjectionMetrics(
            centerX = centerX,
            centerY = centerY,
            fullViewportMeters = fullViewportMeters
        )
    }

    private data class PreviewMeterPoint(
        val xMeters: Double,
        val yMeters: Double
    )

    private fun latLonToPreviewMeters(latitude: Double, longitude: Double): PreviewMeterPoint {
        val normalizedLatitude = latitude.coerceIn(-MAX_MERCATOR_LATITUDE, MAX_MERCATOR_LATITUDE)
        return PreviewMeterPoint(
            xMeters = EARTH_RADIUS_METERS * Math.toRadians(longitude),
            yMeters = EARTH_RADIUS_METERS * ln(tan(PI / 4.0 + Math.toRadians(normalizedLatitude) / 2.0))
        )
    }

    private const val EARTH_RADIUS_METERS = 6_378_137.0
    private const val MAX_MERCATOR_LATITUDE = 85.05112878

    internal fun capRenderLogs(
        logs: List<TrackingLogEntity>,
        maxRenderPingCount: Int = DEFAULT_MAX_RENDER_PING_COUNT
    ): List<TrackingLogEntity> {
        if (logs.size <= maxRenderPingCount || maxRenderPingCount < 3) return logs

        val targetLastIndex = logs.lastIndex
        val step = targetLastIndex.toDouble() / (maxRenderPingCount - 1).toDouble()
        val capped = buildList(maxRenderPingCount) {
            repeat(maxRenderPingCount - 1) { sampleIndex ->
                val sourceIndex = (sampleIndex * step).toInt().coerceIn(0, targetLastIndex)
                val candidate = logs[sourceIndex]
                if (lastOrNull() != candidate) {
                    add(candidate)
                }
            }
            val lastCandidate = logs[targetLastIndex]
            if (lastOrNull() != lastCandidate) {
                add(lastCandidate)
            }
        }
        return capped
    }
}
