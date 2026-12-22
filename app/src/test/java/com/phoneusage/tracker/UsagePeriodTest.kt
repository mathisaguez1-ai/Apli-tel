package com.phoneusage.tracker

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.concurrent.TimeUnit

class UsagePeriodTest {
    @Test
    fun providesExpectedDurations() {
        assertEquals(TimeUnit.HOURS.toMillis(24), UsagePeriod.LAST_24_HOURS.durationMillis)
        assertEquals(TimeUnit.DAYS.toMillis(30), UsagePeriod.LAST_30_DAYS.durationMillis)
    }

    @Test
    fun computesWindowStart() {
        val endTime = TimeUnit.DAYS.toMillis(40)

        assertEquals(
            TimeUnit.DAYS.toMillis(10),
            UsagePeriod.LAST_30_DAYS.startTime(endTime)
        )
        assertEquals(
            TimeUnit.DAYS.toMillis(39),
            UsagePeriod.LAST_24_HOURS.startTime(endTime)
        )
    }
}
