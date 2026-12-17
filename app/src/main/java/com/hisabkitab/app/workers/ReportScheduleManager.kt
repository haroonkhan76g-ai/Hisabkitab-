package com.hisabkitab.app.workers

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.hisabkitab.app.models.ReportPreferencesEntity
import com.hisabkitab.app.models.ReportScheduleFrequency
import java.util.Calendar
import java.util.concurrent.TimeUnit

class ReportScheduleManager(
    private val context: Context
) {
    private val workManager: WorkManager by lazy { WorkManager.getInstance(context) }

    fun syncSchedules(preferences: ReportPreferencesEntity) {
        syncDaily(preferences)
        syncWeekly(preferences)
        syncMonthly(preferences)
        syncYearly(preferences)
    }

    fun triggerImmediateSummary(frequency: ReportScheduleFrequency) {
        if (frequency == ReportScheduleFrequency.MANUAL) return
        val request = OneTimeWorkRequestBuilder<ScheduledReportWorker>()
            .setInputData(
                workDataOf(
                    ScheduledReportWorker.KEY_FREQUENCY to frequency.name,
                    ScheduledReportWorker.KEY_FORCE_GENERATE to true
                )
            )
            .addTag(WORK_TAG)
            .build()
        workManager.enqueueUniqueWork(
            "hisabkitab_report_immediate_${frequency.name.lowercase()}",
            ExistingWorkPolicy.KEEP,
            request
        )
    }

    private fun syncDaily(prefs: ReportPreferencesEntity) {
        val workName = uniqueWorkName(ReportScheduleFrequency.DAILY)
        if (!prefs.dailySummaryEnabled) {
            workManager.cancelUniqueWork(workName)
            return
        }
        val delayMillis = computeDelayUntilNextDaily(prefs.dailyHour, prefs.dailyMinute)
        val request = PeriodicWorkRequestBuilder<ScheduledReportWorker>(24L, TimeUnit.HOURS)
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(ScheduledReportWorker.KEY_FREQUENCY to ReportScheduleFrequency.DAILY.name))
            .addTag(WORK_TAG)
            .build()
        workManager.enqueueUniquePeriodicWork(workName, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    private fun syncWeekly(prefs: ReportPreferencesEntity) {
        val workName = uniqueWorkName(ReportScheduleFrequency.WEEKLY)
        if (!prefs.weeklySummaryEnabled) {
            workManager.cancelUniqueWork(workName)
            return
        }
        val delayMillis = computeDelayUntilNextWeekly(
            dayOfWeek = prefs.weeklyDayOfWeek,
            hour = prefs.weeklyHour,
            minute = prefs.weeklyMinute
        )
        val request = PeriodicWorkRequestBuilder<ScheduledReportWorker>(7L, TimeUnit.DAYS)
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(ScheduledReportWorker.KEY_FREQUENCY to ReportScheduleFrequency.WEEKLY.name))
            .addTag(WORK_TAG)
            .build()
        workManager.enqueueUniquePeriodicWork(workName, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    private fun syncMonthly(prefs: ReportPreferencesEntity) {
        val workName = uniqueWorkName(ReportScheduleFrequency.MONTHLY)
        if (!prefs.monthlySummaryEnabled) {
            workManager.cancelUniqueWork(workName)
            return
        }
        // Run daily check so varying month lengths (28-31) never drift; worker deduplicates strictly per monthly periodKey.
        val delayMillis = computeDelayUntilNextDaily(prefs.monthlyHour, prefs.monthlyMinute)
        val request = PeriodicWorkRequestBuilder<ScheduledReportWorker>(24L, TimeUnit.HOURS)
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(ScheduledReportWorker.KEY_FREQUENCY to ReportScheduleFrequency.MONTHLY.name))
            .addTag(WORK_TAG)
            .build()
        workManager.enqueueUniquePeriodicWork(workName, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    private fun syncYearly(prefs: ReportPreferencesEntity) {
        val workName = uniqueWorkName(ReportScheduleFrequency.YEARLY)
        if (!prefs.yearlySummaryEnabled) {
            workManager.cancelUniqueWork(workName)
            return
        }
        val delayMillis = computeDelayUntilNextDaily(prefs.yearlyHour, prefs.yearlyMinute)
        val request = PeriodicWorkRequestBuilder<ScheduledReportWorker>(7L, TimeUnit.DAYS)
            .setInitialDelay(delayMillis, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(ScheduledReportWorker.KEY_FREQUENCY to ReportScheduleFrequency.YEARLY.name))
            .addTag(WORK_TAG)
            .build()
        workManager.enqueueUniquePeriodicWork(workName, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    private fun computeDelayUntilNextDaily(hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val target = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (!after(now)) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return (target.timeInMillis - now.timeInMillis).coerceAtLeast(1_000L)
    }

    private fun computeDelayUntilNextWeekly(dayOfWeek: Int, hour: Int, minute: Int): Long {
        val now = Calendar.getInstance()
        val normalizedDow = dayOfWeek.coerceIn(Calendar.SUNDAY, Calendar.SATURDAY)
        val target = (now.clone() as Calendar).apply {
            set(Calendar.DAY_OF_WEEK, normalizedDow)
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (!after(now)) {
                add(Calendar.WEEK_OF_YEAR, 1)
            }
        }
        return (target.timeInMillis - now.timeInMillis).coerceAtLeast(1_000L)
    }

    companion object {
        private const val WORK_TAG = "hisabkitab_scheduled_reports"

        fun uniqueWorkName(frequency: ReportScheduleFrequency): String =
            "hisabkitab_report_schedule_${frequency.name.lowercase()}"
    }
}
