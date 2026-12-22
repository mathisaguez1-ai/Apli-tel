package com.phoneusage.tracker

import java.util.concurrent.TimeUnit

enum class UsagePeriod(val days: Int) {
    LAST_24_HOURS(1),
    LAST_30_DAYS(30);

    val durationMillis: Long
        get() = TimeUnit.DAYS.toMillis(days.toLong())

    fun startTime(endTime: Long): Long = endTime - durationMillis
}
