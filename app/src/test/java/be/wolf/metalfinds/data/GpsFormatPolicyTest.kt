package be.wolf.metalfinds.data

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class GpsFormatPolicyTest {

    @Test
    fun `formatCoordinate returns dash for null`() {
        assertEquals("-", GpsFormatPolicy.formatCoordinate(null))
    }

    @Test
    fun `formatCoordinate rounds to max 7 decimals`() {
        assertEquals("50.1234568", GpsFormatPolicy.formatCoordinate(50.123456789))
        assertEquals("4.9876543", GpsFormatPolicy.formatCoordinate(4.987654321))
    }

    @Test
    fun `formatCoordinate trims trailing zeros after rounding`() {
        assertEquals("50.1", GpsFormatPolicy.formatCoordinate(50.1000000001))
    }

    @Test
    fun `formatCoordinateOrEmpty returns empty for null`() {
        assertEquals("", GpsFormatPolicy.formatCoordinateOrEmpty(null))
    }

    @Test
    fun `formatAccuracyMeters always returns one decimal place`() {
        assertEquals("3.1", GpsFormatPolicy.formatAccuracyMeters(3.1415f))
        assertEquals("3.1", GpsFormatPolicy.formatAccuracyMeters(3.1f))
        assertEquals("3.0", GpsFormatPolicy.formatAccuracyMeters(3f))
        assertEquals("0.0", GpsFormatPolicy.formatAccuracyMeters(null))
    }

    @Test
    fun `formatAccuracyMeters uses dot separator regardless of device locale`() {
        val originalLocale = Locale.getDefault()
        Locale.setDefault(Locale.FRANCE)
        try {
            assertEquals("3.1", GpsFormatPolicy.formatAccuracyMeters(3.1415f))
        } finally {
            Locale.setDefault(originalLocale)
        }
    }

    @Test
    fun `roundCoordinate rounds to seven decimals`() {
        assertEquals(50.1234568, GpsFormatPolicy.roundCoordinate(50.123456789), 0.0)
    }
}
