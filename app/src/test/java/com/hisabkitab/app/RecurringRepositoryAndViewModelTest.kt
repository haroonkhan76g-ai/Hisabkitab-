package com.hisabkitab.app

import com.hisabkitab.app.data.DefaultCategories
import com.hisabkitab.app.models.NotificationDeliveryStatus
import com.hisabkitab.app.models.RecurringCustomUnit
import com.hisabkitab.app.models.RecurringExecutionStatus
import com.hisabkitab.app.models.RecurringFrequency
import com.hisabkitab.app.models.RecurringRecordingMethod
import com.hisabkitab.app.models.RecurringStatus
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.models.WalletIcon
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.repositories.RecurringActionResult
import com.hisabkitab.app.repositories.RecurringIncomeAllocationHook
import com.hisabkitab.app.repositories.RecurringRepository
import com.hisabkitab.app.repositories.RecurringSaveResult
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.repositories.TransactionRepository
import com.hisabkitab.app.settings.SettingsPreferencesSource
import com.hisabkitab.app.settings.ThemePreference
import com.hisabkitab.app.settings.UserPreferences
import com.hisabkitab.app.utilities.RecurringReminderDispatcher
import com.hisabkitab.app.utilities.RecurringReminderPayload
import com.hisabkitab.app.viewmodels.AddEditRecurringViewModel
import com.hisabkitab.app.viewmodels.RecurringSectionTab
import com.hisabkitab.app.viewmodels.RecurringStatusFilter
import com.hisabkitab.app.viewmodels.RecurringTransactionsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Calendar

@OptIn(ExperimentalCoroutinesApi::class)
class RecurringRepositoryAndViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeSettingsPrefs : SettingsPreferencesSource {
        private val flow = MutableStateFlow(UserPreferences(hasCompletedOnboarding = true))
        override val userPreferences: Flow<UserPreferences> = flow
        override suspend fun setOnboardingCompleted(completed: Boolean) {
            flow.value = flow.value.copy(hasCompletedOnboarding = completed)
        }
        override suspend fun setThemePreference(themePreference: ThemePreference) {
            flow.value = flow.value.copy(themePreference = themePreference)
        }
        override suspend fun setCurrencyCode(currencyCode: String) {
            flow.value = flow.value.copy(currencyCode = currencyCode)
        }
        override suspend fun setBiometricLockEnabled(enabled: Boolean) {
            flow.value = flow.value.copy(biometricLockEnabled = enabled)
        }
        override suspend fun setFinancialYearStartMonth(month: Int) {
            flow.value = flow.value.copy(financialYearStartMonth = month)
        }
    }

    private class RecordingDispatcher(
        var deliveryStatus: NotificationDeliveryStatus = NotificationDeliveryStatus.POSTED
    ) : RecurringReminderDispatcher {
        val dispatched = mutableListOf<RecurringReminderPayload>()
        override fun dispatchReminder(payload: RecurringReminderPayload): NotificationDeliveryStatus {
            dispatched.add(payload)
            return deliveryStatus
        }

        override fun hasSystemPermission(): Boolean =
            deliveryStatus != NotificationDeliveryStatus.SKIPPED_NO_PERMISSION
    }

    private fun dateTimeMillis(year: Int, monthOneBased: Int, day: Int, hour: Int = 10, minute: Int = 0): Long {
        return Calendar.getInstance().apply {
            clear()
            set(year, monthOneBased - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    private data class Harness(
        val walletDao: FakeWalletDao,
        val txDao: FakeTransactionDao,
        val recurringDao: FakeRecurringDao,
        val dispatcher: RecordingDispatcher,
        val repo: RecurringRepository,
        val settingsRepo: SettingsRepository,
        val incomeHookCalls: MutableList<Long>,
        var currentTimeMillis: Long
    )

    private fun createHarness(initialClockMillis: Long): Harness {
        val salaryCategory = DefaultCategories.predefined.first { it.type == TransactionType.INCOME }
        val expenseCategory = DefaultCategories.predefined.first { it.type == TransactionType.EXPENSE }
        val walletDao = FakeWalletDao(
            listOf(
                WalletEntity(
                    id = 1L,
                    name = "HBL Salary Account",
                    walletType = WalletType.BANK_ACCOUNT,
                    openingBalanceMinor = 50_000_00L,
                    balanceMinor = 50_000_00L,
                    icon = WalletIcon.BANK,
                    color = WalletColor.EMERALD,
                    createdAtMillis = initialClockMillis,
                    isActive = true
                ),
                WalletEntity(
                    id = 2L,
                    name = "Old Dormant Wallet",
                    walletType = WalletType.CUSTOM_WALLET,
                    openingBalanceMinor = 1_000_00L,
                    balanceMinor = 1_000_00L,
                    icon = WalletIcon.WALLET,
                    color = WalletColor.SLATE_NAVY,
                    createdAtMillis = initialClockMillis,
                    isActive = false
                )
            )
        )
        val categoryDao = FakeCategoryDao(listOf(salaryCategory, expenseCategory))
        val txDao = FakeTransactionDao()
        val recurringDao = FakeRecurringDao()
        val dispatcher = RecordingDispatcher()
        val txRepo = TransactionRepository(
            transactionDao = txDao,
            walletDao = walletDao,
            categoryDao = categoryDao,
            transactionRunner = FakeTransactionRunner()
        )
        val incomeHookCalls = mutableListOf<Long>()
        var clockValue = initialClockMillis
        lateinit var harness: Harness
        val repo = RecurringRepository(
            recurringDao = recurringDao,
            transactionRepository = txRepo,
            walletDao = walletDao,
            categoryDao = categoryDao,
            reminderDispatcher = dispatcher,
            incomeAllocationHook = object : RecurringIncomeAllocationHook {
                override suspend fun evaluateIncomeOnAutoRecord(transactionId: Long) {
                    incomeHookCalls.add(transactionId)
                }
            },
            clock = { harness.currentTimeMillis }
        )
        harness = Harness(
            walletDao = walletDao,
            txDao = txDao,
            recurringDao = recurringDao,
            dispatcher = dispatcher,
            repo = repo,
            settingsRepo = SettingsRepository(FakeSettingsPrefs()),
            incomeHookCalls = incomeHookCalls,
            currentTimeMillis = clockValue
        )
        return harness
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `input validation rejects invalid recurring schedules cleanly`() = runTest {
        val now = dateTimeMillis(2025, 6, 10, 12, 0)
        val h = createHarness(now)
        val expCat = DefaultCategories.predefined.first { it.type == TransactionType.EXPENSE }
        val incCat = DefaultCategories.predefined.first { it.type == TransactionType.INCOME }

        assertTrue(
            h.repo.createRecurringTransaction(
                title = "   ",
                type = TransactionType.EXPENSE,
                amountRupees = 500L,
                walletId = 1L,
                categoryId = expCat.id,
                description = null,
                frequency = RecurringFrequency.MONTHLY,
                startDateMillis = now,
                recordingMethod = RecurringRecordingMethod.AUTOMATIC
            ) is RecurringSaveResult.ValidationError
        )
        assertTrue(
            h.repo.createRecurringTransaction(
                title = "Rent",
                type = TransactionType.EXPENSE,
                amountRupees = 0L,
                walletId = 1L,
                categoryId = expCat.id,
                description = null,
                frequency = RecurringFrequency.MONTHLY,
                startDateMillis = now,
                recordingMethod = RecurringRecordingMethod.AUTOMATIC
            ) is RecurringSaveResult.ValidationError
        )
        // Inactive wallet rejected
        assertTrue(
            h.repo.createRecurringTransaction(
                title = "Rent",
                type = TransactionType.EXPENSE,
                amountRupees = 5_000L,
                walletId = 2L,
                categoryId = expCat.id,
                description = null,
                frequency = RecurringFrequency.MONTHLY,
                startDateMillis = now,
                recordingMethod = RecurringRecordingMethod.AUTOMATIC
            ) is RecurringSaveResult.ValidationError
        )
        // Category/type mismatch rejected
        assertTrue(
            h.repo.createRecurringTransaction(
                title = "Salary",
                type = TransactionType.INCOME,
                amountRupees = 50_000L,
                walletId = 1L,
                categoryId = expCat.id,
                description = null,
                frequency = RecurringFrequency.MONTHLY,
                startDateMillis = now,
                recordingMethod = RecurringRecordingMethod.AUTOMATIC
            ) is RecurringSaveResult.ValidationError
        )
        // Weekly without weekdays rejected
        assertTrue(
            h.repo.createRecurringTransaction(
                title = "Side Gig",
                type = TransactionType.INCOME,
                amountRupees = 5_000L,
                walletId = 1L,
                categoryId = incCat.id,
                description = null,
                frequency = RecurringFrequency.WEEKLY,
                weekdaysCsv = "",
                startDateMillis = now,
                recordingMethod = RecurringRecordingMethod.AUTOMATIC
            ) is RecurringSaveResult.ValidationError
        )
        // End date < start date rejected
        assertTrue(
            h.repo.createRecurringTransaction(
                title = "Salary",
                type = TransactionType.INCOME,
                amountRupees = 50_000L,
                walletId = 1L,
                categoryId = incCat.id,
                description = null,
                frequency = RecurringFrequency.MONTHLY,
                startDateMillis = now,
                endDateMillis = dateTimeMillis(2025, 6, 1),
                recordingMethod = RecurringRecordingMethod.AUTOMATIC
            ) is RecurringSaveResult.ValidationError
        )
    }

    @Test
    fun `automatic offline catch-up records missed transactions avoids duplicates and triggers income hook`() = runTest {
        val day1 = dateTimeMillis(2025, 7, 1, 10, 0)
        val day4 = dateTimeMillis(2025, 7, 4, 15, 0)
        val h = createHarness(day1)
        val incCat = DefaultCategories.predefined.first { it.type == TransactionType.INCOME }

        val createRes = h.repo.createRecurringTransaction(
            title = "Daily Stipend",
            type = TransactionType.INCOME,
            amountRupees = 1_000L,
            walletId = 1L,
            categoryId = incCat.id,
            description = "Office travel stipend",
            frequency = RecurringFrequency.DAILY,
            startDateMillis = day1,
            endDateMillis = day4,
            recordingMethod = RecurringRecordingMethod.AUTOMATIC,
            reminderEnabled = true,
            reminderHour = 9,
            reminderMinute = 0
        ) as RecurringSaveResult.Success

        // Simulate app closed from July 1 until July 4 (4 days missed/due)
        h.currentTimeMillis = day4
        val firstRun = h.repo.reconcileDueSchedules()
        assertEquals(4, firstRun.autoRecordedCount)
        assertEquals(0, firstRun.failedCount)
        assertEquals(4, h.incomeHookCalls.size)

        // Wallet started at 50,000 + 4 * 1,000 = 54,000
        assertEquals(54_000_00L, h.walletDao.getWalletById(1L)!!.balanceMinor)
        assertEquals(4, h.txDao.getAllActiveTransactionsOnce().size)

        // End date July 4 reached -> schedule automatically marked COMPLETED
        val completed = h.repo.getScheduleById(createRes.recurringId)!!
        assertEquals(RecurringStatus.COMPLETED, completed.status)
        assertNull(completed.nextDueDateMillis)

        // Re-running reconcile must NOT duplicate anything
        val secondRun = h.repo.reconcileDueSchedules()
        assertEquals(0, secondRun.autoRecordedCount)
        assertEquals(4, h.txDao.getAllActiveTransactionsOnce().size)
    }

    @Test
    fun `reminder mode creates overdue or pending items supports confirm skip snooze and blocks duplicates`() = runTest {
        val dueDay = dateTimeMillis(2025, 8, 10, 8, 0)
        val afterDueDay = dateTimeMillis(2025, 8, 12, 11, 0)
        val h = createHarness(dueDay)
        val expCat = DefaultCategories.predefined.first { it.type == TransactionType.EXPENSE }

        val created = h.repo.createRecurringTransaction(
            title = "Electricity Bill",
            type = TransactionType.EXPENSE,
            amountRupees = 8_500L,
            walletId = 1L,
            categoryId = expCat.id,
            description = null,
            frequency = RecurringFrequency.DAILY,
            startDateMillis = dueDay,
            endDateMillis = dateTimeMillis(2025, 8, 12, 0, 0),
            recordingMethod = RecurringRecordingMethod.REMINDER_CONFIRMATION,
            reminderHour = 9,
            reminderMinute = 0
        ) as RecurringSaveResult.Success

        // Reconcile on Aug 12: Aug 10 & Aug 11 are OVERDUE, Aug 12 is PENDING_CONFIRMATION (because now 11:00 >= 09:00)
        h.currentTimeMillis = afterDueDay
        val summary = h.repo.reconcileDueSchedules()
        assertEquals(0, summary.autoRecordedCount)
        assertEquals(3, summary.remindersQueuedCount)
        assertEquals(3, summary.notificationsPostedCount)

        // Wallet balance untouched until confirmed
        assertEquals(50_000_00L, h.walletDao.getWalletById(1L)!!.balanceMinor)
        assertEquals(0, h.txDao.getAllActiveTransactionsOnce().size)

        val execs = h.recurringDao.getAllExecutionsOnce().sortedBy { it.scheduledDateMillis }
        assertEquals(3, execs.size)
        assertEquals(RecurringExecutionStatus.OVERDUE, execs[0].status)
        assertEquals(RecurringExecutionStatus.OVERDUE, execs[1].status)
        assertEquals(RecurringExecutionStatus.PENDING_CONFIRMATION, execs[2].status)

        // Confirm first execution -> deducts 8,500
        val confirmRes = h.repo.confirmExecution(execs[0].id)
        assertTrue(confirmRes is RecurringActionResult.Success)
        assertEquals(41_500_00L, h.walletDao.getWalletById(1L)!!.balanceMinor)
        assertEquals(1, h.txDao.getAllActiveTransactionsOnce().size)

        // Confirming again is blocked
        val duplicateConfirm = h.repo.confirmExecution(execs[0].id)
        assertTrue(duplicateConfirm is RecurringActionResult.ValidationError)

        // Skip second execution -> no balance change
        val skipRes = h.repo.skipExecution(execs[1].id)
        assertTrue(skipRes is RecurringActionResult.Success)
        assertEquals(41_500_00L, h.walletDao.getWalletById(1L)!!.balanceMinor)

        // Snooze third execution for 60 mins -> status SNOOZED, then wakes up after 61 mins
        val snoozeRes = h.repo.snoozeExecution(execs[2].id, snoozeMinutes = 60L)
        assertTrue(snoozeRes is RecurringActionResult.Success)
        val snoozed = h.recurringDao.getExecutionById(execs[2].id)!!
        assertEquals(RecurringExecutionStatus.SNOOZED, snoozed.status)

        // Advance clock 61 minutes -> wake up to PENDING_CONFIRMATION & post new notification
        h.currentTimeMillis = afterDueDay + 61 * 60_000L
        val wakeupSummary = h.repo.reconcileDueSchedules()
        assertEquals(1, wakeupSummary.notificationsPostedCount)
        val woken = h.recurringDao.getExecutionById(execs[2].id)!!
        assertEquals(RecurringExecutionStatus.PENDING_CONFIRMATION, woken.status)
        assertNull(woken.snoozedUntilMillis)

        assertNotNull(h.repo.getScheduleById(created.recurringId))
    }

    @Test
    fun `pause resume switch method update next due and delete preserve recorded transactions`() = runTest {
        val day1 = dateTimeMillis(2025, 9, 1, 10, 0)
        val h = createHarness(day1)
        val expCat = DefaultCategories.predefined.first { it.type == TransactionType.EXPENSE }

        val created = h.repo.createRecurringTransaction(
            title = "Internet Fiber",
            type = TransactionType.EXPENSE,
            amountRupees = 3_200L,
            walletId = 1L,
            categoryId = expCat.id,
            description = "PTCL",
            frequency = RecurringFrequency.MONTHLY,
            dayOfMonth = 1,
            startDateMillis = day1,
            recordingMethod = RecurringRecordingMethod.AUTOMATIC
        ) as RecurringSaveResult.Success

        // Record Sept 1
        h.repo.reconcileDueSchedules()
        assertEquals(1, h.txDao.getAllActiveTransactionsOnce().size)
        assertEquals(dateTimeMillis(2025, 10, 1, 0, 0), h.repo.getScheduleById(created.recurringId)!!.nextDueDateMillis)

        // Pause schedule and jump clock to Dec 10; reconcile should NOT charge Oct/Nov/Dec while paused
        h.repo.pauseSchedule(created.recurringId)
        h.currentTimeMillis = dateTimeMillis(2025, 12, 10, 10, 0)
        val whilePaused = h.repo.reconcileDueSchedules()
        assertEquals(0, whilePaused.autoRecordedCount)

        // Resume on Dec 10 -> next due advances past missed Oct/Nov/Dec 1 to Jan 1 2026
        val resumeRes = h.repo.resumeSchedule(created.recurringId)
        assertTrue(resumeRes is RecurringActionResult.Success)
        val resumed = h.repo.getScheduleById(created.recurringId)!!
        assertEquals(RecurringStatus.ACTIVE, resumed.status)
        assertEquals(dateTimeMillis(2026, 1, 1, 0, 0), resumed.nextDueDateMillis)

        // Switch recording method & manually override next due date
        assertTrue(
            h.repo.updateRecordingMethod(created.recurringId, RecurringRecordingMethod.REMINDER_CONFIRMATION)
                is RecurringActionResult.Success
        )
        val customNext = dateTimeMillis(2026, 1, 5, 0, 0)
        assertTrue(
            h.repo.updateNextDueDate(created.recurringId, customNext)
                is RecurringActionResult.Success
        )
        val updated = h.repo.getScheduleById(created.recurringId)!!
        assertEquals(RecurringRecordingMethod.REMINDER_CONFIRMATION, updated.recordingMethod)
        assertEquals(customNext, updated.nextDueDateMillis)

        // Delete schedule -> past transaction (Sept 1) & execution history snapshot remain intact!
        val deleteRes = h.repo.deleteSchedulePreservingTransactions(created.recurringId)
        assertTrue(deleteRes is RecurringActionResult.Success)
        assertNull(h.repo.getScheduleById(created.recurringId))
        assertEquals(1, h.txDao.getAllActiveTransactionsOnce().size)
        val exec = h.recurringDao.getAllExecutionsOnce().single()
        assertNull(exec.recurringId)
        assertEquals("Internet Fiber", exec.titleSnapshot)
        assertNotNull(exec.transactionId)
    }

    @Test
    fun `notification disabled or missing permission logs honest delivery status`() = runTest {
        val day1 = dateTimeMillis(2025, 10, 1, 12, 0)
        val h = createHarness(day1)
        val expCat = DefaultCategories.predefined.first { it.type == TransactionType.EXPENSE }

        // Missing permission
        h.dispatcher.deliveryStatus = NotificationDeliveryStatus.SKIPPED_NO_PERMISSION
        h.repo.createRecurringTransaction(
            title = "Water Bill",
            type = TransactionType.EXPENSE,
            amountRupees = 900L,
            walletId = 1L,
            categoryId = expCat.id,
            description = null,
            frequency = RecurringFrequency.MONTHLY,
            dayOfMonth = 1,
            startDateMillis = day1,
            recordingMethod = RecurringRecordingMethod.REMINDER_CONFIRMATION
        )
        val res1 = h.repo.reconcileDueSchedules()
        assertEquals(0, res1.notificationsPostedCount)
        assertEquals(NotificationDeliveryStatus.SKIPPED_NO_PERMISSION, h.recurringDao.getAllExecutionsOnce().single().notificationStatus)

        // Global notifications disabled
        h.repo.updateSettings(
            notificationsEnabled = false,
            defaultReminderHour = 9,
            defaultReminderMinute = 0,
            soundEnabled = true,
            preferredLanguage = ReportLanguage.ENGLISH,
            catchUpAllMissed = true
        )
        h.repo.createRecurringTransaction(
            title = "Gas Bill",
            type = TransactionType.EXPENSE,
            amountRupees = 1_500L,
            walletId = 1L,
            categoryId = expCat.id,
            description = null,
            frequency = RecurringFrequency.MONTHLY,
            dayOfMonth = 1,
            startDateMillis = day1,
            recordingMethod = RecurringRecordingMethod.REMINDER_CONFIRMATION
        )
        h.dispatcher.deliveryStatus = NotificationDeliveryStatus.POSTED
        h.repo.reconcileDueSchedules()
        val gasExec = h.recurringDao.getAllExecutionsOnce().first { it.titleSnapshot == "Gas Bill" }
        assertEquals(NotificationDeliveryStatus.SKIPPED_DISABLED, gasExec.notificationStatus)
    }

    @Test
    fun `addEdit and dashboard ViewModels manage state validation and actions`() = runTest {
        val day1 = dateTimeMillis(2025, 11, 5, 10, 0)
        val h = createHarness(day1)

        val editorVm = AddEditRecurringViewModel(
            editingRecurringId = null,
            initialType = TransactionType.EXPENSE,
            recurringRepository = h.repo,
            settingsRepository = h.settingsRepo
        )
        advanceUntilIdle()

        var savedCalled = false
        // Attempt save with empty title -> sets validationError
        editorVm.saveSchedule { savedCalled = true }
        advanceUntilIdle()
        assertNotNull(editorVm.uiState.value.validationError)
        assertEquals(false, savedCalled)

        // Fill valid fields with CUSTOM interval
        editorVm.onTitleChanged("Gym Membership")
        editorVm.onAmountChanged("4500")
        editorVm.onFrequencySelected(RecurringFrequency.CUSTOM)
        editorVm.onCustomIntervalChanged("2")
        editorVm.onCustomUnitSelected(RecurringCustomUnit.WEEKS)
        editorVm.onRecordingMethodSelected(RecurringRecordingMethod.REMINDER_CONFIRMATION)
        editorVm.onReminderTimeChanged(8, 30)
        editorVm.saveSchedule { savedCalled = true }
        advanceUntilIdle()

        assertTrue(savedCalled)
        assertNull(editorVm.uiState.value.validationError)

        val dashboardVm = RecurringTransactionsViewModel(
            recurringRepository = h.repo,
            settingsRepository = h.settingsRepo
        )
        val state = dashboardVm.uiState.first { !it.isLoading }
        assertEquals(1, state.stats.activeCount)
        assertEquals(1, state.stats.pendingRemindersCount)

        dashboardVm.selectTab(RecurringSectionTab.REMINDERS)
        dashboardVm.selectStatusFilter(RecurringStatusFilter.ACTIVE)
        advanceUntilIdle()

        val reminderExecId = state.pendingReminders.single().id
        dashboardVm.confirmReminder(reminderExecId)
        advanceUntilIdle()

        assertEquals(1, h.txDao.getAllActiveTransactionsOnce().size)
        assertEquals(45_500_00L, h.walletDao.getWalletById(1L)!!.balanceMinor)
    }
}
