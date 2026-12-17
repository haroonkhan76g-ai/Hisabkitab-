package com.hisabkitab.app.utilities

import android.content.Context
import androidx.core.app.NotificationCompat
import com.hisabkitab.app.R
import com.hisabkitab.app.models.NotificationCategory
import com.hisabkitab.app.models.NotificationDeliveryStatus

interface SecurityNotificationDispatcher {
    fun notifyLockoutTriggered(lockoutDurationMillis: Long): NotificationDeliveryStatus
    fun notifyBiometricInvalidated(): NotificationDeliveryStatus
}

object NoOpSecurityNotificationDispatcher : SecurityNotificationDispatcher {
    override fun notifyLockoutTriggered(lockoutDurationMillis: Long): NotificationDeliveryStatus =
        NotificationDeliveryStatus.NOT_APPLICABLE

    override fun notifyBiometricInvalidated(): NotificationDeliveryStatus =
        NotificationDeliveryStatus.NOT_APPLICABLE
}

class AndroidSecurityNotificationDispatcher(
    private val context: Context,
    private val notificationCenter: HisabKitabNotificationCenter = HisabKitabNotificationCenter(context)
) : SecurityNotificationDispatcher {

    override fun notifyLockoutTriggered(lockoutDurationMillis: Long): NotificationDeliveryStatus {
        val prefs = notificationCenter.currentPreferences()
        val strings = NotificationStrings.forLanguage(prefs.preferredLanguage)
        val duration = SecurityStrings.formatDuration(lockoutDurationMillis, prefs.preferredLanguage)
        return dispatchSecurityEvent(
            eventCode = EVENT_CODE_LOCKOUT,
            title = strings.securityLockoutTitle,
            body = strings.securityLockoutBody(duration),
            publicBody = strings.redactedSecurityBody
        )
    }

    override fun notifyBiometricInvalidated(): NotificationDeliveryStatus {
        val prefs = notificationCenter.currentPreferences()
        val strings = NotificationStrings.forLanguage(prefs.preferredLanguage)
        return dispatchSecurityEvent(
            eventCode = EVENT_CODE_BIOMETRIC_RESET,
            title = strings.securityBiometricResetTitle,
            body = strings.securityBiometricResetBody,
            publicBody = strings.redactedSecurityBody
        )
    }

    private fun dispatchSecurityEvent(
        eventCode: Int,
        title: String,
        body: String,
        publicBody: String
    ): NotificationDeliveryStatus {
        val prefs = notificationCenter.currentPreferences()
        notificationCenter.ensureStandardizedChannels(prefs)

        val blockStatus = notificationCenter.canDispatch(
            category = NotificationCategory.SECURITY_NOTIFICATIONS,
            channelId = CHANNEL_ID,
            prefs = prefs
        )
        if (blockStatus != null) {
            notificationCenter.recordHistoryAsync(
                category = NotificationCategory.SECURITY_NOTIFICATIONS,
                sourceId = eventCode.toLong(),
                title = title,
                summaryText = body,
                isRedactedForPrivacy = true,
                deliveryStatus = blockStatus,
                channelId = CHANNEL_ID
            )
            return blockStatus
        }

        val notifId = HisabKitabNotificationCenter.securityNotificationId(eventCode)
        val pendingIntent = notificationCenter.buildActivityDeepLinkPendingIntent(
            requestCode = notifId,
            target = NotificationDeepLinkTarget.SECURITY_SETTINGS
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)

        notificationCenter.applySoundVibrationAndPrivacy(
            builder = builder,
            publicTitle = title,
            publicBody = publicBody,
            prefs = prefs
        )

        val status = notificationCenter.notify(notifId, builder.build())
        notificationCenter.recordHistoryAsync(
            category = NotificationCategory.SECURITY_NOTIFICATIONS,
            sourceId = eventCode.toLong(),
            title = title,
            summaryText = body,
            isRedactedForPrivacy = false,
            deliveryStatus = status,
            channelId = CHANNEL_ID
        )
        return status
    }

    companion object {
        const val CHANNEL_ID = HisabKitabNotificationCenter.CHANNEL_SECURITY_ALERTS
        private const val EVENT_CODE_LOCKOUT = 1
        private const val EVENT_CODE_BIOMETRIC_RESET = 2
    }
}
