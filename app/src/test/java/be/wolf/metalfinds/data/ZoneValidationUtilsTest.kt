package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZoneValidationUtilsTest {

    @Test
    fun `area computation handles exactly one hectare boundary`() {
        val polygon = squareAtEquator(sideMeters = 100.0)

        val area = ZoneValidationUtils.areaHectares(polygon)

        assertEquals(1.0, area, 0.02)
    }

    @Test
    fun `validation accepts polygon at one hectare boundary`() {
        val polygon = squareAtEquator(sideMeters = 100.0)

        val result = ZoneValidationUtils.validate(polygon)

        assertTrue(result.isValid)
        assertEquals(ZoneValidationReason.OK, result.reason)
        assertEquals(1.0, result.areaHectares!!, 0.02)
    }

    @Test
    fun `validation rejects polygon larger than one hectare`() {
        val polygon = squareAtEquator(sideMeters = 110.0)

        val result = ZoneValidationUtils.validate(polygon)

        assertFalse(result.isValid)
        assertEquals(ZoneValidationReason.AREA_TOO_LARGE, result.reason)
        assertTrue(result.areaHectares!! > 1.0)
    }

    @Test
    fun `validation rejects malformed polygons`() {
        val malformed = listOf(
            GeoPoint(0.0, 0.0),
            GeoPoint(Double.NaN, 0.001),
            GeoPoint(0.001, 0.001)
        )

        val result = ZoneValidationUtils.validate(malformed)

        assertFalse(result.isValid)
        assertEquals(ZoneValidationReason.MALFORMED_POINT, result.reason)
    }

    @Test
    fun `validation rejects too few distinct points`() {
        val tooFew = listOf(
            GeoPoint(50.0, 4.0),
            GeoPoint(50.0, 4.0),
            GeoPoint(50.0, 4.0)
        )

        val result = ZoneValidationUtils.validate(tooFew)

        assertFalse(result.isValid)
        assertEquals(ZoneValidationReason.TOO_FEW_POINTS, result.reason)
    }

    @Test
    fun `validation treats explicit closing point as valid polygon`() {
        val open = squareAtEquator(sideMeters = 80.0)
        val closed = open + open.first()

        val result = ZoneValidationUtils.validate(closed)

        assertTrue(result.isValid)
        assertEquals(ZoneValidationReason.OK, result.reason)
    }

    private fun squareAtEquator(sideMeters: Double): List<GeoPoint> {
        val metersToDegrees = 1.0 / 111_320.0
        val delta = sideMeters * metersToDegrees
        return listOf(
            GeoPoint(0.0, 0.0),
            GeoPoint(0.0, delta),
            GeoPoint(delta, delta),
            GeoPoint(delta, 0.0)
        )
    }
}
