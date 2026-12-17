package com.hisabkitab.app.models

enum class NotificationCategory {
    BUDGET_ALERTS,
    RECURRING_REMINDERS,
    FINANCIAL_REMINDERS,
    SECURITY_NOTIFICATIONS
}

enum class FinancialReminderRepeat(val labelEn: String, val labelUr: String) {
    ONE_TIME("One-Time", "ایک بار"),
    DAILY("Daily", "روزانہ"),
    WEEKLY("Weekly", "ہفتہ وار"),
    MONTHLY("Monthly", "ماہانہ"),
    YEARLY("Yearly", "سالانہ")
}

enum class FinancialReminderStatus(val labelEn: String, val labelUr: String) {
    PENDING("Pending", "باقی"),
    SNOOZED("Snoozed", "موخر"),
    PAUSED("Paused", "روکا ہوا"),
    COMPLETED("Completed", "مکمل")
}

data class FinancialReminderRecord(
    val id: Long,
    val title: String,
    val description: String? = null,
    val scheduledAtMillis: Long,
    val repeatFrequency: FinancialReminderRepeat = FinancialReminderRepeat.ONE_TIME,
    val status: FinancialReminderStatus = FinancialReminderStatus.PENDING,
    val snoozedUntilMillis: Long? = null,
    val soundEnabled: Boolean = true,
    val lastTriggeredForMillis: Long? = null,
    val lastNotifiedAtMillis: Long? = null,
    val lastDeliveryStatus: NotificationDeliveryStatus = NotificationDeliveryStatus.NOT_APPLICABLE,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun effectiveTriggerAtMillis(): Long? = when (status) {
        FinancialReminderStatus.PENDING -> scheduledAtMillis
        FinancialReminderStatus.SNOOZED -> snoozedUntilMillis ?: scheduledAtMillis
        FinancialReminderStatus.PAUSED,
        FinancialReminderStatus.COMPLETED -> null
    }
}

data class NotificationHistoryEntry(
    val id: Long,
    val category: NotificationCategory,
    val sourceId: Long,
    val title: String,
    val summaryText: String,
    val isRedactedForPrivacy: Boolean = false,
    val deliveryStatus: NotificationDeliveryStatus,
    val channelId: String,
    val timestampMillis: Long
)

data class FinancialReminderVaultSnapshot(
    val nextReminderId: Long = 1L,
    val nextHistoryId: Long = 1L,
    val reminders: List<FinancialReminderRecord> = emptyList(),
    val history: List<NotificationHistoryEntry> = emptyList()
)

data class NotificationPreferences(
    val allNotificationsEnabled: Boolean = true,
    val budgetAlertsEnabled: Boolean = true,
    val recurringRemindersEnabled: Boolean = true,
    val financialRemindersEnabled: Boolean = true,
    val securityNotificationsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val hideSensitiveContent: Boolean = false,
    val catchUpMissedReminders: Boolean = true,
    val defaultSnoozeMinutes: Int = 15,
    val defaultReminderHour: Int = 9,
    val defaultReminderMinute: Int = 0,
    val preferredLanguage: ReportLanguage = ReportLanguage.ENGLISH
) {
    fun isCategoryEnabled(category: NotificationCategory): Boolean {
        if (!allNotificationsEnabled) return false
        return when (category) {
            NotificationCategory.BUDGET_ALERTS -> budgetAlertsEnabled
            NotificationCategory.RECURRING_REMINDERS -> recurringRemindersEnabled
            NotificationCategory.FINANCIAL_REMINDERS -> financialRemindersEnabled
            NotificationCategory.SECURITY_NOTIFICATIONS -> securityNotificationsEnabled
        }
    }
}

data class NotificationChannelStatusInfo(
    val category: NotificationCategory,
    val channelId: String,
    val title: String,
    val description: String,
    val isEnabledInOs: Boolean,
    val isEnabledInApp: Boolean
)

data class NotificationSystemStatus(
    val hasPostPermission: Boolean,
    val areAppNotificationsEnabledInOs: Boolean,
    val channels: List<NotificationChannelStatusInfo>
) {
    val isGloballyBlockedInOs: Boolean
        get() = !hasPostPermission || !areAppNotificationsEnabledInOs

    fun isChannelBlockedInOs(channelId: String): Boolean {
        if (isGloballyBlockedInOs) return true
        return channels.firstOrNull { it.channelId == channelId }?.isEnabledInOs == false
    }
}

sealed interface FinancialReminderActionResult {
    data class Success(val message: String, val reminderId: Long? = null) : FinancialReminderActionResult
    data class ValidationError(val message: String) : FinancialReminderActionResult
    data object NotFound : FinancialReminderActionResult
}
