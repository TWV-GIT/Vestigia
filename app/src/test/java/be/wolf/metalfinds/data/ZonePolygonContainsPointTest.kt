package be.wolf.metalfinds.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZonePolygonContainsPointTest {

    private val square = listOf(
        ZonePoint(50.0, 4.0),
        ZonePoint(50.0, 4.001),
        ZonePoint(50.001, 4.001),
        ZonePoint(50.001, 4.0)
    )

    @Test
    fun `containsPoint returns true for inside point regardless of winding order`() {
        val inside = ZonePoint(50.0005, 4.0005)

        assertTrue(ZonePolygon.containsPoint(inside, square))
        assertTrue(ZonePolygon.containsPoint(inside, square.reversed()))
    }

    @Test
    fun `containsPoint returns true for boundary point`() {
        val boundary = ZonePoint(50.0, 4.0005)

        assertTrue(ZonePolygon.containsPoint(boundary, square))
    }

    @Test
    fun `containsPoint returns false for outside point`() {
        val outside = ZonePoint(50.002, 4.002)

        assertFalse(ZonePolygon.containsPoint(outside, square))
    }

    @Test
    fun `containsPoint supports closed polygon with repeated first point`() {
        val closed = square + square.first()

        assertTrue(ZonePolygon.containsPoint(ZonePoint(50.0005, 4.0005), closed))
    }
}
