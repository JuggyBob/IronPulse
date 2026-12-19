/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example

import com.example.ui.screens.millisToNextMidnight
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

/**
 * 24-009 remainder: the Home day ticker's midnight math, including DST transition days
 * (the rollover itself needs a production clock seam to script in compose tests).
 */
class HomeTickerTest {

    private lateinit var originalZone: TimeZone

    @Before
    fun setUp() {
        originalZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(originalZone)
    }

    private fun at(year: Int, monthZeroBased: Int, day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    @Test
    fun normalDayCountsToNextMidnight() {
        val noon = at(2025, Calendar.JANUARY, 15, 12, 0)
        assertEquals(12L * 60L * 60L * 1000L, millisToNextMidnight(noon))
    }

    @Test
    fun exactlyMidnightCountsAFullDay() {
        val midnight = at(2025, Calendar.JANUARY, 15, 0, 0)
        assertEquals(24L * 60L * 60L * 1000L, millisToNextMidnight(midnight))
    }

    @Test
    fun springForwardDayIsTwentyThreeHours() {
        val halfPastMidnight = at(2026, Calendar.MARCH, 8, 0, 30)
        assertEquals(22L * 3600L * 1000L + 1800L * 1000L, millisToNextMidnight(halfPastMidnight))
    }

    @Test
    fun fallBackDayIsTwentyFiveHours() {
        val halfPastMidnight = at(2026, Calendar.NOVEMBER, 1, 0, 30)
        assertEquals(24L * 3600L * 1000L + 1800L * 1000L, millisToNextMidnight(halfPastMidnight))
    }
}
