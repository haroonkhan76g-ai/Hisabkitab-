package com.hisabkitab.app.utilities

import android.content.Context
import androidx.core.app.NotificationCompat
import com.hisabkitab.app.R
import com.hisabkitab.app.models.FinancialReminderRecord
import com.hisabkitab.app.models.NotificationCategory
import com.hisabkitab.app.models.NotificationDeliveryStatus
import com.hisabkitab.app.workers.NotificationActionReceiver

interface FinancialReminderDispatcher {
    fun dispatchReminder(reminder: FinancialReminderRecord, isOverdue: Boolean): NotificationDeliveryStatus
    fun cancelReminderNotification(reminderId: Long)
}

object NoOpFinancialReminderDispatcher : FinancialReminderDispatcher {
    override fun dispatchReminder(reminder: FinancialReminderRecord, isOverdue: Boolean): NotificationDeliveryStatus =
        NotificationDeliveryStatus.NOT_APPLICABLE

    override fun cancelReminderNotification(reminderId: Long) = Unit
}

class AndroidFinancialReminderDispatcher(
    private val context: Context,
    private val notificationCenter: HisabKitabNotificationCenter = HisabKitabNotificationCenter(context)
) : FinancialReminderDispatcher {

    override fun dispatchReminder(
        reminder: FinancialReminderRecord,
        isOverdue: Boolean
    ): NotificationDeliveryStatus {
        val prefs = notificationCenter.currentPreferences()
        val strings = NotificationStrings.forLanguage(prefs.preferredLanguage)
        notificationCenter.ensureStandardizedChannels(prefs)

        val blockStatus = notificationCenter.canDispatch(
            category = NotificationCategory.FINANCIAL_REMINDERS,
            channelId = CHANNEL_ID,
            prefs = prefs
        )
        if (blockStatus != null) {
            return blockStatus
        }

        val redact = notificationCenter.shouldRedactSensitiveContent(prefs)
        val detailedTitle = if (isOverdue) {
            strings.reminderOverdueTitle(reminder.title)
        } else {
            strings.reminderDueTitle(reminder.title)
        }
        val dateTimeText = DateTimeFormatter.formatDateTime(reminder.scheduledAtMillis)
        val repeatLabel = strings.repeatOptionLabel(reminder.repeatFrequency)
        val note = reminder.description?.trim()?.takeIf { it.isNotEmpty() }
        val detailedBody = if (note != null) {
            "$note • $dateTimeText ($repeatLabel)"
        } else {
            strings.reminderDefaultBody(dateTimeText, repeatLabel)
        }

        val title = if (redact) strings.redactedReminderTitle else detailedTitle
        val body = if (redact) strings.redactedReminderBody else detailedBody

        val notifId = HisabKitabNotificationCenter.financialReminderNotificationId(reminder.id)
        val contentIntent = notificationCenter.buildActivityDeepLinkPendingIntent(
            requestCode = notifId,
            target = NotificationDeepLinkTarget.FINANCIAL_REMINDERS,
            targetId = reminder.id
        )

        val snoozeIntent = notificationCenter.buildSafeActionPendingIntent(
            requestCode = notifId + 300_000,
            receiverClass = NotificationActionReceiver::class.java,
            action = HisabKitabNotificationCenter.ACTION_REMINDER_SNOOZE,
            target = NotificationDeepLinkTarget.FINANCIAL_REMINDERS,
            targetId = reminder.id,
            snoozeMinutes = prefs.defaultSnoozeMinutes
        )
        val completeIntent = notificationCenter.buildSafeActionPendingIntent(
            requestCode = notifId + 400_000,
            receiverClass = NotificationActionReceiver::class.java,
            action = HisabKitabNotificationCenter.ACTION_REMINDER_COMPLETE,
            target = NotificationDeepLinkTarget.FINANCIAL_REMINDERS,
            targetId = reminder.id
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(contentIntent)
            .addAction(0, strings.snoozeAction, snoozeIntent)
            .addAction(0, strings.markDoneAction, completeIntent)
            .setPriority(
                if (prefs.soundEnabled && reminder.soundEnabled) {
                    NotificationCompat.PRIORITY_HIGH
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                }
            )

        notificationCenter.applySoundVibrationAndPrivacy(
            builder = builder,
            publicTitle = strings.redactedReminderTitle,
            publicBody = strings.redactedReminderBody,
            prefs = prefs,
            itemSoundEnabled = reminder.soundEnabled
        )

        return notificationCenter.notify(notifId, builder.build())
    }

    override fun cancelReminderNotification(reminderId: Long) {
        notificationCenter.cancelNotification(
            HisabKitabNotificationCenter.financialReminderNotificationId(reminderId)
        )
    }

    companion object {
        const val CHANNEL_ID = HisabKitabNotificationCenter.CHANNEL_FINANCIAL_REMINDERS
    }
}
