package com.hisabkitab.app.utilities

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.hisabkitab.app.MainActivity
import com.hisabkitab.app.R
import com.hisabkitab.app.models.NotificationCategory
import com.hisabkitab.app.models.NotificationChannelStatusInfo
import com.hisabkitab.app.models.NotificationDeliveryStatus
import com.hisabkitab.app.models.NotificationHistoryEntry
import com.hisabkitab.app.models.NotificationPreferences
import com.hisabkitab.app.models.NotificationSystemStatus
import com.hisabkitab.app.settings.FinancialReminderStorage
import com.hisabkitab.app.settings.NotificationPreferencesSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

enum class NotificationDeepLinkTarget(val key: String) {
    BUDGETS("budgets"),
    BUDGET_DETAILS("budget_details"),
    RECURRING("recurring"),
    FINANCIAL_REMINDERS("financial_reminders"),
    SECURITY_SETTINGS("security_settings"),
    REPORTS("reports");

    companion object {
        fun fromKey(raw: String?): NotificationDeepLinkTarget? =
            entries.firstOrNull { it.key == raw }
    }
}

data class PendingNotificationNavigation(
    val target: NotificationDeepLinkTarget,
    val targetId: Long? = null,
    val pendingAction: String? = null,
    val snoozeMinutes: Int? = null,
    val triggerStamp: Long = System.currentTimeMillis()
)

class HisabKitabNotificationCenter(
    private val context: Context,
    private val preferencesSource: NotificationPreferencesSource? = null,
    private val historyStorage: FinancialReminderStorage? = null,
    private val isAppLockActiveProvider: () -> Boolean = { false },
    private val isAppCurrentlyLockedProvider: () -> Boolean = { false },
    private val clock: () -> Long = { System.currentTimeMillis() }
) {
    private val historyScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun currentPreferences(): NotificationPreferences =
        preferencesSource?.currentSnapshot() ?: NotificationPreferences()

    fun shouldRedactSensitiveContent(prefs: NotificationPreferences = currentPreferences()): Boolean =
        prefs.hideSensitiveContent || isAppCurrentlyLockedProvider()

    fun isAppLockEnabled(): Boolean = isAppLockActiveProvider()

    fun ensureStandardizedChannels(prefs: NotificationPreferences = currentPreferences()) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val strings = NotificationStrings.forLanguage(prefs.preferredLanguage)

        // Clean up duplicate / legacy pre-Module-11 channels so exactly 4 channels exist
        LEGACY_CHANNEL_IDS.forEach { legacyId ->
            runCatching { manager.deleteNotificationChannel(legacyId) }
        }

        val specs = listOf(
            NotificationChannel(
                CHANNEL_BUDGET_ALERTS,
                strings.budgetChannelTitle,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = strings.budgetChannelDesc
            },
            NotificationChannel(
                CHANNEL_RECURRING_REMINDERS,
                strings.recurringChannelTitle,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = strings.recurringChannelDesc
            },
            NotificationChannel(
                CHANNEL_FINANCIAL_REMINDERS,
                strings.financialRemindersChannelTitle,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = strings.financialRemindersChannelDesc
            },
            NotificationChannel(
                CHANNEL_SECURITY_ALERTS,
                strings.securityChannelTitle,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = strings.securityChannelDesc
            }
        )

        specs.forEach { spec ->
            val existing = manager.getNotificationChannel(spec.id)
            if (existing == null) {
                manager.createNotificationChannel(spec)
            } else {
                existing.name = spec.name
                existing.description = spec.description
                manager.createNotificationChannel(existing)
            }
        }
    }

    fun hasPostNotificationsPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun areAppNotificationsEnabledInOs(): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun isChannelEnabledInOs(channelId: String): Boolean {
        ensureStandardizedChannels()
        if (!areAppNotificationsEnabledInOs()) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return true
        val channel = manager.getNotificationChannel(channelId) ?: return true
        return channel.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun canDispatch(
        category: NotificationCategory,
        channelId: String,
        prefs: NotificationPreferences = currentPreferences()
    ): NotificationDeliveryStatus? {
        if (!prefs.isCategoryEnabled(category)) {
            return NotificationDeliveryStatus.SKIPPED_DISABLED
        }
        if (!hasPostNotificationsPermission()) {
            return NotificationDeliveryStatus.SKIPPED_NO_PERMISSION
        }
        if (!areAppNotificationsEnabledInOs() || !isChannelEnabledInOs(channelId)) {
            return NotificationDeliveryStatus.SKIPPED_DISABLED
        }
        return null
    }

    fun inspectSystemStatus(prefs: NotificationPreferences = currentPreferences()): NotificationSystemStatus {
        ensureStandardizedChannels(prefs)
        val strings = NotificationStrings.forLanguage(prefs.preferredLanguage)
        val hasPerm = hasPostNotificationsPermission()
        val appEnabled = areAppNotificationsEnabledInOs()
        val channelList = listOf(
            NotificationChannelStatusInfo(
                category = NotificationCategory.BUDGET_ALERTS,
                channelId = CHANNEL_BUDGET_ALERTS,
                title = strings.budgetChannelTitle,
                description = strings.budgetChannelDesc,
                isEnabledInOs = hasPerm && appEnabled && isChannelEnabledInOs(CHANNEL_BUDGET_ALERTS),
                isEnabledInApp = prefs.allNotificationsEnabled && prefs.budgetAlertsEnabled
            ),
            NotificationChannelStatusInfo(
                category = NotificationCategory.RECURRING_REMINDERS,
                channelId = CHANNEL_RECURRING_REMINDERS,
                title = strings.recurringChannelTitle,
                description = strings.recurringChannelDesc,
                isEnabledInOs = hasPerm && appEnabled && isChannelEnabledInOs(CHANNEL_RECURRING_REMINDERS),
                isEnabledInApp = prefs.allNotificationsEnabled && prefs.recurringRemindersEnabled
            ),
            NotificationChannelStatusInfo(
                category = NotificationCategory.FINANCIAL_REMINDERS,
                channelId = CHANNEL_FINANCIAL_REMINDERS,
                title = strings.financialRemindersChannelTitle,
                description = strings.financialRemindersChannelDesc,
                isEnabledInOs = hasPerm && appEnabled && isChannelEnabledInOs(CHANNEL_FINANCIAL_REMINDERS),
                isEnabledInApp = prefs.allNotificationsEnabled && prefs.financialRemindersEnabled
            ),
            NotificationChannelStatusInfo(
                category = NotificationCategory.SECURITY_NOTIFICATIONS,
                channelId = CHANNEL_SECURITY_ALERTS,
                title = strings.securityChannelTitle,
                description = strings.securityChannelDesc,
                isEnabledInOs = hasPerm && appEnabled && isChannelEnabledInOs(CHANNEL_SECURITY_ALERTS),
                isEnabledInApp = prefs.allNotificationsEnabled && prefs.securityNotificationsEnabled
            )
        )
        return NotificationSystemStatus(
            hasPostPermission = hasPerm,
            areAppNotificationsEnabledInOs = appEnabled,
            channels = channelList
        )
    }

    fun buildActivityDeepLinkPendingIntent(
        requestCode: Int,
        target: NotificationDeepLinkTarget,
        targetId: Long? = null,
        pendingAction: String? = null,
        snoozeMinutes: Int? = null
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = "com.hisabkitab.app.ACTION_NOTIFICATION_NAV_${target.key}"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_DEEP_LINK_TARGET, target.key)
            if (targetId != null) {
                putExtra(EXTRA_TARGET_ID, targetId)
            }
            if (pendingAction != null) {
                putExtra(EXTRA_PENDING_ACTION, pendingAction)
            }
            if (snoozeMinutes != null) {
                putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            }
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun buildSafeActionPendingIntent(
        requestCode: Int,
        receiverClass: Class<*>,
        action: String,
        target: NotificationDeepLinkTarget,
        targetId: Long,
        snoozeMinutes: Int? = null
    ): PendingIntent {
        // When App Lock is enabled, never allow silent background action execution from notification shade;
        // route directly to MainActivity so PIN/biometric LockScreen gates any action/view.
        if (isAppLockEnabled()) {
            return buildActivityDeepLinkPendingIntent(
                requestCode = requestCode,
                target = target,
                targetId = targetId,
                pendingAction = action,
                snoozeMinutes = snoozeMinutes
            )
        }
        val intent = Intent(context, receiverClass).apply {
            this.action = action
            setPackage(context.packageName)
            putExtra(EXTRA_TARGET_ID, targetId)
            putExtra(EXTRA_DEEP_LINK_TARGET, target.key)
            if (snoozeMinutes != null) {
                putExtra(EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            }
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun applySoundVibrationAndPrivacy(
        builder: NotificationCompat.Builder,
        publicTitle: String,
        publicBody: String,
        prefs: NotificationPreferences,
        itemSoundEnabled: Boolean = true
    ): NotificationCompat.Builder {
        val effectiveSound = prefs.soundEnabled && itemSoundEnabled
        val effectiveVibration = prefs.vibrationEnabled

        val publicVersion = NotificationCompat.Builder(context, builder.build().channelId ?: CHANNEL_FINANCIAL_REMINDERS)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(publicTitle)
            .setContentText(publicBody)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        builder.setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicVersion)
            .setAutoCancel(true)

        if (!effectiveSound && !effectiveVibration) {
            builder.setSilent(true)
        } else {
            var defaults = 0
            if (effectiveSound) {
                defaults = defaults or Notification.DEFAULT_SOUND
            } else {
                builder.setSound(null)
            }
            if (effectiveVibration) {
                defaults = defaults or Notification.DEFAULT_VIBRATE
            } else {
                builder.setVibrate(longArrayOf(0L))
            }
            builder.setDefaults(defaults)
        }
        return builder
    }

    fun notify(notificationId: Int, notification: Notification): NotificationDeliveryStatus {
        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            NotificationDeliveryStatus.POSTED
        } catch (_: SecurityException) {
            NotificationDeliveryStatus.SKIPPED_NO_PERMISSION
        }
    }

    fun cancelNotification(notificationId: Int) {
        runCatching { NotificationManagerCompat.from(context).cancel(notificationId) }
    }

    fun recordHistoryAsync(
        category: NotificationCategory,
        sourceId: Long,
        title: String,
        summaryText: String,
        isRedactedForPrivacy: Boolean,
        deliveryStatus: NotificationDeliveryStatus,
        channelId: String
    ) {
        val store = historyStorage ?: return
        val timestamp = clock()
        historyScope.launch {
            store.mutateSnapshot { snap ->
                val entry = NotificationHistoryEntry(
                    id = snap.nextHistoryId,
                    category = category,
                    sourceId = sourceId,
                    title = title,
                    summaryText = summaryText,
                    isRedactedForPrivacy = isRedactedForPrivacy,
                    deliveryStatus = deliveryStatus,
                    channelId = channelId,
                    timestampMillis = timestamp
                )
                snap.copy(
                    nextHistoryId = snap.nextHistoryId + 1L,
                    history = listOf(entry) + snap.history
                )
            }
        }
    }

    companion object {
        const val CHANNEL_BUDGET_ALERTS = "hisabkitab_budget_alerts"
        const val CHANNEL_RECURRING_REMINDERS = "hisabkitab_recurring_reminders"
        const val CHANNEL_FINANCIAL_REMINDERS = "hisabkitab_financial_reminders"
        const val CHANNEL_SECURITY_ALERTS = "hisabkitab_security_alerts"

        val LEGACY_CHANNEL_IDS = listOf(
            "hisabkitab_recurring_sound",
            "hisabkitab_recurring_silent",
            "hisabkitab_report_summaries"
        )

        const val EXTRA_DEEP_LINK_TARGET = "extra_hk_deep_link_target"
        const val EXTRA_TARGET_ID = "extra_hk_target_id"
        const val EXTRA_PENDING_ACTION = "extra_hk_pending_action"
        const val EXTRA_SNOOZE_MINUTES = "extra_hk_snooze_minutes"

        const val ACTION_RECURRING_SNOOZE = "com.hisabkitab.app.ACTION_RECURRING_SNOOZE"
        const val ACTION_RECURRING_SKIP = "com.hisabkitab.app.ACTION_RECURRING_SKIP"
        const val ACTION_REMINDER_SNOOZE = "com.hisabkitab.app.ACTION_REMINDER_SNOOZE"
        const val ACTION_REMINDER_COMPLETE = "com.hisabkitab.app.ACTION_REMINDER_COMPLETE"

        private const val BUDGET_NOTIF_BASE = 50_000
        private const val REPORT_NOTIF_BASE = 70_000
        private const val RECURRING_NOTIF_BASE = 80_000
        private const val REMINDER_NOTIF_BASE = 90_000
        private const val SECURITY_NOTIF_BASE = 95_000

        fun budgetNotificationId(budgetId: Long, thresholdPercent: Int): Int =
            BUDGET_NOTIF_BASE + (((budgetId * 1_009L) + thresholdPercent).mod(9_900L)).toInt()

        fun reportNotificationId(historyId: Long): Int =
            REPORT_NOTIF_BASE + (historyId.mod(9_900L)).toInt()

        fun recurringNotificationId(executionId: Long): Int =
            RECURRING_NOTIF_BASE + (executionId.mod(9_900L)).toInt()

        fun financialReminderNotificationId(reminderId: Long): Int =
            REMINDER_NOTIF_BASE + (reminderId.mod(4_900L)).toInt()

        fun securityNotificationId(eventCode: Int): Int =
            SECURITY_NOTIF_BASE + (eventCode.mod(900))
    }
}
