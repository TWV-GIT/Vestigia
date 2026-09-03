package be.wolf.metalfinds.data

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

data class GeoPoint(val latitude: Double, val longitude: Double)

enum class ZoneValidationReason {
    OK,
    TOO_FEW_POINTS,
    MALFORMED_POINT,
    ZERO_AREA,
    AREA_TOO_LARGE
}

data class ZoneValidationResult(
    val isValid: Boolean,
    val reason: ZoneValidationReason,
    val areaHectares: Double?
)

object ZoneValidationUtils {
    private const val EARTH_RADIUS_METERS = 6_371_000.0
    const val MAX_AREA_HECTARES = 1.0

    fun areaHectares(points: List<GeoPoint>): Double {
        val normalized = normalize(points)
        if (normalized.size < 3) return 0.0

        val anchorLatRad = normalized.map { it.latitude }.average() * PI / 180.0
        val projected = normalized.map { point ->
            val latRad = point.latitude * PI / 180.0
            val lonRad = point.longitude * PI / 180.0
            val x = EARTH_RADIUS_METERS * lonRad * cos(anchorLatRad)
            val y = EARTH_RADIUS_METERS * latRad
            x to y
        }

        var twiceArea = 0.0
        for (i in projected.indices) {
            val (x1, y1) = projected[i]
            val (x2, y2) = projected[(i + 1) % projected.size]
            twiceArea += (x1 * y2) - (x2 * y1)
        }

        val areaSquareMeters = abs(twiceArea) / 2.0
        return areaSquareMeters / 10_000.0
    }

    fun validate(points: List<GeoPoint>): ZoneValidationResult {
        if (points.any { !it.latitude.isFinite() || !it.longitude.isFinite() }) {
            return ZoneValidationResult(false, ZoneValidationReason.MALFORMED_POINT, null)
        }

        val normalized = normalize(points)
        if (normalized.distinct().size < 3) {
            return ZoneValidationResult(false, ZoneValidationReason.TOO_FEW_POINTS, null)
        }

        val area = areaHectares(normalized)
        if (area <= 0.0) {
            return ZoneValidationResult(false, ZoneValidationReason.ZERO_AREA, area)
        }

        if (area > MAX_AREA_HECTARES) {
            return ZoneValidationResult(false, ZoneValidationReason.AREA_TOO_LARGE, area)
        }

        return ZoneValidationResult(true, ZoneValidationReason.OK, area)
    }

    private fun normalize(points: List<GeoPoint>): List<GeoPoint> {
        if (points.isEmpty()) return points
        return if (points.size >= 2 && points.first() == points.last()) {
            points.dropLast(1)
        } else {
            points
        }
    }
}
