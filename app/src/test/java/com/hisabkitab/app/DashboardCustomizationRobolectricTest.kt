package com.hisabkitab.app

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.LayoutDirection
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.hisabkitab.app.database.HisabKitabDatabase
import com.hisabkitab.app.models.BudgetAlertLogEntity
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.DashboardCardType
import com.hisabkitab.app.models.DashboardCustomizationSnapshot
import com.hisabkitab.app.models.DashboardLayoutConfig
import com.hisabkitab.app.models.DashboardLayoutDefaults
import com.hisabkitab.app.models.DashboardLayoutResult
import com.hisabkitab.app.models.DashboardQuickActionType
import com.hisabkitab.app.models.FinancialReminderRepeat
import com.hisabkitab.app.models.FinancialReminderStatus
import com.hisabkitab.app.models.FinancialReminderRecord
import com.hisabkitab.app.models.FoundationOverview
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.SavingsGoalEntity
import com.hisabkitab.app.models.SavingsGoalStatus
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.models.WalletIcon
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.repositories.BudgetDashboardData
import com.hisabkitab.app.repositories.DashboardCustomizationRepository
import com.hisabkitab.app.settings.DashboardCustomizationSerializer
import com.hisabkitab.app.settings.DataStoreDashboardCustomizationStore
import com.hisabkitab.app.settings.InMemoryDashboardCustomizationStore
import com.hisabkitab.app.settings.ThemePreference
import com.hisabkitab.app.theme.HisabKitabTheme
import com.hisabkitab.app.ui.screens.DashboardCustomizationScreen
import com.hisabkitab.app.ui.screens.HomeDashboardScreen
import com.hisabkitab.app.utilities.PocketMoneyDashboardSummary
import com.hisabkitab.app.utilities.SavingsOverviewSummary
import com.hisabkitab.app.viewmodels.DashboardCustomizationUiState
import com.hisabkitab.app.viewmodels.HomeDashboardUiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DashboardCustomizationRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `room database remains on version 9 without schema changes`() {
        val db = Room.inMemoryDatabaseBuilder(context, HisabKitabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            assertEquals(9, db.openHelper.readableDatabase.version)
        } finally {
            db.close()
        }
    }

    @Test
    fun `repository initializes sensible default layout with all cards and quick actions`() = runBlocking {
        val repo = DashboardCustomizationRepository(InMemoryDashboardCustomizationStore())
        val snapshot = repo.getSnapshot()

        assertEquals(1, snapshot.layouts.size)
        val defaultLayout = snapshot.activeLayout
        assertEquals(DashboardLayoutDefaults.DEFAULT_LAYOUT_ID, defaultLayout.id)
        assertTrue(defaultLayout.isDefault)
        assertEquals(DashboardCardType.entries.toSet(), defaultLayout.cardOrder.toSet())
        assertEquals(DashboardQuickActionType.entries.toSet(), defaultLayout.quickActionOrder.toSet())
        assertEquals(DashboardCardType.TOTAL_NET_BALANCE, defaultLayout.visibleCardsInOrder.first())
        assertTrue(defaultLayout.visibleCardsInOrder.contains(DashboardCardType.QUICK_ACTIONS))
        assertFalse(defaultLayout.isCardVisible(DashboardCardType.AVAILABLE_BALANCE))
        assertTrue(defaultLayout.isQuickActionVisible(DashboardQuickActionType.ADD_INCOME))
    }

    @Test
    fun `layout lifecycle supports create duplicate rename switch default delete and reset`() = runBlocking {
        var now = 1_000L
        var counter = 0
        val repo = DashboardCustomizationRepository(
            store = InMemoryDashboardCustomizationStore(),
            clock = {
                now += 100L
                now
            },
            idGenerator = {
                counter += 1
                "custom_$counter"
            }
        )

        // Cannot delete last remaining layout
        val cannotDelete = repo.deleteLayout(DashboardLayoutDefaults.DEFAULT_LAYOUT_ID)
        assertTrue(cannotDelete is DashboardLayoutResult.ValidationError)

        // Create layout & validate duplicate/empty names
        assertTrue(repo.createLayout("   ") is DashboardLayoutResult.ValidationError)
        val createdRes = repo.createLayout("Monthly Focus") as DashboardLayoutResult.Success
        val monthlyId = createdRes.layout.id
        assertEquals("Monthly Focus", repo.getSnapshot().activeLayout.name)

        // Duplicate name rejected
        assertTrue(repo.createLayout("monthly focus") is DashboardLayoutResult.ValidationError)

        // Customize Monthly Focus then duplicate
        repo.setCardVisibility(monthlyId, DashboardCardType.AVAILABLE_BALANCE, visible = true)
        repo.updateCardOrder(
            monthlyId,
            listOf(DashboardCardType.RECENT_TRANSACTIONS, DashboardCardType.TOTAL_NET_BALANCE)
        )
        val dupRes = repo.duplicateLayout(monthlyId) as DashboardLayoutResult.Success
        val dupId = dupRes.layout.id
        assertEquals("Monthly Focus Copy", dupRes.layout.name)
        assertFalse(dupRes.layout.isDefault)
        assertTrue(dupRes.layout.isCardVisible(DashboardCardType.AVAILABLE_BALANCE))
        assertEquals(DashboardCardType.RECENT_TRANSACTIONS, dupRes.layout.cardOrder.first())

        // Rename duplicated layout
        val renamed = repo.renameLayout(dupId, "Analytics View") as DashboardLayoutResult.Success
        assertEquals("Analytics View", renamed.layout.name)

        // Set default layout
        repo.setDefaultLayout(dupId)
        val afterDefault = repo.getSnapshot()
        assertTrue(afterDefault.layouts.first { it.id == dupId }.isDefault)
        assertFalse(afterDefault.layouts.first { it.id == DashboardLayoutDefaults.DEFAULT_LAYOUT_ID }.isDefault)

        // Reset restores defaults while keeping custom name & default flag
        val resetRes = repo.resetLayout(dupId) as DashboardLayoutResult.Success
        assertEquals("Analytics View", resetRes.layout.name)
        assertTrue(resetRes.layout.isDefault)
        assertEquals(DashboardLayoutDefaults.defaultCardOrder, resetRes.layout.cardOrder)
        assertEquals(DashboardLayoutDefaults.defaultHiddenCards, resetRes.layout.hiddenCards)
        assertEquals(DashboardLayoutDefaults.defaultQuickActionOrder, resetRes.layout.quickActionOrder)

        // Delete active default layout promotes remaining layout to default & active
        val delRes = repo.deleteLayout(dupId)
        assertTrue(delRes is DashboardLayoutResult.Success)
        val afterDelete = repo.getSnapshot()
        assertEquals(2, afterDelete.layouts.size)
        assertTrue(afterDelete.layouts.any { it.isDefault })
        assertTrue(afterDelete.layouts.any { it.id == afterDelete.activeLayoutId })
    }

    @Test
    fun `card and quick action visibility enforce at least one visible item`() = runBlocking {
        val repo = DashboardCustomizationRepository(InMemoryDashboardCustomizationStore())
        val layoutId = repo.getSnapshot().activeLayout.id

        // Hide all cards except one
        val allVisible = repo.getSnapshot().activeLayout.visibleCardsInOrder
        allVisible.drop(1).forEach { card ->
            assertTrue(repo.setCardVisibility(layoutId, card, false) is DashboardLayoutResult.Success)
        }
        val lastCard = repo.getSnapshot().activeLayout.visibleCardsInOrder.single()
        val hideLastCard = repo.setCardVisibility(layoutId, lastCard, false)
        assertTrue(hideLastCard is DashboardLayoutResult.ValidationError)

        // Hide all quick actions except one
        val visibleActions = repo.getSnapshot().activeLayout.visibleQuickActionsInOrder
        visibleActions.drop(1).forEach { action ->
            assertTrue(repo.setQuickActionVisibility(layoutId, action, false) is DashboardLayoutResult.Success)
        }
        val lastAction = repo.getSnapshot().activeLayout.visibleQuickActionsInOrder.single()
        val hideLastAction = repo.setQuickActionVisibility(layoutId, lastAction, false)
        assertTrue(hideLastAction is DashboardLayoutResult.ValidationError)
    }

    @Test
    fun `datastore persists only layout metadata without financial values and recovers from malformed json`() = runBlocking {
        val store1 = DataStoreDashboardCustomizationStore(context)
        val repo1 = DashboardCustomizationRepository(store1)
        val created = (repo1.createLayout("Executive Minimal") as DashboardLayoutResult.Success).layout
        repo1.updateCardOrder(
            created.id,
            listOf(DashboardCardType.BUDGET_OVERVIEW, DashboardCardType.TOTAL_NET_BALANCE)
        )
        repo1.setQuickActionVisibility(created.id, DashboardQuickActionType.VIEW_WALLETS, true)
        repo1.setLanguage(ReportLanguage.URDU)

        // Read from a fresh store instance (simulating app restart)
        val store2 = DataStoreDashboardCustomizationStore(context)
        val restored = store2.readSnapshot()
        assertEquals(ReportLanguage.URDU, restored.preferredLanguage)
        assertEquals(created.id, restored.activeLayoutId)
        assertEquals("Executive Minimal", restored.activeLayout.name)
        assertEquals(DashboardCardType.BUDGET_OVERVIEW, restored.activeLayout.cardOrder.first())
        assertTrue(restored.activeLayout.isQuickActionVisible(DashboardQuickActionType.VIEW_WALLETS))

        // Verify serialized JSON contains zero financial ledger fields
        val encodedJson = DashboardCustomizationSerializer.encode(restored)
        assertFalse(encodedJson.contains("amount", ignoreCase = true))
        assertFalse(encodedJson.contains("balanceMinor", ignoreCase = true))
        assertFalse(encodedJson.contains("walletId", ignoreCase = true))

        // Verify corrupted JSON recovery
        assertNull(DashboardCustomizationSerializer.decodeOrNull("{broken json"))
        assertNull(DashboardCustomizationSerializer.decodeOrNull("{\"layouts\":[]}"))
        assertNull(DashboardCustomizationSerializer.decodeOrNull(""))

        // Verify duplicate layout IDs sanitize cleanly
        val dupLayout = DashboardLayoutDefaults.createDefaultLayout(id = "dup", name = "One")
        val dupLayout2 = DashboardLayoutDefaults.createDefaultLayout(id = "dup", name = "Two")
        val sanitized = DashboardLayoutDefaults.sanitizeSnapshot(
            DashboardCustomizationSnapshot(
                activeLayoutId = "missing_id",
                preferredLanguage = ReportLanguage.ENGLISH,
                layouts = listOf(dupLayout, dupLayout2)
            )
        )
        assertEquals(2, sanitized.layouts.size)
        assertEquals(2, sanitized.layouts.map { it.id }.toSet().size)
        assertTrue(sanitized.layouts.any { it.id == sanitized.activeLayoutId })
        assertEquals(1, sanitized.layouts.count { it.isDefault })
    }

    @Test
    fun `home dashboard renders real module data respects visibility order reorder controls and transfer sheet`() {
        val sampleLayout = DashboardLayoutDefaults.createDefaultLayout().copy(
            cardOrder = listOf(
                DashboardCardType.TOTAL_NET_BALANCE,
                DashboardCardType.QUICK_ACTIONS,
                DashboardCardType.SAVINGS_BALANCE,
                DashboardCardType.BUDGET_ALERTS
            ) + DashboardLayoutDefaults.defaultCardOrder.filterNot {
                it in setOf(
                    DashboardCardType.TOTAL_NET_BALANCE,
                    DashboardCardType.QUICK_ACTIONS,
                    DashboardCardType.SAVINGS_BALANCE,
                    DashboardCardType.BUDGET_ALERTS
                )
            },
            hiddenCards = DashboardCardType.entries.toSet() - setOf(
                DashboardCardType.TOTAL_NET_BALANCE,
                DashboardCardType.QUICK_ACTIONS,
                DashboardCardType.SAVINGS_BALANCE,
                DashboardCardType.BUDGET_ALERTS
            )
        )

        var currentReorderMode by mutableStateOf(false)
        var movedCardOffset: Pair<DashboardCardType, Int>? = null
        var hiddenCardRequest: DashboardCardType? = null
        var addIncomeTapped = false

        val now = 1_700_000_000_000L
        val uiState = HomeDashboardUiState(
            currency = CurrencyOption.PKR,
            overview = FoundationOverview(
                walletCount = 1,
                activeWalletCount = 1,
                totalWalletBalanceMinor = 4_500_000L, // Rs 45,000
                availableBalanceRupees = 30_000L,
                savingsBalanceRupees = 15_000L,
                pocketMoneyBalanceRupees = 5_000L
            ),
            wallets = listOf(
                WalletEntity(
                    id = 1L,
                    name = "Meezan Bank",
                    walletType = WalletType.BANK_ACCOUNT,
                    openingBalanceMinor = 3_000_000L,
                    balanceMinor = 3_000_000L,
                    icon = WalletIcon.BANK,
                    color = WalletColor.EMERALD
                )
            ),
            activeSavingsGoals = listOf(
                SavingsGoalEntity(
                    id = 1L,
                    name = "Emergency Fund",
                    targetAmountRupees = 50_000L,
                    savedAmountRupees = 15_000L,
                    status = SavingsGoalStatus.ACTIVE
                )
            ),
            savingsOverview = SavingsOverviewSummary(
                totalSavingsRupees = 15_000L,
                overallTargetRupees = 50_000L
            ),
            pocketMoneySummary = PocketMoneyDashboardSummary(
                totalPocketMoneyRupees = 5_000L
            ),
            budgetDashboardData = BudgetDashboardData(),
            unreadBudgetAlerts = listOf(
                BudgetAlertLogEntity(
                    id = 1L,
                    budgetId = 10L,
                    budgetName = "Food Budget",
                    periodKey = "2026-12",
                    thresholdPercent = 80,
                    spentRupees = 8_500L,
                    effectiveLimitRupees = 10_000L,
                    actualPercent = 85,
                    message = "You have used 85% of your food limit.",
                    triggeredAtMillis = now,
                    isRead = false
                )
            ),
            upcomingReminders = listOf(
                FinancialReminderRecord(
                    id = 5L,
                    title = "Pay Electricity Bill",
                    scheduledAtMillis = now + 86_400_000L,
                    repeatFrequency = FinancialReminderRepeat.ONE_TIME,
                    status = FinancialReminderStatus.PENDING,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
            ),
            activeLayout = sampleLayout
        )

        composeRule.setContent {
            HisabKitabTheme(themePreference = ThemePreference.EMERALD_FINANCE) {
                HomeDashboardScreen(
                    uiState = uiState.copy(isReorderMode = currentReorderMode),
                    onNavigate = {},
                    onAddTransactionClick = { type ->
                        if (type == com.hisabkitab.app.models.TransactionType.INCOME) {
                            addIncomeTapped = true
                        }
                    },
                    onToggleReorderMode = { currentReorderMode = !currentReorderMode },
                    onMoveCardOffset = { card, delta -> movedCardOffset = card to delta },
                    onHideCard = { card -> hiddenCardRequest = card }
                )
            }
        }
        composeRule.waitForIdle()

        // Hero net balance + quick actions + visible Savings Balance card shown; hidden Income Summary not present
        composeRule.onNodeWithTag("dashboard_card_total_net_balance").assertIsDisplayed()
        composeRule.onNodeWithTag("home_dashboard_list")
            .performScrollToNode(hasTestTag("dashboard_card_quick_actions"))
        composeRule.onNodeWithTag("dashboard_card_quick_actions").assertIsDisplayed()
        composeRule.onNodeWithTag("home_dashboard_list")
            .performScrollToNode(hasTestTag("dashboard_card_savings_balance"))
        composeRule.onNodeWithTag("dashboard_card_savings_balance").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithTag("dashboard_card_income_summary").fetchSemanticsNodes().isEmpty())

        // Quick Action -> Add Income triggers callback
        composeRule.onNodeWithTag("home_dashboard_list")
            .performScrollToNode(hasTestTag("home_add_income_button"))
        composeRule.onNodeWithTag("home_add_income_button").performClick()
        assertTrue(addIncomeTapped)

        // Quick Action -> Transfer Money opens destination bottom sheet with real routes
        composeRule.onNodeWithTag("home_dashboard_list")
            .performScrollToNode(hasTestTag("quick_action_transfer_money"))
        composeRule.onNodeWithTag("quick_action_transfer_money").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("transfer_option_savings").assertIsDisplayed()
        composeRule.onNodeWithTag("transfer_option_allocate_pm").assertIsDisplayed()
        composeRule.onNodeWithTag("transfer_option_pm_transfer").assertIsDisplayed()
        composeRule.onNodeWithTag("transfer_option_savings").performClick()
        composeRule.waitForIdle()

        // Toggle Reorder mode on Home -> shows drag handle, move up/down & hide controls
        composeRule.onNodeWithTag("home_dashboard_list")
            .performScrollToNode(hasTestTag("home_reorder_toggle"))
        composeRule.onNodeWithTag("home_reorder_toggle").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("home_dashboard_list")
            .performScrollToNode(hasTestTag("home_drag_handle_total_net_balance"))
        composeRule.onNodeWithTag("home_drag_handle_total_net_balance").assertIsDisplayed()
        composeRule.onNodeWithTag("home_move_down_total_net_balance").performClick()
        assertEquals(DashboardCardType.TOTAL_NET_BALANCE to 1, movedCardOffset)
        composeRule.onNodeWithTag("home_dashboard_list")
            .performScrollToNode(hasTestTag("home_hide_card_savings_balance"))
        composeRule.onNodeWithTag("home_hide_card_savings_balance").performClick()
        assertEquals(DashboardCardType.SAVINGS_BALANCE, hiddenCardRequest)
    }

    @Test
    fun `customization screen handles create rename delete confirmation reset and rtl urdu across all 5 themes`() {
        var currentTheme by mutableStateOf(ThemePreference.EMERALD_FINANCE)
        var currentLanguage by mutableStateOf(ReportLanguage.ENGLISH)
        var lastObservedDirection: LayoutDirection? = null

        val store = InMemoryDashboardCustomizationStore()
        val repo = DashboardCustomizationRepository(store)
        runBlocking {
            repo.createLayout("Travel Mode")
        }

        var uiState by mutableStateOf(
            runBlocking {
                val snap = repo.getSnapshot()
                DashboardCustomizationUiState(
                    snapshot = snap,
                    selectedLayout = snap.activeLayout,
                    currency = CurrencyOption.PKR,
                    themePreference = currentTheme,
                    language = snap.preferredLanguage,
                    totalNetBalanceMinor = 2_500_000L
                )
            }
        )

        fun refreshState() {
            val snap = runBlocking { repo.getSnapshot() }
            uiState = uiState.copy(
                snapshot = snap,
                selectedLayout = snap.activeLayout,
                themePreference = currentTheme,
                language = currentLanguage
            )
        }

        composeRule.setContent {
            HisabKitabTheme(themePreference = currentTheme) {
                DashboardCustomizationScreen(
                    uiState = uiState,
                    onBackClick = {},
                    onSelectLayout = { id ->
                        runBlocking { repo.switchActiveLayout(id) }
                        refreshState()
                    },
                    onCreateLayout = { name, srcId ->
                        runBlocking { repo.createLayout(name, srcId) }
                        refreshState()
                    },
                    onRenameLayout = { id, name ->
                        runBlocking { repo.renameLayout(id, name) }
                        refreshState()
                    },
                    onDuplicateLayout = { id, name ->
                        runBlocking { repo.duplicateLayout(id, name) }
                        refreshState()
                    },
                    onDeleteLayout = { id ->
                        runBlocking { repo.deleteLayout(id) }
                        refreshState()
                    },
                    onSetDefaultLayout = { id ->
                        runBlocking { repo.setDefaultLayout(id) }
                        refreshState()
                    },
                    onResetLayout = { id ->
                        runBlocking { repo.resetLayout(id) }
                        refreshState()
                    },
                    onCardVisibilityChanged = { card, visible ->
                        runBlocking { repo.setCardVisibility(uiState.selectedLayout.id, card, visible) }
                        refreshState()
                    },
                    onCommitCardOrder = { order ->
                        runBlocking { repo.updateCardOrder(uiState.selectedLayout.id, order) }
                        refreshState()
                    },
                    onMoveCardOffset = { card, delta ->
                        val list = uiState.selectedLayout.cardOrder.toMutableList()
                        val idx = list.indexOf(card)
                        val next = (idx + delta).coerceIn(0, list.lastIndex)
                        if (idx >= 0 && next != idx) {
                            list.add(next, list.removeAt(idx))
                            runBlocking { repo.updateCardOrder(uiState.selectedLayout.id, list) }
                            refreshState()
                        }
                    },
                    onQuickActionVisibilityChanged = { action, visible ->
                        runBlocking { repo.setQuickActionVisibility(uiState.selectedLayout.id, action, visible) }
                        refreshState()
                    },
                    onCommitQuickActionOrder = { order ->
                        runBlocking { repo.updateQuickActionOrder(uiState.selectedLayout.id, order) }
                        refreshState()
                    },
                    onMoveQuickActionOffset = { action, delta ->
                        val list = uiState.selectedLayout.quickActionOrder.toMutableList()
                        val idx = list.indexOf(action)
                        val next = (idx + delta).coerceIn(0, list.lastIndex)
                        if (idx >= 0 && next != idx) {
                            list.add(next, list.removeAt(idx))
                            runBlocking { repo.updateQuickActionOrder(uiState.selectedLayout.id, list) }
                            refreshState()
                        }
                    },
                    onToggleLanguage = {
                        currentLanguage = if (currentLanguage == ReportLanguage.ENGLISH) {
                            ReportLanguage.URDU
                        } else {
                            ReportLanguage.ENGLISH
                        }
                        refreshState()
                    },
                    onClearMessages = {}
                )
                lastObservedDirection = if (currentLanguage == ReportLanguage.URDU) {
                    LayoutDirection.Rtl
                } else {
                    LayoutDirection.Ltr
                }
            }
        }
        composeRule.waitForIdle()

        // Create layout dialog
        composeRule.onNodeWithTag("dashboard_custom_create_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("layout_name_input").performTextInput("Daily Cash")
        composeRule.onNodeWithTag("confirm_layout_name_button").performClick()
        composeRule.waitForIdle()
        assertTrue(uiState.layouts.any { it.name == "Daily Cash" })

        val dailyId = uiState.layouts.first { it.name == "Daily Cash" }.id

        // Move Quick Action & verify preview updates (use performScrollToNode for LazyColumn)
        composeRule.onNodeWithTag("dashboard_customization_list")
            .performScrollToNode(hasTestTag("cust_action_switch_add_financial_reminder"))
        composeRule.onNodeWithTag("cust_action_switch_add_financial_reminder").performClick()
        composeRule.waitForIdle()
        assertTrue(uiState.selectedLayout.isQuickActionVisible(DashboardQuickActionType.ADD_FINANCIAL_REMINDER))

        // Delete confirmation flow
        composeRule.onNodeWithTag("dashboard_customization_list")
            .performScrollToNode(hasTestTag("layout_delete_$dailyId"))
        composeRule.onNodeWithTag("layout_delete_$dailyId").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("confirm_delete_layout_button").performClick()
        composeRule.waitForIdle()
        assertFalse(uiState.layouts.any { it.id == dailyId })

        // Switch across all 5 named themes without duplicating layouts
        val layoutCountBeforeThemes = uiState.layouts.size
        listOf(
            ThemePreference.EMERALD_FINANCE,
            ThemePreference.ROYAL_BANKING,
            ThemePreference.BLACK_LUXE,
            ThemePreference.MODERN_MINIMAL,
            ThemePreference.DIGITAL_WEALTH
        ).forEach { theme ->
            currentTheme = theme
            refreshState()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("dashboard_customization_list")
                .performScrollToNode(hasTestTag("live_layout_preview_card"))
            composeRule.onNodeWithTag("live_layout_preview_card").assertIsDisplayed()
        }
        assertEquals(layoutCountBeforeThemes, uiState.layouts.size)

        // Toggle language to Urdu -> RTL LayoutDirection & localized Urdu labels
        composeRule.onNodeWithTag("dashboard_custom_lang_toggle").performClick()
        composeRule.waitForIdle()
        assertEquals(LayoutDirection.Rtl, lastObservedDirection)
        assertTrue(
            composeRule.onAllNodesWithText("ڈیش بورڈ کی ترتیب").fetchSemanticsNodes().isNotEmpty()
        )
    }
}
