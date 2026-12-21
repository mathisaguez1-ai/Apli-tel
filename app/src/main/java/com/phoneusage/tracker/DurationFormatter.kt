package com.phoneusage.tracker

object DurationFormatter {
    fun format(durationMillis: Long): String {
        val totalSeconds = (durationMillis / 1000).coerceAtLeast(0)
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60

        return when {
            hours > 0 -> "${hours} h ${minutes.toString().padStart(2, '0')} min"
            minutes > 0 -> "$minutes min"
            else -> "$seconds s"
        }
    }
}
