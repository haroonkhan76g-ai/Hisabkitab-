package com.hisabkitab.app.database

import androidx.room.TypeConverter
import com.hisabkitab.app.models.BudgetIcon
import com.hisabkitab.app.models.BudgetOverlapMode
import com.hisabkitab.app.models.BudgetPeriodType
import com.hisabkitab.app.models.BudgetRolloverMode
import com.hisabkitab.app.models.BudgetStatus
import com.hisabkitab.app.models.BudgetType
import com.hisabkitab.app.models.NotificationDeliveryStatus
import com.hisabkitab.app.models.PocketMoneyActivityType
import com.hisabkitab.app.models.PocketMoneyAllocationMode
import com.hisabkitab.app.models.PocketMoneyCalculationMethod
import com.hisabkitab.app.models.PocketMoneySubWalletIcon
import com.hisabkitab.app.models.PocketMoneyTargetScope
import com.hisabkitab.app.models.RecurringCustomUnit
import com.hisabkitab.app.models.RecurringExecutionStatus
import com.hisabkitab.app.models.RecurringFrequency
import com.hisabkitab.app.models.RecurringRecordingMethod
import com.hisabkitab.app.models.RecurringStatus
import com.hisabkitab.app.models.ReportComparisonMode
import com.hisabkitab.app.models.ReportExportFormat
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.ReportPeriodType
import com.hisabkitab.app.models.ReportRetentionPolicy
import com.hisabkitab.app.models.ReportScheduleFrequency
import com.hisabkitab.app.models.SavingsActivityType
import com.hisabkitab.app.models.SavingsAllocationMode
import com.hisabkitab.app.models.SavingsCalculationMethod
import com.hisabkitab.app.models.SavingsGoalIcon
import com.hisabkitab.app.models.SavingsGoalStatus
import com.hisabkitab.app.models.SavingsTargetScope
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletIcon
import com.hisabkitab.app.models.WalletType

class Converters {
    @TypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType =
        runCatching { TransactionType.valueOf(value) }.getOrDefault(TransactionType.EXPENSE)

    @TypeConverter
    fun fromWalletType(value: WalletType): String = value.name

    @TypeConverter
    fun toWalletType(value: String): WalletType =
        runCatching { WalletType.valueOf(value) }.getOrDefault(WalletType.CUSTOM_WALLET)

    @TypeConverter
    fun fromWalletIcon(value: WalletIcon): String = value.name

    @TypeConverter
    fun toWalletIcon(value: String): WalletIcon =
        runCatching { WalletIcon.valueOf(value) }.getOrDefault(WalletIcon.WALLET)

    @TypeConverter
    fun fromWalletColor(value: WalletColor): String = value.name

    @TypeConverter
    fun toWalletColor(value: String): WalletColor =
        runCatching { WalletColor.valueOf(value) }.getOrDefault(WalletColor.EMERALD)

    @TypeConverter
    fun fromSavingsGoalStatus(value: SavingsGoalStatus): String = value.name

    @TypeConverter
    fun toSavingsGoalStatus(value: String): SavingsGoalStatus =
        runCatching { SavingsGoalStatus.valueOf(value) }.getOrDefault(SavingsGoalStatus.ACTIVE)

    @TypeConverter
    fun fromSavingsGoalIcon(value: SavingsGoalIcon): String = value.name

    @TypeConverter
    fun toSavingsGoalIcon(value: String): SavingsGoalIcon =
        runCatching { SavingsGoalIcon.valueOf(value) }.getOrDefault(SavingsGoalIcon.SAVINGS)

    @TypeConverter
    fun fromSavingsAllocationMode(value: SavingsAllocationMode): String = value.name

    @TypeConverter
    fun toSavingsAllocationMode(value: String): SavingsAllocationMode =
        runCatching { SavingsAllocationMode.valueOf(value) }.getOrDefault(SavingsAllocationMode.CONFIRMATION)

    @TypeConverter
    fun fromSavingsCalculationMethod(value: SavingsCalculationMethod): String = value.name

    @TypeConverter
    fun toSavingsCalculationMethod(value: String): SavingsCalculationMethod =
        runCatching { SavingsCalculationMethod.valueOf(value) }.getOrDefault(SavingsCalculationMethod.PERCENTAGE)

    @TypeConverter
    fun fromSavingsTargetScope(value: SavingsTargetScope): String = value.name

    @TypeConverter
    fun toSavingsTargetScope(value: String): SavingsTargetScope =
        runCatching { SavingsTargetScope.valueOf(value) }.getOrDefault(SavingsTargetScope.GENERAL)

    @TypeConverter
    fun fromSavingsActivityType(value: SavingsActivityType): String = value.name

    @TypeConverter
    fun toSavingsActivityType(value: String): SavingsActivityType =
        runCatching { SavingsActivityType.valueOf(value) }.getOrDefault(SavingsActivityType.MANUAL_CONTRIBUTION)

    @TypeConverter
    fun fromBudgetType(value: BudgetType): String = value.name

    @TypeConverter
    fun toBudgetType(value: String): BudgetType =
        runCatching { BudgetType.valueOf(value) }.getOrDefault(BudgetType.CATEGORY)

    @TypeConverter
    fun fromBudgetPeriodType(value: BudgetPeriodType): String = value.name

    @TypeConverter
    fun toBudgetPeriodType(value: String): BudgetPeriodType =
        runCatching { BudgetPeriodType.valueOf(value) }.getOrDefault(BudgetPeriodType.MONTHLY)

    @TypeConverter
    fun fromBudgetRolloverMode(value: BudgetRolloverMode): String = value.name

    @TypeConverter
    fun toBudgetRolloverMode(value: String): BudgetRolloverMode =
        runCatching { BudgetRolloverMode.valueOf(value) }.getOrDefault(BudgetRolloverMode.RESET)

    @TypeConverter
    fun fromBudgetOverlapMode(value: BudgetOverlapMode): String = value.name

    @TypeConverter
    fun toBudgetOverlapMode(value: String): BudgetOverlapMode =
        runCatching { BudgetOverlapMode.valueOf(value) }.getOrDefault(BudgetOverlapMode.COUNT_EVERY_MATCHING)

    @TypeConverter
    fun fromBudgetStatus(value: BudgetStatus): String = value.name

    @TypeConverter
    fun toBudgetStatus(value: String): BudgetStatus =
        runCatching { BudgetStatus.valueOf(value) }.getOrDefault(BudgetStatus.ACTIVE)

    @TypeConverter
    fun fromBudgetIcon(value: BudgetIcon): String = value.name

    @TypeConverter
    fun toBudgetIcon(value: String): BudgetIcon =
        runCatching { BudgetIcon.valueOf(value) }.getOrDefault(BudgetIcon.PIE_CHART)

    @TypeConverter
    fun fromReportPeriodType(value: ReportPeriodType): String = value.name

    @TypeConverter
    fun toReportPeriodType(value: String): ReportPeriodType =
        runCatching { ReportPeriodType.valueOf(value) }.getOrDefault(ReportPeriodType.MONTHLY)

    @TypeConverter
    fun fromReportComparisonMode(value: ReportComparisonMode): String = value.name

    @TypeConverter
    fun toReportComparisonMode(value: String): ReportComparisonMode =
        runCatching { ReportComparisonMode.valueOf(value) }.getOrDefault(ReportComparisonMode.PREVIOUS_PERIOD)

    @TypeConverter
    fun fromReportExportFormat(value: ReportExportFormat?): String? = value?.name

    @TypeConverter
    fun toReportExportFormat(value: String?): ReportExportFormat? =
        value?.let { raw -> runCatching { ReportExportFormat.valueOf(raw) }.getOrNull() }

    @TypeConverter
    fun fromReportLanguage(value: ReportLanguage): String = value.name

    @TypeConverter
    fun toReportLanguage(value: String): ReportLanguage =
        runCatching { ReportLanguage.valueOf(value) }.getOrDefault(ReportLanguage.ENGLISH)

    @TypeConverter
    fun fromReportScheduleFrequency(value: ReportScheduleFrequency): String = value.name

    @TypeConverter
    fun toReportScheduleFrequency(value: String): ReportScheduleFrequency =
        runCatching { ReportScheduleFrequency.valueOf(value) }.getOrDefault(ReportScheduleFrequency.MANUAL)

    @TypeConverter
    fun fromReportRetentionPolicy(value: ReportRetentionPolicy): String = value.name

    @TypeConverter
    fun toReportRetentionPolicy(value: String): ReportRetentionPolicy =
        runCatching { ReportRetentionPolicy.valueOf(value) }.getOrDefault(ReportRetentionPolicy.ONE_YEAR)

    @TypeConverter
    fun fromPocketMoneySubWalletIcon(value: PocketMoneySubWalletIcon): String = value.name

    @TypeConverter
    fun toPocketMoneySubWalletIcon(value: String): PocketMoneySubWalletIcon =
        runCatching { PocketMoneySubWalletIcon.valueOf(value) }.getOrDefault(PocketMoneySubWalletIcon.WALLET)

    @TypeConverter
    fun fromPocketMoneyActivityType(value: PocketMoneyActivityType): String = value.name

    @TypeConverter
    fun toPocketMoneyActivityType(value: String): PocketMoneyActivityType =
        runCatching { PocketMoneyActivityType.valueOf(value) }.getOrDefault(PocketMoneyActivityType.SPENDING)

    @TypeConverter
    fun fromPocketMoneyAllocationMode(value: PocketMoneyAllocationMode): String = value.name

    @TypeConverter
    fun toPocketMoneyAllocationMode(value: String): PocketMoneyAllocationMode =
        runCatching { PocketMoneyAllocationMode.valueOf(value) }.getOrDefault(PocketMoneyAllocationMode.CONFIRMATION)

    @TypeConverter
    fun fromPocketMoneyCalculationMethod(value: PocketMoneyCalculationMethod): String = value.name

    @TypeConverter
    fun toPocketMoneyCalculationMethod(value: String): PocketMoneyCalculationMethod =
        runCatching { PocketMoneyCalculationMethod.valueOf(value) }.getOrDefault(PocketMoneyCalculationMethod.PERCENTAGE)

    @TypeConverter
    fun fromPocketMoneyTargetScope(value: PocketMoneyTargetScope): String = value.name

    @TypeConverter
    fun toPocketMoneyTargetScope(value: String): PocketMoneyTargetScope =
        runCatching { PocketMoneyTargetScope.valueOf(value) }.getOrDefault(PocketMoneyTargetScope.MAIN)

    @TypeConverter
    fun fromRecurringFrequency(value: RecurringFrequency): String = value.name

    @TypeConverter
    fun toRecurringFrequency(value: String): RecurringFrequency =
        runCatching { RecurringFrequency.valueOf(value) }.getOrDefault(RecurringFrequency.MONTHLY)

    @TypeConverter
    fun fromRecurringCustomUnit(value: RecurringCustomUnit): String = value.name

    @TypeConverter
    fun toRecurringCustomUnit(value: String): RecurringCustomUnit =
        runCatching { RecurringCustomUnit.valueOf(value) }.getOrDefault(RecurringCustomUnit.MONTHS)

    @TypeConverter
    fun fromRecurringRecordingMethod(value: RecurringRecordingMethod): String = value.name

    @TypeConverter
    fun toRecurringRecordingMethod(value: String): RecurringRecordingMethod =
        runCatching { RecurringRecordingMethod.valueOf(value) }
            .getOrDefault(RecurringRecordingMethod.AUTOMATIC)

    @TypeConverter
    fun fromRecurringStatus(value: RecurringStatus): String = value.name

    @TypeConverter
    fun toRecurringStatus(value: String): RecurringStatus =
        runCatching { RecurringStatus.valueOf(value) }.getOrDefault(RecurringStatus.ACTIVE)

    @TypeConverter
    fun fromRecurringExecutionStatus(value: RecurringExecutionStatus): String = value.name

    @TypeConverter
    fun toRecurringExecutionStatus(value: String): RecurringExecutionStatus =
        runCatching { RecurringExecutionStatus.valueOf(value) }
            .getOrDefault(RecurringExecutionStatus.PENDING_CONFIRMATION)

    @TypeConverter
    fun fromNotificationDeliveryStatus(value: NotificationDeliveryStatus): String = value.name

    @TypeConverter
    fun toNotificationDeliveryStatus(value: String): NotificationDeliveryStatus =
        runCatching { NotificationDeliveryStatus.valueOf(value) }
            .getOrDefault(NotificationDeliveryStatus.NOT_APPLICABLE)
}
