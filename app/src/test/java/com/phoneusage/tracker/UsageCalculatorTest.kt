package com.phoneusage.tracker

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class UsageCalculatorTest {
    @Test
    fun aggregatesForegroundSessionsWithinWindow() {
        val events = listOf(
            event(900, "app.a", UsageEventType.FOREGROUND),
            event(2_000, "app.a", UsageEventType.BACKGROUND),
            event(3_000, "app.b", UsageEventType.FOREGROUND),
            event(5_000, "app.b", UsageEventType.BACKGROUND),
            event(6_000, "app.a", UsageEventType.FOREGROUND),
            event(8_000, "app.a", UsageEventType.BACKGROUND)
        )

        val result = UsageCalculator.calculate(events, windowStart = 1_000, windowEnd = 10_000)

        assertEquals(mapOf("app.a" to 3_000L, "app.b" to 2_000L), result)
    }

    @Test
    fun clipsSessionsToWindowBoundaries() {
        val events = listOf(
            event(0, "app.a", UsageEventType.FOREGROUND),
            event(10_000, "app.a", UsageEventType.BACKGROUND)
        )

        val result = UsageCalculator.calculate(events, windowStart = 1_000, windowEnd = 5_000)

        assertEquals(mapOf("app.a" to 4_000L), result)
    }

    @Test
    fun infersForegroundAppWhenHistoryIsMissing() {
        val events = listOf(
            event(3_000, "app.a", UsageEventType.BACKGROUND),
            event(4_000, "app.b", UsageEventType.FOREGROUND),
            event(6_000, "app.b", UsageEventType.BACKGROUND)
        )

        val result = UsageCalculator.calculate(events, windowStart = 1_000, windowEnd = 10_000)

        assertEquals(mapOf("app.a" to 2_000L, "app.b" to 2_000L), result)
    }

    @Test
    fun sortsUnorderedEvents() {
        val events = listOf(
            event(5_000, "app.b", UsageEventType.BACKGROUND),
            event(1_000, "app.a", UsageEventType.FOREGROUND),
            event(3_000, "app.b", UsageEventType.FOREGROUND),
            event(2_000, "app.a", UsageEventType.BACKGROUND)
        )

        val result = UsageCalculator.calculate(events, windowStart = 0, windowEnd = 10_000)

        assertEquals(mapOf("app.a" to 1_000L, "app.b" to 2_000L), result)
    }

    @Test
    fun aggregatesAcrossThirtyDays() {
        val day = TimeUnit.DAYS.toMillis(1)
        val events = listOf(
            event(0, "app.a", UsageEventType.FOREGROUND),
            event(day, "app.a", UsageEventType.BACKGROUND),
            event(20 * day, "app.b", UsageEventType.FOREGROUND),
            event(25 * day, "app.b", UsageEventType.BACKGROUND)
        )

        val result = UsageCalculator.calculate(events, windowStart = 0, windowEnd = 30 * day)

        assertEquals(mapOf("app.a" to day, "app.b" to 5 * day), result)
    }

    @Test
    fun returnsEmptyMapWithoutEvents() {
        val result = UsageCalculator.calculate(emptyList(), windowStart = 0, windowEnd = 10_000)

        assertTrue(result.isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidWindow() {
        UsageCalculator.calculate(emptyList(), windowStart = 2_000, windowEnd = 1_000)
    }

    private fun event(timestamp: Long, packageName: String, type: UsageEventType) =
        UsageEventRecord(timestamp, packageName, type)
}
