package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class FindDateFilterPolicyTest {
    private val zoneId = ZoneId.of("Europe/Brussels")

    @Test
    fun `matches applies inclusive start and end date semantics`() {
        val day = LocalDate.of(2026, 3, 18)
        val noon = day.atTime(12, 0).atZone(zoneId).toInstant().toEpochMilli()

        assertTrue(FindDateFilterPolicy.matches(noon, "2026-03-18", "", zoneId))
        assertTrue(FindDateFilterPolicy.matches(noon, "", "2026-03-18", zoneId))
        assertTrue(FindDateFilterPolicy.matches(noon, "2026-03-18", "2026-03-18", zoneId))
        assertFalse(FindDateFilterPolicy.matches(noon, "2026-03-19", "", zoneId))
        assertFalse(FindDateFilterPolicy.matches(noon, "", "2026-03-17", zoneId))
    }

    @Test
    fun `todayRange returns same day bounds inputs`() {
        assertEquals("2026-03-18" to "2026-03-18", FindDateFilterPolicy.todayRange(zoneId, LocalDate.of(2026, 3, 18)))
    }

    @Test
    fun `lastDaysRange spans the requested number of calendar days inclusive`() {
        val today = LocalDate.of(2026, 3, 18)

        assertEquals("2026-03-12" to "2026-03-18", FindDateFilterPolicy.lastDaysRange(7, zoneId, today))
        assertEquals("2026-03-18" to "2026-03-18", FindDateFilterPolicy.lastDaysRange(1, zoneId, today))
    }

    @Test
    fun `lastDaysRange treats non positive spans as a single day`() {
        val today = LocalDate.of(2026, 3, 18)

        assertEquals("2026-03-18" to "2026-03-18", FindDateFilterPolicy.lastDaysRange(0, zoneId, today))
        assertEquals("2026-03-18" to "2026-03-18", FindDateFilterPolicy.lastDaysRange(-5, zoneId, today))
    }

    @Test
    fun `thisMonthRange covers the whole containing month`() {
        assertEquals(
            "2026-02-01" to "2026-02-28",
            FindDateFilterPolicy.thisMonthRange(zoneId, LocalDate.of(2026, 2, 18))
        )
        assertEquals(
            "2026-03-01" to "2026-03-31",
            FindDateFilterPolicy.thisMonthRange(zoneId, LocalDate.of(2026, 3, 1))
        )
    }

    @Test
    fun `thisMonthRange handles leap year february`() {
        assertEquals(
            "2028-02-01" to "2028-02-29",
            FindDateFilterPolicy.thisMonthRange(zoneId, LocalDate.of(2028, 2, 10))
        )
    }

    @Test
    fun `isValidDateInput accepts blank and iso dates but rejects malformed input`() {
        assertTrue(FindDateFilterPolicy.isValidDateInput(""))
        assertTrue(FindDateFilterPolicy.isValidDateInput("   "))
        assertTrue(FindDateFilterPolicy.isValidDateInput("2026-03-18"))
        assertFalse(FindDateFilterPolicy.isValidDateInput("18-03-2026"))
        assertFalse(FindDateFilterPolicy.isValidDateInput("2026-13-01"))
        assertFalse(FindDateFilterPolicy.isValidDateInput("2026-02-30"))
        assertFalse(FindDateFilterPolicy.isValidDateInput("tomorrow"))
    }

    @Test
    fun `isRangeOrdered only rejects a start strictly after a parseable end`() {
        assertTrue(FindDateFilterPolicy.isRangeOrdered("2026-03-18", "2026-03-18"))
        assertTrue(FindDateFilterPolicy.isRangeOrdered("2026-03-17", "2026-03-18"))
        assertFalse(FindDateFilterPolicy.isRangeOrdered("2026-03-19", "2026-03-18"))
    }

    @Test
    fun `isRangeOrdered stays permissive when a bound is missing or unparseable`() {
        assertTrue(FindDateFilterPolicy.isRangeOrdered("", "2026-03-18"))
        assertTrue(FindDateFilterPolicy.isRangeOrdered("2026-03-18", ""))
        assertTrue(FindDateFilterPolicy.isRangeOrdered("", ""))
        assertTrue(FindDateFilterPolicy.isRangeOrdered("nonsense", "2026-03-18"))
    }

    @Test
    fun `hasDateBound reports whether either bound is set`() {
        assertFalse(FindDateFilterPolicy.hasDateBound("", ""))
        assertTrue(FindDateFilterPolicy.hasDateBound("2026-03-18", ""))
        assertTrue(FindDateFilterPolicy.hasDateBound("", "2026-03-18"))
    }

    @Test
    fun `date picker millis round trip through utc midnight`() {
        val millis = FindDateFilterPolicy.isoDateToUtcMillis("2026-03-18")

        assertEquals(1773792000000L, millis)
        assertEquals("2026-03-18", FindDateFilterPolicy.utcMillisToIsoDate(millis!!))
    }

    @Test
    fun `isoDateToUtcMillis returns null for unusable input`() {
        assertEquals(null, FindDateFilterPolicy.isoDateToUtcMillis(""))
        assertEquals(null, FindDateFilterPolicy.isoDateToUtcMillis("18/03/2026"))
    }

    @Test
    fun `matches still ignores an unparseable bound`() {
        val noon = LocalDate.of(2026, 3, 18).atTime(12, 0).atZone(zoneId).toInstant().toEpochMilli()

        assertTrue(FindDateFilterPolicy.matches(noon, "not-a-date", "", zoneId))
        assertTrue(FindDateFilterPolicy.matches(noon, "", "not-a-date", zoneId))
    }
}
