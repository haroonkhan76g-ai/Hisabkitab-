package com.hisabkitab.app.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.hisabkitab.app.data.AppContainer
import java.util.concurrent.TimeUnit

class FinancialReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val container = AppContainer.getInstance(applicationContext)
            container.financialReminderRepository.reconcileDueReminders()
            val delayMillis = container.financialReminderRepository.computeNextWakeupDelayMillis()
            container.financialReminderWorkScheduler.syncNextTrigger(delayMillis)
            Result.success()
        } catch (_: Exception) {
            if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
        }
    }

    companion object {
        private const val MAX_RETRIES = 3
    }
}

class FinancialReminderWorkScheduler(
    private val context: Context
) {
    private val workManager: WorkManager by lazy { WorkManager.getInstance(context) }

    fun ensurePeriodicSyncScheduled() {
        val periodicRequest = PeriodicWorkRequestBuilder<FinancialReminderWorker>(
            6L,
            TimeUnit.HOURS
        )
            .addTag(WORK_TAG)
            .build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            periodicRequest
        )
    }

    fun syncNextTrigger(delayMillis: Long?) {
        if (delayMillis == null) {
            workManager.cancelUniqueWork(UNIQUE_NEXT_TRIGGER_WORK_NAME)
            return
        }
        ensurePeriodicSyncScheduled()
        val request = OneTimeWorkRequestBuilder<FinancialReminderWorker>()
            .setInitialDelay(delayMillis.coerceAtLeast(1_000L), TimeUnit.MILLISECONDS)
            .addTag(WORK_TAG)
            .build()

        workManager.enqueueUniqueWork(
            UNIQUE_NEXT_TRIGGER_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancelAll() {
        workManager.cancelUniqueWork(UNIQUE_NEXT_TRIGGER_WORK_NAME)
        workManager.cancelUniqueWork(UNIQUE_PERIODIC_WORK_NAME)
    }

    companion object {
        const val WORK_TAG = "hisabkitab_financial_reminders_work"
        const val UNIQUE_PERIODIC_WORK_NAME = "hisabkitab_financial_reminders_periodic_sync"
        const val UNIQUE_NEXT_TRIGGER_WORK_NAME = "hisabkitab_financial_reminders_next_trigger"
    }
}
