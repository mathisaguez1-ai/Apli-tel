package com.phoneusage.tracker

enum class UsageEventType {
    FOREGROUND,
    BACKGROUND
}

data class UsageEventRecord(
    val timestamp: Long,
    val packageName: String,
    val type: UsageEventType
)

object UsageCalculator {
    fun calculate(
        events: List<UsageEventRecord>,
        windowStart: Long,
        windowEnd: Long
    ): Map<String, Long> {
        require(windowEnd >= windowStart) { "windowEnd must be greater than or equal to windowStart" }
        if (windowEnd == windowStart || events.isEmpty()) return emptyMap()

        val sortedEvents = events.sortedBy { it.timestamp }
        val totals = mutableMapOf<String, Long>()
        var foregroundPackage: String? = null
        var foregroundSince = 0L

        fun updateState(event: UsageEventRecord) {
            when (event.type) {
                UsageEventType.FOREGROUND -> {
                    foregroundPackage = event.packageName
                    foregroundSince = event.timestamp
                }
                UsageEventType.BACKGROUND -> {
                    if (foregroundPackage == event.packageName) {
                        foregroundPackage = null
                    }
                }
            }
        }

        fun addDuration(from: Long, until: Long) {
            val packageName = foregroundPackage ?: return
            val clippedFrom = maxOf(from, windowStart)
            val clippedUntil = minOf(until, windowEnd)
            if (clippedUntil > clippedFrom) {
                totals[packageName] = (totals[packageName] ?: 0L) + clippedUntil - clippedFrom
            }
        }

        for (event in sortedEvents) {
            if (event.timestamp >= windowStart) break
            updateState(event)
        }

        val windowEvents = sortedEvents.dropWhile { it.timestamp < windowStart }
        if (foregroundPackage == null) {
            val firstWindowEvent = windowEvents.firstOrNull { it.timestamp <= windowEnd }
            if (firstWindowEvent?.type == UsageEventType.BACKGROUND) {
                foregroundPackage = firstWindowEvent.packageName
                foregroundSince = windowStart
            }
        }

        for (event in windowEvents) {
            if (event.timestamp > windowEnd) break
            addDuration(foregroundSince, event.timestamp)
            updateState(event)
        }
        addDuration(foregroundSince, windowEnd)

        return totals
    }
}
