package com.phoneusage.tracker

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build

class UsageRepository(context: Context) {
    private val usageStatsManager = context.getSystemService(UsageStatsManager::class.java)
    private val packageManager = context.packageManager

    fun queryEvents(beginTime: Long, endTime: Long): List<UsageEventRecord> {
        val usageEvents = usageStatsManager.queryEvents(beginTime, endTime)
        val records = mutableListOf<UsageEventRecord>()
        val event = UsageEvents.Event()

        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event)
            val type = normalizedType(event.eventType) ?: continue
            records += UsageEventRecord(event.timeStamp, event.packageName, type)
        }

        return records
    }

    fun getAppLabel(packageName: String): String {
        return try {
            val applicationInfo = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(applicationInfo).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            packageName
        }
    }

    fun getAppIcon(packageName: String): Drawable? {
        return try {
            val applicationInfo = packageManager.getApplicationInfo(packageName, 0)
            applicationInfo.loadIcon(packageManager)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun normalizedType(eventType: Int): UsageEventType? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            when (eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> UsageEventType.FOREGROUND
                UsageEvents.Event.ACTIVITY_PAUSED -> UsageEventType.BACKGROUND
                else -> null
            }
        } else {
            when (eventType) {
                UsageEvents.Event.MOVE_TO_FOREGROUND -> UsageEventType.FOREGROUND
                UsageEvents.Event.MOVE_TO_BACKGROUND -> UsageEventType.BACKGROUND
                else -> null
            }
        }
    }
}
