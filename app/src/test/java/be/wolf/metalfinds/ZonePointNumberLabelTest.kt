package be.wolf.metalfinds

import org.junit.Assert.assertEquals
import org.junit.Test

class ZonePointNumberLabelTest {

    @Test
    fun `zone point number is one-based`() {
        assertEquals(1, zonePointNumber(0))
        assertEquals(2, zonePointNumber(1))
        assertEquals(10, zonePointNumber(9))
    }

    @Test
    fun `zone point number label matches numeric point number`() {
        assertEquals("1", zonePointNumberLabel(0))
        assertEquals("2", zonePointNumberLabel(1))
        assertEquals("10", zonePointNumberLabel(9))
    }
}
