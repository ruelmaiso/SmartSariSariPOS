package com.smartsarisari.pos.database

import java.util.Calendar

data class TimeWindow(
    val startAt: Long,
    val endAt: Long
)

object AnalyticsTimeRanges {
    fun day(now: Long = System.currentTimeMillis()): TimeWindow {
        val start = calendarAt(now).apply { clearTime() }
        val end = (start.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, 1)
            add(Calendar.MILLISECOND, -1)
        }
        return TimeWindow(start.timeInMillis, end.timeInMillis)
    }

    fun week(now: Long = System.currentTimeMillis()): TimeWindow {
        val start = calendarAt(now).apply {
            clearTime()
            while (get(Calendar.DAY_OF_WEEK) != firstDayOfWeek) {
                add(Calendar.DAY_OF_YEAR, -1)
            }
        }
        val end = (start.clone() as Calendar).apply {
            add(Calendar.WEEK_OF_YEAR, 1)
            add(Calendar.MILLISECOND, -1)
        }
        return TimeWindow(start.timeInMillis, end.timeInMillis)
    }

    fun month(now: Long = System.currentTimeMillis()): TimeWindow {
        val start = calendarAt(now).apply {
            clearTime()
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val end = (start.clone() as Calendar).apply {
            add(Calendar.MONTH, 1)
            add(Calendar.MILLISECOND, -1)
        }
        return TimeWindow(start.timeInMillis, end.timeInMillis)
    }

    fun year(now: Long = System.currentTimeMillis()): TimeWindow {
        val start = calendarAt(now).apply {
            clearTime()
            set(Calendar.DAY_OF_YEAR, 1)
        }
        val end = (start.clone() as Calendar).apply {
            add(Calendar.YEAR, 1)
            add(Calendar.MILLISECOND, -1)
        }
        return TimeWindow(start.timeInMillis, end.timeInMillis)
    }

    private fun calendarAt(epochMillis: Long): Calendar =
        Calendar.getInstance().apply { timeInMillis = epochMillis }

    private fun Calendar.clearTime() {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
}
