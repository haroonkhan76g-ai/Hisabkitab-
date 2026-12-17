package com.hisabkitab.app.repositories

import com.hisabkitab.app.models.FinancialReminderActionResult
import com.hisabkitab.app.models.FinancialReminderRecord
import com.hisabkitab.app.models.FinancialReminderRepeat
import com.hisabkitab.app.models.FinancialReminderStatus
import com.hisabkitab.app.models.NotificationCategory
import com.hisabkitab.app.models.NotificationDeliveryStatus
import com.hisabkitab.app.models.NotificationHistoryEntry
import com.hisabkitab.app.settings.FinancialReminderStorage
import com.hisabkitab.app.settings.NotificationPreferencesSource
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.FinancialReminderCalculator
import com.hisabkitab.app.utilities.FinancialReminderDispatcher
import com.hisabkitab.app.utilities.HisabKitabNotificationCenter
import com.hisabkitab.app.utilities.NoOpFinancialReminderDispatcher
import com.hisabkitab.app.utilities.NotificationStrings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class FinancialReminderReconcileSummary(
    val dueProcessedCount: Int,
    val notificationsPostedCount: Int,
    val skippedCount: Int
)

/**
 * Offline-first repository for standalone Financial Reminders and unified notification delivery history.
 * Strictly isolated from TransactionRepository and WalletDao so reminders NEVER auto-create transactions.
 */
class FinancialReminderRepository(
    private val storage: FinancialReminderStorage,
    private val preferencesSource: NotificationPreferencesSource,
    private val dispatcher: FinancialReminderDispatcher = NoOpFinancialReminderDispatcher,
    private val onSchedulesMutated: () -> Unit = {},
    private val shouldRedactProvider: () -> Boolean = { preferencesSource.currentSnapshot().hideSensitiveContent },
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    private val operationMutex = Mutex()

    val reminders: Flow<List<FinancialReminderRecord>> = storage.reminders
    val notificationHistory: Flow<List<NotificationHistoryEntry>> = storage.history

    suspend fun getReminderById(id: Long): FinancialReminderRecord? =
        storage.readSnapshot().reminders.firstOrNull { it.id == id }

    suspend fun createReminder(
        title: String,
        description: String?,
        scheduledAtMillis: Long,
        repeatFrequency: FinancialReminderRepeat,
        soundEnabled: Boolean = true
    ): FinancialReminderActionResult = operationMutex.withLock {
        val error = validateFields(title, description, scheduledAtMillis)
        if (error != null) return@withLock FinancialReminderActionResult.ValidationError(error)

        val now = clock()
        var createdId = 0L
        storage.mutateSnapshot { snap ->
            createdId = snap.nextReminderId
            val record = FinancialReminderRecord(
                id = createdId,
                title = title.trim(),
                description = description?.trim()?.takeIf { it.isNotEmpty() },
                scheduledAtMillis = scheduledAtMillis,
                repeatFrequency = repeatFrequency,
                status = FinancialReminderStatus.PENDING,
                snoozedUntilMillis = null,
                soundEnabled = soundEnabled,
                lastTriggeredForMillis = null,
                lastNotifiedAtMillis = null,
                lastDeliveryStatus = NotificationDeliveryStatus.NOT_APPLICABLE,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            snap.copy(
                nextReminderId = snap.nextReminderId + 1L,
                reminders = snap.reminders + record
            )
        }
        onSchedulesMutated()
        FinancialReminderActionResult.Success("Reminder scheduled.", createdId)
    }

    suspend fun updateReminder(
        id: Long,
        title: String,
        description: String?,
        scheduledAtMillis: Long,
        repeatFrequency: FinancialReminderRepeat,
        soundEnabled: Boolean
    ): FinancialReminderActionResult = operationMutex.withLock {
        val error = validateFields(title, description, scheduledAtMillis)
        if (error != null) return@withLock FinancialReminderActionResult.ValidationError(error)

        val now = clock()
        var found = false
        storage.mutateSnapshot { snap ->
            val updated = snap.reminders.map { rec ->
                if (rec.id == id) {
                    found = true
                    val nextStatus = if (rec.status == FinancialReminderStatus.PAUSED) {
                        FinancialReminderStatus.PAUSED
                    } else {
                        FinancialReminderStatus.PENDING
                    }
                    rec.copy(
                        title = title.trim(),
                        description = description?.trim()?.takeIf { it.isNotEmpty() },
                        scheduledAtMillis = scheduledAtMillis,
                        repeatFrequency = repeatFrequency,
                        status = nextStatus,
                        snoozedUntilMillis = null,
                        soundEnabled = soundEnabled,
                        lastTriggeredForMillis = if (scheduledAtMillis != rec.scheduledAtMillis) null else rec.lastTriggeredForMillis,
                        updatedAtMillis = now
                    )
                } else {
                    rec
                }
            }
            snap.copy(reminders = updated)
        }
        if (!found) return@withLock FinancialReminderActionResult.NotFound
        dispatcher.cancelReminderNotification(id)
        onSchedulesMutated()
        FinancialReminderActionResult.Success("Reminder updated.", id)
    }

    suspend fun pauseReminder(id: Long): FinancialReminderActionResult = operationMutex.withLock {
        val now = clock()
        var found = false
        storage.mutateSnapshot { snap ->
            snap.copy(
                reminders = snap.reminders.map { rec ->
                    if (rec.id == id) {
                        found = true
                        rec.copy(
                            status = FinancialReminderStatus.PAUSED,
                            snoozedUntilMillis = null,
                            updatedAtMillis = now
                        )
                    } else rec
                }
            )
        }
        if (!found) return@withLock FinancialReminderActionResult.NotFound
        dispatcher.cancelReminderNotification(id)
        onSchedulesMutated()
        FinancialReminderActionResult.Success("Reminder paused.", id)
    }

    suspend fun resumeReminder(id: Long): FinancialReminderActionResult = operationMutex.withLock {
        val now = clock()
        var found = false
        storage.mutateSnapshot { snap ->
            snap.copy(
                reminders = snap.reminders.map { rec ->
                    if (rec.id == id) {
                        found = true
                        val targetSchedule = if (
                            rec.repeatFrequency != FinancialReminderRepeat.ONE_TIME &&
                            rec.scheduledAtMillis <= now
                        ) {
                            FinancialReminderCalculator.resolveDueAndNextOccurrence(
                                anchorMillis = rec.createdAtMillis,
                                scheduledMillis = rec.scheduledAtMillis,
                                repeatFrequency = rec.repeatFrequency,
                                nowMillis = now
                            ).second ?: rec.scheduledAtMillis
                        } else {
                            rec.scheduledAtMillis
                        }
                        rec.copy(
                            status = FinancialReminderStatus.PENDING,
                            scheduledAtMillis = targetSchedule,
                            snoozedUntilMillis = null,
                            updatedAtMillis = now
                        )
                    } else rec
                }
            )
        }
        if (!found) return@withLock FinancialReminderActionResult.NotFound
        onSchedulesMutated()
        FinancialReminderActionResult.Success("Reminder resumed.", id)
    }

    suspend fun markCompleted(id: Long): FinancialReminderActionResult = operationMutex.withLock {
        val now = clock()
        var found = false
        storage.mutateSnapshot { snap ->
            snap.copy(
                reminders = snap.reminders.map { rec ->
                    if (rec.id == id) {
                        found = true
                        rec.copy(
                            status = FinancialReminderStatus.COMPLETED,
                            snoozedUntilMillis = null,
                            updatedAtMillis = now
                        )
                    } else rec
                }
            )
        }
        if (!found) return@withLock FinancialReminderActionResult.NotFound
        dispatcher.cancelReminderNotification(id)
        onSchedulesMutated()
        FinancialReminderActionResult.Success("Reminder marked completed.", id)
    }

    suspend fun reopenAsPending(id: Long): FinancialReminderActionResult = operationMutex.withLock {
        val now = clock()
        var found = false
        storage.mutateSnapshot { snap ->
            snap.copy(
                reminders = snap.reminders.map { rec ->
                    if (rec.id == id) {
                        found = true
                        rec.copy(
                            status = FinancialReminderStatus.PENDING,
                            snoozedUntilMillis = null,
                            lastTriggeredForMillis = null,
                            updatedAtMillis = now
                        )
                    } else rec
                }
            )
        }
        if (!found) return@withLock FinancialReminderActionResult.NotFound
        onSchedulesMutated()
        FinancialReminderActionResult.Success("Reminder reopened.", id)
    }

    suspend fun snoozeReminder(id: Long, snoozeMinutes: Long): FinancialReminderActionResult =
        operationMutex.withLock {
            if (snoozeMinutes <= 0L) {
                return@withLock FinancialReminderActionResult.ValidationError("Snooze duration must be greater than zero.")
            }
            val now = clock()
            val until = now + snoozeMinutes * 60_000L
            var found = false
            storage.mutateSnapshot { snap ->
                snap.copy(
                    reminders = snap.reminders.map { rec ->
                        if (rec.id == id) {
                            found = true
                            rec.copy(
                                status = FinancialReminderStatus.SNOOZED,
                                snoozedUntilMillis = until,
                                updatedAtMillis = now
                            )
                        } else rec
                    }
                )
            }
            if (!found) return@withLock FinancialReminderActionResult.NotFound
            dispatcher.cancelReminderNotification(id)
            onSchedulesMutated()
            FinancialReminderActionResult.Success("Reminder snoozed for $snoozeMinutes minutes.", id)
        }

    suspend fun deleteReminder(id: Long): FinancialReminderActionResult = operationMutex.withLock {
        var found = false
        storage.mutateSnapshot { snap ->
            val filtered = snap.reminders.filterNot { rec ->
                if (rec.id == id) {
                    found = true
                    true
                } else false
            }
            snap.copy(reminders = filtered)
        }
        if (!found) return@withLock FinancialReminderActionResult.NotFound
        dispatcher.cancelReminderNotification(id)
        onSchedulesMutated()
        FinancialReminderActionResult.Success("Reminder deleted.", id)
    }

    suspend fun clearNotificationHistory() = operationMutex.withLock {
        storage.mutateSnapshot { snap -> snap.copy(history = emptyList()) }
    }

    suspend fun reconcileDueReminders(nowMillis: Long = clock()): FinancialReminderReconcileSummary =
        operationMutex.withLock {
            val prefs = preferencesSource.currentSnapshot()
            val strings = NotificationStrings.forLanguage(prefs.preferredLanguage)
            val redact = shouldRedactProvider()
            val snap = storage.readSnapshot()
            if (snap.reminders.isEmpty()) {
                return@withLock FinancialReminderReconcileSummary(0, 0, 0)
            }

            var dueProcessed = 0
            var posted = 0
            var skipped = 0
            var nextHistoryId = snap.nextHistoryId
            val newHistoryEntries = mutableListOf<NotificationHistoryEntry>()

            val updatedReminders = snap.reminders.map { reminder ->
                val triggerAt = reminder.effectiveTriggerAtMillis()
                if (triggerAt == null || triggerAt > nowMillis) {
                    return@map reminder
                }

                // Prevent duplicate notification for the same scheduled occurrence
                if (reminder.status == FinancialReminderStatus.PENDING &&
                    reminder.lastTriggeredForMillis == triggerAt
                ) {
                    return@map reminder
                }

                val isMissedOld = (nowMillis - triggerAt) > MISSED_THRESHOLD_MILLIS
                dueProcessed++

                val deliveryStatus = if (isMissedOld && !prefs.catchUpMissedReminders) {
                    NotificationDeliveryStatus.SKIPPED_DISABLED
                } else {
                    dispatcher.dispatchReminder(reminder = reminder, isOverdue = isMissedOld)
                }

                if (deliveryStatus == NotificationDeliveryStatus.POSTED) {
                    posted++
                } else if (deliveryStatus == NotificationDeliveryStatus.SKIPPED_NO_PERMISSION ||
                    deliveryStatus == NotificationDeliveryStatus.SKIPPED_DISABLED
                ) {
                    skipped++
                }

                val historyTitle = if (redact) strings.redactedReminderTitle else reminder.title
                val historyBody = if (redact) {
                    strings.redactedReminderBody
                } else {
                    "${DateTimeFormatter.formatDateTime(triggerAt)} • ${strings.repeatOptionLabel(reminder.repeatFrequency)}"
                }
                newHistoryEntries.add(
                    NotificationHistoryEntry(
                        id = nextHistoryId++,
                        category = NotificationCategory.FINANCIAL_REMINDERS,
                        sourceId = reminder.id,
                        title = historyTitle,
                        summaryText = historyBody,
                        isRedactedForPrivacy = redact,
                        deliveryStatus = deliveryStatus,
                        channelId = HisabKitabNotificationCenter.CHANNEL_FINANCIAL_REMINDERS,
                        timestampMillis = nowMillis
                    )
                )

                if (reminder.repeatFrequency == FinancialReminderRepeat.ONE_TIME) {
                    reminder.copy(
                        status = FinancialReminderStatus.PENDING,
                        snoozedUntilMillis = null,
                        lastTriggeredForMillis = triggerAt,
                        lastNotifiedAtMillis = if (deliveryStatus == NotificationDeliveryStatus.POSTED) nowMillis else reminder.lastNotifiedAtMillis,
                        lastDeliveryStatus = deliveryStatus,
                        updatedAtMillis = nowMillis
                    )
                } else {
                    val (_, nextFuture) = FinancialReminderCalculator.resolveDueAndNextOccurrence(
                        anchorMillis = reminder.scheduledAtMillis,
                        scheduledMillis = reminder.scheduledAtMillis,
                        repeatFrequency = reminder.repeatFrequency,
                        nowMillis = nowMillis
                    )
                    reminder.copy(
                        status = FinancialReminderStatus.PENDING,
                        scheduledAtMillis = nextFuture ?: reminder.scheduledAtMillis,
                        snoozedUntilMillis = null,
                        lastTriggeredForMillis = triggerAt,
                        lastNotifiedAtMillis = if (deliveryStatus == NotificationDeliveryStatus.POSTED) nowMillis else reminder.lastNotifiedAtMillis,
                        lastDeliveryStatus = deliveryStatus,
                        updatedAtMillis = nowMillis
                    )
                }
            }

            if (dueProcessed > 0) {
                storage.mutateSnapshot { latest ->
                    latest.copy(
                        nextHistoryId = maxOf(latest.nextHistoryId, nextHistoryId),
                        reminders = updatedReminders,
                        history = newHistoryEntries.sortedByDescending { it.timestampMillis } + latest.history
                    )
                }
                onSchedulesMutated()
            }

            FinancialReminderReconcileSummary(
                dueProcessedCount = dueProcessed,
                notificationsPostedCount = posted,
                skippedCount = skipped
            )
        }

    suspend fun computeNextWakeupDelayMillis(nowMillis: Long = clock()): Long? {
        val snap = storage.readSnapshot()
        val earliest = snap.reminders.mapNotNull { rec ->
            val triggerAt = rec.effectiveTriggerAtMillis() ?: return@mapNotNull null
            if (rec.status == FinancialReminderStatus.PENDING && rec.lastTriggeredForMillis == triggerAt) {
                null
            } else {
                triggerAt
            }
        }.minOrNull() ?: return null
        return (earliest - nowMillis).coerceAtLeast(5_000L)
    }

    private fun validateFields(
        title: String,
        description: String?,
        scheduledAtMillis: Long
    ): String? {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return "Reminder title cannot be empty."
        if (trimmed.length > 60) return "Reminder title must be 60 characters or fewer."
        if ((description?.trim()?.length ?: 0) > 240) {
            return "Description must be 240 characters or fewer."
        }
        if (scheduledAtMillis <= 0L) return "Please select a valid date and time."
        return null
    }

    companion object {
        private const val MISSED_THRESHOLD_MILLIS = 15L * 60_000L
    }
}
