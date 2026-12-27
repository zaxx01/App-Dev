package com.example.core.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private val localeId = Locale("in", "ID")

    fun formatShortDate(epochMillis: Long): String =
        SimpleDateFormat("d MMM yyyy", localeId).format(Date(epochMillis))

    fun formatDateWithDay(epochMillis: Long): String =
        SimpleDateFormat("EEEE, d MMM yyyy", localeId).format(Date(epochMillis))

    fun formatDayMonth(epochMillis: Long): String =
        SimpleDateFormat("d MMM", localeId).format(Date(epochMillis))

    fun formatTime(epochMillis: Long): String =
        SimpleDateFormat("HH:mm", localeId).format(Date(epochMillis))

    fun formatDateTime(epochMillis: Long): String =
        SimpleDateFormat("d MMM yyyy • HH:mm", localeId).format(Date(epochMillis))

    fun formatMonthYearLabel(monthYear: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM", Locale.US)
            val date = parser.parse(monthYear) ?: return monthYear
            SimpleDateFormat("MMMM yyyy", localeId).format(date)
        } catch (_: Exception) {
            monthYear
        }
    }

    fun formatShortMonth(epochMillis: Long): String =
        SimpleDateFormat("MMM", localeId).format(Date(epochMillis))

    fun currentMonthYear(epochMillis: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyy-MM", Locale.US).format(Date(epochMillis))

    fun previousMonthYear(epochMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = epochMillis
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, -1)
        }
        return currentMonthYear(cal.timeInMillis)
    }

    fun startOfDay(epochMillis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = epochMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun endOfDay(epochMillis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = epochMillis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    fun startOfWeek(epochMillis: Long): Long {
        return Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            timeInMillis = epochMillis
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun endOfWeek(epochMillis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = startOfWeek(epochMillis)
            add(Calendar.DAY_OF_YEAR, 6)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    fun startOfMonth(epochMillis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = epochMillis
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun endOfMonth(epochMillis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = epochMillis
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    fun startOfYear(epochMillis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = epochMillis
            set(Calendar.MONTH, Calendar.JANUARY)
            set(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun endOfYear(epochMillis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = epochMillis
            set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, 31)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    fun daysBetween(fromEpoch: Long, toEpoch: Long): Int {
        val diff = startOfDay(toEpoch) - startOfDay(fromEpoch)
        return (diff / (1000L * 60 * 60 * 24)).toInt()
    }

    fun nextDueDate(currentDueEpoch: Long, cycle: String): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = currentDueEpoch }
        when (cycle) {
            "WEEKLY" -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            "YEARLY" -> cal.add(Calendar.YEAR, 1)
            else -> cal.add(Calendar.MONTH, 1)
        }
        return cal.timeInMillis
    }

    fun monthRangeForKey(monthYear: String): Pair<Long, Long> {
        return try {
            val date = SimpleDateFormat("yyyy-MM", Locale.US).parse(monthYear)
            val ms = date?.time ?: System.currentTimeMillis()
            startOfMonth(ms) to endOfMonth(ms)
        } catch (_: Exception) {
            val now = System.currentTimeMillis()
            startOfMonth(now) to endOfMonth(now)
        }
    }

    fun relativeDayHeader(epochMillis: Long): String {
        val today = startOfDay(System.currentTimeMillis())
        val target = startOfDay(epochMillis)
        val diffDays = ((today - target) / (1000L * 60 * 60 * 24)).toInt()
        return when (diffDays) {
            0 -> "Hari ini • ${formatDayMonth(epochMillis)}"
            1 -> "Kemarin • ${formatDayMonth(epochMillis)}"
            else -> formatDateWithDay(epochMillis)
        }
    }

    fun dayOfMonth(epochMillis: Long = System.currentTimeMillis()): Int {
        return Calendar.getInstance().apply { timeInMillis = epochMillis }.get(Calendar.DAY_OF_MONTH)
    }

    fun lastNMonths(count: Int, anchorEpoch: Long = System.currentTimeMillis()): List<String> {
        val result = mutableListOf<String>()
        val cal = Calendar.getInstance().apply {
            timeInMillis = anchorEpoch
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, -(count - 1))
        }
        repeat(count) {
            result.add(currentMonthYear(cal.timeInMillis))
            cal.add(Calendar.MONTH, 1)
        }
        return result
    }
}
