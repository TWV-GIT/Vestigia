package be.wolf.metalfinds.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class AcquiredTimeEditorPolicyTest {
    private val default = LocalDateTime.of(2026, 1, 2, 8, 30)

    @Test
    fun `parse accepts the canonical pattern and rejects others`() {
        assertEquals(LocalDateTime.of(2026, 3, 18, 14, 5), AcquiredTimeEditorPolicy.parse("2026-03-18 14:05"))
        assertNull(AcquiredTimeEditorPolicy.parse("2026-03-18"))
        assertNull(AcquiredTimeEditorPolicy.parse("18/03/2026 14:05"))
        assertNull(AcquiredTimeEditorPolicy.parse("2026-13-01 00:00"))
        assertNull(AcquiredTimeEditorPolicy.parse("nonsense"))
    }

    @Test
    fun `parse treats blank and dash as no value`() {
        assertNull(AcquiredTimeEditorPolicy.parse(""))
        assertNull(AcquiredTimeEditorPolicy.parse("   "))
        assertNull(AcquiredTimeEditorPolicy.parse("-"))
    }

    @Test
    fun `isValidOrBlank permits empty input but not malformed input`() {
        assertTrue(AcquiredTimeEditorPolicy.isValidOrBlank(""))
        assertTrue(AcquiredTimeEditorPolicy.isValidOrBlank("-"))
        assertTrue(AcquiredTimeEditorPolicy.isValidOrBlank("2026-03-18 14:05"))
        assertFalse(AcquiredTimeEditorPolicy.isValidOrBlank("2026-03-18"))
        assertFalse(AcquiredTimeEditorPolicy.isValidOrBlank("garbage"))
    }

    @Test
    fun `isApplyable only for a concrete instant`() {
        assertTrue(AcquiredTimeEditorPolicy.isApplyable("2026-03-18 14:05"))
        assertFalse(AcquiredTimeEditorPolicy.isApplyable(""))
        assertFalse(AcquiredTimeEditorPolicy.isApplyable("2026-03-18"))
    }

    @Test
    fun `effectiveOrDefault falls back only when unusable`() {
        assertEquals(
            LocalDateTime.of(2026, 3, 18, 14, 5),
            AcquiredTimeEditorPolicy.effectiveOrDefault("2026-03-18 14:05", default)
        )
        assertEquals(default, AcquiredTimeEditorPolicy.effectiveOrDefault("", default))
        assertEquals(default, AcquiredTimeEditorPolicy.effectiveOrDefault("bad", default))
    }

    @Test
    fun `date round trips through utc midnight millis`() {
        val millis = AcquiredTimeEditorPolicy.dateToUtcMillis(LocalDate.of(2026, 3, 18))

        assertEquals(1773792000000L, millis)
        assertEquals(LocalDate.of(2026, 3, 18), AcquiredTimeEditorPolicy.utcMillisToDate(millis))
    }

    @Test
    fun `withDate swaps the day but keeps the time`() {
        val result = AcquiredTimeEditorPolicy.withDate("2026-03-18 14:05", LocalDate.of(2026, 12, 25), default)

        assertEquals("2026-12-25 14:05", result)
    }

    @Test
    fun `withDate uses the default time when the draft has none`() {
        val result = AcquiredTimeEditorPolicy.withDate("", LocalDate.of(2026, 12, 25), default)

        assertEquals("2026-12-25 08:30", result)
    }

    @Test
    fun `withTime swaps the clock but keeps the day`() {
        val result = AcquiredTimeEditorPolicy.withTime("2026-03-18 14:05", 9, 7, default)

        assertEquals("2026-03-18 09:07", result)
    }

    @Test
    fun `withTime uses the default date when the draft has none`() {
        val result = AcquiredTimeEditorPolicy.withTime("bad", 23, 59, default)

        assertEquals("2026-01-02 23:59", result)
    }

    @Test
    fun `format is stable and reparses to the same value`() {
        val dt = LocalDateTime.of(2026, 7, 9, 6, 4)
        val text = AcquiredTimeEditorPolicy.format(dt)

        assertEquals("2026-07-09 06:04", text)
        assertEquals(dt, AcquiredTimeEditorPolicy.parse(text))
    }
}
