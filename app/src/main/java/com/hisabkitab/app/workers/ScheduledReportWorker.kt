package com.hisabkitab.app.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.hisabkitab.app.data.AppContainer
import com.hisabkitab.app.models.ReportScheduleFrequency

class ScheduledReportWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val rawFrequency = inputData.getString(KEY_FREQUENCY) ?: return Result.failure()
        val frequency = ReportScheduleFrequency.entries.firstOrNull { it.name == rawFrequency }
            ?: return Result.failure()
        val forceGenerate = inputData.getBoolean(KEY_FORCE_GENERATE, false)

        return try {
            val container = AppContainer.getInstance(applicationContext)
            container.reportRepository.generateScheduledSummaryIfNeeded(
                frequency = frequency,
                forceGenerate = forceGenerate
            )
            Result.success()
        } catch (_: Exception) {
            if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val KEY_FREQUENCY = "report_schedule_frequency"
        const val KEY_FORCE_GENERATE = "report_force_generate"
        private const val MAX_RETRIES = 3
    }
}
