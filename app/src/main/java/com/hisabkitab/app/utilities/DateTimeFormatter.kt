package com.hisabkitab.app.utilities

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class CalendarDayCell(
    val dayOfMonth: Int,
    val dayStartMillis: Long,
    val isCurrentMonth: Boolean
)

object DateTimeFormatter {
    @Volatile
    var activeDatePattern: String = "dd MMM yyyy"
        private set

    fun setDateFormatPattern(pattern: String) {
        activeDatePattern = pattern.ifBlank { "dd MMM yyyy" }
    }

    private fun shortDateFormat() = SimpleDateFormat(activeDatePattern, Locale.getDefault())
    private fun dateTimeFormat() = SimpleDateFormat("$activeDatePattern, hh:mm a", Locale.getDefault())
    private fun monthYearFormat() = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
    private fun dayHeaderFormat() = SimpleDateFormat("EEE, $activeDatePattern", Locale.getDefault())

    fun formatDate(millis: Long): String = shortDateFormat().format(Date(millis))

    fun formatDate(millis: Long, pattern: String): String =
        SimpleDateFormat(pattern.ifBlank { activeDatePattern }, Locale.getDefault()).format(Date(millis))

    fun formatDateTime(millis: Long): String = dateTimeFormat().format(Date(millis))

    fun currentMonthYear(millis: Long = System.currentTimeMillis()): String =
        monthYearFormat().format(Date(millis))

    fun formatMonthYear(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return monthYearFormat().format(cal.time)
    }

    fun startOfDayLocal(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfDayLocal(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    fun utcPickerMillisToLocalStartOfDay(utcMillis: Long): Long {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        val localCal = Calendar.getInstance().apply {
            clear()
            set(
                utcCal.get(Calendar.YEAR),
                utcCal.get(Calendar.MONTH),
                utcCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }
        return localCal.timeInMillis
    }

    fun localStartOfDayToUtcPickerMillis(localMillis: Long): Long {
        val localCal = Calendar.getInstance().apply {
            timeInMillis = localMillis
        }
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }
        return utcCal.timeInMillis
    }

    fun relativeDateLabel(
        millis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val targetDay = startOfDayLocal(millis)
        val today = startOfDayLocal(nowMillis)
        val yesterdayCal = Calendar.getInstance().apply {
            timeInMillis = today
            add(Calendar.DAY_OF_YEAR, -1)
        }
        return when (targetDay) {
            today -> "Today • ${shortDateFormat().format(Date(targetDay))}"
            yesterdayCal.timeInMillis -> "Yesterday • ${shortDateFormat().format(Date(targetDay))}"
            else -> dayHeaderFormat().format(Date(targetDay))
        }
    }

    fun buildMonthCalendarCells(year: Int, monthZeroBased: Int): List<CalendarDayCell?> {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val firstDayOfWeekOffset = (cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY + 7) % 7
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)

        val cells = mutableListOf<CalendarDayCell?>()
        repeat(firstDayOfWeekOffset) { cells.add(null) }
        for (day in 1..daysInMonth) {
            cal.set(Calendar.DAY_OF_MONTH, day)
            cells.add(
                CalendarDayCell(
                    dayOfMonth = day,
                    dayStartMillis = cal.timeInMillis,
                    isCurrentMonth = true
                )
            )
        }
        while (cells.size % 7 != 0) {
            cells.add(null)
        }
        return cells
    }

    fun startOfThisWeekLocal(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = startOfDayLocal(nowMillis)
            set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
        }
        return cal.timeInMillis
    }

    fun startOfThisMonthLocal(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = startOfDayLocal(nowMillis)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.timeInMillis
    }
}
