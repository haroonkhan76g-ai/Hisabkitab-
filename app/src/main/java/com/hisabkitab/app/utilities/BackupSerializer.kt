package com.hisabkitab.app.utilities

import com.hisabkitab.app.models.BackupHistoryEntry
import com.hisabkitab.app.models.BackupManifest
import com.hisabkitab.app.models.BackupSectionMetadata
import com.hisabkitab.app.models.BackupUserSettingsSnapshot
import com.hisabkitab.app.models.BackupVerificationStatus
import com.hisabkitab.app.models.BudgetAlertLogEntity
import com.hisabkitab.app.models.BudgetEntity
import com.hisabkitab.app.models.BudgetExpenseAssignmentEntity
import com.hisabkitab.app.models.BudgetIcon
import com.hisabkitab.app.models.BudgetOverlapMode
import com.hisabkitab.app.models.BudgetPeriodEntity
import com.hisabkitab.app.models.BudgetPeriodType
import com.hisabkitab.app.models.BudgetRolloverMode
import com.hisabkitab.app.models.BudgetSettingsEntity
import com.hisabkitab.app.models.BudgetStatus
import com.hisabkitab.app.models.BudgetType
import com.hisabkitab.app.models.CategoryEntity
import com.hisabkitab.app.models.FinancialReminderRecord
import com.hisabkitab.app.models.FinancialReminderRepeat
import com.hisabkitab.app.models.FinancialReminderStatus
import com.hisabkitab.app.models.GeneratedReportHistoryEntity
import com.hisabkitab.app.models.IncomeSourceEntity
import com.hisabkitab.app.models.NotificationDeliveryStatus
import com.hisabkitab.app.models.NotificationPreferences
import com.hisabkitab.app.models.PocketMoneyAccountEntity
import com.hisabkitab.app.models.PocketMoneyActivityEntity
import com.hisabkitab.app.models.PocketMoneyActivityType
import com.hisabkitab.app.models.PocketMoneyAllocationMode
import com.hisabkitab.app.models.PocketMoneyCalculationMethod
import com.hisabkitab.app.models.PocketMoneySettingsEntity
import com.hisabkitab.app.models.PocketMoneySubWalletEntity
import com.hisabkitab.app.models.PocketMoneySubWalletIcon
import com.hisabkitab.app.models.PocketMoneyTargetScope
import com.hisabkitab.app.models.RecurringCustomUnit
import com.hisabkitab.app.models.RecurringExecutionEntity
import com.hisabkitab.app.models.RecurringExecutionStatus
import com.hisabkitab.app.models.RecurringFrequency
import com.hisabkitab.app.models.RecurringRecordingMethod
import com.hisabkitab.app.models.RecurringSettingsEntity
import com.hisabkitab.app.models.RecurringStatus
import com.hisabkitab.app.models.RecurringTransactionEntity
import com.hisabkitab.app.models.ReportComparisonMode
import com.hisabkitab.app.models.ReportExportFormat
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.ReportPeriodType
import com.hisabkitab.app.models.ReportPreferencesEntity
import com.hisabkitab.app.models.ReportRetentionPolicy
import com.hisabkitab.app.models.ReportScheduleFrequency
import com.hisabkitab.app.models.SavedReportConfigurationEntity
import com.hisabkitab.app.models.SavingsActivityEntity
import com.hisabkitab.app.models.SavingsActivityType
import com.hisabkitab.app.models.SavingsAllocationMode
import com.hisabkitab.app.models.SavingsCalculationMethod
import com.hisabkitab.app.models.SavingsGoalEntity
import com.hisabkitab.app.models.SavingsGoalIcon
import com.hisabkitab.app.models.SavingsGoalStatus
import com.hisabkitab.app.models.SavingsSettingsEntity
import com.hisabkitab.app.models.SavingsTargetScope
import com.hisabkitab.app.models.TransactionEntity
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.models.WalletIcon
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.settings.ThemePreference
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class BackupParseException(message: String, cause: Throwable? = null) : Exception(message, cause)

object BackupSerializer {

    fun encodeManifest(manifest: BackupManifest): String = JSONObject().apply {
        put("appId", manifest.appId)
        put("format", manifest.format)
        put("backupFormatVersion", manifest.backupFormatVersion)
        put("appVersionName", manifest.appVersionName)
        put("appVersionCode", manifest.appVersionCode)
        put("sourceDatabaseVersion", manifest.sourceDatabaseVersion)
        put("createdAtMillis", manifest.createdAtMillis)
        put("encrypted", manifest.encrypted)
        put("securityNote", manifest.securityNote)
        put("hadBiometricPreferenceEnabled", manifest.hadBiometricPreferenceEnabled)
        put("payloadAggregateSha256", manifest.payloadAggregateSha256)
        put("sections", JSONArray().apply {
            manifest.sections.forEach { sec ->
                put(JSONObject().apply {
                    put("path", sec.path)
                    put("recordCount", sec.recordCount)
                    put("sha256", sec.sha256)
                })
            }
        })
    }.toString(2)

    fun decodeManifest(json: String): BackupManifest {
        val obj = parseObject(json, "manifest.json")
        val secArray = obj.reqArray("sections")
        val sections = (0 until secArray.length()).map { idx ->
            val item = secArray.optJSONObject(idx)
                ?: throw BackupParseException("Manifest section[$idx] is not an object.")
            BackupSectionMetadata(
                path = item.reqString("path"),
                recordCount = item.reqInt("recordCount"),
                sha256 = item.reqString("sha256")
            )
        }
        return BackupManifest(
            appId = obj.reqString("appId"),
            format = obj.reqString("format"),
            backupFormatVersion = obj.reqInt("backupFormatVersion"),
            appVersionName = obj.reqString("appVersionName"),
            appVersionCode = obj.reqInt("appVersionCode"),
            sourceDatabaseVersion = obj.reqInt("sourceDatabaseVersion"),
            createdAtMillis = obj.reqLong("createdAtMillis"),
            encrypted = obj.reqBoolean("encrypted"),
            securityNote = obj.optString("securityNote", ""),
            hadBiometricPreferenceEnabled = obj.optBoolean("hadBiometricPreferenceEnabled", false),
            payloadAggregateSha256 = obj.reqString("payloadAggregateSha256"),
            sections = sections
        )
    }

    fun encodeUserSettings(settings: BackupUserSettingsSnapshot): String = JSONObject().apply {
        put("hasCompletedOnboarding", settings.hasCompletedOnboarding)
        put("themePreference", settings.themePreference.name)
        put("currencyCode", settings.currencyCode)
        put("financialYearStartMonth", settings.financialYearStartMonth)
        put("biometricPreferenceExcluded", settings.biometricPreferenceExcluded)
        put("dateFormatPreference", settings.dateFormatPreference.name)
        put("appearanceMode", settings.appearanceMode.name)
        put("textSizePreference", settings.textSizePreference.name)
        put("interfaceDensity", settings.interfaceDensity.name)
        put("reducedAnimations", settings.reducedAnimations)
    }.toString()

    fun decodeUserSettings(json: String): BackupUserSettingsSnapshot {
        val obj = parseObject(json, "settings.json")
        return BackupUserSettingsSnapshot(
            hasCompletedOnboarding = obj.reqBoolean("hasCompletedOnboarding"),
            themePreference = obj.reqEnum<ThemePreference>("themePreference"),
            currencyCode = obj.reqString("currencyCode"),
            financialYearStartMonth = obj.reqInt("financialYearStartMonth"),
            biometricPreferenceExcluded = obj.optBoolean("biometricPreferenceExcluded", true),
            dateFormatPreference = com.hisabkitab.app.settings.DateFormatPreference.fromName(
                obj.optString("dateFormatPreference", com.hisabkitab.app.settings.DateFormatPreference.DD_MMM_YYYY.name)
            ),
            appearanceMode = com.hisabkitab.app.settings.AppearanceMode.fromName(
                obj.optString("appearanceMode", com.hisabkitab.app.settings.AppearanceMode.SYSTEM.name)
            ),
            textSizePreference = com.hisabkitab.app.settings.TextSizePreference.fromName(
                obj.optString("textSizePreference", com.hisabkitab.app.settings.TextSizePreference.DEFAULT.name)
            ),
            interfaceDensity = com.hisabkitab.app.settings.InterfaceDensityPreference.fromName(
                obj.optString("interfaceDensity", com.hisabkitab.app.settings.InterfaceDensityPreference.COMFORTABLE.name)
            ),
            reducedAnimations = obj.optBoolean("reducedAnimations", false)
        )
    }

    fun encodeWallets(list: List<WalletEntity>): String = encodeList(list) { w ->
        JSONObject().apply {
            put("id", w.id)
            put("name", w.name)
            put("walletType", w.walletType.name)
            put("openingBalanceMinor", w.openingBalanceMinor)
            put("balanceMinor", w.balanceMinor)
            put("icon", w.icon.name)
            put("color", w.color.name)
            put("createdAtMillis", w.createdAtMillis)
            put("isActive", w.isActive)
        }
    }

    fun decodeWallets(json: String): List<WalletEntity> = decodeList(json, "wallets") { obj ->
        WalletEntity(
            id = obj.reqLong("id"),
            name = obj.reqString("name"),
            walletType = obj.reqEnum("walletType"),
            openingBalanceMinor = obj.reqLong("openingBalanceMinor"),
            balanceMinor = obj.reqLong("balanceMinor"),
            icon = obj.reqEnum("icon"),
            color = obj.reqEnum("color"),
            createdAtMillis = obj.reqLong("createdAtMillis"),
            isActive = obj.reqBoolean("isActive")
        )
    }

    fun encodeCategories(list: List<CategoryEntity>): String = encodeList(list) { c ->
        JSONObject().apply {
            put("id", c.id)
            put("name", c.name)
            put("type", c.type.name)
            put("iconKey", c.iconKey)
            put("color", c.color.name)
            put("isDefault", c.isDefault)
            put("isPredefined", c.isPredefined)
            put("isActive", c.isActive)
            put("createdAtMillis", c.createdAtMillis)
            put("updatedAtMillis", c.updatedAtMillis)
        }
    }

    fun decodeCategories(json: String): List<CategoryEntity> = decodeList(json, "categories") { obj ->
        CategoryEntity(
            id = obj.reqLong("id"),
            name = obj.reqString("name"),
            type = obj.reqEnum("type"),
            iconKey = obj.reqString("iconKey"),
            color = obj.reqEnum("color"),
            isDefault = obj.reqBoolean("isDefault"),
            isPredefined = obj.reqBoolean("isPredefined"),
            isActive = obj.reqBoolean("isActive"),
            createdAtMillis = obj.reqLong("createdAtMillis"),
            updatedAtMillis = obj.reqLong("updatedAtMillis")
        )
    }

    fun encodeIncomeSources(list: List<IncomeSourceEntity>): String = encodeList(list) { s ->
        JSONObject().apply {
            put("id", s.id)
            put("name", s.name)
            put("iconKey", s.iconKey)
            put("color", s.color.name)
            putNullable("description", s.description)
            put("isDefault", s.isDefault)
            put("isPredefined", s.isPredefined)
            put("isActive", s.isActive)
            put("createdAtMillis", s.createdAtMillis)
            put("updatedAtMillis", s.updatedAtMillis)
        }
    }

    fun decodeIncomeSources(json: String): List<IncomeSourceEntity> = decodeList(json, "income_sources") { obj ->
        IncomeSourceEntity(
            id = obj.reqLong("id"),
            name = obj.reqString("name"),
            iconKey = obj.reqString("iconKey"),
            color = obj.reqEnum("color"),
            description = obj.optNullableString("description"),
            isDefault = obj.reqBoolean("isDefault"),
            isPredefined = obj.reqBoolean("isPredefined"),
            isActive = obj.reqBoolean("isActive"),
            createdAtMillis = obj.reqLong("createdAtMillis"),
            updatedAtMillis = obj.reqLong("updatedAtMillis")
        )
    }

    fun encodeTransactions(list: List<TransactionEntity>): String = encodeList(list) { t ->
        JSONObject().apply {
            put("id", t.id)
            put("type", t.type.name)
            put("amountRupees", t.amountRupees)
            put("walletId", t.walletId)
            putNullable("categoryId", t.categoryId)
            put("categoryName", t.categoryName)
            put("transactionDateMillis", t.transactionDateMillis)
            putNullable("description", t.description)
            put("createdAtMillis", t.createdAtMillis)
            put("updatedAtMillis", t.updatedAtMillis)
            put("isDeleted", t.isDeleted)
            putNullable("deletedAtMillis", t.deletedAtMillis)
            putNullable("incomeSourceId", t.incomeSourceId)
            putNullable("incomeSourceName", t.incomeSourceName)
        }
    }

    fun decodeTransactions(json: String): List<TransactionEntity> = decodeList(json, "transactions") { obj ->
        TransactionEntity(
            id = obj.reqLong("id"),
            type = obj.reqEnum<TransactionType>("type"),
            amountRupees = obj.reqLong("amountRupees"),
            walletId = obj.reqLong("walletId"),
            categoryId = obj.optNullableLong("categoryId"),
            categoryName = obj.reqString("categoryName"),
            transactionDateMillis = obj.reqLong("transactionDateMillis"),
            description = obj.optNullableString("description"),
            createdAtMillis = obj.reqLong("createdAtMillis"),
            updatedAtMillis = obj.reqLong("updatedAtMillis"),
            isDeleted = obj.reqBoolean("isDeleted"),
            deletedAtMillis = obj.optNullableLong("deletedAtMillis"),
            incomeSourceId = obj.optNullableLong("incomeSourceId"),
            incomeSourceName = obj.optNullableString("incomeSourceName")
        )
    }

    fun encodeSavingsGoals(list: List<SavingsGoalEntity>): String = encodeList(list) { g ->
        JSONObject().apply {
            put("id", g.id)
            put("name", g.name)
            put("targetAmountRupees", g.targetAmountRupees)
            put("savedAmountRupees", g.savedAmountRupees)
            putNullable("deadlineMillis", g.deadlineMillis)
            put("icon", g.icon.name)
            put("color", g.color.name)
            put("createdAtMillis", g.createdAtMillis)
            put("updatedAtMillis", g.updatedAtMillis)
            put("status", g.status.name)
            putNullable("description", g.description)
        }
    }

    fun decodeSavingsGoals(json: String): List<SavingsGoalEntity> = decodeList(json, "savings_goals") { obj ->
        SavingsGoalEntity(
            id = obj.reqLong("id"),
            name = obj.reqString("name"),
            targetAmountRupees = obj.reqLong("targetAmountRupees"),
            savedAmountRupees = obj.reqLong("savedAmountRupees"),
            deadlineMillis = obj.optNullableLong("deadlineMillis"),
            icon = obj.reqEnum<SavingsGoalIcon>("icon"),
            color = obj.reqEnum<WalletColor>("color"),
            createdAtMillis = obj.reqLong("createdAtMillis"),
            updatedAtMillis = obj.reqLong("updatedAtMillis"),
            status = obj.reqEnum<SavingsGoalStatus>("status"),
            description = obj.optNullableString("description")
        )
    }

    fun encodeSavingsSettings(settings: SavingsSettingsEntity?): String = encodeSingletonList(settings) { s ->
        JSONObject().apply {
            put("id", s.id)
            put("overallTargetRupees", s.overallTargetRupees)
            put("autoAllocationEnabled", s.autoAllocationEnabled)
            put("allocationMode", s.allocationMode.name)
            put("calculationMethod", s.calculationMethod.name)
            put("fixedAmountRupees", s.fixedAmountRupees)
            put("percentage", s.percentage)
            put("defaultTargetType", s.defaultTargetType.name)
            putNullable("defaultGoalId", s.defaultGoalId)
            put("updatedAtMillis", s.updatedAtMillis)
        }
    }

    fun decodeSavingsSettings(json: String): SavingsSettingsEntity? = decodeSingletonList(json, "savings_settings") { obj ->
        SavingsSettingsEntity(
            id = obj.reqLong("id"),
            overallTargetRupees = obj.reqLong("overallTargetRupees"),
            autoAllocationEnabled = obj.reqBoolean("autoAllocationEnabled"),
            allocationMode = obj.reqEnum<SavingsAllocationMode>("allocationMode"),
            calculationMethod = obj.reqEnum<SavingsCalculationMethod>("calculationMethod"),
            fixedAmountRupees = obj.reqLong("fixedAmountRupees"),
            percentage = obj.reqInt("percentage"),
            defaultTargetType = obj.reqEnum<SavingsTargetScope>("defaultTargetType"),
            defaultGoalId = obj.optNullableLong("defaultGoalId"),
            updatedAtMillis = obj.reqLong("updatedAtMillis")
        )
    }

    fun encodeSavingsActivities(list: List<SavingsActivityEntity>): String = encodeList(list) { a ->
        JSONObject().apply {
            put("id", a.id)
            put("activityType", a.activityType.name)
            put("amountRupees", a.amountRupees)
            putNullable("sourceWalletId", a.sourceWalletId)
            putNullable("destinationWalletId", a.destinationWalletId)
            putNullable("sourceWalletName", a.sourceWalletName)
            putNullable("destinationWalletName", a.destinationWalletName)
            putNullable("goalId", a.goalId)
            putNullable("goalName", a.goalName)
            putNullable("sourceTransactionId", a.sourceTransactionId)
            put("activityDateMillis", a.activityDateMillis)
            putNullable("description", a.description)
            put("createdAtMillis", a.createdAtMillis)
        }
    }

    fun decodeSavingsActivities(json: String): List<SavingsActivityEntity> = decodeList(json, "savings_activities") { obj ->
        SavingsActivityEntity(
            id = obj.reqLong("id"),
            activityType = obj.reqEnum<SavingsActivityType>("activityType"),
            amountRupees = obj.reqLong("amountRupees"),
            sourceWalletId = obj.optNullableLong("sourceWalletId"),
            destinationWalletId = obj.optNullableLong("destinationWalletId"),
            sourceWalletName = obj.optNullableString("sourceWalletName"),
            destinationWalletName = obj.optNullableString("destinationWalletName"),
            goalId = obj.optNullableLong("goalId"),
            goalName = obj.optNullableString("goalName"),
            sourceTransactionId = obj.optNullableLong("sourceTransactionId"),
            activityDateMillis = obj.reqLong("activityDateMillis"),
            description = obj.optNullableString("description"),
            createdAtMillis = obj.reqLong("createdAtMillis")
        )
    }

    fun encodeBudgets(list: List<BudgetEntity>): String = encodeList(list) { b ->
        JSONObject().apply {
            put("id", b.id)
            put("name", b.name)
            put("budgetType", b.budgetType.name)
            put("amountRupees", b.amountRupees)
            put("periodType", b.periodType.name)
            put("startDateMillis", b.startDateMillis)
            putNullable("endDateMillis", b.endDateMillis)
            put("categoryIdsCsv", b.categoryIdsCsv)
            put("excludedWalletIdsCsv", b.excludedWalletIdsCsv)
            put("rolloverMode", b.rolloverMode.name)
            put("overlapMode", b.overlapMode.name)
            put("useFinancialYearForYearly", b.useFinancialYearForYearly)
            put("priorityOrder", b.priorityOrder)
            put("icon", b.icon.name)
            put("color", b.color.name)
            putNullable("description", b.description)
            put("status", b.status.name)
            put("createdAtMillis", b.createdAtMillis)
            put("updatedAtMillis", b.updatedAtMillis)
        }
    }

    fun decodeBudgets(json: String): List<BudgetEntity> = decodeList(json, "budgets") { obj ->
        BudgetEntity(
            id = obj.reqLong("id"),
            name = obj.reqString("name"),
            budgetType = obj.reqEnum<BudgetType>("budgetType"),
            amountRupees = obj.reqLong("amountRupees"),
            periodType = obj.reqEnum<BudgetPeriodType>("periodType"),
            startDateMillis = obj.reqLong("startDateMillis"),
            endDateMillis = obj.optNullableLong("endDateMillis"),
            categoryIdsCsv = obj.reqStringAllowEmpty("categoryIdsCsv"),
            excludedWalletIdsCsv = obj.reqStringAllowEmpty("excludedWalletIdsCsv"),
            rolloverMode = obj.reqEnum<BudgetRolloverMode>("rolloverMode"),
            overlapMode = obj.reqEnum<BudgetOverlapMode>("overlapMode"),
            useFinancialYearForYearly = obj.reqBoolean("useFinancialYearForYearly"),
            priorityOrder = obj.reqInt("priorityOrder"),
            icon = obj.reqEnum<BudgetIcon>("icon"),
            color = obj.reqEnum<WalletColor>("color"),
            description = obj.optNullableString("description"),
            status = obj.reqEnum<BudgetStatus>("status"),
            createdAtMillis = obj.reqLong("createdAtMillis"),
            updatedAtMillis = obj.reqLong("updatedAtMillis")
        )
    }

    fun encodeBudgetPeriods(list: List<BudgetPeriodEntity>): String = encodeList(list) { p ->
        JSONObject().apply {
            put("id", p.id)
            put("budgetId", p.budgetId)
            put("periodKey", p.periodKey)
            put("periodLabel", p.periodLabel)
            put("periodStartMillis", p.periodStartMillis)
            put("periodEndMillis", p.periodEndMillis)
            put("baseBudgetRupees", p.baseBudgetRupees)
            put("carriedForwardRupees", p.carriedForwardRupees)
            put("effectiveBudgetRupees", p.effectiveBudgetRupees)
            putNullable("closedSpentRupees", p.closedSpentRupees)
            put("isClosed", p.isClosed)
            putNullable("closedAtMillis", p.closedAtMillis)
        }
    }

    fun decodeBudgetPeriods(json: String): List<BudgetPeriodEntity> = decodeList(json, "budget_periods") { obj ->
        BudgetPeriodEntity(
            id = obj.reqLong("id"),
            budgetId = obj.reqLong("budgetId"),
            periodKey = obj.reqString("periodKey"),
            periodLabel = obj.reqString("periodLabel"),
            periodStartMillis = obj.reqLong("periodStartMillis"),
            periodEndMillis = obj.reqLong("periodEndMillis"),
            baseBudgetRupees = obj.reqLong("baseBudgetRupees"),
            carriedForwardRupees = obj.reqLong("carriedForwardRupees"),
            effectiveBudgetRupees = obj.reqLong("effectiveBudgetRupees"),
            closedSpentRupees = obj.optNullableLong("closedSpentRupees"),
            isClosed = obj.reqBoolean("isClosed"),
            closedAtMillis = obj.optNullableLong("closedAtMillis")
        )
    }

    fun encodeBudgetSettings(settings: BudgetSettingsEntity?): String = encodeSingletonList(settings) { s ->
        JSONObject().apply {
            put("id", s.id)
            put("defaultRolloverMode", s.defaultRolloverMode.name)
            put("defaultOverlapMode", s.defaultOverlapMode.name)
            put("defaultPeriodType", s.defaultPeriodType.name)
            put("defaultExcludedWalletIdsCsv", s.defaultExcludedWalletIdsCsv)
            put("alertLevelsCsv", s.alertLevelsCsv)
            put("exceededAlertsEnabled", s.exceededAlertsEnabled)
            put("notificationsEnabled", s.notificationsEnabled)
            put("updatedAtMillis", s.updatedAtMillis)
        }
    }

    fun decodeBudgetSettings(json: String): BudgetSettingsEntity? = decodeSingletonList(json, "budget_settings") { obj ->
        BudgetSettingsEntity(
            id = obj.reqLong("id"),
            defaultRolloverMode = obj.reqEnum<BudgetRolloverMode>("defaultRolloverMode"),
            defaultOverlapMode = obj.reqEnum<BudgetOverlapMode>("defaultOverlapMode"),
            defaultPeriodType = obj.reqEnum<BudgetPeriodType>("defaultPeriodType"),
            defaultExcludedWalletIdsCsv = obj.reqStringAllowEmpty("defaultExcludedWalletIdsCsv"),
            alertLevelsCsv = obj.reqStringAllowEmpty("alertLevelsCsv"),
            exceededAlertsEnabled = obj.reqBoolean("exceededAlertsEnabled"),
            notificationsEnabled = obj.reqBoolean("notificationsEnabled"),
            updatedAtMillis = obj.reqLong("updatedAtMillis")
        )
    }

    fun encodeBudgetAlertLogs(list: List<BudgetAlertLogEntity>): String = encodeList(list) { a ->
        JSONObject().apply {
            put("id", a.id)
            put("budgetId", a.budgetId)
            put("budgetName", a.budgetName)
            put("periodKey", a.periodKey)
            put("thresholdPercent", a.thresholdPercent)
            put("spentRupees", a.spentRupees)
            put("effectiveLimitRupees", a.effectiveLimitRupees)
            put("actualPercent", a.actualPercent)
            put("message", a.message)
            put("isRead", a.isRead)
            put("triggeredAtMillis", a.triggeredAtMillis)
        }
    }

    fun decodeBudgetAlertLogs(json: String): List<BudgetAlertLogEntity> = decodeList(json, "budget_alert_logs") { obj ->
        BudgetAlertLogEntity(
            id = obj.reqLong("id"),
            budgetId = obj.reqLong("budgetId"),
            budgetName = obj.reqString("budgetName"),
            periodKey = obj.reqString("periodKey"),
            thresholdPercent = obj.reqInt("thresholdPercent"),
            spentRupees = obj.reqLong("spentRupees"),
            effectiveLimitRupees = obj.reqLong("effectiveLimitRupees"),
            actualPercent = obj.reqInt("actualPercent"),
            message = obj.reqString("message"),
            isRead = obj.reqBoolean("isRead"),
            triggeredAtMillis = obj.reqLong("triggeredAtMillis")
        )
    }

    fun encodeBudgetExpenseAssignments(list: List<BudgetExpenseAssignmentEntity>): String = encodeList(list) { a ->
        JSONObject().apply {
            put("transactionId", a.transactionId)
            put("budgetId", a.budgetId)
            put("assignedAtMillis", a.assignedAtMillis)
        }
    }

    fun decodeBudgetExpenseAssignments(json: String): List<BudgetExpenseAssignmentEntity> =
        decodeList(json, "budget_expense_assignments") { obj ->
            BudgetExpenseAssignmentEntity(
                transactionId = obj.reqLong("transactionId"),
                budgetId = obj.reqLong("budgetId"),
                assignedAtMillis = obj.reqLong("assignedAtMillis")
            )
        }

    fun encodePocketMoneyAccount(account: PocketMoneyAccountEntity?): String = encodeSingletonList(account) { a ->
        JSONObject().apply {
            put("id", a.id)
            put("mainBalanceRupees", a.mainBalanceRupees)
            put("updatedAtMillis", a.updatedAtMillis)
        }
    }

    fun decodePocketMoneyAccount(json: String): PocketMoneyAccountEntity? =
        decodeSingletonList(json, "pocket_money_account") { obj ->
            PocketMoneyAccountEntity(
                id = obj.reqLong("id"),
                mainBalanceRupees = obj.reqLong("mainBalanceRupees"),
                updatedAtMillis = obj.reqLong("updatedAtMillis")
            )
        }

    fun encodePocketMoneySubWallets(list: List<PocketMoneySubWalletEntity>): String = encodeList(list) { sw ->
        JSONObject().apply {
            put("id", sw.id)
            put("name", sw.name)
            put("isDefault", sw.isDefault)
            putNullable("defaultKey", sw.defaultKey)
            put("balanceRupees", sw.balanceRupees)
            put("icon", sw.icon.name)
            put("color", sw.color.name)
            put("isActive", sw.isActive)
            put("sortOrder", sw.sortOrder)
            put("createdAtMillis", sw.createdAtMillis)
            put("updatedAtMillis", sw.updatedAtMillis)
        }
    }

    fun decodePocketMoneySubWallets(json: String): List<PocketMoneySubWalletEntity> =
        decodeList(json, "pocket_money_sub_wallets") { obj ->
            PocketMoneySubWalletEntity(
                id = obj.reqLong("id"),
                name = obj.reqString("name"),
                isDefault = obj.reqBoolean("isDefault"),
                defaultKey = obj.optNullableString("defaultKey"),
                balanceRupees = obj.reqLong("balanceRupees"),
                icon = obj.reqEnum<PocketMoneySubWalletIcon>("icon"),
                color = obj.reqEnum<WalletColor>("color"),
                isActive = obj.reqBoolean("isActive"),
                sortOrder = obj.reqInt("sortOrder"),
                createdAtMillis = obj.reqLong("createdAtMillis"),
                updatedAtMillis = obj.reqLong("updatedAtMillis")
            )
        }

    fun encodePocketMoneySettings(settings: PocketMoneySettingsEntity?): String = encodeSingletonList(settings) { s ->
        JSONObject().apply {
            put("id", s.id)
            put("autoAllocationEnabled", s.autoAllocationEnabled)
            put("allocationMode", s.allocationMode.name)
            put("calculationMethod", s.calculationMethod.name)
            put("fixedAmountRupees", s.fixedAmountRupees)
            put("percentage", s.percentage)
            put("defaultTargetScope", s.defaultTargetScope.name)
            putNullable("defaultSubWalletId", s.defaultSubWalletId)
            put("preferredLanguage", s.preferredLanguage.name)
            put("updatedAtMillis", s.updatedAtMillis)
        }
    }

    fun decodePocketMoneySettings(json: String): PocketMoneySettingsEntity? =
        decodeSingletonList(json, "pocket_money_settings") { obj ->
            PocketMoneySettingsEntity(
                id = obj.reqLong("id"),
                autoAllocationEnabled = obj.reqBoolean("autoAllocationEnabled"),
                allocationMode = obj.reqEnum<PocketMoneyAllocationMode>("allocationMode"),
                calculationMethod = obj.reqEnum<PocketMoneyCalculationMethod>("calculationMethod"),
                fixedAmountRupees = obj.reqLong("fixedAmountRupees"),
                percentage = obj.reqInt("percentage"),
                defaultTargetScope = obj.reqEnum<PocketMoneyTargetScope>("defaultTargetScope"),
                defaultSubWalletId = obj.optNullableLong("defaultSubWalletId"),
                preferredLanguage = obj.reqEnum<ReportLanguage>("preferredLanguage"),
                updatedAtMillis = obj.reqLong("updatedAtMillis")
            )
        }

    fun encodePocketMoneyActivities(list: List<PocketMoneyActivityEntity>): String = encodeList(list) { a ->
        JSONObject().apply {
            put("id", a.id)
            put("activityType", a.activityType.name)
            put("amountRupees", a.amountRupees)
            putNullable("sourceWalletId", a.sourceWalletId)
            putNullable("sourceWalletName", a.sourceWalletName)
            putNullable("subWalletId", a.subWalletId)
            putNullable("subWalletName", a.subWalletName)
            putNullable("targetSubWalletId", a.targetSubWalletId)
            putNullable("targetSubWalletName", a.targetSubWalletName)
            putNullable("categoryId", a.categoryId)
            putNullable("categoryName", a.categoryName)
            putNullable("sourceTransactionId", a.sourceTransactionId)
            put("activityDateMillis", a.activityDateMillis)
            putNullable("description", a.description)
            put("createdAtMillis", a.createdAtMillis)
            put("updatedAtMillis", a.updatedAtMillis)
        }
    }

    fun decodePocketMoneyActivities(json: String): List<PocketMoneyActivityEntity> =
        decodeList(json, "pocket_money_activities") { obj ->
            PocketMoneyActivityEntity(
                id = obj.reqLong("id"),
                activityType = obj.reqEnum<PocketMoneyActivityType>("activityType"),
                amountRupees = obj.reqLong("amountRupees"),
                sourceWalletId = obj.optNullableLong("sourceWalletId"),
                sourceWalletName = obj.optNullableString("sourceWalletName"),
                subWalletId = obj.optNullableLong("subWalletId"),
                subWalletName = obj.optNullableString("subWalletName"),
                targetSubWalletId = obj.optNullableLong("targetSubWalletId"),
                targetSubWalletName = obj.optNullableString("targetSubWalletName"),
                categoryId = obj.optNullableLong("categoryId"),
                categoryName = obj.optNullableString("categoryName"),
                sourceTransactionId = obj.optNullableLong("sourceTransactionId"),
                activityDateMillis = obj.reqLong("activityDateMillis"),
                description = obj.optNullableString("description"),
                createdAtMillis = obj.reqLong("createdAtMillis"),
                updatedAtMillis = obj.reqLong("updatedAtMillis")
            )
        }

    fun encodeRecurringSchedules(list: List<RecurringTransactionEntity>): String = encodeList(list) { r ->
        JSONObject().apply {
            put("id", r.id)
            put("title", r.title)
            put("type", r.type.name)
            put("amountRupees", r.amountRupees)
            putNullable("walletId", r.walletId)
            putNullable("categoryId", r.categoryId)
            put("categoryNameSnapshot", r.categoryNameSnapshot)
            putNullable("incomeSourceId", r.incomeSourceId)
            putNullable("incomeSourceNameSnapshot", r.incomeSourceNameSnapshot)
            putNullable("description", r.description)
            put("frequency", r.frequency.name)
            put("customInterval", r.customInterval)
            put("customUnit", r.customUnit.name)
            put("weekdaysCsv", r.weekdaysCsv)
            put("dayOfMonth", r.dayOfMonth)
            put("monthOfYear", r.monthOfYear)
            put("startDateMillis", r.startDateMillis)
            putNullable("endDateMillis", r.endDateMillis)
            putNullable("nextDueDateMillis", r.nextDueDateMillis)
            put("recordingMethod", r.recordingMethod.name)
            put("reminderEnabled", r.reminderEnabled)
            put("reminderHour", r.reminderHour)
            put("reminderMinute", r.reminderMinute)
            put("soundEnabled", r.soundEnabled)
            put("status", r.status.name)
            putNullable("lastProcessedDueMillis", r.lastProcessedDueMillis)
            put("createdAtMillis", r.createdAtMillis)
            put("updatedAtMillis", r.updatedAtMillis)
        }
    }

    fun decodeRecurringSchedules(json: String): List<RecurringTransactionEntity> =
        decodeList(json, "recurring_transactions") { obj ->
            RecurringTransactionEntity(
                id = obj.reqLong("id"),
                title = obj.reqString("title"),
                type = obj.reqEnum<TransactionType>("type"),
                amountRupees = obj.reqLong("amountRupees"),
                walletId = obj.optNullableLong("walletId"),
                categoryId = obj.optNullableLong("categoryId"),
                categoryNameSnapshot = obj.reqString("categoryNameSnapshot"),
                incomeSourceId = obj.optNullableLong("incomeSourceId"),
                incomeSourceNameSnapshot = obj.optNullableString("incomeSourceNameSnapshot"),
                description = obj.optNullableString("description"),
                frequency = obj.reqEnum<RecurringFrequency>("frequency"),
                customInterval = obj.reqInt("customInterval"),
                customUnit = obj.reqEnum<RecurringCustomUnit>("customUnit"),
                weekdaysCsv = obj.reqStringAllowEmpty("weekdaysCsv"),
                dayOfMonth = obj.reqInt("dayOfMonth"),
                monthOfYear = obj.reqInt("monthOfYear"),
                startDateMillis = obj.reqLong("startDateMillis"),
                endDateMillis = obj.optNullableLong("endDateMillis"),
                nextDueDateMillis = obj.optNullableLong("nextDueDateMillis"),
                recordingMethod = obj.reqEnum<RecurringRecordingMethod>("recordingMethod"),
                reminderEnabled = obj.reqBoolean("reminderEnabled"),
                reminderHour = obj.reqInt("reminderHour"),
                reminderMinute = obj.reqInt("reminderMinute"),
                soundEnabled = obj.reqBoolean("soundEnabled"),
                status = obj.reqEnum<RecurringStatus>("status"),
                lastProcessedDueMillis = obj.optNullableLong("lastProcessedDueMillis"),
                createdAtMillis = obj.reqLong("createdAtMillis"),
                updatedAtMillis = obj.reqLong("updatedAtMillis")
            )
        }

    fun encodeRecurringExecutions(list: List<RecurringExecutionEntity>): String = encodeList(list) { e ->
        JSONObject().apply {
            put("id", e.id)
            putNullable("recurringId", e.recurringId)
            put("scheduledDateMillis", e.scheduledDateMillis)
            put("status", e.status.name)
            put("recordingMethodSnapshot", e.recordingMethodSnapshot.name)
            putNullable("transactionId", e.transactionId)
            put("amountRupeesSnapshot", e.amountRupeesSnapshot)
            put("typeSnapshot", e.typeSnapshot.name)
            put("titleSnapshot", e.titleSnapshot)
            put("walletNameSnapshot", e.walletNameSnapshot)
            put("categoryNameSnapshot", e.categoryNameSnapshot)
            putNullable("notificationPostedAtMillis", e.notificationPostedAtMillis)
            put("notificationStatus", e.notificationStatus.name)
            putNullable("snoozedUntilMillis", e.snoozedUntilMillis)
            putNullable("resolvedAtMillis", e.resolvedAtMillis)
            putNullable("failureReason", e.failureReason)
            put("createdAtMillis", e.createdAtMillis)
            put("updatedAtMillis", e.updatedAtMillis)
        }
    }

    fun decodeRecurringExecutions(json: String): List<RecurringExecutionEntity> =
        decodeList(json, "recurring_executions") { obj ->
            RecurringExecutionEntity(
                id = obj.reqLong("id"),
                recurringId = obj.optNullableLong("recurringId"),
                scheduledDateMillis = obj.reqLong("scheduledDateMillis"),
                status = obj.reqEnum<RecurringExecutionStatus>("status"),
                recordingMethodSnapshot = obj.reqEnum<RecurringRecordingMethod>("recordingMethodSnapshot"),
                transactionId = obj.optNullableLong("transactionId"),
                amountRupeesSnapshot = obj.reqLong("amountRupeesSnapshot"),
                typeSnapshot = obj.reqEnum<TransactionType>("typeSnapshot"),
                titleSnapshot = obj.reqString("titleSnapshot"),
                walletNameSnapshot = obj.reqString("walletNameSnapshot"),
                categoryNameSnapshot = obj.reqString("categoryNameSnapshot"),
                notificationPostedAtMillis = obj.optNullableLong("notificationPostedAtMillis"),
                notificationStatus = obj.reqEnum<NotificationDeliveryStatus>("notificationStatus"),
                snoozedUntilMillis = obj.optNullableLong("snoozedUntilMillis"),
                resolvedAtMillis = obj.optNullableLong("resolvedAtMillis"),
                failureReason = obj.optNullableString("failureReason"),
                createdAtMillis = obj.reqLong("createdAtMillis"),
                updatedAtMillis = obj.reqLong("updatedAtMillis")
            )
        }

    fun encodeRecurringSettings(settings: RecurringSettingsEntity?): String = encodeSingletonList(settings) { s ->
        JSONObject().apply {
            put("id", s.id)
            put("notificationsEnabled", s.notificationsEnabled)
            put("defaultReminderHour", s.defaultReminderHour)
            put("defaultReminderMinute", s.defaultReminderMinute)
            put("soundEnabled", s.soundEnabled)
            put("preferredLanguage", s.preferredLanguage.name)
            put("catchUpAllMissed", s.catchUpAllMissed)
            put("updatedAtMillis", s.updatedAtMillis)
        }
    }

    fun decodeRecurringSettings(json: String): RecurringSettingsEntity? =
        decodeSingletonList(json, "recurring_settings") { obj ->
            RecurringSettingsEntity(
                id = obj.reqLong("id"),
                notificationsEnabled = obj.reqBoolean("notificationsEnabled"),
                defaultReminderHour = obj.reqInt("defaultReminderHour"),
                defaultReminderMinute = obj.reqInt("defaultReminderMinute"),
                soundEnabled = obj.reqBoolean("soundEnabled"),
                preferredLanguage = obj.reqEnum<ReportLanguage>("preferredLanguage"),
                catchUpAllMissed = obj.reqBoolean("catchUpAllMissed"),
                updatedAtMillis = obj.reqLong("updatedAtMillis")
            )
        }

    fun encodeSavedReportConfigurations(list: List<SavedReportConfigurationEntity>): String = encodeList(list) { c ->
        JSONObject().apply {
            put("id", c.id)
            put("name", c.name)
            put("sectionsCsv", c.sectionsCsv)
            put("categoryIdsCsv", c.categoryIdsCsv)
            put("incomeSourceIdsCsv", c.incomeSourceIdsCsv)
            put("walletIdsCsv", c.walletIdsCsv)
            put("periodType", c.periodType.name)
            putNullable("customStartMillis", c.customStartMillis)
            putNullable("customEndMillis", c.customEndMillis)
            put("comparisonMode", c.comparisonMode.name)
            putNullable("customCompareStartMillis", c.customCompareStartMillis)
            putNullable("customCompareEndMillis", c.customCompareEndMillis)
            put("exportFormat", c.exportFormat.name)
            put("reportLanguage", c.reportLanguage.name)
            put("includePersonalDetails", c.includePersonalDetails)
            putNullable("statementTitle", c.statementTitle)
            put("createdAtMillis", c.createdAtMillis)
            put("updatedAtMillis", c.updatedAtMillis)
        }
    }

    fun decodeSavedReportConfigurations(json: String): List<SavedReportConfigurationEntity> =
        decodeList(json, "saved_report_configurations") { obj ->
            SavedReportConfigurationEntity(
                id = obj.reqLong("id"),
                name = obj.reqString("name"),
                sectionsCsv = obj.reqStringAllowEmpty("sectionsCsv"),
                categoryIdsCsv = obj.reqStringAllowEmpty("categoryIdsCsv"),
                incomeSourceIdsCsv = obj.reqStringAllowEmpty("incomeSourceIdsCsv"),
                walletIdsCsv = obj.reqStringAllowEmpty("walletIdsCsv"),
                periodType = obj.reqEnum<ReportPeriodType>("periodType"),
                customStartMillis = obj.optNullableLong("customStartMillis"),
                customEndMillis = obj.optNullableLong("customEndMillis"),
                comparisonMode = obj.reqEnum<ReportComparisonMode>("comparisonMode"),
                customCompareStartMillis = obj.optNullableLong("customCompareStartMillis"),
                customCompareEndMillis = obj.optNullableLong("customCompareEndMillis"),
                exportFormat = obj.reqEnum<ReportExportFormat>("exportFormat"),
                reportLanguage = obj.reqEnum<ReportLanguage>("reportLanguage"),
                includePersonalDetails = obj.reqBoolean("includePersonalDetails"),
                statementTitle = obj.optNullableString("statementTitle"),
                createdAtMillis = obj.reqLong("createdAtMillis"),
                updatedAtMillis = obj.reqLong("updatedAtMillis")
            )
        }

    fun encodeGeneratedReportHistory(list: List<GeneratedReportHistoryEntity>): String = encodeList(list) { h ->
        JSONObject().apply {
            put("id", h.id)
            putNullable("configurationId", h.configurationId)
            put("title", h.title)
            put("reportLanguage", h.reportLanguage.name)
            put("exportFormat", h.exportFormat.name)
            put("sectionsCsv", h.sectionsCsv)
            put("periodLabel", h.periodLabel)
            put("periodKey", h.periodKey)
            put("periodStartMillis", h.periodStartMillis)
            put("periodEndMillis", h.periodEndMillis)
            put("scheduleFrequency", h.scheduleFrequency.name)
            put("isAutoGenerated", h.isAutoGenerated)
            putNullable("filePath", h.filePath)
            put("fileSizeBytes", h.fileSizeBytes)
            put("totalIncomeRupees", h.totalIncomeRupees)
            put("totalExpenseRupees", h.totalExpenseRupees)
            put("netSavingsRupees", h.netSavingsRupees)
            putNullable("healthScore", h.healthScore)
            put("summaryNote", h.summaryNote)
            put("generatedAtMillis", h.generatedAtMillis)
        }
    }

    fun decodeGeneratedReportHistory(json: String): List<GeneratedReportHistoryEntity> =
        decodeList(json, "generated_report_history") { obj ->
            GeneratedReportHistoryEntity(
                id = obj.reqLong("id"),
                configurationId = obj.optNullableLong("configurationId"),
                title = obj.reqString("title"),
                reportLanguage = obj.reqEnum<ReportLanguage>("reportLanguage"),
                exportFormat = obj.reqEnum<ReportExportFormat>("exportFormat"),
                sectionsCsv = obj.reqStringAllowEmpty("sectionsCsv"),
                periodLabel = obj.reqString("periodLabel"),
                periodKey = obj.reqString("periodKey"),
                periodStartMillis = obj.reqLong("periodStartMillis"),
                periodEndMillis = obj.reqLong("periodEndMillis"),
                scheduleFrequency = obj.reqEnum<ReportScheduleFrequency>("scheduleFrequency"),
                isAutoGenerated = obj.reqBoolean("isAutoGenerated"),
                filePath = obj.optNullableString("filePath"),
                fileSizeBytes = obj.reqLong("fileSizeBytes"),
                totalIncomeRupees = obj.reqLong("totalIncomeRupees"),
                totalExpenseRupees = obj.reqLong("totalExpenseRupees"),
                netSavingsRupees = obj.reqLong("netSavingsRupees"),
                healthScore = obj.optNullableInt("healthScore"),
                summaryNote = obj.reqStringAllowEmpty("summaryNote"),
                generatedAtMillis = obj.reqLong("generatedAtMillis")
            )
        }

    fun encodeReportPreferences(prefs: ReportPreferencesEntity?): String = encodeSingletonList(prefs) { p ->
        JSONObject().apply {
            put("id", p.id)
            put("defaultLanguage", p.defaultLanguage.name)
            put("personalName", p.personalName)
            put("defaultStatementTitle", p.defaultStatementTitle)
            putNullable("customLogoUri", p.customLogoUri)
            put("showPersonalDetailsByDefault", p.showPersonalDetailsByDefault)
            put("retentionPolicy", p.retentionPolicy.name)
            put("dailySummaryEnabled", p.dailySummaryEnabled)
            put("dailyHour", p.dailyHour)
            put("dailyMinute", p.dailyMinute)
            put("weeklySummaryEnabled", p.weeklySummaryEnabled)
            put("weeklyDayOfWeek", p.weeklyDayOfWeek)
            put("weeklyHour", p.weeklyHour)
            put("weeklyMinute", p.weeklyMinute)
            put("monthlySummaryEnabled", p.monthlySummaryEnabled)
            put("monthlyDayOfMonth", p.monthlyDayOfMonth)
            put("monthlyHour", p.monthlyHour)
            put("monthlyMinute", p.monthlyMinute)
            put("yearlySummaryEnabled", p.yearlySummaryEnabled)
            put("yearlyHour", p.yearlyHour)
            put("yearlyMinute", p.yearlyMinute)
            putNullable("autoExportFormat", p.autoExportFormat?.name)
            put("updatedAtMillis", p.updatedAtMillis)
        }
    }

    fun decodeReportPreferences(json: String): ReportPreferencesEntity? =
        decodeSingletonList(json, "report_preferences") { obj ->
            ReportPreferencesEntity(
                id = obj.reqLong("id"),
                defaultLanguage = obj.reqEnum<ReportLanguage>("defaultLanguage"),
                personalName = obj.reqStringAllowEmpty("personalName"),
                defaultStatementTitle = obj.reqString("defaultStatementTitle"),
                customLogoUri = obj.optNullableString("customLogoUri"),
                showPersonalDetailsByDefault = obj.reqBoolean("showPersonalDetailsByDefault"),
                retentionPolicy = obj.reqEnum<ReportRetentionPolicy>("retentionPolicy"),
                dailySummaryEnabled = obj.reqBoolean("dailySummaryEnabled"),
                dailyHour = obj.reqInt("dailyHour"),
                dailyMinute = obj.reqInt("dailyMinute"),
                weeklySummaryEnabled = obj.reqBoolean("weeklySummaryEnabled"),
                weeklyDayOfWeek = obj.reqInt("weeklyDayOfWeek"),
                weeklyHour = obj.reqInt("weeklyHour"),
                weeklyMinute = obj.reqInt("weeklyMinute"),
                monthlySummaryEnabled = obj.reqBoolean("monthlySummaryEnabled"),
                monthlyDayOfMonth = obj.reqInt("monthlyDayOfMonth"),
                monthlyHour = obj.reqInt("monthlyHour"),
                monthlyMinute = obj.reqInt("monthlyMinute"),
                yearlySummaryEnabled = obj.reqBoolean("yearlySummaryEnabled"),
                yearlyHour = obj.reqInt("yearlyHour"),
                yearlyMinute = obj.reqInt("yearlyMinute"),
                autoExportFormat = obj.optNullableEnum<ReportExportFormat>("autoExportFormat"),
                updatedAtMillis = obj.reqLong("updatedAtMillis")
            )
        }

    fun encodeFinancialReminders(list: List<FinancialReminderRecord>): String = encodeList(list) { r ->
        JSONObject().apply {
            put("id", r.id)
            put("title", r.title)
            putNullable("description", r.description)
            put("scheduledAtMillis", r.scheduledAtMillis)
            put("repeatFrequency", r.repeatFrequency.name)
            put("status", r.status.name)
            putNullable("snoozedUntilMillis", r.snoozedUntilMillis)
            put("soundEnabled", r.soundEnabled)
            putNullable("lastTriggeredForMillis", r.lastTriggeredForMillis)
            putNullable("lastNotifiedAtMillis", r.lastNotifiedAtMillis)
            put("lastDeliveryStatus", r.lastDeliveryStatus.name)
            put("createdAtMillis", r.createdAtMillis)
            put("updatedAtMillis", r.updatedAtMillis)
        }
    }

    fun decodeFinancialReminders(json: String): List<FinancialReminderRecord> =
        decodeList(json, "financial_reminders") { obj ->
            FinancialReminderRecord(
                id = obj.reqLong("id"),
                title = obj.reqString("title"),
                description = obj.optNullableString("description"),
                scheduledAtMillis = obj.reqLong("scheduledAtMillis"),
                repeatFrequency = obj.reqEnum<FinancialReminderRepeat>("repeatFrequency"),
                status = obj.reqEnum<FinancialReminderStatus>("status"),
                snoozedUntilMillis = obj.optNullableLong("snoozedUntilMillis"),
                soundEnabled = obj.reqBoolean("soundEnabled"),
                lastTriggeredForMillis = obj.optNullableLong("lastTriggeredForMillis"),
                lastNotifiedAtMillis = obj.optNullableLong("lastNotifiedAtMillis"),
                lastDeliveryStatus = obj.reqEnum<NotificationDeliveryStatus>("lastDeliveryStatus"),
                createdAtMillis = obj.reqLong("createdAtMillis"),
                updatedAtMillis = obj.reqLong("updatedAtMillis")
            )
        }

    fun encodeNotificationPreferences(prefs: NotificationPreferences?): String =
        encodeSingletonList(prefs) { p ->
            JSONObject().apply {
                put("allNotificationsEnabled", p.allNotificationsEnabled)
                put("budgetAlertsEnabled", p.budgetAlertsEnabled)
                put("recurringRemindersEnabled", p.recurringRemindersEnabled)
                put("financialRemindersEnabled", p.financialRemindersEnabled)
                put("securityNotificationsEnabled", p.securityNotificationsEnabled)
                put("soundEnabled", p.soundEnabled)
                put("vibrationEnabled", p.vibrationEnabled)
                put("hideSensitiveContent", p.hideSensitiveContent)
                put("catchUpMissedReminders", p.catchUpMissedReminders)
                put("defaultSnoozeMinutes", p.defaultSnoozeMinutes)
                put("defaultReminderHour", p.defaultReminderHour)
                put("defaultReminderMinute", p.defaultReminderMinute)
                put("preferredLanguage", p.preferredLanguage.name)
            }
        }

    fun decodeNotificationPreferences(json: String): NotificationPreferences? =
        decodeSingletonList(json, "notification_preferences") { obj ->
            NotificationPreferences(
                allNotificationsEnabled = obj.reqBoolean("allNotificationsEnabled"),
                budgetAlertsEnabled = obj.reqBoolean("budgetAlertsEnabled"),
                recurringRemindersEnabled = obj.reqBoolean("recurringRemindersEnabled"),
                financialRemindersEnabled = obj.reqBoolean("financialRemindersEnabled"),
                securityNotificationsEnabled = obj.reqBoolean("securityNotificationsEnabled"),
                soundEnabled = obj.reqBoolean("soundEnabled"),
                vibrationEnabled = obj.reqBoolean("vibrationEnabled"),
                hideSensitiveContent = obj.reqBoolean("hideSensitiveContent"),
                catchUpMissedReminders = obj.reqBoolean("catchUpMissedReminders"),
                defaultSnoozeMinutes = obj.reqInt("defaultSnoozeMinutes"),
                defaultReminderHour = obj.reqInt("defaultReminderHour"),
                defaultReminderMinute = obj.reqInt("defaultReminderMinute"),
                preferredLanguage = obj.reqEnum<ReportLanguage>("preferredLanguage")
            )
        }

    fun encodeHistoryEntries(entries: List<BackupHistoryEntry>): String = encodeList(entries) { e ->
        JSONObject().apply {
            put("id", e.id)
            put("fileName", e.fileName)
            put("destinationUri", e.destinationUri)
            put("destinationLabel", e.destinationLabel)
            put("createdAtMillis", e.createdAtMillis)
            put("fileSizeBytes", e.fileSizeBytes)
            put("backupFormatVersion", e.backupFormatVersion)
            put("sourceDatabaseVersion", e.sourceDatabaseVersion)
            put("appVersionName", e.appVersionName)
            put("payloadAggregateSha256", e.payloadAggregateSha256)
            put("totalRecordCount", e.totalRecordCount)
            put("walletCount", e.walletCount)
            put("transactionCount", e.transactionCount)
            put("savingsGoalCount", e.savingsGoalCount)
            put("budgetCount", e.budgetCount)
            put("recurringScheduleCount", e.recurringScheduleCount)
            put("financialReminderCount", e.financialReminderCount)
            put("encrypted", e.encrypted)
            put("verificationStatus", e.verificationStatus.name)
            put("lastVerifiedAtMillis", e.lastVerifiedAtMillis)
            putNullable("statusMessage", e.statusMessage)
        }
    }

    fun decodeHistoryEntries(json: String): List<BackupHistoryEntry> {
        if (json.isBlank()) return emptyList()
        return runCatching {
            decodeList(json, "backup_history") { obj ->
                BackupHistoryEntry(
                    id = obj.reqString("id"),
                    fileName = obj.reqString("fileName"),
                    destinationUri = obj.reqString("destinationUri"),
                    destinationLabel = obj.reqString("destinationLabel"),
                    createdAtMillis = obj.reqLong("createdAtMillis"),
                    fileSizeBytes = obj.reqLong("fileSizeBytes"),
                    backupFormatVersion = obj.reqInt("backupFormatVersion"),
                    sourceDatabaseVersion = obj.reqInt("sourceDatabaseVersion"),
                    appVersionName = obj.reqString("appVersionName"),
                    payloadAggregateSha256 = obj.reqString("payloadAggregateSha256"),
                    totalRecordCount = obj.reqInt("totalRecordCount"),
                    walletCount = obj.reqInt("walletCount"),
                    transactionCount = obj.reqInt("transactionCount"),
                    savingsGoalCount = obj.reqInt("savingsGoalCount"),
                    budgetCount = obj.reqInt("budgetCount"),
                    recurringScheduleCount = obj.reqInt("recurringScheduleCount"),
                    financialReminderCount = obj.optInt("financialReminderCount", 0),
                    encrypted = obj.optBoolean("encrypted", false),
                    verificationStatus = obj.reqEnum<BackupVerificationStatus>("verificationStatus"),
                    lastVerifiedAtMillis = obj.reqLong("lastVerifiedAtMillis"),
                    statusMessage = obj.optNullableString("statusMessage")
                )
            }
        }.getOrDefault(emptyList())
    }

    private inline fun <T> encodeList(list: List<T>, mapper: (T) -> JSONObject): String =
        JSONArray().apply { list.forEach { put(mapper(it)) } }.toString()

    private inline fun <T> encodeSingletonList(item: T?, mapper: (T) -> JSONObject): String =
        JSONArray().apply { if (item != null) put(mapper(item)) }.toString()

    private inline fun <T> decodeList(
        json: String,
        sectionName: String,
        mapper: (JSONObject) -> T
    ): List<T> {
        val array = try {
            JSONArray(json)
        } catch (ex: JSONException) {
            throw BackupParseException("Invalid JSON array in $sectionName", ex)
        }
        return (0 until array.length()).map { idx ->
            val obj = array.optJSONObject(idx)
                ?: throw BackupParseException("Expected JSON object at $sectionName[$idx]")
            mapper(obj)
        }
    }

    private inline fun <T> decodeSingletonList(
        json: String,
        sectionName: String,
        mapper: (JSONObject) -> T
    ): T? {
        val list = decodeList(json, sectionName, mapper)
        if (list.size > 1) {
            throw BackupParseException("Expected at most 1 singleton record in $sectionName, found ${list.size}")
        }
        return list.firstOrNull()
    }

    private fun parseObject(json: String, name: String): JSONObject =
        try {
            JSONObject(json)
        } catch (ex: JSONException) {
            throw BackupParseException("Invalid JSON object in $name", ex)
        }

    private fun JSONObject.putNullable(key: String, value: Any?) {
        if (value == null) put(key, JSONObject.NULL) else put(key, value)
    }

    private fun JSONObject.reqString(key: String): String {
        if (!has(key) || isNull(key)) throw BackupParseException("Missing required string '$key'")
        val value = get(key)
        if (value !is String) throw BackupParseException("Field '$key' must be a string")
        return value
    }

    private fun JSONObject.reqStringAllowEmpty(key: String): String = reqString(key)

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val value = get(key)
        if (value !is String) throw BackupParseException("Field '$key' must be a string or null")
        return value
    }

    private fun JSONObject.reqLong(key: String): Long {
        if (!has(key) || isNull(key)) throw BackupParseException("Missing required integer '$key'")
        val value = get(key)
        if (value !is Number) throw BackupParseException("Field '$key' must be a number")
        return value.toLong()
    }

    private fun JSONObject.optNullableLong(key: String): Long? {
        if (!has(key) || isNull(key)) return null
        val value = get(key)
        if (value !is Number) throw BackupParseException("Field '$key' must be a number or null")
        return value.toLong()
    }

    private fun JSONObject.reqInt(key: String): Int {
        if (!has(key) || isNull(key)) throw BackupParseException("Missing required integer '$key'")
        val value = get(key)
        if (value !is Number) throw BackupParseException("Field '$key' must be a number")
        return value.toInt()
    }

    private fun JSONObject.optNullableInt(key: String): Int? {
        if (!has(key) || isNull(key)) return null
        val value = get(key)
        if (value !is Number) throw BackupParseException("Field '$key' must be a number or null")
        return value.toInt()
    }

    private fun JSONObject.reqBoolean(key: String): Boolean {
        if (!has(key) || isNull(key)) throw BackupParseException("Missing required boolean '$key'")
        val value = get(key)
        if (value !is Boolean) throw BackupParseException("Field '$key' must be a boolean")
        return value
    }

    private fun JSONObject.reqArray(key: String): JSONArray {
        if (!has(key) || isNull(key)) throw BackupParseException("Missing required array '$key'")
        return optJSONArray(key) ?: throw BackupParseException("Field '$key' must be a JSON array")
    }

    private inline fun <reified E : Enum<E>> JSONObject.reqEnum(key: String): E {
        val raw = reqString(key)
        return enumValues<E>().firstOrNull { it.name == raw }
            ?: throw BackupParseException("Unsupported enum value '$raw' for '$key'")
    }

    private inline fun <reified E : Enum<E>> JSONObject.optNullableEnum(key: String): E? {
        val raw = optNullableString(key) ?: return null
        return enumValues<E>().firstOrNull { it.name == raw }
            ?: throw BackupParseException("Unsupported enum value '$raw' for '$key'")
    }
}
