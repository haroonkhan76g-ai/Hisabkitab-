package com.hisabkitab.app.workers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.hisabkitab.app.data.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class RecurringBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in SUPPORTED_ACTIONS) {
            return
        }

        val pendingResult: PendingResult? = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                performRecovery(appContext)
            } finally {
                pendingResult?.finish()
            }
        }
    }

    companion object {
        private val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED
        )

        internal suspend fun performRecovery(appContext: Context) {
            val container = AppContainer.getInstance(appContext)
            container.notificationCenter.ensureStandardizedChannels()

            // 1. Recurring Transactions recovery & next trigger
            container.recurringWorkScheduler.ensurePeriodicSyncScheduled()
            container.recurringRepository.reconcileDueSchedules()
            val nextRecurringDelay = container.recurringRepository.computeNextWakeupDelayMillis()
            container.recurringWorkScheduler.syncNextTrigger(nextRecurringDelay)

            // 2. Financial Reminders recovery & next trigger
            container.financialReminderWorkScheduler.ensurePeriodicSyncScheduled()
            container.financialReminderRepository.reconcileDueReminders()
            val nextReminderDelay = container.financialReminderRepository.computeNextWakeupDelayMillis()
            container.financialReminderWorkScheduler.syncNextTrigger(nextReminderDelay)

            // 3. Re-sync Scheduled Reports on boot / app update / timezone / time change to prevent DST drift
            val reportPrefs = container.database.reportDao().getReportPreferences()
            if (reportPrefs != null) {
                container.reportScheduleManager.syncSchedules(reportPrefs)
            }
        }
    }
}
