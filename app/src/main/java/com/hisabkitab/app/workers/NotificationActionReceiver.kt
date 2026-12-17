package com.hisabkitab.app.workers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.hisabkitab.app.data.AppContainer
import com.hisabkitab.app.utilities.HisabKitabNotificationCenter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles quick non-destructive notification actions (Snooze, Skip, Mark Reminder Done)
 * ONLY when App Lock is not protecting the app. If App Lock is enabled or locked,
 * background actions are refused so PIN/biometric authentication can never be bypassed.
 */
class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val targetId = intent.getLongExtra(HisabKitabNotificationCenter.EXTRA_TARGET_ID, -1L)
        if (targetId <= 0L) return

        val pendingResult: PendingResult? = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val container = AppContainer.getInstance(appContext)
                processNotificationAction(
                    intent = intent,
                    isProtectedByLock = {
                        val sec = container.securityRepository.securityState.value
                        sec.appLockEnabled || sec.isLocked
                    },
                    defaultSnoozeMinutes = container.notificationPreferencesStore.currentSnapshot().defaultSnoozeMinutes,
                    onRecurringSnooze = { id, mins ->
                        container.recurringRepository.snoozeExecution(id, mins)
                    },
                    onRecurringSkip = { id ->
                        container.recurringRepository.skipExecution(id)
                    },
                    onReminderSnooze = { id, mins ->
                        container.financialReminderRepository.snoozeReminder(id, mins)
                    },
                    onReminderComplete = { id ->
                        container.financialReminderRepository.markCompleted(id)
                    }
                )
            } finally {
                pendingResult?.finish()
            }
        }
    }

    companion object {
        internal suspend fun processNotificationAction(
            intent: Intent?,
            isProtectedByLock: () -> Boolean,
            defaultSnoozeMinutes: Int,
            onRecurringSnooze: suspend (Long, Long) -> Unit,
            onRecurringSkip: suspend (Long) -> Unit,
            onReminderSnooze: suspend (Long, Long) -> Unit,
            onReminderComplete: suspend (Long) -> Unit
        ): Boolean {
            val action = intent?.action ?: return false
            val targetId = intent.getLongExtra(HisabKitabNotificationCenter.EXTRA_TARGET_ID, -1L)
            if (targetId <= 0L) return false

            // Strict security boundary: refuse direct background mutation if App Lock is enabled/locked
            if (isProtectedByLock()) {
                return false
            }

            val snoozeMins = intent.getIntExtra(
                HisabKitabNotificationCenter.EXTRA_SNOOZE_MINUTES,
                defaultSnoozeMinutes
            ).coerceAtLeast(1).toLong()

            when (action) {
                HisabKitabNotificationCenter.ACTION_RECURRING_SNOOZE -> {
                    onRecurringSnooze(targetId, snoozeMins)
                    return true
                }
                HisabKitabNotificationCenter.ACTION_RECURRING_SKIP -> {
                    onRecurringSkip(targetId)
                    return true
                }
                HisabKitabNotificationCenter.ACTION_REMINDER_SNOOZE -> {
                    onReminderSnooze(targetId, snoozeMins)
                    return true
                }
                HisabKitabNotificationCenter.ACTION_REMINDER_COMPLETE -> {
                    onReminderComplete(targetId)
                    return true
                }
                else -> return false
            }
        }
    }
}
