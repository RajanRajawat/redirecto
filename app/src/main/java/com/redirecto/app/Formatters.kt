package com.redirecto.app

import java.util.Calendar
import java.util.Locale

/**
 * Zero-dependency date, time, and call duration formatting helpers.
 */
object Formatters {
    private val monthsShort = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
    )

    /** Returns "Today", "Yesterday", or a full date like "18 Dec 2026". */
    fun dateHeader(callTimeMillis: Long, nowMillis: Long): String {
        val callCal = Calendar.getInstance().apply { timeInMillis = callTimeMillis }
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }

        val callYear = callCal.get(Calendar.YEAR)
        val callDayOfYear = callCal.get(Calendar.DAY_OF_YEAR)
        val nowYear = nowCal.get(Calendar.YEAR)
        val nowDayOfYear = nowCal.get(Calendar.DAY_OF_YEAR)

        if (callYear == nowYear && callDayOfYear == nowDayOfYear) {
            return "Today"
        }

        val yesterdayCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -1)
        }
        if (callYear == yesterdayCal.get(Calendar.YEAR) &&
            callDayOfYear == yesterdayCal.get(Calendar.DAY_OF_YEAR)
        ) {
            return "Yesterday"
        }

        val day = callCal.get(Calendar.DAY_OF_MONTH)
        val month = monthsShort[callCal.get(Calendar.MONTH)]
        return "$day $month $callYear"
    }

    /** Formats a local epoch timestamp into a readable clock time (`6:05 PM` or `18:05`). */
    fun timeOfDay(callTimeMillis: Long, use24HourFormat: Boolean): String {
        val cal = Calendar.getInstance().apply { timeInMillis = callTimeMillis }
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = String.format(Locale.US, "%02d", cal.get(Calendar.MINUTE))

        if (use24HourFormat) {
            val hour = String.format(Locale.US, "%02d", hour24)
            return "$hour:$minute"
        }

        val period = if (hour24 >= 12) "PM" else "AM"
        val hour12 = if (hour24 % 12 == 0) 12 else hour24 % 12
        return "$hour12:$minute $period"
    }

    /** Formats a duration in seconds (e.g. `0s`, `42s`, `3m 12s`, `1h 04m`). */
    fun duration(seconds: Long): String {
        val total = seconds.coerceIn(0L, 864_000L)
        if (total == 0L) return "0s"

        val hours = total / 3600L
        val minutes = (total % 3600L) / 60L
        val secs = total % 60L

        if (hours > 0L) {
            return if (minutes == 0L) {
                "${hours}h"
            } else {
                String.format(Locale.US, "%dh %02dm", hours, minutes)
            }
        }
        if (minutes > 0L) {
            return if (secs == 0L) {
                "${minutes}m"
            } else {
                String.format(Locale.US, "%dm %02ds", minutes, secs)
            }
        }
        return "${secs}s"
    }

    /** Returns a stable local-calendar day key used to group calls without allocations. */
    fun dayKey(timeMillis: Long): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = timeMillis }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return year * 10000 + month * 100 + day
    }
}
