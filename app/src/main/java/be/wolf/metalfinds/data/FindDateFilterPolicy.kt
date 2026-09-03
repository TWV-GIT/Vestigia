package be.wolf.metalfinds.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

object FindDateFilterPolicy {
    fun matches(foundAt: Long, startDate: String, endDate: String, zoneId: ZoneId = ZoneId.systemDefault()): Boolean {
        val start = parseStartMillis(startDate, zoneId)
        val end = parseEndMillis(endDate, zoneId)
        if (start != null && foundAt < start) return false
        if (end != null && foundAt > end) return false
        return true
    }

    fun todayRange(zoneId: ZoneId = ZoneId.systemDefault(), today: LocalDate = LocalDate.now(zoneId)): Pair<String, String> =
        today.toString() to today.toString()

    /** Inclusive range covering the last [days] calendar days, ending today. */
    fun lastDaysRange(
        days: Int,
        zoneId: ZoneId = ZoneId.systemDefault(),
        today: LocalDate = LocalDate.now(zoneId)
    ): Pair<String, String> {
        val span = days.coerceAtLeast(1)
        return today.minusDays((span - 1).toLong()).toString() to today.toString()
    }

    /** Inclusive range covering the calendar month that contains [today]. */
    fun thisMonthRange(
        zoneId: ZoneId = ZoneId.systemDefault(),
        today: LocalDate = LocalDate.now(zoneId)
    ): Pair<String, String> =
        today.withDayOfMonth(1).toString() to today.withDayOfMonth(today.lengthOfMonth()).toString()

    fun parseDate(value: String): LocalDate? =
        value.trim().takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    /**
     * A blank field means "no bound", which is always acceptable. Anything else has to parse,
     * otherwise the bound is silently dropped when filtering.
     */
    fun isValidDateInput(value: String): Boolean = value.isBlank() || parseDate(value) != null

    /** True unless both bounds parse and the start lies strictly after the end. */
    fun isRangeOrdered(startDate: String, endDate: String): Boolean {
        val start = parseDate(startDate) ?: return true
        val end = parseDate(endDate) ?: return true
        return !start.isAfter(end)
    }

    fun hasDateBound(startDate: String, endDate: String): Boolean =
        startDate.isNotBlank() || endDate.isNotBlank()

    /** Material date pickers hand back UTC-midnight millis rather than local-zone millis. */
    fun isoDateToUtcMillis(value: String): Long? =
        parseDate(value)?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()

    fun utcMillisToIsoDate(millis: Long): String =
        Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()

    internal fun parseStartMillis(value: String, zoneId: ZoneId = ZoneId.systemDefault()): Long? =
        parseDate(value)?.atStartOfDay(zoneId)?.toInstant()?.toEpochMilli()

    internal fun parseEndMillis(value: String, zoneId: ZoneId = ZoneId.systemDefault()): Long? =
        parseDate(value)?.plusDays(1)?.atStartOfDay(zoneId)?.toInstant()?.toEpochMilli()?.minus(1L)
}
