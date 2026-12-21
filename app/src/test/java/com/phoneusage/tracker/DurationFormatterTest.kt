package com.phoneusage.tracker

import org.junit.Assert.assertEquals
import org.junit.Test

class DurationFormatterTest {
    @Test
    fun formatsSeconds() {
        assertEquals("0 s", DurationFormatter.format(0))
        assertEquals("59 s", DurationFormatter.format(59_000))
    }

    @Test
    fun formatsMinutes() {
        assertEquals("1 min", DurationFormatter.format(60_000))
        assertEquals("45 min", DurationFormatter.format(2_700_000))
    }

    @Test
    fun formatsHoursAndMinutes() {
        assertEquals("1 h 00 min", DurationFormatter.format(3_600_000))
        assertEquals("1 h 02 min", DurationFormatter.format(3_720_000))
    }
}
