package be.wolf.metalfinds.data

import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

private const val ARC_SECONDS_TO_RADIANS = PI / (180.0 * 3600.0)
private const val WGS84_A = 6378137.0
private const val WGS84_F = 1.0 / 298.257223563
private const val INTL1979_A = 6378388.0
private const val INTL1979_F = 1.0 / 297.0
private const val LAMBERT72_FALSE_EASTING = 150_000.013
private const val LAMBERT72_FALSE_NORTHING = 5_400_088.438
private const val LAMBERT72_CENTRAL_MERIDIAN_DEGREES = 4.367486666666666
private const val LAMBERT72_SCALE = 0.7716421928
private const val LAMBERT72_PROJECTION_CONSTANT = 11_565_915.812935

private data class CartesianPoint(val x: Double, val y: Double, val z: Double)
private data class GeodeticPoint(val latitudeDegrees: Double, val longitudeDegrees: Double)

enum class ZoneCoordinateSystem(
    val storageValue: String,
    val displayName: String,
    val xLabel: String,
    val yLabel: String
) {
    WGS84(
        storageValue = "wgs84",
        displayName = "WGS 84",
        xLabel = "X (lon)",
        yLabel = "Y (lat)"
    ),
    BELGIAN_LAMBERT_72(
        storageValue = "belgian_lambert_72",
        displayName = "Belgian Lambert 72",
        xLabel = "X (m)",
        yLabel = "Y (m)"
    );

    companion object {
        val default: ZoneCoordinateSystem = WGS84
    }
}

data class ZoneCoordinateFields(
    val x: String,
    val y: String
)

object ZoneCoordinateFormatter {
    fun format(point: ZonePoint, coordinateSystem: ZoneCoordinateSystem): ZoneCoordinateFields {
        return when (coordinateSystem) {
            ZoneCoordinateSystem.WGS84 -> ZoneCoordinateFields(
                x = GpsFormatPolicy.formatCoordinate(point.longitude),
                y = GpsFormatPolicy.formatCoordinate(point.latitude)
            )
            ZoneCoordinateSystem.BELGIAN_LAMBERT_72 -> {
                val projected = Lambert72Converter.fromWgs84(point)
                ZoneCoordinateFields(
                    x = formatProjected(projected.first),
                    y = formatProjected(projected.second)
                )
            }
        }
    }

    fun parsePointOrNull(
        xInput: String,
        yInput: String,
        coordinateSystem: ZoneCoordinateSystem
    ): ZonePoint? {
        val x = xInput.trim().replace(',', '.').toDoubleOrNull() ?: return null
        val y = yInput.trim().replace(',', '.').toDoubleOrNull() ?: return null
        return when (coordinateSystem) {
            ZoneCoordinateSystem.WGS84 -> {
                if (y !in -90.0..90.0 || x !in -180.0..180.0) return null
                ZonePoint(
                    latitude = GpsFormatPolicy.roundCoordinate(y),
                    longitude = GpsFormatPolicy.roundCoordinate(x)
                )
            }
            ZoneCoordinateSystem.BELGIAN_LAMBERT_72 -> Lambert72Converter.toWgs84(x, y)
        }
    }

    private fun formatProjected(value: Double): String =
        java.math.BigDecimal.valueOf(value)
            .setScale(2, java.math.RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
}

object Lambert72Converter {
    private val wgs84E2 = eccentricitySquared(WGS84_F)
    private val intlE2 = eccentricitySquared(INTL1979_F)
    private val intlE = sqrt(intlE2)
    private val wgs84E = sqrt(wgs84E2)
    private val centralMeridianRadians = Math.toRadians(LAMBERT72_CENTRAL_MERIDIAN_DEGREES)

    fun fromWgs84(point: ZonePoint): Pair<Double, Double> {
        val belgianDatum = applyHelmert(
            geodeticToCartesian(point.latitude, point.longitude, WGS84_A, wgs84E2),
            dx = 106.868628,
            dy = -52.297783,
            dz = 103.723893,
            rxArcSeconds = -0.336570,
            ryArcSeconds = 0.456955,
            rzArcSeconds = -1.842183,
            dsPpm = 1.2727
        )
        val geodetic = cartesianToGeodetic(belgianDatum, INTL1979_A, intlE2)
        return projectBelgianDatum(geodetic.latitudeDegrees, geodetic.longitudeDegrees)
    }

    fun toWgs84(x: Double, y: Double): ZonePoint? {
        val belgianGeodetic = unprojectBelgianDatum(x, y)
        val wgs84Cartesian = applyHelmert(
            geodeticToCartesian(belgianGeodetic.latitudeDegrees, belgianGeodetic.longitudeDegrees, INTL1979_A, intlE2),
            dx = -106.868628,
            dy = 52.297783,
            dz = -103.723893,
            rxArcSeconds = 0.336570,
            ryArcSeconds = -0.456955,
            rzArcSeconds = 1.842183,
            dsPpm = -1.2727
        )
        val geodetic = cartesianToGeodetic(wgs84Cartesian, WGS84_A, wgs84E2)
        if (geodetic.latitudeDegrees !in -90.0..90.0 || geodetic.longitudeDegrees !in -180.0..180.0) return null
        return ZonePoint(
            latitude = GpsFormatPolicy.roundCoordinate(geodetic.latitudeDegrees),
            longitude = GpsFormatPolicy.roundCoordinate(geodetic.longitudeDegrees)
        )
    }

    private fun projectBelgianDatum(latitudeDegrees: Double, longitudeDegrees: Double): Pair<Double, Double> {
        val latitude = Math.toRadians(latitudeDegrees)
        val longitude = Math.toRadians(longitudeDegrees)
        val t = tan(PI / 4.0 - latitude / 2.0) / ((1 - intlE * sin(latitude)) / (1 + intlE * sin(latitude))).pow(intlE / 2.0)
        val r = LAMBERT72_PROJECTION_CONSTANT * t.pow(LAMBERT72_SCALE)
        val theta = LAMBERT72_SCALE * (longitude - centralMeridianRadians)
        val x = LAMBERT72_FALSE_EASTING + r * sin(theta)
        val y = LAMBERT72_FALSE_NORTHING - r * cos(theta)
        return x to y
    }

    private fun unprojectBelgianDatum(x: Double, y: Double): GeodeticPoint {
        val dx = x - LAMBERT72_FALSE_EASTING
        val dy = LAMBERT72_FALSE_NORTHING - y
        val theta = atan2(dx, dy)
        val longitude = centralMeridianRadians + theta / LAMBERT72_SCALE
        val radius = sqrt(dx * dx + dy * dy)
        val t = (radius / LAMBERT72_PROJECTION_CONSTANT).pow(1.0 / LAMBERT72_SCALE)
        var latitude = PI / 2.0 - 2.0 * atan(t)
        repeat(8) {
            latitude = PI / 2.0 - 2.0 * atan(t * ((1 - intlE * sin(latitude)) / (1 + intlE * sin(latitude))).pow(intlE / 2.0))
        }
        return GeodeticPoint(Math.toDegrees(latitude), Math.toDegrees(longitude))
    }

    private fun geodeticToCartesian(latitudeDegrees: Double, longitudeDegrees: Double, semiMajorAxis: Double, eccentricitySquared: Double): CartesianPoint {
        val latitude = Math.toRadians(latitudeDegrees)
        val longitude = Math.toRadians(longitudeDegrees)
        val sinLatitude = sin(latitude)
        val cosLatitude = cos(latitude)
        val radius = semiMajorAxis / sqrt(1 - eccentricitySquared * sinLatitude * sinLatitude)
        return CartesianPoint(
            x = radius * cosLatitude * cos(longitude),
            y = radius * cosLatitude * sin(longitude),
            z = radius * (1 - eccentricitySquared) * sinLatitude
        )
    }

    private fun cartesianToGeodetic(point: CartesianPoint, semiMajorAxis: Double, eccentricitySquared: Double): GeodeticPoint {
        val longitude = atan2(point.y, point.x)
        val p = sqrt(point.x * point.x + point.y * point.y)
        var latitude = atan(point.z / (p * (1 - eccentricitySquared)))
        repeat(8) {
            val sinLatitude = sin(latitude)
            val radius = semiMajorAxis / sqrt(1 - eccentricitySquared * sinLatitude * sinLatitude)
            latitude = atan((point.z + eccentricitySquared * radius * sinLatitude) / p)
        }
        return GeodeticPoint(Math.toDegrees(latitude), Math.toDegrees(longitude))
    }

    private fun applyHelmert(
        point: CartesianPoint,
        dx: Double,
        dy: Double,
        dz: Double,
        rxArcSeconds: Double,
        ryArcSeconds: Double,
        rzArcSeconds: Double,
        dsPpm: Double
    ): CartesianPoint {
        val rx = rxArcSeconds * ARC_SECONDS_TO_RADIANS
        val ry = ryArcSeconds * ARC_SECONDS_TO_RADIANS
        val rz = rzArcSeconds * ARC_SECONDS_TO_RADIANS
        val scale = 1.0 + dsPpm * 1e-6
        return CartesianPoint(
            x = dx + scale * point.x - rz * point.y + ry * point.z,
            y = dy + rz * point.x + scale * point.y - rx * point.z,
            z = dz - ry * point.x + rx * point.y + scale * point.z
        )
    }

    private fun eccentricitySquared(flattening: Double): Double = 2 * flattening - flattening * flattening
}
