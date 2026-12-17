package com.hisabkitab.app.models

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class RecurringFrequency(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly"),
    CUSTOM("Custom")
}

enum class RecurringCustomUnit(val label: String, val singularLabel: String) {
    DAYS("Days", "Day"),
    WEEKS("Weeks", "Week"),
    MONTHS("Months", "Month"),
    YEARS("Years", "Year")
}

enum class RecurringRecordingMethod(val label: String) {
    AUTOMATIC("Automatic"),
    REMINDER_CONFIRMATION("Reminder & Confirmation")
}

enum class RecurringStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    COMPLETED("Completed")
}

enum class RecurringExecutionStatus(val label: String) {
    AUTO_RECORDED("Auto-Recorded"),
    CONFIRMED_RECORDED("Confirmed"),
    PENDING_CONFIRMATION("Pending Confirmation"),
    OVERDUE("Overdue Reminder"),
    SNOOZED("Snoozed"),
    SKIPPED("Skipped"),
    FAILED("Failed")
}

enum class NotificationDeliveryStatus(val label: String) {
    POSTED("Notification Posted"),
    SKIPPED_DISABLED("Notifications Disabled"),
    SKIPPED_NO_PERMISSION("Permission Required"),
    NOT_APPLICABLE("Silent / None")
}

@Entity(
    tableName = "recurring_transactions",
    foreignKeys = [
        ForeignKey(
            entity = WalletEntity::class,
            parentColumns = ["id"],
            childColumns = ["walletId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = IncomeSourceEntity::class,
            parentColumns = ["id"],
            childColumns = ["incomeSourceId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["walletId"]),
        Index(value = ["categoryId"]),
        Index(value = ["incomeSourceId"]),
        Index(value = ["status"]),
        Index(value = ["nextDueDateMillis"])
    ]
)
data class RecurringTransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val type: TransactionType,
    val amountRupees: Long,
    val walletId: Long?,
    val categoryId: Long?,
    val categoryNameSnapshot: String,
    val incomeSourceId: Long? = null,
    val incomeSourceNameSnapshot: String? = null,
    val description: String? = null,
    val frequency: RecurringFrequency = RecurringFrequency.MONTHLY,
    val customInterval: Int = 1,
    val customUnit: RecurringCustomUnit = RecurringCustomUnit.MONTHS,
    val weekdaysCsv: String = "",
    val dayOfMonth: Int = 1,
    val monthOfYear: Int = 1,
    val startDateMillis: Long,
    val endDateMillis: Long? = null,
    val nextDueDateMillis: Long? = null,
    val recordingMethod: RecurringRecordingMethod = RecurringRecordingMethod.AUTOMATIC,
    val reminderEnabled: Boolean = true,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val soundEnabled: Boolean = true,
    val status: RecurringStatus = RecurringStatus.ACTIVE,
    val lastProcessedDueMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "recurring_executions",
    foreignKeys = [
        ForeignKey(
            entity = RecurringTransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["recurringId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["transactionId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["recurringId", "scheduledDateMillis"], unique = true),
        Index(value = ["recurringId"]),
        Index(value = ["transactionId"]),
        Index(value = ["status"]),
        Index(value = ["scheduledDateMillis"])
    ]
)
data class RecurringExecutionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val recurringId: Long?,
    val scheduledDateMillis: Long,
    val status: RecurringExecutionStatus,
    val recordingMethodSnapshot: RecurringRecordingMethod,
    val transactionId: Long? = null,
    val amountRupeesSnapshot: Long,
    val typeSnapshot: TransactionType,
    val titleSnapshot: String,
    val walletNameSnapshot: String,
    val categoryNameSnapshot: String,
    val notificationPostedAtMillis: Long? = null,
    val notificationStatus: NotificationDeliveryStatus = NotificationDeliveryStatus.NOT_APPLICABLE,
    val snoozedUntilMillis: Long? = null,
    val resolvedAtMillis: Long? = null,
    val failureReason: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "recurring_settings")
data class RecurringSettingsEntity(
    @PrimaryKey
    val id: Long = SINGLETON_ID,
    val notificationsEnabled: Boolean = true,
    val defaultReminderHour: Int = 9,
    val defaultReminderMinute: Int = 0,
    val soundEnabled: Boolean = true,
    val preferredLanguage: ReportLanguage = ReportLanguage.ENGLISH,
    val catchUpAllMissed: Boolean = true,
    val updatedAtMillis: Long = 0L
) {
    companion object {
        const val SINGLETON_ID = 1L
    }
}

data class RecurringScheduleOverview(
    val schedule: RecurringTransactionEntity,
    val walletName: String,
    val walletIcon: WalletIcon?,
    val walletColor: WalletColor?,
    val walletIsActive: Boolean,
    val categoryName: String,
    val categoryIconKey: String,
    val incomeSourceName: String? = null,
    val pendingCount: Int,
    val recordedCount: Int,
    val upcomingDatesMillis: List<Long>
)

data class UpcomingRecurringItem(
    val recurringId: Long,
    val title: String,
    val type: TransactionType,
    val amountRupees: Long,
    val walletName: String,
    val categoryName: String,
    val dueDateMillis: Long,
    val recordingMethod: RecurringRecordingMethod,
    val isPendingAction: Boolean,
    val executionId: Long? = null
)

data class RecurringDashboardStats(
    val activeCount: Int = 0,
    val pausedCount: Int = 0,
    val completedCount: Int = 0,
    val pendingRemindersCount: Int = 0,
    val overdueRemindersCount: Int = 0,
    val monthlyProjectedIncomeRupees: Long = 0L,
    val monthlyProjectedExpenseRupees: Long = 0L
)
