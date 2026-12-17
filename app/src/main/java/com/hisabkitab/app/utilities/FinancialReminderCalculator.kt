package com.hisabkitab.app.utilities

import com.hisabkitab.app.models.FinancialReminderRepeat
import java.util.Calendar
import java.util.TimeZone

object FinancialReminderCalculator {

    /**
     * Computes the next occurrence timestamp preserving local wall-clock time-of-day across DST
     * transitions and clamping month-end (e.g., 31st -> 28/29/30) and Feb 29th cleanly.
     */
    fun computeNextOccurrenceMillis(
        anchorMillis: Long,
        currentScheduledMillis: Long,
        repeatFrequency: FinancialReminderRepeat,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long? {
        if (repeatFrequency == FinancialReminderRepeat.ONE_TIME) return null

        val anchorCal = Calendar.getInstance(timeZone).apply { timeInMillis = anchorMillis }
        val anchorDay = anchorCal.get(Calendar.DAY_OF_MONTH)
        val anchorMonth = anchorCal.get(Calendar.MONTH)
        val hour = anchorCal.get(Calendar.HOUR_OF_DAY)
        val minute = anchorCal.get(Calendar.MINUTE)

        val next = Calendar.getInstance(timeZone).apply {
            timeInMillis = currentScheduledMillis
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        when (repeatFrequency) {
            FinancialReminderRepeat.ONE_TIME -> return null
            FinancialReminderRepeat.DAILY -> {
                next.add(Calendar.DAY_OF_YEAR, 1)
            }
            FinancialReminderRepeat.WEEKLY -> {
                next.add(Calendar.WEEK_OF_YEAR, 1)
            }
            FinancialReminderRepeat.MONTHLY -> {
                next.set(Calendar.DAY_OF_MONTH, 1)
                next.add(Calendar.MONTH, 1)
                val maxDay = next.getActualMaximum(Calendar.DAY_OF_MONTH)
                next.set(Calendar.DAY_OF_MONTH, anchorDay.coerceAtMost(maxDay))
            }
            FinancialReminderRepeat.YEARLY -> {
                next.set(Calendar.DAY_OF_MONTH, 1)
                next.set(Calendar.MONTH, anchorMonth)
                next.add(Calendar.YEAR, 1)
                val maxDay = next.getActualMaximum(Calendar.DAY_OF_MONTH)
                next.set(Calendar.DAY_OF_MONTH, anchorDay.coerceAtMost(maxDay))
            }
        }
        next.set(Calendar.HOUR_OF_DAY, hour)
        next.set(Calendar.MINUTE, minute)
        next.set(Calendar.SECOND, 0)
        next.set(Calendar.MILLISECOND, 0)
        return next.timeInMillis
    }

    /**
     * Advances a repeating reminder to the first occurrence strictly after [nowMillis],
     * returning both the last due timestamp `<= nowMillis` and the next future timestamp.
     */
    fun resolveDueAndNextOccurrence(
        anchorMillis: Long,
        scheduledMillis: Long,
        repeatFrequency: FinancialReminderRepeat,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Pair<Long?, Long?> {
        if (scheduledMillis > nowMillis) return null to scheduledMillis
        if (repeatFrequency == FinancialReminderRepeat.ONE_TIME) {
            return scheduledMillis to null
        }

        var cursor = scheduledMillis
        var lastDue = scheduledMillis
        var guard = 0
        while (cursor <= nowMillis && guard < MAX_ADVANCE_STEPS) {
            lastDue = cursor
            val next = computeNextOccurrenceMillis(
                anchorMillis = anchorMillis,
                currentScheduledMillis = cursor,
                repeatFrequency = repeatFrequency,
                timeZone = timeZone
            ) ?: break
            if (next <= cursor) break
            cursor = next
            guard++
        }
        val futureNext = if (cursor > nowMillis) cursor else computeNextOccurrenceMillis(
            anchorMillis = anchorMillis,
            currentScheduledMillis = cursor,
            repeatFrequency = repeatFrequency,
            timeZone = timeZone
        )
        return lastDue to futureNext
    }

    fun combineDateAndTimeMillis(
        dateStartMillis: Long,
        hour: Int,
        minute: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        return Calendar.getInstance(timeZone).apply {
            timeInMillis = dateStartMillis
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private const val MAX_ADVANCE_STEPS = 4000
}
