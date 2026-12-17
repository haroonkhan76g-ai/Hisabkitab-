package com.hisabkitab.app

import com.hisabkitab.app.models.RecurringCustomUnit
import com.hisabkitab.app.models.RecurringFrequency
import com.hisabkitab.app.models.RecurringRecordingMethod
import com.hisabkitab.app.models.RecurringStatus
import com.hisabkitab.app.models.RecurringTransactionEntity
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.utilities.RecurringScheduleCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class RecurringScheduleCalculatorTest {

    private fun dayMillis(year: Int, monthOneBased: Int, day: Int): Long {
        return Calendar.getInstance().apply {
            clear()
            set(year, monthOneBased - 1, day, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun `monthly day 31 clamps across feb non-leap leap and 30 day months`() {
        val jan31NonLeap = dayMillis(2025, 1, 31)
        val scheduleNonLeap = RecurringTransactionEntity(
            id = 1L,
            title = "Rent",
            type = TransactionType.EXPENSE,
            amountRupees = 25_000L,
            walletId = 1L,
            categoryId = 10L,
            categoryNameSnapshot = "Bills",
            frequency = RecurringFrequency.MONTHLY,
            dayOfMonth = 31,
            startDateMillis = jan31NonLeap,
            nextDueDateMillis = jan31NonLeap
        )

        val feb2025 = RecurringScheduleCalculator.computeNextOccurrenceAfter(scheduleNonLeap, jan31NonLeap)!!
        assertEquals(dayMillis(2025, 2, 28), feb2025)

        val mar2025 = RecurringScheduleCalculator.computeNextOccurrenceAfter(scheduleNonLeap, feb2025)!!
        assertEquals(dayMillis(2025, 3, 31), mar2025)

        val apr2025 = RecurringScheduleCalculator.computeNextOccurrenceAfter(scheduleNonLeap, mar2025)!!
        assertEquals(dayMillis(2025, 4, 30), apr2025)

        // Leap year 2024 clamps day 31 -> Feb 29, then Mar 31
        val jan31Leap = dayMillis(2024, 1, 31)
        val feb2024 = RecurringScheduleCalculator.computeNextOccurrenceAfter(
            scheduleNonLeap.copy(startDateMillis = jan31Leap),
            jan31Leap
        )!!
        assertEquals(dayMillis(2024, 2, 29), feb2024)
        val mar2024 = RecurringScheduleCalculator.computeNextOccurrenceAfter(
            scheduleNonLeap.copy(startDateMillis = jan31Leap),
            feb2024
        )!!
        assertEquals(dayMillis(2024, 3, 31), mar2024)
    }

    @Test
    fun `yearly feb 29 clamps to feb 28 in non-leap year and returns to feb 29 on next leap year`() {
        val feb29Leap = dayMillis(2024, 2, 29)
        val schedule = RecurringTransactionEntity(
            id = 2L,
            title = "Annual License",
            type = TransactionType.EXPENSE,
            amountRupees = 12_000L,
            walletId = 1L,
            categoryId = 10L,
            categoryNameSnapshot = "Subscriptions",
            frequency = RecurringFrequency.YEARLY,
            dayOfMonth = 29,
            monthOfYear = 2,
            startDateMillis = feb29Leap,
            nextDueDateMillis = feb29Leap
        )

        val y2025 = RecurringScheduleCalculator.computeNextOccurrenceAfter(schedule, feb29Leap)!!
        assertEquals(dayMillis(2025, 2, 28), y2025)

        val y2026 = RecurringScheduleCalculator.computeNextOccurrenceAfter(schedule, y2025)!!
        assertEquals(dayMillis(2026, 2, 28), y2026)

        val y2027 = RecurringScheduleCalculator.computeNextOccurrenceAfter(schedule, y2026)!!
        assertEquals(dayMillis(2027, 2, 28), y2027)

        val y2028 = RecurringScheduleCalculator.computeNextOccurrenceAfter(schedule, y2027)!!
        assertEquals(dayMillis(2028, 2, 29), y2028)
    }

    @Test
    fun `weekly multi-weekday sequence advances through selected weekdays across weeks`() {
        // 2025-01-05 is Sunday; select Monday (2) & Thursday (5)
        val startSunday = dayMillis(2025, 1, 5)
        val csv = RecurringScheduleCalculator.formatWeekdaysCsv(setOf(Calendar.THURSDAY, Calendar.MONDAY))
        val initial = RecurringScheduleCalculator.computeInitialDueDateMillis(
            frequency = RecurringFrequency.WEEKLY,
            startDateMillis = startSunday,
            weekdaysCsv = csv
        )!!
        assertEquals(dayMillis(2025, 1, 6), initial) // Monday

        val schedule = RecurringTransactionEntity(
            id = 3L,
            title = "Gym Pass",
            type = TransactionType.EXPENSE,
            amountRupees = 500L,
            walletId = 1L,
            categoryId = 10L,
            categoryNameSnapshot = "Health",
            frequency = RecurringFrequency.WEEKLY,
            weekdaysCsv = csv,
            startDateMillis = startSunday,
            nextDueDateMillis = initial
        )

        val thu = RecurringScheduleCalculator.computeNextOccurrenceAfter(schedule, initial)!!
        assertEquals(dayMillis(2025, 1, 9), thu)

        val nextMon = RecurringScheduleCalculator.computeNextOccurrenceAfter(schedule, thu)!!
        assertEquals(dayMillis(2025, 1, 13), nextMon)
    }

    @Test
    fun `custom units days weeks months years and end date bounds work accurately`() {
        val start = dayMillis(2025, 3, 15)
        val end = dayMillis(2025, 3, 25)
        val dailyEvery3 = RecurringTransactionEntity(
            id = 4L,
            title = "Tiffin",
            type = TransactionType.EXPENSE,
            amountRupees = 300L,
            walletId = 1L,
            categoryId = 10L,
            categoryNameSnapshot = "Food",
            frequency = RecurringFrequency.CUSTOM,
            customInterval = 3,
            customUnit = RecurringCustomUnit.DAYS,
            startDateMillis = start,
            endDateMillis = end,
            nextDueDateMillis = start
        )

        val (dueList, remaining) = RecurringScheduleCalculator.collectDueOccurrencesUpTo(
            schedule = dailyEvery3,
            asOfDayStartMillis = dayMillis(2025, 4, 1)
        )
        assertEquals(
            listOf(
                dayMillis(2025, 3, 15),
                dayMillis(2025, 3, 18),
                dayMillis(2025, 3, 21),
                dayMillis(2025, 3, 24)
            ),
            dueList
        )
        assertNull(remaining) // 2025-03-27 exceeds endDate 2025-03-25

        // Custom every 2 weeks
        val biweekly = dailyEvery3.copy(
            frequency = RecurringFrequency.CUSTOM,
            customInterval = 2,
            customUnit = RecurringCustomUnit.WEEKS,
            endDateMillis = null
        )
        assertEquals(
            dayMillis(2025, 3, 29),
            RecurringScheduleCalculator.computeNextOccurrenceAfter(biweekly, start)
        )

        // Custom every 2 months with day 31 clamping
        val bimonthly = dailyEvery3.copy(
            frequency = RecurringFrequency.CUSTOM,
            customInterval = 2,
            customUnit = RecurringCustomUnit.MONTHS,
            dayOfMonth = 31,
            endDateMillis = null
        )
        assertEquals(
            dayMillis(2025, 4, 30),
            RecurringScheduleCalculator.computeNextOccurrenceAfter(bimonthly, dayMillis(2025, 2, 28))
        )

        // Custom every 4 years preserving Feb 29 -> Feb 29
        val quadYearly = dailyEvery3.copy(
            frequency = RecurringFrequency.CUSTOM,
            customInterval = 4,
            customUnit = RecurringCustomUnit.YEARS,
            dayOfMonth = 29,
            monthOfYear = 2,
            endDateMillis = null
        )
        assertEquals(
            dayMillis(2028, 2, 29),
            RecurringScheduleCalculator.computeNextOccurrenceAfter(quadYearly, dayMillis(2024, 2, 29))
        )
    }

    @Test
    fun `countOccurrencesInMonth and previewUpcomingOccurrences respect active status and bounds`() {
        val start = dayMillis(2025, 5, 10)
        val schedule = RecurringTransactionEntity(
            id = 5L,
            title = "Daily Commute",
            type = TransactionType.EXPENSE,
            amountRupees = 200L,
            walletId = 1L,
            categoryId = 10L,
            categoryNameSnapshot = "Transport",
            frequency = RecurringFrequency.DAILY,
            startDateMillis = start,
            endDateMillis = dayMillis(2025, 5, 14),
            nextDueDateMillis = start,
            recordingMethod = RecurringRecordingMethod.AUTOMATIC,
            status = RecurringStatus.ACTIVE
        )

        assertEquals(5, RecurringScheduleCalculator.countOccurrencesInMonth(schedule, dayMillis(2025, 5, 1)))
        assertEquals(0, RecurringScheduleCalculator.countOccurrencesInMonth(schedule.copy(status = RecurringStatus.PAUSED), dayMillis(2025, 5, 1)))

        val preview = RecurringScheduleCalculator.previewUpcomingOccurrences(schedule, count = 10)
        assertEquals(5, preview.size)
        assertTrue(preview.first() == dayMillis(2025, 5, 10) && preview.last() == dayMillis(2025, 5, 14))
    }
}
