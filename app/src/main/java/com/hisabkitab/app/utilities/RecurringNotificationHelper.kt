package com.hisabkitab.app.utilities

import android.content.Context
import androidx.core.app.NotificationCompat
import com.hisabkitab.app.R
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.NotificationCategory
import com.hisabkitab.app.models.NotificationDeliveryStatus
import com.hisabkitab.app.workers.NotificationActionReceiver

data class RecurringReminderPayload(
    val recurringId: Long,
    val executionId: Long,
    val title: String,
    val type: com.hisabkitab.app.models.TransactionType,
    val amountRupees: Long,
    val walletName: String,
    val categoryName: String,
    val scheduledDateMillis: Long,
    val isOverdue: Boolean,
    val isAutoRecordedNotice: Boolean,
    val soundEnabled: Boolean
)

interface RecurringReminderDispatcher {
    fun dispatchReminder(payload: RecurringReminderPayload): NotificationDeliveryStatus
    fun hasSystemPermission(): Boolean
    fun cancelNotificationForExecution(executionId: Long) = Unit
}

object NoOpRecurringReminderDispatcher : RecurringReminderDispatcher {
    override fun dispatchReminder(payload: RecurringReminderPayload): NotificationDeliveryStatus =
        NotificationDeliveryStatus.NOT_APPLICABLE

    override fun hasSystemPermission(): Boolean = true
}

class AndroidRecurringNotificationDispatcher(
    private val context: Context,
    private val notificationCenter: HisabKitabNotificationCenter = HisabKitabNotificationCenter(context)
) : RecurringReminderDispatcher {

    override fun hasSystemPermission(): Boolean =
        notificationCenter.hasPostNotificationsPermission() &&
            notificationCenter.isChannelEnabledInOs(CHANNEL_ID)

    override fun dispatchReminder(payload: RecurringReminderPayload): NotificationDeliveryStatus {
        val prefs = notificationCenter.currentPreferences()
        val strings = NotificationStrings.forLanguage(prefs.preferredLanguage)
        notificationCenter.ensureStandardizedChannels(prefs)

        val blockStatus = notificationCenter.canDispatch(
            category = NotificationCategory.RECURRING_REMINDERS,
            channelId = CHANNEL_ID,
            prefs = prefs
        )
        if (blockStatus != null) {
            notificationCenter.recordHistoryAsync(
                category = NotificationCategory.RECURRING_REMINDERS,
                sourceId = payload.executionId,
                title = strings.redactedRecurringTitle,
                summaryText = strings.redactedRecurringBody,
                isRedactedForPrivacy = true,
                deliveryStatus = blockStatus,
                channelId = CHANNEL_ID
            )
            return blockStatus
        }

        val redact = notificationCenter.shouldRedactSensitiveContent(prefs)
        val formattedAmount = CurrencyFormatter.formatRupees(payload.amountRupees, CurrencyOption.PKR)
        val formattedDate = DateTimeFormatter.formatDate(payload.scheduledDateMillis)

        val detailedTitle = when {
            payload.isAutoRecordedNotice -> strings.recurringAutoTitle(payload.type, payload.title)
            payload.isOverdue -> strings.recurringOverdueTitle(payload.type, payload.title)
            else -> strings.recurringDueTitle(payload.type, payload.title)
        }
        val detailedBody = when {
            payload.isAutoRecordedNotice -> strings.recurringAutoBody(
                formattedAmount,
                payload.categoryName,
                payload.walletName,
                formattedDate
            )
            else -> strings.recurringDueBody(
                formattedAmount,
                payload.categoryName,
                payload.walletName,
                formattedDate
            )
        }

        val notificationTitle = if (redact) strings.redactedRecurringTitle else detailedTitle
        val notificationBody = if (redact) strings.redactedRecurringBody else detailedBody

        val notifId = HisabKitabNotificationCenter.recurringNotificationId(payload.executionId)
        val contentIntent = notificationCenter.buildActivityDeepLinkPendingIntent(
            requestCode = notifId,
            target = NotificationDeepLinkTarget.RECURRING,
            targetId = payload.executionId
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(notificationTitle)
            .setContentText(notificationBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notificationBody))
            .setContentIntent(contentIntent)
            .setPriority(
                if (prefs.soundEnabled && payload.soundEnabled) {
                    NotificationCompat.PRIORITY_HIGH
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                }
            )

        if (!payload.isAutoRecordedNotice && payload.executionId > 0L) {
            val snoozeIntent = notificationCenter.buildSafeActionPendingIntent(
                requestCode = notifId + 100_000,
                receiverClass = NotificationActionReceiver::class.java,
                action = HisabKitabNotificationCenter.ACTION_RECURRING_SNOOZE,
                target = NotificationDeepLinkTarget.RECURRING,
                targetId = payload.executionId,
                snoozeMinutes = prefs.defaultSnoozeMinutes
            )
            val skipIntent = notificationCenter.buildSafeActionPendingIntent(
                requestCode = notifId + 200_000,
                receiverClass = NotificationActionReceiver::class.java,
                action = HisabKitabNotificationCenter.ACTION_RECURRING_SKIP,
                target = NotificationDeepLinkTarget.RECURRING,
                targetId = payload.executionId
            )
            builder.addAction(0, strings.snoozeAction, snoozeIntent)
            builder.addAction(0, strings.skipAction, skipIntent)
        }

        notificationCenter.applySoundVibrationAndPrivacy(
            builder = builder,
            publicTitle = strings.redactedRecurringTitle,
            publicBody = strings.redactedRecurringBody,
            prefs = prefs,
            itemSoundEnabled = payload.soundEnabled
        )

        val status = notificationCenter.notify(notifId, builder.build())
        notificationCenter.recordHistoryAsync(
            category = NotificationCategory.RECURRING_REMINDERS,
            sourceId = payload.executionId,
            title = notificationTitle,
            summaryText = notificationBody,
            isRedactedForPrivacy = redact,
            deliveryStatus = status,
            channelId = CHANNEL_ID
        )
        return status
    }

    override fun cancelNotificationForExecution(executionId: Long) {
        if (executionId <= 0L) return
        notificationCenter.cancelNotification(
            HisabKitabNotificationCenter.recurringNotificationId(executionId)
        )
    }

    companion object {
        const val CHANNEL_ID = HisabKitabNotificationCenter.CHANNEL_RECURRING_REMINDERS
        const val EXTRA_OPEN_RECURRING = "extra_open_recurring"
        const val EXTRA_EXECUTION_ID = "extra_recurring_execution_id"
    }
}
