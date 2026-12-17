package com.hisabkitab.app.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hisabkitab.app.models.OnboardingProgressDraft
import com.hisabkitab.app.models.OnboardingStep
import com.hisabkitab.app.models.SavingsAllocationMode
import com.hisabkitab.app.models.SavingsCalculationMethod
import com.hisabkitab.app.models.WalletType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

interface OnboardingProgressSource {
    val draft: Flow<OnboardingProgressDraft>
    suspend fun readDraft(): OnboardingProgressDraft
    suspend fun mutateDraft(transform: (OnboardingProgressDraft) -> OnboardingProgressDraft): OnboardingProgressDraft
    suspend fun clearDraft()
}

private val Context.onboardingDraftDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "hisabkitab_onboarding_draft"
)

class DataStoreOnboardingProgressStore(
    private val context: Context
) : OnboardingProgressSource {

    private object Keys {
        val DRAFT_JSON = stringPreferencesKey("onboarding_progress_draft_json")
    }

    private val mutex = Mutex()

    override val draft: Flow<OnboardingProgressDraft> = context.onboardingDraftDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            OnboardingProgressSerializer.decodeOrDefault(prefs[Keys.DRAFT_JSON])
        }

    override suspend fun readDraft(): OnboardingProgressDraft = mutex.withLock {
        val prefs = context.onboardingDraftDataStore.data.first()
        OnboardingProgressSerializer.decodeOrDefault(prefs[Keys.DRAFT_JSON])
    }

    override suspend fun mutateDraft(
        transform: (OnboardingProgressDraft) -> OnboardingProgressDraft
    ): OnboardingProgressDraft = mutex.withLock {
        var result = OnboardingProgressDraft()
        context.onboardingDraftDataStore.edit { prefs ->
            val current = OnboardingProgressSerializer.decodeOrDefault(prefs[Keys.DRAFT_JSON])
            val updated = transform(current)
            prefs[Keys.DRAFT_JSON] = OnboardingProgressSerializer.encode(updated)
            result = updated
        }
        result
    }

    override suspend fun clearDraft() {
        mutex.withLock {
            context.onboardingDraftDataStore.edit { prefs ->
                prefs.remove(Keys.DRAFT_JSON)
            }
        }
    }
}

class InMemoryOnboardingProgressStore(
    initialDraft: OnboardingProgressDraft = OnboardingProgressDraft()
) : OnboardingProgressSource {
    private val mutex = Mutex()
    private val state = MutableStateFlow(initialDraft)

    override val draft: Flow<OnboardingProgressDraft> = state.asStateFlow()

    override suspend fun readDraft(): OnboardingProgressDraft = mutex.withLock {
        state.value
    }

    override suspend fun mutateDraft(
        transform: (OnboardingProgressDraft) -> OnboardingProgressDraft
    ): OnboardingProgressDraft = mutex.withLock {
        val next = transform(state.value)
        state.value = next
        next
    }

    override suspend fun clearDraft() {
        mutex.withLock {
            state.value = OnboardingProgressDraft()
        }
    }
}

object OnboardingProgressSerializer {
    fun encode(draft: OnboardingProgressDraft): String = JSONObject().apply {
        put("currentStep", draft.currentStep.name)
        put("hasStarted", draft.hasStarted)
        if (draft.createdWalletId != null) put("createdWalletId", draft.createdWalletId)
        put("walletName", draft.walletName)
        put("walletNameUserEdited", draft.walletNameUserEdited)
        put("walletType", draft.walletType.name)
        put("walletOpeningBalanceRupees", draft.walletOpeningBalanceRupees)
        put("walletSkipped", draft.walletSkipped)
        if (draft.createdGoalId != null) put("createdGoalId", draft.createdGoalId)
        put("savingsGoalName", draft.savingsGoalName)
        put("savingsGoalTargetRupees", draft.savingsGoalTargetRupees)
        if (draft.savingsGoalDeadlineMillis != null) {
            put("savingsGoalDeadlineMillis", draft.savingsGoalDeadlineMillis)
        }
        put("savingsAutoAllocationEnabled", draft.savingsAutoAllocationEnabled)
        put("savingsAllocationMode", draft.savingsAllocationMode.name)
        put("savingsCalculationMethod", draft.savingsCalculationMethod.name)
        put("savingsPercentage", draft.savingsPercentage)
        put("savingsFixedRupees", draft.savingsFixedRupees)
        put("savingsConfiguredInOnboarding", draft.savingsConfiguredInOnboarding)
        put("savingsSkipped", draft.savingsSkipped)
        if (draft.createdOverallBudgetId != null) put("createdOverallBudgetId", draft.createdOverallBudgetId)
        if (draft.createdCategoryBudgetId != null) put("createdCategoryBudgetId", draft.createdCategoryBudgetId)
        put("monthlyBudgetAmountRupees", draft.monthlyBudgetAmountRupees)
        put("enableCategoryBudget", draft.enableCategoryBudget)
        put("categoryBudgetName", draft.categoryBudgetName)
        put("categoryBudgetAmountRupees", draft.categoryBudgetAmountRupees)
        put("selectedBudgetCategoryIds", JSONArray().apply {
            draft.selectedBudgetCategoryIds.sorted().forEach { put(it) }
        })
        put("budgetAlertThresholds", JSONArray().apply {
            draft.budgetAlertThresholds.distinct().sorted().forEach { put(it) }
        })
        put("budgetExceededAlertsEnabled", draft.budgetExceededAlertsEnabled)
        put("budgetAlertsCustomizedInOnboarding", draft.budgetAlertsCustomizedInOnboarding)
        put("budgetSkipped", draft.budgetSkipped)
        put("securityConfiguredInOnboarding", draft.securityConfiguredInOnboarding)
        put("securitySkipped", draft.securitySkipped)
        if (draft.selectedDashboardLayoutId != null) {
            put("selectedDashboardLayoutId", draft.selectedDashboardLayoutId)
        }
        put("dashboardSkipped", draft.dashboardSkipped)
    }.toString()

    fun decodeOrDefault(rawJson: String?): OnboardingProgressDraft {
        if (rawJson.isNullOrBlank()) return OnboardingProgressDraft()
        return runCatching {
            val obj = JSONObject(rawJson)
            val step = runCatching {
                OnboardingStep.valueOf(obj.optString("currentStep", OnboardingStep.WELCOME.name))
            }.getOrDefault(OnboardingStep.WELCOME)
            val walletType = runCatching {
                WalletType.valueOf(obj.optString("walletType", WalletType.CASH_IN_HAND.name))
            }.getOrDefault(WalletType.CASH_IN_HAND)
            val allocMode = runCatching {
                SavingsAllocationMode.valueOf(
                    obj.optString("savingsAllocationMode", SavingsAllocationMode.CONFIRMATION.name)
                )
            }.getOrDefault(SavingsAllocationMode.CONFIRMATION)
            val calcMethod = runCatching {
                SavingsCalculationMethod.valueOf(
                    obj.optString("savingsCalculationMethod", SavingsCalculationMethod.PERCENTAGE.name)
                )
            }.getOrDefault(SavingsCalculationMethod.PERCENTAGE)

            val catArr = obj.optJSONArray("selectedBudgetCategoryIds")
            val categoryIds = buildSet {
                if (catArr != null) {
                    for (i in 0 until catArr.length()) {
                        val id = catArr.optLong(i, -1L)
                        if (id > 0L) add(id)
                    }
                }
            }
            val thresholdArr = obj.optJSONArray("budgetAlertThresholds")
            val thresholds = buildList {
                if (thresholdArr != null) {
                    for (i in 0 until thresholdArr.length()) {
                        val pct = thresholdArr.optInt(i, -1)
                        if (pct in 1..500) add(pct)
                    }
                }
            }.distinct().sorted().ifEmpty { listOf(50, 75, 90, 100) }

            OnboardingProgressDraft(
                currentStep = step,
                hasStarted = obj.optBoolean("hasStarted", false),
                createdWalletId = if (obj.has("createdWalletId")) obj.optLong("createdWalletId").takeIf { it > 0L } else null,
                walletName = obj.optString("walletName", ""),
                walletNameUserEdited = obj.optBoolean("walletNameUserEdited", false),
                walletType = walletType,
                walletOpeningBalanceRupees = obj.optString("walletOpeningBalanceRupees", ""),
                walletSkipped = obj.optBoolean("walletSkipped", false),
                createdGoalId = if (obj.has("createdGoalId")) obj.optLong("createdGoalId").takeIf { it > 0L } else null,
                savingsGoalName = obj.optString("savingsGoalName", ""),
                savingsGoalTargetRupees = obj.optString("savingsGoalTargetRupees", ""),
                savingsGoalDeadlineMillis = if (obj.has("savingsGoalDeadlineMillis")) {
                    obj.optLong("savingsGoalDeadlineMillis").takeIf { it > 0L }
                } else null,
                savingsAutoAllocationEnabled = obj.optBoolean("savingsAutoAllocationEnabled", false),
                savingsAllocationMode = allocMode,
                savingsCalculationMethod = calcMethod,
                savingsPercentage = obj.optString("savingsPercentage", "10"),
                savingsFixedRupees = obj.optString("savingsFixedRupees", "5000"),
                savingsConfiguredInOnboarding = obj.optBoolean("savingsConfiguredInOnboarding", false),
                savingsSkipped = obj.optBoolean("savingsSkipped", false),
                createdOverallBudgetId = if (obj.has("createdOverallBudgetId")) {
                    obj.optLong("createdOverallBudgetId").takeIf { it > 0L }
                } else null,
                createdCategoryBudgetId = if (obj.has("createdCategoryBudgetId")) {
                    obj.optLong("createdCategoryBudgetId").takeIf { it > 0L }
                } else null,
                monthlyBudgetAmountRupees = obj.optString("monthlyBudgetAmountRupees", ""),
                enableCategoryBudget = obj.optBoolean("enableCategoryBudget", false),
                categoryBudgetName = obj.optString("categoryBudgetName", ""),
                categoryBudgetAmountRupees = obj.optString("categoryBudgetAmountRupees", ""),
                selectedBudgetCategoryIds = categoryIds,
                budgetAlertThresholds = thresholds,
                budgetExceededAlertsEnabled = obj.optBoolean("budgetExceededAlertsEnabled", true),
                budgetAlertsCustomizedInOnboarding = obj.optBoolean("budgetAlertsCustomizedInOnboarding", false),
                budgetSkipped = obj.optBoolean("budgetSkipped", false),
                securityConfiguredInOnboarding = obj.optBoolean("securityConfiguredInOnboarding", false),
                securitySkipped = obj.optBoolean("securitySkipped", false),
                selectedDashboardLayoutId = obj.optString("selectedDashboardLayoutId", "")
                    .takeIf { it.isNotBlank() },
                dashboardSkipped = obj.optBoolean("dashboardSkipped", false)
            )
        }.getOrDefault(OnboardingProgressDraft())
    }
}
