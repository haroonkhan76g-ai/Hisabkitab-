package com.hisabkitab.app.workers

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class RecurringWorkScheduler(
    private val context: Context
) {
    private val workManager: WorkManager by lazy { WorkManager.getInstance(context) }

    fun ensurePeriodicSyncScheduled() {
        val periodicRequest = PeriodicWorkRequestBuilder<RecurringTransactionWorker>(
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
        ensurePeriodicSyncScheduled()
        if (delayMillis == null) {
            workManager.cancelUniqueWork(UNIQUE_NEXT_CHECK_WORK_NAME)
            return
        }

        val oneTimeRequest = OneTimeWorkRequestBuilder<RecurringTransactionWorker>()
            .setInitialDelay(delayMillis.coerceAtLeast(1_000L), TimeUnit.MILLISECONDS)
            .addTag(WORK_TAG)
            .build()

        workManager.enqueueUniqueWork(
            UNIQUE_NEXT_CHECK_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            oneTimeRequest
        )
    }

    fun runImmediateReconciliation() {
        ensurePeriodicSyncScheduled()
        val request = OneTimeWorkRequestBuilder<RecurringTransactionWorker>()
            .addTag(WORK_TAG)
            .build()
        workManager.enqueueUniqueWork(
            UNIQUE_IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request
        )
    }

    companion object {
        const val WORK_TAG = "hisabkitab_recurring_work"
        const val UNIQUE_PERIODIC_WORK_NAME = "hisabkitab_recurring_periodic_sync"
        const val UNIQUE_NEXT_CHECK_WORK_NAME = "hisabkitab_recurring_next_trigger"
        const val UNIQUE_IMMEDIATE_WORK_NAME = "hisabkitab_recurring_immediate_sync"
    }
}
