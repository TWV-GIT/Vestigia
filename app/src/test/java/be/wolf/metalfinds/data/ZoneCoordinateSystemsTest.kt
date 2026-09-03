package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ZoneCoordinateSystemsTest {

    @Test
    fun `wgs84 fields map x to longitude and y to latitude`() {
        val point = ZonePoint(latitude = 50.8503, longitude = 4.3517)

        val fields = ZoneCoordinateFormatter.format(point, ZoneCoordinateSystem.WGS84)
        val parsed = ZoneCoordinateFormatter.parsePointOrNull(fields.x, fields.y, ZoneCoordinateSystem.WGS84)

        assertEquals("4.3517", fields.x)
        assertEquals("50.8503", fields.y)
        assertEquals(point, parsed)
    }

    @Test
    fun `lambert72 conversion matches stakeholder reference and round trips back to original wgs84 point`() {
        val point = ZonePoint(latitude = 50.8476452, longitude = 4.3575587)

        val lambert = Lambert72Converter.fromWgs84(point)
        val roundTripped = Lambert72Converter.toWgs84(lambert.first, lambert.second)

        assertEquals(149211.70, lambert.first, 0.2)
        assertEquals(170804.76, lambert.second, 0.2)
        assertNotNull(roundTripped)
        assertEquals(point.latitude, roundTripped!!.latitude, 0.0002)
        assertEquals(point.longitude, roundTripped.longitude, 0.0002)
    }

    @Test
    fun `lambert72 formatted fields parse back to near original point`() {
        val point = ZonePoint(latitude = 51.2194, longitude = 4.4025)

        val fields = ZoneCoordinateFormatter.format(point, ZoneCoordinateSystem.BELGIAN_LAMBERT_72)
        val parsed = ZoneCoordinateFormatter.parsePointOrNull(
            fields.x,
            fields.y,
            ZoneCoordinateSystem.BELGIAN_LAMBERT_72
        )

        assertNotNull(parsed)
        assertTrue(fields.x.toDouble() > 0.0)
        assertTrue(fields.y.toDouble() > 0.0)
        assertEquals(point.latitude, parsed!!.latitude, 0.0003)
        assertEquals(point.longitude, parsed.longitude, 0.0003)
    }

}
