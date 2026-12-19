/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.data.model

import java.util.Calendar

/**
 * A timezone-stable local calendar date, encoded as `yyyyMMdd` in a Long.
 *
 * A streak is about the athlete's calendar, not about a UTC instant. Storing only a local midnight
 * epoch is not enough: if the athlete flies from Berlin to New York, that epoch can resolve to the
 * neighbouring date. The key is derived from the calendar fields and therefore survives timezone
 * changes, DST and clock changes without moving a planned workout to another day.
 */
object LocalDateKey {

    /** The key for the local date containing [timestamp], or 0 for a missing timestamp. */
    fun keyOf(timestamp: Long): Long {
        if (timestamp <= 0L) return 0L
        val calendar = Calendar.getInstance().apply { timeInMillis = timestamp }
        return keyOf(
            year = calendar.get(Calendar.YEAR),
            month = calendar.get(Calendar.MONTH) + 1,
            day = calendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun keyOf(year: Int, month: Int, day: Int): Long =
        if (isValidDate(year, month, day)) year * 10_000L + month * 100L + day else 0L

    private fun isLeapYear(year: Int): Boolean =
        year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)

    private fun daysInMonth(year: Int, month: Int): Int = when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> 0
    }

    private fun isValidDate(year: Int, month: Int, day: Int): Boolean =
        year >= 1 && day in 1..daysInMonth(year, month)

    /** True only for a key that encodes a real calendar date; 0 (missing) is invalid. */
    private fun isValidKey(key: Long): Boolean {
        if (key <= 0L) return false
        val year = (key / 10_000L).toInt()
        val month = ((key / 100L) % 100L).toInt()
        val day = (key % 100L).toInt()
        return isValidDate(year, month, day)
    }

    /** Local midnight of [key] in the device's current timezone, or 0 for an invalid key. */
    fun timestampOf(key: Long): Long {
        if (!isValidKey(key)) return 0L
        val year = (key / 10_000L).toInt()
        val month = ((key / 100L) % 100L).toInt()
        val day = (key % 100L).toInt()
        val calendar = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day, 0, 0, 0)
        }
        // A date a timezone skipped entirely (and any other lenient roll) resolves to different
        // fields; reject it instead of silently moving the workout to a neighbouring date.
        val resolved = calendar.timeInMillis
        return if (calendar.get(Calendar.YEAR) == year &&
            calendar.get(Calendar.MONTH) == month - 1 &&
            calendar.get(Calendar.DAY_OF_MONTH) == day
        ) {
            resolved
        } else {
            0L
        }
    }

    /** Moves [key] by [days] calendar days, staying on the same wall-clock date. */
    fun plusDays(key: Long, days: Int): Long {
        val timestamp = timestampOf(key)
        if (timestamp <= 0L) return 0L
        val calendar = Calendar.getInstance().apply {
            timeInMillis = timestamp
            add(Calendar.DAY_OF_MONTH, days)
        }
        return keyOf(calendar.timeInMillis)
    }

    /** ISO weekday of [key]: 1 = Monday ... 7 = Sunday, or 0 for an invalid/missing key. */
    fun isoDayOfWeek(key: Long): Int {
        val timestamp = timestampOf(key)
        return if (timestamp > 0L) ActivityHeatmap.isoDayOfWeek(timestamp) else 0
    }

    /** The first day of the calendar week containing [key], or 0 for an invalid/missing key. */
    fun startOfWeekKey(key: Long, weekStartsOnMonday: Boolean): Long {
        val iso = isoDayOfWeek(key)
        if (iso <= 0) return 0L
        val offset = if (weekStartsOnMonday) iso - 1 else iso % 7
        return plusDays(key, -offset)
    }
}
