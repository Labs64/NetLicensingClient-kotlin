package com.labs64.netlicensing.util

import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.TimeZone

/** Date-time conversion in the ISO 8601 format of the API, always in UTC. */
object DateUtils {
    private val UTC: TimeZone = TimeZone.getTimeZone("UTC")

    @JvmStatic
    fun getCurrentDate(): Calendar = Calendar.getInstance(UTC)

    /**
     * Parses an ISO 8601 date-time such as `2026-12-10T10:00:00Z` or `2026-12-10T10:00:00.123+01:00`.
     *
     * @throws IllegalArgumentException if the text is not a valid date-time.
     */
    @JvmStatic
    fun parseDate(dateTime: String): Calendar {
        val instant =
            try {
                OffsetDateTime.parse(dateTime.trim(), DateTimeFormatter.ISO_OFFSET_DATE_TIME).toInstant()
            } catch (e: Exception) {
                try {
                    java.time.LocalDateTime
                        .parse(dateTime.trim())
                        .toInstant(java.time.ZoneOffset.UTC)
                } catch (e2: Exception) {
                    throw IllegalArgumentException("Not an ISO 8601 date-time: $dateTime", e)
                }
            }
        return GregorianCalendar(UTC).apply { timeInMillis = instant.toEpochMilli() }
    }

    /** Formats [date] as ISO 8601 in UTC, for example `2026-12-10T10:00:00Z`. */
    @JvmStatic
    fun printDate(date: Calendar): String = DateTimeFormatter.ISO_INSTANT.format(date.toInstant())

    /** Formats [date] as ISO 8601 in UTC, for example `2026-12-10T10:00:00Z`. */
    @JvmStatic
    fun printDate(date: Date): String = DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochMilli(date.time))
}
