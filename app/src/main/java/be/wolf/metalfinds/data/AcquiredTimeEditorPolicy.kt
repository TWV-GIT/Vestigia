package be.wolf.metalfinds.data

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * Backs the "Edit acquired time" editor, which mixes manual `yyyy-MM-dd HH:mm` entry with a calendar
 * and a clock picker. All functions operate on the draft string so the manual field stays the single
 * source of truth; the pickers just rewrite it.
 */
object AcquiredTimeEditorPolicy {
    val PATTERN: String = "yyyy-MM-dd HH:mm"
    private val formatter = DateTimeFormatter.ofPattern(PATTERN)

    fun parse(draft: String): LocalDateTime? =
        draft.trim().takeIf { it.isNotBlank() && it != "-" }?.let {
            runCatching { LocalDateTime.parse(it, formatter) }.getOrNull()
        }

    fun format(dateTime: LocalDateTime): String = dateTime.format(formatter)

    /** A blank field is allowed (it clears nothing / saves nothing); anything else must parse. */
    fun isValidOrBlank(draft: String): Boolean {
        val trimmed = draft.trim()
        return trimmed.isBlank() || trimmed == "-" || parse(draft) != null
    }

    /** True only when the draft resolves to a concrete instant that can be saved. */
    fun isApplyable(draft: String): Boolean = parse(draft) != null

    /** The datetime the pickers should open on: the draft if usable, else [default]. */
    fun effectiveOrDefault(draft: String, default: LocalDateTime): LocalDateTime =
        parse(draft) ?: default

    /** Material's DatePicker exchanges UTC-midnight millis rather than local-zone millis. */
    fun dateToUtcMillis(date: LocalDate): Long =
        date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    fun utcMillisToDate(millis: Long): LocalDate =
        Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()

    /** Replace the date part, keeping the time from the draft (or [default] when unusable). */
    fun withDate(draft: String, date: LocalDate, default: LocalDateTime): String {
        val base = effectiveOrDefault(draft, default)
        return format(LocalDateTime.of(date, base.toLocalTime()))
    }

    /** Replace the time part, keeping the date from the draft (or [default] when unusable). */
    fun withTime(draft: String, hour: Int, minute: Int, default: LocalDateTime): String {
        val base = effectiveOrDefault(draft, default)
        return format(LocalDateTime.of(base.toLocalDate(), LocalTime.of(hour, minute)))
    }
}
