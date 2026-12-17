package com.hisabkitab.app.utilities

import android.content.Context
import androidx.core.app.NotificationCompat
import com.hisabkitab.app.R
import com.hisabkitab.app.models.BudgetAlertLogEntity
import com.hisabkitab.app.models.NotificationCategory
import com.hisabkitab.app.models.NotificationDeliveryStatus

interface BudgetAlertDispatcher {
    fun dispatchBudgetAlerts(alerts: List<BudgetAlertLogEntity>)
    fun cancelAlertsForBudget(budgetId: Long, thresholds: List<Int> = listOf(50, 75, 80, 90, 100, 120, 150, 200)) = Unit
}

object NoOpBudgetAlertDispatcher : BudgetAlertDispatcher {
    override fun dispatchBudgetAlerts(alerts: List<BudgetAlertLogEntity>) = Unit
}

class AndroidBudgetNotificationDispatcher(
    private val context: Context,
    private val notificationCenter: HisabKitabNotificationCenter = HisabKitabNotificationCenter(context)
) : BudgetAlertDispatcher {

    override fun dispatchBudgetAlerts(alerts: List<BudgetAlertLogEntity>) {
        if (alerts.isEmpty()) return
        val prefs = notificationCenter.currentPreferences()
        val strings = NotificationStrings.forLanguage(prefs.preferredLanguage)
        notificationCenter.ensureStandardizedChannels(prefs)

        val blockStatus = notificationCenter.canDispatch(
            category = NotificationCategory.BUDGET_ALERTS,
            channelId = CHANNEL_ID,
            prefs = prefs
        )
        if (blockStatus != null) {
            alerts.forEach { alert ->
                notificationCenter.recordHistoryAsync(
                    category = NotificationCategory.BUDGET_ALERTS,
                    sourceId = alert.budgetId,
                    title = strings.redactedBudgetTitle,
                    summaryText = strings.redactedBudgetBody,
                    isRedactedForPrivacy = true,
                    deliveryStatus = blockStatus,
                    channelId = CHANNEL_ID
                )
            }
            return
        }

        val redact = notificationCenter.shouldRedactSensitiveContent(prefs)

        alerts.forEach { alert ->
            val (localizedTitle, localizedBody) = NotificationStrings.formatBudgetSummaryForLocale(
                budgetName = alert.budgetName,
                thresholdPercent = alert.thresholdPercent,
                spentRupees = alert.spentRupees,
                effectiveLimitRupees = alert.effectiveLimitRupees,
                language = prefs.preferredLanguage
            )
            val title = if (redact) strings.redactedBudgetTitle else localizedTitle
            val body = if (redact) strings.redactedBudgetBody else localizedBody

            val notifId = HisabKitabNotificationCenter.budgetNotificationId(alert.budgetId, alert.thresholdPercent)
            val pendingIntent = notificationCenter.buildActivityDeepLinkPendingIntent(
                requestCode = notifId,
                target = NotificationDeepLinkTarget.BUDGET_DETAILS,
                targetId = alert.budgetId
            )

            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher_round)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(pendingIntent)
                .setPriority(
                    if (alert.thresholdPercent >= BudgetCalculator.EXCEEDED_THRESHOLD_PERCENT) {
                        NotificationCompat.PRIORITY_HIGH
                    } else {
                        NotificationCompat.PRIORITY_DEFAULT
                    }
                )

            notificationCenter.applySoundVibrationAndPrivacy(
                builder = builder,
                publicTitle = strings.redactedBudgetTitle,
                publicBody = strings.redactedBudgetBody,
                prefs = prefs
            )

            val status = notificationCenter.notify(notifId, builder.build())
            notificationCenter.recordHistoryAsync(
                category = NotificationCategory.BUDGET_ALERTS,
                sourceId = alert.budgetId,
                title = title,
                summaryText = body,
                isRedactedForPrivacy = redact,
                deliveryStatus = status,
                channelId = CHANNEL_ID
            )
        }
    }

    override fun cancelAlertsForBudget(budgetId: Long, thresholds: List<Int>) {
        thresholds.distinct().forEach { threshold ->
            notificationCenter.cancelNotification(
                HisabKitabNotificationCenter.budgetNotificationId(budgetId, threshold)
            )
        }
    }

    companion object {
        const val CHANNEL_ID = HisabKitabNotificationCenter.CHANNEL_BUDGET_ALERTS
    }
}
