package com.hisabkitab.app.utilities

import com.hisabkitab.app.models.RecurringCustomUnit
import com.hisabkitab.app.models.RecurringFrequency
import com.hisabkitab.app.models.RecurringStatus
import com.hisabkitab.app.models.RecurringTransactionEntity
import java.util.Calendar

/**
 * Pure calendar arithmetic for Module 7 (Recurring Transactions).
 *
 * Month-end & Leap-year rule:
 * - For MONTHLY and CUSTOM(MONTHS), target day-of-month (1..31) is clamped per month via
 *   `min(desiredDayOfMonth, calendar.getActualMaximum(Calendar.DAY_OF_MONTH))`.
 *   Example: day 31 -> Jan 31 -> Feb 28 (or Feb 29 in leap year) -> Mar 31 -> Apr 30.
 * - For YEARLY and CUSTOM(YEARS), target month (1..12) and day-of-month (1..31) are clamped
 *   against the target year's actual month length (e.g., Feb 29 -> Feb 28 in non-leap years).
 * - All occurrence dates are normalized to local midnight (`00:00:00.000`).
 */
object RecurringScheduleCalculator {

    private const val MAX_CATCHUP_OCCURRENCES = 366

    fun parseWeekdaysCsv(csv: String): Set<Int> {
        if (csv.isBlank()) return emptySet()
        return csv.split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in Calendar.SUNDAY..Calendar.SATURDAY }
            .toSet()
    }

    fun formatWeekdaysCsv(weekdays: Set<Int>): String =
        weekdays.filter { it in Calendar.SUNDAY..Calendar.SATURDAY }
            .sorted()
            .joinToString(",")

    fun dueReminderTimestampMillis(
        dueDayStartMillis: Long,
        reminderHour: Int,
        reminderMinute: Int
    ): Long {
        val normalizedDay = DateTimeFormatter.startOfDayLocal(dueDayStartMillis)
        return Calendar.getInstance().apply {
            timeInMillis = normalizedDay
            set(Calendar.HOUR_OF_DAY, reminderHour.coerceIn(0, 23))
            set(Calendar.MINUTE, reminderMinute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun computeInitialDueDateMillis(
        frequency: RecurringFrequency,
        startDateMillis: Long,
        endDateMillis: Long? = null,
        weekdaysCsv: String = "",
        dayOfMonth: Int = 1,
        monthOfYear: Int = 1
    ): Long? {
        val normalizedStart = DateTimeFormatter.startOfDayLocal(startDateMillis)
        val normalizedEnd = endDateMillis?.let { DateTimeFormatter.startOfDayLocal(it) }
        if (normalizedEnd != null && normalizedEnd < normalizedStart) return null

        val candidate = when (frequency) {
            RecurringFrequency.DAILY,
            RecurringFrequency.CUSTOM -> normalizedStart

            RecurringFrequency.WEEKLY -> {
                val selectedDays = parseWeekdaysCsv(weekdaysCsv)
                findFirstWeeklyOnOrAfter(normalizedStart, selectedDays)
            }

            RecurringFrequency.MONTHLY -> {
                val desiredDay = dayOfMonth.coerceIn(1, 31)
                val cal = Calendar.getInstance().apply { timeInMillis = normalizedStart }
                val currentMonthCandidate = clampedDayInMonth(
                    year = cal.get(Calendar.YEAR),
                    monthZeroBased = cal.get(Calendar.MONTH),
                    desiredDay = desiredDay
                )
                if (currentMonthCandidate >= normalizedStart) {
                    currentMonthCandidate
                } else {
                    cal.set(Calendar.DAY_OF_MONTH, 1)
                    cal.add(Calendar.MONTH, 1)
                    clampedDayInMonth(
                        year = cal.get(Calendar.YEAR),
                        monthZeroBased = cal.get(Calendar.MONTH),
                        desiredDay = desiredDay
                    )
                }
            }

            RecurringFrequency.YEARLY -> {
                val desiredMonthZeroBased = (monthOfYear.coerceIn(1, 12)) - 1
                val desiredDay = dayOfMonth.coerceIn(1, 31)
                val cal = Calendar.getInstance().apply { timeInMillis = normalizedStart }
                val startYear = cal.get(Calendar.YEAR)
                val thisYearCandidate = clampedDayInMonth(
                    year = startYear,
                    monthZeroBased = desiredMonthZeroBased,
                    desiredDay = desiredDay
                )
                if (thisYearCandidate >= normalizedStart) {
                    thisYearCandidate
                } else {
                    clampedDayInMonth(
                        year = startYear + 1,
                        monthZeroBased = desiredMonthZeroBased,
                        desiredDay = desiredDay
                    )
                }
            }
        }

        return if (normalizedEnd != null && candidate > normalizedEnd) null else candidate
    }

    fun computeNextOccurrenceAfter(
        schedule: RecurringTransactionEntity,
        currentOccurrenceMillis: Long
    ): Long? {
        val current = DateTimeFormatter.startOfDayLocal(currentOccurrenceMillis)
        val endLimit = schedule.endDateMillis?.let { DateTimeFormatter.startOfDayLocal(it) }
        val next = computeNextOccurrenceUnbounded(
            frequency = schedule.frequency,
            customInterval = schedule.customInterval,
            customUnit = schedule.customUnit,
            weekdaysCsv = schedule.weekdaysCsv,
            dayOfMonth = schedule.dayOfMonth,
            monthOfYear = schedule.monthOfYear,
            currentOccurrenceMillis = current
        )
        return if (endLimit != null && next > endLimit) null else next
    }

    fun computeNextOccurrenceUnbounded(
        frequency: RecurringFrequency,
        customInterval: Int,
        customUnit: RecurringCustomUnit,
        weekdaysCsv: String,
        dayOfMonth: Int,
        monthOfYear: Int,
        currentOccurrenceMillis: Long
    ): Long {
        val current = DateTimeFormatter.startOfDayLocal(currentOccurrenceMillis)
        val cal = Calendar.getInstance().apply { timeInMillis = current }

        return when (frequency) {
            RecurringFrequency.DAILY -> {
                cal.add(Calendar.DAY_OF_YEAR, 1)
                cal.timeInMillis
            }

            RecurringFrequency.WEEKLY -> {
                val selectedDays = parseWeekdaysCsv(weekdaysCsv)
                if (selectedDays.isEmpty()) {
                    cal.add(Calendar.DAY_OF_YEAR, 7)
                    cal.timeInMillis
                } else {
                    cal.add(Calendar.DAY_OF_YEAR, 1)
                    findFirstWeeklyOnOrAfter(cal.timeInMillis, selectedDays)
                }
            }

            RecurringFrequency.MONTHLY -> {
                cal.set(Calendar.DAY_OF_MONTH, 1)
                cal.add(Calendar.MONTH, 1)
                clampedDayInMonth(
                    year = cal.get(Calendar.YEAR),
                    monthZeroBased = cal.get(Calendar.MONTH),
                    desiredDay = dayOfMonth.coerceIn(1, 31)
                )
            }

            RecurringFrequency.YEARLY -> {
                val nextYear = cal.get(Calendar.YEAR) + 1
                val desiredMonthZeroBased = (monthOfYear.coerceIn(1, 12)) - 1
                clampedDayInMonth(
                    year = nextYear,
                    monthZeroBased = desiredMonthZeroBased,
                    desiredDay = dayOfMonth.coerceIn(1, 31)
                )
            }

            RecurringFrequency.CUSTOM -> {
                val step = customInterval.coerceAtLeast(1)
                when (customUnit) {
                    RecurringCustomUnit.DAYS -> {
                        cal.add(Calendar.DAY_OF_YEAR, step)
                        cal.timeInMillis
                    }

                    RecurringCustomUnit.WEEKS -> {
                        cal.add(Calendar.DAY_OF_YEAR, step * 7)
                        cal.timeInMillis
                    }

                    RecurringCustomUnit.MONTHS -> {
                        cal.set(Calendar.DAY_OF_MONTH, 1)
                        cal.add(Calendar.MONTH, step)
                        clampedDayInMonth(
                            year = cal.get(Calendar.YEAR),
                            monthZeroBased = cal.get(Calendar.MONTH),
                            desiredDay = dayOfMonth.coerceIn(1, 31)
                        )
                    }

                    RecurringCustomUnit.YEARS -> {
                        val targetYear = cal.get(Calendar.YEAR) + step
                        val desiredMonthZeroBased = (monthOfYear.coerceIn(1, 12)) - 1
                        clampedDayInMonth(
                            year = targetYear,
                            monthZeroBased = desiredMonthZeroBased,
                            desiredDay = dayOfMonth.coerceIn(1, 31)
                        )
                    }
                }
            }
        }
    }

    /**
     * Collects all scheduled occurrence day-start timestamps `<= todayDayStart` starting from
     * `schedule.nextDueDateMillis` (honoring `endDateMillis`), up to [maxCount] safety bound.
     */
    fun collectDueOccurrencesUpTo(
        schedule: RecurringTransactionEntity,
        asOfDayStartMillis: Long,
        maxCount: Int = MAX_CATCHUP_OCCURRENCES
    ): Pair<List<Long>, Long?> {
        if (schedule.status != RecurringStatus.ACTIVE) {
            return emptyList<Long>() to schedule.nextDueDateMillis
        }
        val limitDay = DateTimeFormatter.startOfDayLocal(asOfDayStartMillis)
        val endLimit = schedule.endDateMillis?.let { DateTimeFormatter.startOfDayLocal(it) }
        var cursor = schedule.nextDueDateMillis?.let { DateTimeFormatter.startOfDayLocal(it) }
            ?: return emptyList<Long>() to null

        if (endLimit != null && cursor > endLimit) {
            return emptyList<Long>() to null
        }

        val dueList = mutableListOf<Long>()
        var iterations = 0
        while (cursor <= limitDay && iterations < maxCount) {
            if (endLimit != null && cursor > endLimit) {
                return dueList to null
            }
            dueList.add(cursor)
            iterations++
            val next = computeNextOccurrenceAfter(schedule, cursor)
                ?: return dueList to null
            cursor = next
        }

        val remainingNext = if (endLimit != null && cursor > endLimit) null else cursor
        return dueList to remainingNext
    }

    /**
     * Generates upcoming occurrence dates starting from `schedule.nextDueDateMillis`.
     */
    fun previewUpcomingOccurrences(
        schedule: RecurringTransactionEntity,
        count: Int = 5
    ): List<Long> {
        if (schedule.status != RecurringStatus.ACTIVE || count <= 0) return emptyList()
        var cursor = schedule.nextDueDateMillis?.let { DateTimeFormatter.startOfDayLocal(it) }
            ?: return emptyList()
        val endLimit = schedule.endDateMillis?.let { DateTimeFormatter.startOfDayLocal(it) }
        val results = mutableListOf<Long>()
        while (results.size < count) {
            if (endLimit != null && cursor > endLimit) break
            results.add(cursor)
            cursor = computeNextOccurrenceAfter(schedule, cursor) ?: break
        }
        return results
    }

    fun countOccurrencesInMonth(
        schedule: RecurringTransactionEntity,
        referenceMillis: Long
    ): Int {
        if (schedule.status != RecurringStatus.ACTIVE) return 0
        val cal = Calendar.getInstance().apply { timeInMillis = referenceMillis }
        val monthStart = Calendar.getInstance().apply {
            clear()
            set(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val monthEnd = Calendar.getInstance().apply {
            timeInMillis = monthStart
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
        }.timeInMillis

        val effectiveStart = maxOf(
            DateTimeFormatter.startOfDayLocal(schedule.startDateMillis),
            monthStart
        )
        val effectiveEnd = schedule.endDateMillis?.let {
            minOf(DateTimeFormatter.startOfDayLocal(it), monthEnd)
        } ?: monthEnd
        if (effectiveEnd < effectiveStart) return 0

        var cursor = computeInitialDueDateMillis(
            frequency = schedule.frequency,
            startDateMillis = schedule.startDateMillis,
            endDateMillis = schedule.endDateMillis,
            weekdaysCsv = schedule.weekdaysCsv,
            dayOfMonth = schedule.dayOfMonth,
            monthOfYear = schedule.monthOfYear
        ) ?: return 0

        var safety = 0
        while (cursor < monthStart && safety < 500) {
            cursor = computeNextOccurrenceAfter(schedule, cursor) ?: return 0
            safety++
        }

        var count = 0
        while (cursor <= effectiveEnd && safety < 1000) {
            if (cursor in monthStart..effectiveEnd) count++
            cursor = computeNextOccurrenceAfter(schedule, cursor) ?: break
            safety++
        }
        return count
    }

    private fun findFirstWeeklyOnOrAfter(startDayMillis: Long, selectedDays: Set<Int>): Long {
        if (selectedDays.isEmpty()) return startDayMillis
        val cal = Calendar.getInstance().apply { timeInMillis = startDayMillis }
        for (offset in 0 until 7) {
            if (cal.get(Calendar.DAY_OF_WEEK) in selectedDays) {
                return cal.timeInMillis
            }
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return startDayMillis
    }

    internal fun clampedDayInMonth(
        year: Int,
        monthZeroBased: Int,
        desiredDay: Int
    ): Long {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased.coerceIn(Calendar.JANUARY, Calendar.DECEMBER))
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        cal.set(Calendar.DAY_OF_MONTH, desiredDay.coerceIn(1, maxDay))
        return cal.timeInMillis
    }
}
