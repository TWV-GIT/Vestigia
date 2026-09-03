package be.wolf.metalfinds.data

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.tan

object TrackingPolicy {
    private const val EARTH_RADIUS_METERS = 6_378_137.0
    private const val MAX_MERCATOR_LATITUDE = 85.05112878
    private const val STORED_INTERVAL_GAP_MULTIPLIER = 3L

    data class HeatmapTile(
        val zoneId: String,
        val bucketX: Int,
        val bucketY: Int,
        val visitCount: Int,
        val trackedMillis: Long,
        val intensity: Float,
        val corners: List<ZonePoint>
    )

    data class RgbColor(
        val red: Int,
        val green: Int,
        val blue: Int
    )

    data class DeletionWindow(
        val startInclusive: Long,
        val endInclusive: Long
    )

    private data class MercatorPoint(
        val xMeters: Double,
        val yMeters: Double
    )

    private data class BucketShare(
        val bucket: Pair<Int, Int>,
        val fraction: Double,
        val order: Int
    )

    private data class BucketStats(
        var visitCount: Int = 0,
        var trackedMillis: Long = 0L
    )

    fun trackedDurationMillis(logs: List<TrackingLogEntity>): Long =
        buildTrackSegments(logs).sumOf { segment ->
            if (segment.size < 2) 0L else (segment.last().timestamp - segment.first().timestamp).coerceAtLeast(0L)
        }

    fun trackedHoursText(logs: List<TrackingLogEntity>): String {
        val hours = trackedDurationMillis(logs).toDouble() / 3_600_000.0
        return String.format(java.util.Locale.getDefault(), "%.1f h", hours)
    }

    fun buildDeletionWindow(
        selectAll: Boolean,
        allLogs: List<TrackingLogEntity>,
        startInclusive: Long?,
        endInclusive: Long?
    ): DeletionWindow? {
        if (allLogs.isEmpty()) return null
        if (selectAll) {
            return DeletionWindow(
                startInclusive = allLogs.minOf { it.timestamp },
                endInclusive = allLogs.maxOf { it.timestamp }
            )
        }
        val start = startInclusive ?: return null
        val end = endInclusive ?: return null
        if (end < start) return null
        return DeletionWindow(startInclusive = start, endInclusive = end)
    }

    fun buildTrackSegments(logs: List<TrackingLogEntity>): List<List<TrackingLogEntity>> {
        if (logs.isEmpty()) return emptyList()
        val sorted = logs.sortedWith(
            compareBy<TrackingLogEntity> { it.trackingSessionId }
                .thenBy { it.timestamp }
                .thenBy { it.id }
        )
        val segments = mutableListOf<MutableList<TrackingLogEntity>>()
        sorted.forEach { log ->
            val previous = segments.lastOrNull()?.lastOrNull()
            if (previous == null || !isSameTrackSegment(previous, log)) {
                segments += mutableListOf(log)
            } else {
                segments.last() += log
            }
        }
        return segments.map { it.toList() }
    }

    fun buildHeatmapTiles(
        zoneId: String,
        logs: List<TrackingLogEntity>,
        tileSizeMeters: Int,
        zonePolygon: List<ZonePoint> = emptyList()
    ): List<HeatmapTile> {
        if (logs.isEmpty()) return emptyList()
        val clampedTileSizeMeters = TrackingSettingsPolicy.clampHeatmapTileMeters(tileSizeMeters)
        val bucketStats = linkedMapOf<Pair<Int, Int>, BucketStats>()

        fun bucketFor(log: TrackingLogEntity): Pair<Int, Int> {
            val point = latLonToMercatorMeters(log.latitude, log.longitude)
            val bucketX = floor(point.xMeters / clampedTileSizeMeters.toDouble()).toInt()
            val bucketY = floor(point.yMeters / clampedTileSizeMeters.toDouble()).toInt()
            return bucketX to bucketY
        }

        logs.forEach { log ->
            val bucket = bucketFor(log)
            bucketStats.getOrPut(bucket) { BucketStats() }.visitCount += 1
        }

        buildTrackSegments(logs).forEach { segment ->
            segment.zipWithNext().forEach { (previous, current) ->
                val delta = (current.timestamp - previous.timestamp).coerceAtLeast(0L)
                if (delta > 0L) {
                    distributeTrackedMillis(
                        start = latLonToMercatorMeters(previous.latitude, previous.longitude),
                        end = latLonToMercatorMeters(current.latitude, current.longitude),
                        tileSizeMeters = clampedTileSizeMeters,
                        deltaMillis = delta
                    ).forEach { (bucket, trackedMillis) ->
                        bucketStats.getOrPut(bucket) { BucketStats() }.trackedMillis += trackedMillis
                    }
                }
            }
        }

        val maxTrackedMillis = bucketStats.maxOfOrNull { it.value.trackedMillis }?.coerceAtLeast(1L) ?: 1L
        return bucketStats.mapNotNull { (bucket, stats) ->
            val x0 = bucket.first * clampedTileSizeMeters.toDouble()
            val y0 = bucket.second * clampedTileSizeMeters.toDouble()
            val x1 = x0 + clampedTileSizeMeters
            val y1 = y0 + clampedTileSizeMeters
            val rawTile = listOf(
                mercatorMetersToLatLon(x0, y0),
                mercatorMetersToLatLon(x1, y0),
                mercatorMetersToLatLon(x1, y1),
                mercatorMetersToLatLon(x0, y1)
            )
            val clippedTile = if (zonePolygon.size >= 3) {
                clipPolygonToRect(
                    polygon = zonePolygon,
                    minLatitude = rawTile.minOf { it.latitude },
                    maxLatitude = rawTile.maxOf { it.latitude },
                    minLongitude = rawTile.minOf { it.longitude },
                    maxLongitude = rawTile.maxOf { it.longitude }
                )
            } else {
                rawTile
            }
            if (clippedTile.size < 3) {
                null
            } else {
                HeatmapTile(
                    zoneId = zoneId,
                    bucketX = bucket.first,
                    bucketY = bucket.second,
                    visitCount = stats.visitCount,
                    trackedMillis = stats.trackedMillis,
                    intensity = (stats.trackedMillis.toFloat() / maxTrackedMillis.toFloat()).coerceIn(0.15f, 1f),
                    corners = clippedTile
                )
            }
        }
    }

    fun buildOverlaySignature(
        logs: List<TrackingLogEntity>,
        displayModeKey: String,
        tileSizeMeters: Int,
        heatmapAlphaPercent: Int,
        trackAlphaPercent: Int,
        heatmapColorModeKey: String,
        heatmapGradientThresholds: TrackingSettingsPolicy.HeatmapGradientThresholds
    ): String {
        val payload = buildString {
            append("display=")
            append(displayModeKey)
            append("|tile=")
            append(tileSizeMeters)
            append("|heatmapAlpha=")
            append(heatmapAlphaPercent)
            append("|trackAlpha=")
            append(trackAlphaPercent)
            append("|heatmapColor=")
            append(heatmapColorModeKey)
            append("|gradientThresholds=")
            append(heatmapGradientThresholds.asList.joinToString(separator = ","))
            append("|logs=")
            append(fingerprint(logs))
        }
        return payload
    }

    /**
     * Order-independent fingerprint of a set of tracking logs.
     *
     * This used to sort every log, concatenate roughly ninety characters per log into one
     * string and SHA-256 the result, on the main thread, just to answer "did anything
     * change?". After a hundred hours of tracking that is a multi-megabyte string built and
     * hashed on every map input change. Summing and XOR-ing a mixed per-log hash answers the
     * same question in a single allocation-free pass, and needs no sort because both
     * combiners are commutative.
     */
    fun fingerprint(logs: List<TrackingLogEntity>): String {
        var sum = 0L
        var xor = 0L
        logs.forEach { log ->
            var hash = 1_125_899_906_842_597L
            hash = hash * 31 + log.id.hashCode()
            hash = hash * 31 + log.zoneId.hashCode()
            hash = hash * 31 + log.trackingSessionId.hashCode()
            hash = hash * 31 + log.timestamp
            hash = hash * 31 + log.latitude.toRawBits()
            hash = hash * 31 + log.longitude.toRawBits()
            hash = hash * 31 + (log.accuracyMeters?.toRawBits()?.toLong() ?: -1L)
            hash = hash * 31 + log.captureIntervalMillis
            val mixed = mix64(hash)
            sum += mixed
            xor = xor xor mixed
        }
        return "${logs.size}:${sum.toULong().toString(16)}:${xor.toULong().toString(16)}"
    }

    /** splitmix64 finalizer: cheap avalanche so similar logs do not cancel out in the XOR. */
    private fun mix64(value: Long): Long {
        var z = value
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }

    fun resolveHeatmapColor(
        tile: HeatmapTile,
        mode: TrackingHeatmapColorMode,
        gradientThresholds: TrackingSettingsPolicy.HeatmapGradientThresholds = TrackingSettingsPolicy.DEFAULT_HEATMAP_GRADIENT_THRESHOLDS
    ): RgbColor = when (mode) {
        TrackingHeatmapColorMode.SINGLE_COLOR -> RgbColor(red = 0x21, green = 0x96, blue = 0xF3)
        TrackingHeatmapColorMode.GRADIENT -> gradientHeatmapColor(tile.trackedMillis, gradientThresholds)
    }

    fun resolveHeatmapTileAlpha(
        tile: HeatmapTile,
        alphaPercent: Int,
        colorMode: TrackingHeatmapColorMode
    ): Int {
        val baseAlpha = ((TrackingSettingsPolicy.clampHeatmapAlphaPercent(alphaPercent) / 100f) * 255f)
            .toInt()
            .coerceIn(0, 255)
        return when (colorMode) {
            TrackingHeatmapColorMode.GRADIENT -> baseAlpha
            TrackingHeatmapColorMode.SINGLE_COLOR -> (baseAlpha * tile.intensity)
                .toInt()
                .coerceIn(if (baseAlpha == 0) 0 else 20, 255)
        }
    }

    fun trackAlpha(alphaPercent: Int): Int =
        ((TrackingSettingsPolicy.clampTrackAlphaPercent(alphaPercent) / 100f) * 255f).toInt().coerceIn(0, 255)

    fun resolveTrackColor(alphaPercent: Int): Int =
        withAlpha(RgbColor(red = 0x6A, green = 0x1B, blue = 0x9A), trackAlpha(alphaPercent))

    fun withAlpha(color: RgbColor, alpha: Int): Int =
        ((alpha.coerceIn(0, 255) and 0xFF) shl 24) or
            ((color.red.coerceIn(0, 255) and 0xFF) shl 16) or
            ((color.green.coerceIn(0, 255) and 0xFF) shl 8) or
            (color.blue.coerceIn(0, 255) and 0xFF)

    fun formatIntervalLabel(intervalMillis: Long): String {
        val seconds = intervalMillis / 1_000L
        return if (seconds < 60L) "$seconds s" else "${seconds / 60L} min"
    }

    fun parseDateTimeInputOrNull(input: String): Long? = runCatching {
        java.time.LocalDateTime.parse(
            input.trim(),
            java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        ).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
    }.getOrNull()

    fun suggestDeletionStart(allLogs: List<TrackingLogEntity>): String =
        allLogs.minByOrNull { it.timestamp }?.timestamp?.let(::formatEpochMinuteForInput).orEmpty()

    fun suggestDeletionEnd(allLogs: List<TrackingLogEntity>): String =
        allLogs.maxByOrNull { it.timestamp }?.timestamp?.let(::formatEpochMinuteForInput).orEmpty()

    private fun formatEpochMinuteForInput(value: Long): String =
        java.time.Instant.ofEpochMilli(value)
            .atZone(java.time.ZoneId.systemDefault())
            .format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))

    private fun isSameTrackSegment(
        previous: TrackingLogEntity,
        current: TrackingLogEntity
    ): Boolean {
        if (previous.trackingSessionId != current.trackingSessionId) return false
        val gapMillis = current.timestamp - previous.timestamp
        if (gapMillis < 0L) return false
        return gapMillis <= continuityThresholdMillis(previous, current)
    }

    private fun continuityThresholdMillis(
        previous: TrackingLogEntity,
        current: TrackingLogEntity
    ): Long = maxOf(previous.captureIntervalMillis, current.captureIntervalMillis)
        .coerceAtLeast(0L)
        .times(STORED_INTERVAL_GAP_MULTIPLIER)

    private fun latLonToMercatorMeters(latitude: Double, longitude: Double): MercatorPoint {
        val normalizedLatitude = latitude.coerceIn(-MAX_MERCATOR_LATITUDE, MAX_MERCATOR_LATITUDE)
        val x = EARTH_RADIUS_METERS * Math.toRadians(longitude)
        val y = EARTH_RADIUS_METERS * ln(tan(PI / 4.0 + Math.toRadians(normalizedLatitude) / 2.0))
        return MercatorPoint(x, y)
    }

    private fun mercatorMetersToLatLon(xMeters: Double, yMeters: Double): ZonePoint {
        val longitude = Math.toDegrees(xMeters / EARTH_RADIUS_METERS)
        val latitude = Math.toDegrees(2.0 * atan(exp(yMeters / EARTH_RADIUS_METERS)) - PI / 2.0)
        return ZonePoint(latitude = latitude, longitude = longitude)
    }

    private fun distributeTrackedMillis(
        start: MercatorPoint,
        end: MercatorPoint,
        tileSizeMeters: Int,
        deltaMillis: Long
    ): Map<Pair<Int, Int>, Long> {
        val shares = segmentBucketShares(start, end, tileSizeMeters)
        if (shares.isEmpty()) return emptyMap()
        if (shares.size == 1) return mapOf(shares.single().bucket to deltaMillis)

        val allocations = shares.map { share ->
            val exactMillis = deltaMillis.toDouble() * share.fraction
            val baseMillis = floor(exactMillis).toLong()
            val remainder = exactMillis - baseMillis.toDouble()
            Triple(share, baseMillis, remainder)
        }
        val remainingMillis = (deltaMillis - allocations.sumOf { it.second }).coerceAtLeast(0L)
        val extraByBucket = allocations
            .sortedWith(
                compareByDescending<Triple<BucketShare, Long, Double>> { it.third }
                    .thenBy { it.first.order }
                    .thenBy { it.first.bucket.first }
                    .thenBy { it.first.bucket.second }
            )
            .take(remainingMillis.coerceAtMost(allocations.size.toLong()).toInt())
            .groupingBy { it.first.bucket }
            .eachCount()

        return buildMap {
            allocations.forEach { (share, baseMillis, _) ->
                put(share.bucket, baseMillis + (extraByBucket[share.bucket] ?: 0))
            }
        }
    }

    private fun segmentBucketShares(
        start: MercatorPoint,
        end: MercatorPoint,
        tileSizeMeters: Int
    ): List<BucketShare> {
        val startBucket = mercatorBucket(start, tileSizeMeters)
        val endBucket = mercatorBucket(end, tileSizeMeters)
        if (startBucket == endBucket) {
            return listOf(BucketShare(bucket = startBucket, fraction = 1.0, order = 0))
        }

        val dx = end.xMeters - start.xMeters
        val dy = end.yMeters - start.yMeters
        val length = kotlin.math.hypot(dx, dy)
        if (length <= 1e-9) {
            return listOf(BucketShare(bucket = startBucket, fraction = 1.0, order = 0))
        }

        val tBreaks = mutableSetOf(0.0, 1.0)
        collectGridCrossings(start.xMeters, end.xMeters, tileSizeMeters.toDouble()).forEach(tBreaks::add)
        collectGridCrossings(start.yMeters, end.yMeters, tileSizeMeters.toDouble()).forEach(tBreaks::add)
        val orderedBreaks = tBreaks
            .map { it.coerceIn(0.0, 1.0) }
            .distinct()
            .sorted()

        val sharesByBucket = linkedMapOf<Pair<Int, Int>, Double>()
        orderedBreaks.zipWithNext().forEach { (t0, t1) ->
            val span = t1 - t0
            if (span <= 1e-9) return@forEach
            val midT = ((t0 + t1) / 2.0).coerceIn(0.0, 1.0)
            val bucket = mercatorBucket(
                MercatorPoint(
                    xMeters = start.xMeters + dx * midT,
                    yMeters = start.yMeters + dy * midT
                ),
                tileSizeMeters
            )
            sharesByBucket[bucket] = (sharesByBucket[bucket] ?: 0.0) + span
        }

        return sharesByBucket.entries.mapIndexed { index, (bucket, fraction) ->
            BucketShare(bucket = bucket, fraction = fraction, order = index)
        }
    }

    private fun mercatorBucket(point: MercatorPoint, tileSizeMeters: Int): Pair<Int, Int> {
        val bucketX = floor(point.xMeters / tileSizeMeters.toDouble()).toInt()
        val bucketY = floor(point.yMeters / tileSizeMeters.toDouble()).toInt()
        return bucketX to bucketY
    }

    private fun collectGridCrossings(start: Double, end: Double, tileSizeMeters: Double): List<Double> {
        val delta = end - start
        if (abs(delta) <= 1e-9) return emptyList()

        val minValue = minOf(start, end)
        val maxValue = maxOf(start, end)
        val firstGridIndex = floor(minValue / tileSizeMeters).toInt() + 1
        val lastGridIndex = floor(maxValue / tileSizeMeters).toInt()
        if (firstGridIndex > lastGridIndex) return emptyList()

        return buildList {
            for (gridIndex in firstGridIndex..lastGridIndex) {
                val boundary = gridIndex * tileSizeMeters
                val t = (boundary - start) / delta
                if (t > 1e-9 && t < 1.0 - 1e-9) {
                    add(t)
                }
            }
        }
    }

    private fun clipPolygonToRect(
        polygon: List<ZonePoint>,
        minLatitude: Double,
        maxLatitude: Double,
        minLongitude: Double,
        maxLongitude: Double
    ): List<ZonePoint> {
        var output = normalizePolygon(polygon)
        if (output.size < 3) return emptyList()
        output = clipPolygon(output, isInside = { it.longitude >= minLongitude }, intersect = { start, end ->
            intersectVertical(start, end, minLongitude)
        })
        output = clipPolygon(output, isInside = { it.longitude <= maxLongitude }, intersect = { start, end ->
            intersectVertical(start, end, maxLongitude)
        })
        output = clipPolygon(output, isInside = { it.latitude >= minLatitude }, intersect = { start, end ->
            intersectHorizontal(start, end, minLatitude)
        })
        output = clipPolygon(output, isInside = { it.latitude <= maxLatitude }, intersect = { start, end ->
            intersectHorizontal(start, end, maxLatitude)
        })
        return normalizePolygon(output)
    }

    private fun clipPolygon(
        polygon: List<ZonePoint>,
        isInside: (ZonePoint) -> Boolean,
        intersect: (ZonePoint, ZonePoint) -> ZonePoint
    ): List<ZonePoint> {
        if (polygon.isEmpty()) return emptyList()
        val output = mutableListOf<ZonePoint>()
        var previous = polygon.last()
        var previousInside = isInside(previous)
        polygon.forEach { current ->
            val currentInside = isInside(current)
            when {
                currentInside && previousInside -> output += current
                currentInside && !previousInside -> {
                    output += intersect(previous, current)
                    output += current
                }
                !currentInside && previousInside -> output += intersect(previous, current)
            }
            previous = current
            previousInside = currentInside
        }
        return dedupePoints(output)
    }

    private fun intersectVertical(start: ZonePoint, end: ZonePoint, longitude: Double): ZonePoint {
        if (abs(end.longitude - start.longitude) < 1e-12) {
            return ZonePoint(start.latitude, longitude)
        }
        val t = (longitude - start.longitude) / (end.longitude - start.longitude)
        return ZonePoint(
            latitude = start.latitude + (end.latitude - start.latitude) * t,
            longitude = longitude
        )
    }

    private fun intersectHorizontal(start: ZonePoint, end: ZonePoint, latitude: Double): ZonePoint {
        if (abs(end.latitude - start.latitude) < 1e-12) {
            return ZonePoint(latitude, start.longitude)
        }
        val t = (latitude - start.latitude) / (end.latitude - start.latitude)
        return ZonePoint(
            latitude = latitude,
            longitude = start.longitude + (end.longitude - start.longitude) * t
        )
    }

    private fun normalizePolygon(points: List<ZonePoint>): List<ZonePoint> =
        dedupePoints(if (points.size > 1 && points.first() == points.last()) points.dropLast(1) else points)

    private fun gradientHeatmapColor(
        trackedMillis: Long,
        gradientThresholds: TrackingSettingsPolicy.HeatmapGradientThresholds
    ): RgbColor {
        val thresholdsMillis = gradientThresholds.asList.map { it * 60_000L }
        val blue = RgbColor(red = 0x21, green = 0x96, blue = 0xF3)
        val green = RgbColor(red = 0x4C, green = 0xAF, blue = 0x50)
        val yellow = RgbColor(red = 0xFF, green = 0xEB, blue = 0x3B)
        val red = RgbColor(red = 0xF4, green = 0x43, blue = 0x36)
        return when {
            trackedMillis <= thresholdsMillis[0] -> blue
            trackedMillis < thresholdsMillis[1] -> interpolateColor(
                start = blue,
                end = green,
                fraction = fractionBetween(trackedMillis, thresholdsMillis[0], thresholdsMillis[1])
            )
            trackedMillis == thresholdsMillis[1] -> green
            trackedMillis < thresholdsMillis[2] -> interpolateColor(
                start = green,
                end = yellow,
                fraction = fractionBetween(trackedMillis, thresholdsMillis[1], thresholdsMillis[2])
            )
            trackedMillis == thresholdsMillis[2] -> yellow
            trackedMillis < thresholdsMillis[3] -> interpolateColor(
                start = yellow,
                end = red,
                fraction = fractionBetween(trackedMillis, thresholdsMillis[2], thresholdsMillis[3])
            )
            else -> red
        }
    }

    private fun fractionBetween(value: Long, startInclusive: Long, endExclusive: Long): Float {
        val denominator = (endExclusive - startInclusive).coerceAtLeast(1L)
        return ((value - startInclusive).toFloat() / denominator.toFloat()).coerceIn(0f, 1f)
    }

    private fun interpolateColor(start: RgbColor, end: RgbColor, fraction: Float): RgbColor {
        val clamped = fraction.coerceIn(0f, 1f)
        fun channel(from: Int, to: Int): Int =
            (from + ((to - from) * clamped)).toInt().coerceIn(0, 255)
        return RgbColor(
            red = channel(start.red, end.red),
            green = channel(start.green, end.green),
            blue = channel(start.blue, end.blue)
        )
    }

    private fun dedupePoints(points: List<ZonePoint>): List<ZonePoint> {
        if (points.isEmpty()) return emptyList()
        val deduped = mutableListOf<ZonePoint>()
        points.forEach { point ->
            if (deduped.lastOrNull() != point) deduped += point
        }
        return if (deduped.size > 1 && deduped.first() == deduped.last()) deduped.dropLast(1) else deduped
    }

}
