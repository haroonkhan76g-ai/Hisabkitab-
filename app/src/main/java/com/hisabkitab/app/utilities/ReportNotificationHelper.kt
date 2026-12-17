package com.hisabkitab.app.utilities

import android.content.Context
import androidx.core.app.NotificationCompat
import com.hisabkitab.app.R
import com.hisabkitab.app.models.GeneratedReportHistoryEntity
import com.hisabkitab.app.models.NotificationCategory

interface ReportSummaryDispatcher {
    fun dispatchReportSummaryNotification(historyEntry: GeneratedReportHistoryEntity)
}

object NoOpReportSummaryDispatcher : ReportSummaryDispatcher {
    override fun dispatchReportSummaryNotification(historyEntry: GeneratedReportHistoryEntity) = Unit
}

class AndroidReportNotificationDispatcher(
    private val context: Context,
    private val notificationCenter: HisabKitabNotificationCenter = HisabKitabNotificationCenter(context)
) : ReportSummaryDispatcher {

    override fun dispatchReportSummaryNotification(historyEntry: GeneratedReportHistoryEntity) {
        val prefs = notificationCenter.currentPreferences()
        val strings = NotificationStrings.forLanguage(prefs.preferredLanguage)
        notificationCenter.ensureStandardizedChannels(prefs)

        val blockStatus = notificationCenter.canDispatch(
            category = NotificationCategory.FINANCIAL_REMINDERS,
            channelId = CHANNEL_ID,
            prefs = prefs
        )
        if (blockStatus != null) return

        val redact = notificationCenter.shouldRedactSensitiveContent(prefs)
        val title = if (redact) strings.redactedReportTitle else historyEntry.title
        val body = if (redact) strings.redactedReportBody else historyEntry.summaryNote

        val notifId = HisabKitabNotificationCenter.reportNotificationId(historyEntry.id)
        val pendingIntent = notificationCenter.buildActivityDeepLinkPendingIntent(
            requestCode = notifId,
            target = NotificationDeepLinkTarget.REPORTS,
            targetId = historyEntry.id
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)

        notificationCenter.applySoundVibrationAndPrivacy(
            builder = builder,
            publicTitle = strings.redactedReportTitle,
            publicBody = strings.redactedReportBody,
            prefs = prefs
        )

        val status = notificationCenter.notify(notifId, builder.build())
        notificationCenter.recordHistoryAsync(
            category = NotificationCategory.FINANCIAL_REMINDERS,
            sourceId = historyEntry.id,
            title = title,
            summaryText = body,
            isRedactedForPrivacy = redact,
            deliveryStatus = status,
            channelId = CHANNEL_ID
        )
    }

    companion object {
        const val CHANNEL_ID = HisabKitabNotificationCenter.CHANNEL_FINANCIAL_REMINDERS
    }
}
