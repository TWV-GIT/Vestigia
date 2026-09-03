package be.wolf.metalfinds.data

import kotlin.math.abs
import kotlin.math.cos

private const val EARTH_RADIUS_METERS = 6_371_008.8
private const val GEOMETRY_EPSILON = 1e-9

data class ZonePoint(
    val latitude: Double,
    val longitude: Double
)

data class ZoneArea(
    val squareMeters: Double,
    val hectares: Double
)

enum class ZoneValidationStatus {
    VALID,
    TOO_LARGE,
    INVALID
}

object ZonePolygon {

    private val NUMERIC_TOKEN_CHARS = setOf('-', '+', '.', 'e', 'E') + ('0'..'9').toSet()

    fun parseDraft(text: String): List<ZonePoint> {
        return text.lineSequence()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val parts = line.split(',')
                if (parts.size != 2) return@mapNotNull null
                val lat = parts[0].trim().toDoubleOrNull() ?: return@mapNotNull null
                val lng = parts[1].trim().toDoubleOrNull() ?: return@mapNotNull null
                toPointOrNull(lat, lng)
            }
            .toList()
    }

    fun toDraftText(points: List<ZonePoint>): String =
        points.joinToString(separator = "\n") {
            "${GpsFormatPolicy.formatCoordinate(it.latitude)},${GpsFormatPolicy.formatCoordinate(it.longitude)}"
        }

    fun toJson(points: List<ZonePoint>): String {
        val rows = points.joinToString(separator = ",") {
            "{\"lat\":${GpsFormatPolicy.formatCoordinate(it.latitude)},\"lng\":${GpsFormatPolicy.formatCoordinate(it.longitude)}}"
        }
        return "[$rows]"
    }

    fun fromJson(json: String?): List<ZonePoint> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val input = json.trim()
            extractObjectPayloads(input)
                .mapNotNull { parsePointFromObject(it) }
                .distinct()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun fromStored(polygonDraft: String?, polygonJson: String?): List<ZonePoint> {
        val jsonText = polygonJson?.trim()
        val parsedJson = if (!jsonText.isNullOrBlank() && isStructurallyBalanced(jsonText)) fromJson(jsonText) else emptyList()
        if (parsedJson.isNotEmpty()) return parsedJson
        return parseDraft(polygonDraft.orEmpty())
    }

    fun computeArea(points: List<ZonePoint>): ZoneArea {
        if (points.size < 3) return ZoneArea(squareMeters = 0.0, hectares = 0.0)

        val meanLatitudeRad = points.map { Math.toRadians(it.latitude) }.average()
        val projected = points.map { point ->
            val latRad = Math.toRadians(point.latitude)
            val lonRad = Math.toRadians(point.longitude)
            val x = EARTH_RADIUS_METERS * lonRad * cos(meanLatitudeRad)
            val y = EARTH_RADIUS_METERS * latRad
            x to y
        }

        var sum = 0.0
        for (i in projected.indices) {
            val (x1, y1) = projected[i]
            val (x2, y2) = projected[(i + 1) % projected.size]
            sum += (x1 * y2) - (x2 * y1)
        }

        val squareMeters = kotlin.math.abs(sum) / 2.0
        return ZoneArea(squareMeters = squareMeters, hectares = squareMeters / 10_000.0)
    }

    fun validate(points: List<ZonePoint>): ZoneValidationStatus {
        val area = computeArea(points).hectares
        return when {
            area <= 0.0 -> ZoneValidationStatus.INVALID
            area <= 1.0 -> ZoneValidationStatus.VALID
            else -> ZoneValidationStatus.TOO_LARGE
        }
    }

    fun containsPoint(point: ZonePoint, polygon: List<ZonePoint>): Boolean {
        val normalized = normalizePolygon(polygon)
        if (normalized.size < 3) return false

        var inside = false
        var previous = normalized.last()
        for (current in normalized) {
            if (isPointOnSegment(point, previous, current)) return true

            val yi = current.latitude
            val yj = previous.latitude
            val intersects = ((yi > point.latitude) != (yj > point.latitude)) &&
                (point.longitude < (previous.longitude - current.longitude) *
                (point.latitude - yi) / (yj - yi) + current.longitude)
            if (intersects) inside = !inside
            previous = current
        }
        return inside
    }

    fun wouldSegmentOverlapExistingZone(
        existingDraftPoints: List<ZonePoint>,
        candidatePoint: ZonePoint,
        otherZonePolygons: List<List<ZonePoint>>
    ): Boolean {
        val previousPoint = existingDraftPoints.lastOrNull() ?: return false
        val candidateSegmentMidpoint = ZonePoint(
            latitude = (previousPoint.latitude + candidatePoint.latitude) / 2.0,
            longitude = (previousPoint.longitude + candidatePoint.longitude) / 2.0
        )

        return otherZonePolygons
            .map(::normalizePolygon)
            .filter { it.size >= 3 }
            .any { polygon ->
                containsPoint(candidatePoint, polygon) ||
                    containsPoint(candidateSegmentMidpoint, polygon) ||
                    polygonEdges(polygon).any { (edgeStart, edgeEnd) ->
                        segmentsIntersect(previousPoint, candidatePoint, edgeStart, edgeEnd)
                    }
            }
    }

    private fun parsePointFromObject(objectPayload: String): ZonePoint? {
        if (objectPayload.drop(1).contains('{')) return null
        val latitude = extractNumberByKeys(objectPayload, listOf("lat", "latitude")) ?: return null
        val longitude = extractNumberByKeys(objectPayload, listOf("lng", "lon", "longitude")) ?: return null
        return toPointOrNull(latitude, longitude)
    }

    private fun extractObjectPayloads(input: String): List<String> {
        val payloads = mutableListOf<String>()
        val starts = ArrayDeque<Int>()
        for (i in input.indices) {
            when (input[i]) {
                '{' -> starts.addLast(i)
                '}' -> {
                    val start = starts.removeLastOrNull() ?: continue
                    payloads += input.substring(start, i + 1)
                }
            }
        }
        return payloads
    }

    private fun isStructurallyBalanced(input: String): Boolean {
        var braceDepth = 0
        var bracketDepth = 0
        var inQuotes = false
        var escaped = false
        for (char in input) {
            if (escaped) {
                escaped = false
                continue
            }
            when (char) {
                '\\' -> if (inQuotes) escaped = true
                '"' -> inQuotes = !inQuotes
                '{' -> if (!inQuotes) braceDepth++
                '}' -> if (!inQuotes) {
                    braceDepth--
                    if (braceDepth < 0) return false
                }
                '[' -> if (!inQuotes) bracketDepth++
                ']' -> if (!inQuotes) {
                    bracketDepth--
                    if (bracketDepth < 0) return false
                }
            }
        }
        return !inQuotes && !escaped && braceDepth == 0 && bracketDepth == 0
    }

    private fun extractNumberByKeys(objectPayload: String, keys: List<String>): Double? {
        val lower = objectPayload.lowercase()
        for (key in keys) {
            val token = "\"${key.lowercase()}\""
            val keyIndex = lower.indexOf(token)
            if (keyIndex < 0) continue

            var cursor = keyIndex + token.length
            while (cursor < objectPayload.length && objectPayload[cursor].isWhitespace()) cursor++
            if (cursor >= objectPayload.length || objectPayload[cursor] != ':') continue
            cursor++
            while (cursor < objectPayload.length && objectPayload[cursor].isWhitespace()) cursor++
            if (cursor >= objectPayload.length) continue

            val value = readNumericToken(objectPayload, cursor) ?: continue
            return value.toDoubleOrNull()
        }
        return null
    }

    private fun readNumericToken(text: String, startIndex: Int): String? {
        var start = startIndex
        var end = startIndex

        val quoted = text[start] == '"'
        if (quoted) {
            start++
            end = start
            while (end < text.length && text[end] != '"') end++
            if (end >= text.length) return null
            return text.substring(start, end).trim()
        }

        while (end < text.length && text[end] in NUMERIC_TOKEN_CHARS) {
            end++
        }
        if (end <= start) return null
        return text.substring(start, end).trim()
    }

    private fun normalizePolygon(polygon: List<ZonePoint>): List<ZonePoint> {
        if (polygon.size < 2) return polygon
        val first = polygon.first()
        val last = polygon.last()
        return if (first == last) polygon.dropLast(1) else polygon
    }

    private fun polygonEdges(polygon: List<ZonePoint>): List<Pair<ZonePoint, ZonePoint>> {
        if (polygon.size < 2) return emptyList()
        return polygon.indices.map { index ->
            polygon[index] to polygon[(index + 1) % polygon.size]
        }
    }

    private fun segmentsIntersect(a: ZonePoint, b: ZonePoint, c: ZonePoint, d: ZonePoint): Boolean {
        val o1 = orientation(a, b, c)
        val o2 = orientation(a, b, d)
        val o3 = orientation(c, d, a)
        val o4 = orientation(c, d, b)

        if (o1 != o2 && o3 != o4) return true
        if (o1 == 0 && isPointOnSegment(c, a, b)) return true
        if (o2 == 0 && isPointOnSegment(d, a, b)) return true
        if (o3 == 0 && isPointOnSegment(a, c, d)) return true
        if (o4 == 0 && isPointOnSegment(b, c, d)) return true
        return false
    }

    private fun orientation(a: ZonePoint, b: ZonePoint, c: ZonePoint): Int {
        val cross = (b.longitude - a.longitude) * (c.latitude - a.latitude) -
            (b.latitude - a.latitude) * (c.longitude - a.longitude)
        return when {
            abs(cross) <= GEOMETRY_EPSILON -> 0
            cross > 0 -> 1
            else -> 2
        }
    }

    private fun isPointOnSegment(point: ZonePoint, a: ZonePoint, b: ZonePoint): Boolean {
        val cross = (point.latitude - a.latitude) * (b.longitude - a.longitude) -
            (point.longitude - a.longitude) * (b.latitude - a.latitude)
        if (abs(cross) > GEOMETRY_EPSILON) return false

        val minLat = minOf(a.latitude, b.latitude) - GEOMETRY_EPSILON
        val maxLat = maxOf(a.latitude, b.latitude) + GEOMETRY_EPSILON
        val minLon = minOf(a.longitude, b.longitude) - GEOMETRY_EPSILON
        val maxLon = maxOf(a.longitude, b.longitude) + GEOMETRY_EPSILON
        return point.latitude in minLat..maxLat && point.longitude in minLon..maxLon
    }

    private fun toPointOrNull(lat: Double, lng: Double): ZonePoint? {
        if (lat !in -90.0..90.0 || lng !in -180.0..180.0) return null
        return ZonePoint(
            latitude = GpsFormatPolicy.roundCoordinate(lat),
            longitude = GpsFormatPolicy.roundCoordinate(lng)
        )
    }
}
