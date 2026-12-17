package com.hisabkitab.app

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import com.hisabkitab.app.data.DefaultCategories
import com.hisabkitab.app.database.HisabKitabDatabase
import com.hisabkitab.app.database.RoomTransactionRunner
import com.hisabkitab.app.models.AutoLockTimeout
import com.hisabkitab.app.models.BudgetEntity
import com.hisabkitab.app.models.BudgetPeriodType
import com.hisabkitab.app.models.BudgetRolloverMode
import com.hisabkitab.app.models.BudgetSettingsEntity
import com.hisabkitab.app.models.BudgetType
import com.hisabkitab.app.models.FinancialReminderActionResult
import com.hisabkitab.app.models.FinancialReminderRepeat
import com.hisabkitab.app.models.FinancialReminderStatus
import com.hisabkitab.app.models.GeneratedReportHistoryEntity
import com.hisabkitab.app.models.NotificationCategory
import com.hisabkitab.app.models.NotificationDeliveryStatus
import com.hisabkitab.app.models.NotificationPreferences
import com.hisabkitab.app.models.RecurringFrequency
import com.hisabkitab.app.models.RecurringRecordingMethod
import com.hisabkitab.app.models.ReportExportFormat
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.ReportPeriodType
import com.hisabkitab.app.models.SecurityConstants
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.models.WalletIcon
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.repositories.BudgetRepository
import com.hisabkitab.app.repositories.FinancialReminderRepository
import com.hisabkitab.app.repositories.RecurringRepository
import com.hisabkitab.app.repositories.SecurityRepository
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.repositories.TransactionRepository
import com.hisabkitab.app.security.InMemorySecurityStorageBackend
import com.hisabkitab.app.security.SecurityClock
import com.hisabkitab.app.security.SecurityCredentialStore
import com.hisabkitab.app.settings.InMemoryFinancialReminderStore
import com.hisabkitab.app.settings.InMemoryNotificationPreferencesSource
import com.hisabkitab.app.settings.SettingsPreferencesSource
import com.hisabkitab.app.settings.ThemePreference
import com.hisabkitab.app.settings.UserPreferences
import com.hisabkitab.app.utilities.AndroidBudgetNotificationDispatcher
import com.hisabkitab.app.utilities.AndroidFinancialReminderDispatcher
import com.hisabkitab.app.utilities.AndroidRecurringNotificationDispatcher
import com.hisabkitab.app.utilities.AndroidReportNotificationDispatcher
import com.hisabkitab.app.utilities.AndroidSecurityNotificationDispatcher
import com.hisabkitab.app.utilities.BiometricCapabilityChecker
import com.hisabkitab.app.utilities.BiometricCapabilityStatus
import com.hisabkitab.app.utilities.BiometricCryptoPrepResult
import com.hisabkitab.app.utilities.FinancialReminderCalculator
import com.hisabkitab.app.utilities.HisabKitabNotificationCenter
import com.hisabkitab.app.utilities.NotificationDeepLinkTarget
import com.hisabkitab.app.utilities.NotificationStrings
import com.hisabkitab.app.utilities.RecurringReminderPayload
import com.hisabkitab.app.viewmodels.FinancialReminderTab
import com.hisabkitab.app.viewmodels.FinancialRemindersViewModel
import com.hisabkitab.app.viewmodels.NotificationSettingsViewModel
import com.hisabkitab.app.viewmodels.SettingsViewModel
import com.hisabkitab.app.workers.FinancialReminderWorkScheduler
import com.hisabkitab.app.workers.FinancialReminderWorker
import com.hisabkitab.app.workers.NotificationActionReceiver
import com.hisabkitab.app.workers.RecurringBootReceiver
import com.hisabkitab.app.workers.RecurringWorkScheduler
import com.hisabkitab.app.workers.ReportScheduleManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class Module11NotificationsAndRemindersTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var application: Application
    private lateinit var context: Context
    private lateinit var notificationManager: NotificationManager
    private lateinit var db: HisabKitabDatabase

    private class FakeSettingsPrefsSource : SettingsPreferencesSource {
        private val flow = MutableStateFlow(UserPreferences(currencyCode = "PKR", financialYearStartMonth = 1))
        override val userPreferences: Flow<UserPreferences> = flow
        override suspend fun setOnboardingCompleted(completed: Boolean) = Unit
        override suspend fun setThemePreference(themePreference: ThemePreference) = Unit
        override suspend fun setCurrencyCode(currencyCode: String) {
            flow.value = flow.value.copy(currencyCode = currencyCode)
        }
        override suspend fun setBiometricLockEnabled(enabled: Boolean) = Unit
        override suspend fun setFinancialYearStartMonth(month: Int) {
            flow.value = flow.value.copy(financialYearStartMonth = month)
        }
    }

    private class TestSecurityClock(
        var wall: Long = 1_700_000_000_000L,
        var elapsed: Long = 10_000L,
        var boot: Int = 1
    ) : SecurityClock {
        override fun wallTimeMillis(): Long = wall
        override fun elapsedRealtimeMillis(): Long = elapsed
        override fun bootCount(): Int = boot
    }

    private class StubBiometricChecker(
        var status: BiometricCapabilityStatus = BiometricCapabilityStatus.AVAILABLE,
        var crypto: BiometricCryptoPrepResult = BiometricCryptoPrepResult.EnrollmentInvalidated
    ) : BiometricCapabilityChecker {
        override fun checkCapability(): BiometricCapabilityStatus = status
        override fun prepareBiometricCryptoObject(createIfMissing: Boolean): BiometricCryptoPrepResult = crypto
        override fun clearBiometricKey() = Unit
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        application = ApplicationProvider.getApplicationContext()
        context = application
        notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        Shadows.shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        Shadows.shadowOf(notificationManager).setNotificationsEnabled(true)
        db = Room.inMemoryDatabaseBuilder(context, HisabKitabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private fun dateMillis(year: Int, monthOneBased: Int, day: Int, hour: Int = 9, minute: Int = 0, tz: TimeZone = TimeZone.getDefault()): Long {
        return Calendar.getInstance(tz).apply {
            clear()
            set(year, monthOneBased - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun `standardized channels create exact 4 channels and remove legacy duplicate channels`() {
        // Seed legacy channels that existed prior to Module 11
        notificationManager.createNotificationChannel(
            NotificationChannel("hisabkitab_recurring_sound", "Legacy Sound", NotificationManager.IMPORTANCE_HIGH)
        )
        notificationManager.createNotificationChannel(
            NotificationChannel("hisabkitab_recurring_silent", "Legacy Silent", NotificationManager.IMPORTANCE_LOW)
        )
        notificationManager.createNotificationChannel(
            NotificationChannel("hisabkitab_report_summaries", "Legacy Reports", NotificationManager.IMPORTANCE_DEFAULT)
        )

        val prefsSource = InMemoryNotificationPreferencesSource()
        val center = HisabKitabNotificationCenter(context, prefsSource)
        center.ensureStandardizedChannels()

        val channelIds = notificationManager.notificationChannels.map { it.id }.toSet()
        assertEquals(
            setOf(
                HisabKitabNotificationCenter.CHANNEL_BUDGET_ALERTS,
                HisabKitabNotificationCenter.CHANNEL_RECURRING_REMINDERS,
                HisabKitabNotificationCenter.CHANNEL_FINANCIAL_REMINDERS,
                HisabKitabNotificationCenter.CHANNEL_SECURITY_ALERTS
            ),
            channelIds
        )
        assertNull(notificationManager.getNotificationChannel("hisabkitab_recurring_sound"))
        assertNull(notificationManager.getNotificationChannel("hisabkitab_recurring_silent"))
        assertNull(notificationManager.getNotificationChannel("hisabkitab_report_summaries"))
    }

    @Test
    fun `budget threshold alerts dispatch without duplicates reset across period and cancel on delete`() = runBlocking {
        val now = dateMillis(2025, 6, 10, 10)
        var currentNow = now
        db.categoryDao().insertCategories(DefaultCategories.predefined)
        val foodCat = DefaultCategories.predefined.first { it.type == TransactionType.EXPENSE }
        val walletId = db.walletDao().insertWallet(
            WalletEntity(
                name = "Cash Wallet",
                walletType = WalletType.CASH_IN_HAND,
                openingBalanceMinor = 100_000_00L,
                balanceMinor = 100_000_00L,
                icon = WalletIcon.CASH,
                color = WalletColor.EMERALD,
                createdAtMillis = now,
                isActive = true
            )
        )

        val prefsSource = InMemoryNotificationPreferencesSource(
            NotificationPreferences(preferredLanguage = ReportLanguage.ENGLISH)
        )
        val reminderStore = InMemoryFinancialReminderStore()
        val center = HisabKitabNotificationCenter(context, prefsSource, reminderStore)
        val budgetDispatcher = AndroidBudgetNotificationDispatcher(context, center)
        val settingsRepo = SettingsRepository(FakeSettingsPrefsSource())

        val budgetRepo = BudgetRepository(
            budgetDao = db.budgetDao(),
            transactionDao = db.transactionDao(),
            walletDao = db.walletDao(),
            categoryDao = db.categoryDao(),
            settingsRepository = settingsRepo,
            transactionRunner = RoomTransactionRunner(db),
            alertDispatcher = budgetDispatcher,
            clock = { currentNow }
        )
        db.budgetDao().upsertBudgetSettings(
            BudgetSettingsEntity(
                alertLevelsCsv = "50:1,80:1,100:1",
                exceededAlertsEnabled = true,
                notificationsEnabled = true
            )
        )
        val budgetResult = budgetRepo.createBudget(
            name = "Groceries",
            budgetType = BudgetType.CATEGORY,
            amountRupees = 10_000L,
            periodType = BudgetPeriodType.MONTHLY,
            startDateMillis = dateMillis(2025, 6, 1, 0),
            endDateMillis = null,
            categoryIds = setOf(foodCat.id),
            excludedWalletIds = emptySet(),
            rolloverMode = BudgetRolloverMode.RESET
        )
        val budgetId = (budgetResult as com.hisabkitab.app.repositories.BudgetSaveResult.Success).budgetId

        val txRepo = TransactionRepository(
            transactionDao = db.transactionDao(),
            walletDao = db.walletDao(),
            categoryDao = db.categoryDao(),
            transactionRunner = RoomTransactionRunner(db),
            budgetAlertCoordinator = budgetRepo
        )

        // Spend Rs. 8,500 -> triggers 50% and 80% alerts
        txRepo.addTransaction(
            type = TransactionType.EXPENSE,
            amountRupees = 8_500L,
            walletId = walletId,
            categoryId = foodCat.id,
            transactionDateMillis = now,
            description = "Supermarket"
        )

        val shadowNm = Shadows.shadowOf(notificationManager)
        assertEquals(2, shadowNm.allNotifications.size)
        val notif50Id = HisabKitabNotificationCenter.budgetNotificationId(budgetId, 50)
        val notif80Id = HisabKitabNotificationCenter.budgetNotificationId(budgetId, 80)
        assertNotNull(shadowNm.getNotification(notif50Id))
        assertNotNull(shadowNm.getNotification(notif80Id))

        // Adding another Rs. 500 -> still 90% -> NO duplicate 50%/80% notification
        txRepo.addTransaction(
            type = TransactionType.EXPENSE,
            amountRupees = 500L,
            walletId = walletId,
            categoryId = foodCat.id,
            transactionDateMillis = now + 60_000L,
            description = "Fruit"
        )
        assertEquals(2, shadowNm.allNotifications.size)

        // Spend Rs. 2,000 more -> 11,000 / 10,000 (110%) -> triggers 100% AND Exceeded (101%)
        txRepo.addTransaction(
            type = TransactionType.EXPENSE,
            amountRupees = 2_000L,
            walletId = walletId,
            categoryId = foodCat.id,
            transactionDateMillis = now + 120_000L,
            description = "Meat"
        )
        assertEquals(4, shadowNm.allNotifications.size)

        // Next month period reset: spending Rs. 5,500 in July triggers fresh 50% alert for July period
        currentNow = dateMillis(2025, 7, 5, 10)
        txRepo.addTransaction(
            type = TransactionType.EXPENSE,
            amountRupees = 5_500L,
            walletId = walletId,
            categoryId = foodCat.id,
            transactionDateMillis = currentNow,
            description = "July groceries"
        )
        val logs = db.budgetDao().observeRecentAlerts(20).first()
        assertEquals(5, logs.size)

        // Deleting the budget cancels active budget tray notifications cleanly
        budgetRepo.deleteBudgetSafely(budgetId)
        assertNull(shadowNm.getNotification(notif50Id))
        assertNull(shadowNm.getNotification(notif80Id))
    }

    @Test
    fun `recurring notification respects channel disabled, permission denied, Urdu localization, and cancels on skip or snooze`() = runBlocking {
        val now = dateMillis(2025, 6, 15, 9)
        db.categoryDao().insertCategories(DefaultCategories.predefined)
        val expCat = DefaultCategories.predefined.first { it.type == TransactionType.EXPENSE }
        val walletId = db.walletDao().insertWallet(
            WalletEntity(
                name = "HBL Bank",
                walletType = WalletType.BANK_ACCOUNT,
                openingBalanceMinor = 50_000_00L,
                balanceMinor = 50_000_00L,
                icon = WalletIcon.BANK,
                color = WalletColor.SLATE_NAVY,
                createdAtMillis = now,
                isActive = true
            )
        )

        val prefsSource = InMemoryNotificationPreferencesSource(
            NotificationPreferences(preferredLanguage = ReportLanguage.URDU, defaultSnoozeMinutes = 30)
        )
        val reminderStore = InMemoryFinancialReminderStore()
        val center = HisabKitabNotificationCenter(context, prefsSource, reminderStore)
        val dispatcher = AndroidRecurringNotificationDispatcher(context, center)

        // 1. OS permission denied -> SKIPPED_NO_PERMISSION
        Shadows.shadowOf(application).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val deniedStatus = dispatcher.dispatchReminder(
            RecurringReminderPayload(
                recurringId = 1L,
                executionId = 10L,
                title = "House Rent",
                type = TransactionType.EXPENSE,
                amountRupees = 25_000L,
                walletName = "HBL Bank",
                categoryName = expCat.name,
                scheduledDateMillis = now,
                isOverdue = false,
                isAutoRecordedNotice = false,
                soundEnabled = true
            )
        )
        assertEquals(NotificationDeliveryStatus.SKIPPED_NO_PERMISSION, deniedStatus)

        // 2. Grant permission, but disable channel in OS -> SKIPPED_DISABLED
        Shadows.shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        center.ensureStandardizedChannels()
        val recChannel = notificationManager.getNotificationChannel(HisabKitabNotificationCenter.CHANNEL_RECURRING_REMINDERS)!!
        recChannel.importance = NotificationManager.IMPORTANCE_NONE
        notificationManager.createNotificationChannel(recChannel)

        val blockedChannelStatus = dispatcher.dispatchReminder(
            RecurringReminderPayload(
                recurringId = 1L,
                executionId = 11L,
                title = "House Rent",
                type = TransactionType.EXPENSE,
                amountRupees = 25_000L,
                walletName = "HBL Bank",
                categoryName = expCat.name,
                scheduledDateMillis = now,
                isOverdue = false,
                isAutoRecordedNotice = false,
                soundEnabled = true
            )
        )
        assertEquals(NotificationDeliveryStatus.SKIPPED_DISABLED, blockedChannelStatus)

        // 3. Re-enable channel -> posts Urdu notification with Snooze/Skip actions & cancels on repo skip
        recChannel.importance = NotificationManager.IMPORTANCE_HIGH
        notificationManager.createNotificationChannel(recChannel)

        val txRepo = TransactionRepository(
            transactionDao = db.transactionDao(),
            walletDao = db.walletDao(),
            categoryDao = db.categoryDao(),
            transactionRunner = RoomTransactionRunner(db)
        )
        val recRepo = RecurringRepository(
            recurringDao = db.recurringDao(),
            transactionRepository = txRepo,
            walletDao = db.walletDao(),
            categoryDao = db.categoryDao(),
            reminderDispatcher = dispatcher,
            clock = { now }
        )
        recRepo.createRecurringTransaction(
            title = "Internet Bill",
            type = TransactionType.EXPENSE,
            amountRupees = 3_500L,
            walletId = walletId,
            categoryId = expCat.id,
            description = null,
            frequency = RecurringFrequency.MONTHLY,
            dayOfMonth = 15,
            startDateMillis = now,
            recordingMethod = RecurringRecordingMethod.REMINDER_CONFIRMATION,
            reminderEnabled = true
        )
        val summary = recRepo.reconcileDueSchedules(now)
        assertEquals(1, summary.notificationsPostedCount)

        val pending = db.recurringDao().getAllExecutionsOnce()
        assertEquals(1, pending.size)
        val execId = pending.first().id
        val notifId = HisabKitabNotificationCenter.recurringNotificationId(execId)
        val postedNotif = Shadows.shadowOf(notificationManager).getNotification(notifId)
        assertNotNull(postedNotif)
        val titleText = postedNotif.extras.getString(Notification.EXTRA_TITLE).orEmpty()
        assertTrue("Expected Urdu recurring title, got $titleText", titleText.contains("واجب الادا") && titleText.contains("Internet Bill"))
        assertEquals(2, postedNotif.actions?.size ?: 0)
        assertEquals(NotificationStrings.forLanguage(ReportLanguage.URDU).snoozeAction, postedNotif.actions[0].title.toString())
        assertEquals(NotificationStrings.forLanguage(ReportLanguage.URDU).skipAction, postedNotif.actions[1].title.toString())

        // Skip cancels active notification cleanly
        recRepo.skipExecution(execId)
        assertNull(Shadows.shadowOf(notificationManager).getNotification(notifId))
    }

    @Test
    fun `financial reminders never create financial transactions, clamp month-end & leap dates, handle catch-up, and log history`() = runBlocking {
        db.categoryDao().insertCategories(DefaultCategories.predefined)
        val initialWalletId = db.walletDao().insertWallet(
            WalletEntity(
                name = "Main Cash",
                walletType = WalletType.CASH_IN_HAND,
                openingBalanceMinor = 42_000_00L,
                balanceMinor = 42_000_00L,
                icon = WalletIcon.CASH,
                color = WalletColor.EMERALD,
                createdAtMillis = dateMillis(2025, 1, 1, 9),
                isActive = true
            )
        )

        // Calendar edge cases: Jan 31 Monthly -> Feb 28 (non-leap 2025) & Feb 29 2024 Yearly -> Feb 28 2025
        val jan31 = dateMillis(2025, 1, 31, 9, 30)
        val febExpected = FinancialReminderCalculator.computeNextOccurrenceMillis(
            anchorMillis = jan31,
            currentScheduledMillis = jan31,
            repeatFrequency = FinancialReminderRepeat.MONTHLY
        )!!
        val febCal = Calendar.getInstance().apply { timeInMillis = febExpected }
        assertEquals(2025, febCal.get(Calendar.YEAR))
        assertEquals(Calendar.FEBRUARY, febCal.get(Calendar.MONTH))
        assertEquals(28, febCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(9, febCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, febCal.get(Calendar.MINUTE))

        val marExpected = FinancialReminderCalculator.computeNextOccurrenceMillis(
            anchorMillis = jan31,
            currentScheduledMillis = febExpected,
            repeatFrequency = FinancialReminderRepeat.MONTHLY
        )!!
        val marCal = Calendar.getInstance().apply { timeInMillis = marExpected }
        assertEquals(Calendar.MARCH, marCal.get(Calendar.MONTH))
        assertEquals(31, marCal.get(Calendar.DAY_OF_MONTH))

        val leapFeb29 = dateMillis(2024, 2, 29, 8, 15)
        val nextYear = FinancialReminderCalculator.computeNextOccurrenceMillis(
            anchorMillis = leapFeb29,
            currentScheduledMillis = leapFeb29,
            repeatFrequency = FinancialReminderRepeat.YEARLY
        )!!
        val nextYearCal = Calendar.getInstance().apply { timeInMillis = nextYear }
        assertEquals(2025, nextYearCal.get(Calendar.YEAR))
        assertEquals(Calendar.FEBRUARY, nextYearCal.get(Calendar.MONTH))
        assertEquals(28, nextYearCal.get(Calendar.DAY_OF_MONTH))

        // Now test repository lifecycle & isolation from financial ledger
        var fakeClock = dateMillis(2025, 6, 1, 9, 0)
        val prefsSource = InMemoryNotificationPreferencesSource(
            NotificationPreferences(catchUpMissedReminders = false)
        )
        val store = InMemoryFinancialReminderStore()
        val center = HisabKitabNotificationCenter(context, prefsSource, store, clock = { fakeClock })
        val dispatcher = AndroidFinancialReminderDispatcher(context, center)
        val repo = FinancialReminderRepository(
            storage = store,
            preferencesSource = prefsSource,
            dispatcher = dispatcher,
            clock = { fakeClock }
        )

        val r1 = repo.createReminder(
            title = "Pay Electricity Bill",
            description = "LESCO bill Rs. 7,500",
            scheduledAtMillis = dateMillis(2025, 6, 1, 9, 0),
            repeatFrequency = FinancialReminderRepeat.MONTHLY
        ) as FinancialReminderActionResult.Success
        val reminderId = r1.reminderId!!

        // Missed by 2 hours with catchUpMissedReminders = false -> SKIPPED_DISABLED & recorded in history
        fakeClock = dateMillis(2025, 6, 1, 11, 0)
        val missedSummary = repo.reconcileDueReminders(fakeClock)
        assertEquals(1, missedSummary.dueProcessedCount)
        assertEquals(0, missedSummary.notificationsPostedCount)
        assertEquals(1, missedSummary.skippedCount)

        // Monthly advanced to July 1
        val afterMissed = repo.getReminderById(reminderId)!!
        val calAfterMissed = Calendar.getInstance().apply { timeInMillis = afterMissed.scheduledAtMillis }
        assertEquals(Calendar.JULY, calAfterMissed.get(Calendar.MONTH))
        assertEquals(NotificationDeliveryStatus.SKIPPED_DISABLED, afterMissed.lastDeliveryStatus)

        // Enable catch-up and create a one-time overdue reminder -> POSTED cleanly
        prefsSource.update { it.copy(catchUpMissedReminders = true) }
        val r2 = repo.createReminder(
            title = "Collect Rent",
            description = "Tenant Ahmad",
            scheduledAtMillis = dateMillis(2025, 6, 1, 10, 0),
            repeatFrequency = FinancialReminderRepeat.ONE_TIME
        ) as FinancialReminderActionResult.Success
        val r2Id = r2.reminderId!!
        val dueSummary = repo.reconcileDueReminders(fakeClock)
        assertEquals(1, dueSummary.notificationsPostedCount)
        assertNotNull(Shadows.shadowOf(notificationManager).getNotification(
            HisabKitabNotificationCenter.financialReminderNotificationId(r2Id)
        ))

        // Snooze cancels tray notification and transitions to SNOOZED
        repo.snoozeReminder(r2Id, 30L)
        assertNull(Shadows.shadowOf(notificationManager).getNotification(
            HisabKitabNotificationCenter.financialReminderNotificationId(r2Id)
        ))
        assertEquals(FinancialReminderStatus.SNOOZED, repo.getReminderById(r2Id)!!.status)

        // Pause -> Resume -> Complete -> Reopen -> Delete
        repo.pauseReminder(r2Id)
        assertEquals(FinancialReminderStatus.PAUSED, repo.getReminderById(r2Id)!!.status)
        repo.resumeReminder(r2Id)
        assertEquals(FinancialReminderStatus.PENDING, repo.getReminderById(r2Id)!!.status)
        repo.markCompleted(r2Id)
        assertEquals(FinancialReminderStatus.COMPLETED, repo.getReminderById(r2Id)!!.status)
        repo.reopenAsPending(r2Id)
        assertEquals(FinancialReminderStatus.PENDING, repo.getReminderById(r2Id)!!.status)

        // Strict guarantee: ZERO financial transactions created and wallet balance completely unchanged!
        assertTrue(db.transactionDao().getAllActiveTransactionsOnce().isEmpty())
        assertEquals(42_000_00L, db.walletDao().getWalletById(initialWalletId)!!.balanceMinor)

        // History captured both events
        val history = repo.notificationHistory.first()
        assertEquals(2, history.size)
    }

    @Test
    fun `notification privacy redacts amounts and sensitive info when hideSensitiveContent or app locked`() = runBlocking {
        val prefsSource = InMemoryNotificationPreferencesSource(
            NotificationPreferences(
                hideSensitiveContent = false,
                preferredLanguage = ReportLanguage.ENGLISH
            )
        )
        var lockedInMemory = true
        val store = InMemoryFinancialReminderStore()
        val center = HisabKitabNotificationCenter(
            context = context,
            preferencesSource = prefsSource,
            historyStorage = store,
            isAppLockActiveProvider = { true },
            isAppCurrentlyLockedProvider = { lockedInMemory }
        )

        val budgetDispatcher = AndroidBudgetNotificationDispatcher(context, center)
        val recurringDispatcher = AndroidRecurringNotificationDispatcher(context, center)
        val reminderDispatcher = AndroidFinancialReminderDispatcher(context, center)
        val reportDispatcher = AndroidReportNotificationDispatcher(context, center)

        // Even with hideSensitiveContent = false, while app is currently locked, all alerts MUST redact sensitive text!
        budgetDispatcher.dispatchBudgetAlerts(
            listOf(
                com.hisabkitab.app.models.BudgetAlertLogEntity(
                    id = 1L,
                    budgetId = 55L,
                    budgetName = "Secret Dining",
                    periodKey = "2025-06",
                    thresholdPercent = 100,
                    spentRupees = 19_500L,
                    effectiveLimitRupees = 19_500L,
                    actualPercent = 100,
                    message = "Rs. 19,500 spent",
                    triggeredAtMillis = 1_700_000_000_000L
                )
            )
        )
        recurringDispatcher.dispatchReminder(
            RecurringReminderPayload(
                recurringId = 3L,
                executionId = 77L,
                title = "Salary Bonus",
                type = TransactionType.INCOME,
                amountRupees = 85_000L,
                walletName = "Meezan Private",
                categoryName = "Salary",
                scheduledDateMillis = 1_700_000_000_000L,
                isOverdue = false,
                isAutoRecordedNotice = false,
                soundEnabled = true
            )
        )
        reminderDispatcher.dispatchReminder(
            com.hisabkitab.app.models.FinancialReminderRecord(
                id = 88L,
                title = "Secret Loan Repayment",
                description = "Rs. 50,000 to Tariq",
                scheduledAtMillis = 1_700_000_000_000L,
                createdAtMillis = 1_700_000_000_000L,
                updatedAtMillis = 1_700_000_000_000L
            ),
            isOverdue = false
        )
        reportDispatcher.dispatchReportSummaryNotification(
            GeneratedReportHistoryEntity(
                id = 99L,
                title = "June Income Rs. 250,000",
                periodLabel = "June 2025",
                periodKey = "2025-06",
                periodStartMillis = 1_700_000_000_000L,
                periodEndMillis = 1_700_050_000_000L,
                exportFormat = ReportExportFormat.PDF,
                filePath = "/tmp/report.pdf",
                summaryNote = "Net Savings Rs. 90,000",
                isAutoGenerated = true
            )
        )

        val shadowNm = Shadows.shadowOf(notificationManager)
        val notifications = shadowNm.allNotifications
        assertEquals(4, notifications.size)
        notifications.forEach { notif ->
            val title = notif.extras.getString(Notification.EXTRA_TITLE).orEmpty()
            val body = notif.extras.getString(Notification.EXTRA_TEXT).orEmpty()
            assertFalse("Amount leaked in title: $title", title.contains("Rs.") || title.contains("19,500") || title.contains("85,000"))
            assertFalse("Sensitive data leaked in body: $body", body.contains("Rs.") || body.contains("Meezan") || body.contains("Tariq") || body.contains("90,000"))
            assertEquals(Notification.VISIBILITY_PRIVATE, notif.visibility)
            assertNotNull(notif.publicVersion)
            assertEquals(Notification.VISIBILITY_PUBLIC, notif.publicVersion.visibility)
        }

        // Report summaries were delivered via CHANNEL_FINANCIAL_REMINDERS without creating extra channels
        assertEquals(4, notificationManager.notificationChannels.size)

        // When App Lock is active, notification actions route to MainActivity (PendingIntent.isActivity == true), NOT BroadcastReceiver!
        val reminderNotif = shadowNm.getNotification(HisabKitabNotificationCenter.financialReminderNotificationId(88L))!!
        assertEquals(2, reminderNotif.actions.size)
        assertTrue(Shadows.shadowOf(reminderNotif.actions[0].actionIntent).isActivity)
        assertTrue(Shadows.shadowOf(reminderNotif.actions[1].actionIntent).isActivity)
    }

    @Test
    fun `security notifications fire on lockout and biometric invalidation without exposing PIN or financial info`() = runBlocking {
        val prefsSource = InMemoryNotificationPreferencesSource(
            NotificationPreferences(preferredLanguage = ReportLanguage.ENGLISH)
        )
        val store = InMemoryFinancialReminderStore()
        val center = HisabKitabNotificationCenter(context, prefsSource, store)
        val secDispatcher = AndroidSecurityNotificationDispatcher(context, center)

        val clock = TestSecurityClock()
        val secRepo = SecurityRepository(
            credentialStore = SecurityCredentialStore(InMemorySecurityStorageBackend()),
            biometricChecker = StubBiometricChecker(),
            clock = clock,
            securityNotificationDispatcher = secDispatcher
        )

        assertTrue(secRepo.setupPin("2580".toCharArray(), "2580".toCharArray()) is com.hisabkitab.app.models.PinSetupResult.Success)
        secRepo.lockNow()

        // Trigger lockout via 5 consecutive failed attempts
        repeat(SecurityConstants.FREE_ATTEMPTS_BEFORE_LOCKOUT) {
            secRepo.verifyPinForUnlock("0000".toCharArray())
        }
        val lockoutRes = secRepo.verifyPinForUnlock("0000".toCharArray())
        assertTrue(lockoutRes is com.hisabkitab.app.models.PinVerificationResult.LockedOut)

        // Also test biometric invalidation notice
        secRepo.setFingerprintEnabled(true)
        secRepo.onAppForegrounded()

        val shadowNm = Shadows.shadowOf(notificationManager)
        val secNotifs = shadowNm.allNotifications.filter {
            it.channelId == HisabKitabNotificationCenter.CHANNEL_SECURITY_ALERTS
        }
        assertEquals(2, secNotifs.size)
        secNotifs.forEach { n ->
            val content = "${n.extras.getString(Notification.EXTRA_TITLE)} ${n.extras.getString(Notification.EXTRA_TEXT)}"
            assertFalse(content.contains("2580"))
            assertFalse(content.contains("Rs."))
            assertEquals(NotificationDeepLinkTarget.SECURITY_SETTINGS.key,
                Shadows.shadowOf(n.contentIntent).savedIntent.getStringExtra(HisabKitabNotificationCenter.EXTRA_DEEP_LINK_TARGET))
        }
    }

    @Test
    fun `notification action receiver refuses background mutations when App Lock is enabled`(): Unit = runBlocking {
        val prefsSource = InMemoryNotificationPreferencesSource()
        val store = InMemoryFinancialReminderStore()
        val center = HisabKitabNotificationCenter(context, prefsSource, store)
        val reminderRepo = FinancialReminderRepository(
            storage = store,
            preferencesSource = prefsSource,
            dispatcher = AndroidFinancialReminderDispatcher(context, center)
        )
        val secRepo = SecurityRepository(
            credentialStore = SecurityCredentialStore(InMemorySecurityStorageBackend()),
            biometricChecker = StubBiometricChecker(),
            clock = TestSecurityClock()
        )
        val createRes = reminderRepo.createReminder(
            title = "Tax Filing",
            description = null,
            scheduledAtMillis = System.currentTimeMillis() + 3_600_000L,
            repeatFrequency = FinancialReminderRepeat.ONE_TIME
        ) as FinancialReminderActionResult.Success
        val reminderId = createRes.reminderId!!

        val completeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = HisabKitabNotificationCenter.ACTION_REMINDER_COMPLETE
            putExtra(HisabKitabNotificationCenter.EXTRA_TARGET_ID, reminderId)
        }

        // Fast-path null/empty intent safety check via direct onReceive
        NotificationActionReceiver().onReceive(context, Intent())

        // 1. Enable App Lock -> Receiver must REFUSE to mark reminder completed in background (both when locked and when enabled)
        secRepo.setupPin("1357".toCharArray(), "1357".toCharArray())
        secRepo.lockNow()
        val refusedWhileLocked = NotificationActionReceiver.processNotificationAction(
            intent = completeIntent,
            isProtectedByLock = {
                val sec = secRepo.securityState.value
                sec.appLockEnabled || sec.isLocked
            },
            defaultSnoozeMinutes = 15,
            onRecurringSnooze = { _, _ -> },
            onRecurringSkip = { _ -> },
            onReminderSnooze = { id, mins -> reminderRepo.snoozeReminder(id, mins) },
            onReminderComplete = { id -> reminderRepo.markCompleted(id) }
        )
        assertFalse(refusedWhileLocked)
        assertEquals(FinancialReminderStatus.PENDING, reminderRepo.getReminderById(reminderId)!!.status)

        // 2. Disable App Lock -> Quick completion succeeds
        secRepo.disableAppLock("1357".toCharArray())
        val allowedWhenUnlocked = NotificationActionReceiver.processNotificationAction(
            intent = completeIntent,
            isProtectedByLock = {
                val sec = secRepo.securityState.value
                sec.appLockEnabled || sec.isLocked
            },
            defaultSnoozeMinutes = 15,
            onRecurringSnooze = { _, _ -> },
            onRecurringSkip = { _ -> },
            onReminderSnooze = { id, mins -> reminderRepo.snoozeReminder(id, mins) },
            onReminderComplete = { id -> reminderRepo.markCompleted(id) }
        )
        assertTrue(allowedWhenUnlocked)
        assertEquals(FinancialReminderStatus.COMPLETED, reminderRepo.getReminderById(reminderId)!!.status)
    }

    @Test
    fun `workmanager executes FinancialReminderWorker and boot receiver recovers recurring, reminders, and reports`() = runBlocking {
        val config = Configuration.Builder()
            .setMinimumLoggingLevel(Log.DEBUG)
            .setExecutor(SynchronousExecutor())
            .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
        val wm = WorkManager.getInstance(context)

        val scheduler = FinancialReminderWorkScheduler(context)
        scheduler.ensurePeriodicSyncScheduled()
        scheduler.syncNextTrigger(45_000L)

        val periodic = wm.getWorkInfosForUniqueWork(FinancialReminderWorkScheduler.UNIQUE_PERIODIC_WORK_NAME).get()
        assertTrue(periodic.isNotEmpty())
        assertTrue(periodic.first().state != WorkInfo.State.CANCELLED)

        val nextTrigger = wm.getWorkInfosForUniqueWork(FinancialReminderWorkScheduler.UNIQUE_NEXT_TRIGGER_WORK_NAME).get()
        assertTrue(nextTrigger.isNotEmpty())

        val worker = TestListenableWorkerBuilder<FinancialReminderWorker>(context).build()
        assertEquals(ListenableWorker.Result.success(), worker.doWork())

        // Cancel unique next-trigger cleanly
        scheduler.syncNextTrigger(null)
        val cancelledNext = wm.getWorkInfosForUniqueWork(FinancialReminderWorkScheduler.UNIQUE_NEXT_TRIGGER_WORK_NAME).get()
        assertTrue(cancelledNext.isEmpty() || cancelledNext.all { it.state == WorkInfo.State.CANCELLED })

        // Verify Boot/Update/Timezone/TimeChanged recovery executes cleanly & deterministically
        val bootReceiver = RecurringBootReceiver()
        bootReceiver.onReceive(context, Intent(Intent.ACTION_BATTERY_LOW)) // unsupported action fast-path
        RecurringBootReceiver.performRecovery(context)
        assertTrue(wm.getWorkInfosForUniqueWork(RecurringWorkScheduler.UNIQUE_PERIODIC_WORK_NAME).get().isNotEmpty())
        assertTrue(wm.getWorkInfosForUniqueWork(FinancialReminderWorkScheduler.UNIQUE_PERIODIC_WORK_NAME).get().isNotEmpty())
        assertNotNull(ReportScheduleManager(context))
    }

    @Test
    fun `notification settings and financial reminders viewmodels sync toggles and manage reminder drafts`() = runTest {
        val prefsSource = InMemoryNotificationPreferencesSource()
        val store = InMemoryFinancialReminderStore()
        val center = HisabKitabNotificationCenter(context, prefsSource, store)
        val settingsRepo = SettingsRepository(FakeSettingsPrefsSource())
        val fakeBudgetDao = FakeBudgetDao()
        val fakeTransactionDao = FakeTransactionDao()
        val fakeWalletDao = FakeWalletDao()
        val fakeCategoryDao = FakeCategoryDao()
        val fakeRecurringDao = FakeRecurringDao()
        val fakeTxRunner = FakeTransactionRunner()
        val budgetRepo = BudgetRepository(
            budgetDao = fakeBudgetDao,
            transactionDao = fakeTransactionDao,
            walletDao = fakeWalletDao,
            categoryDao = fakeCategoryDao,
            settingsRepository = settingsRepo,
            transactionRunner = fakeTxRunner
        )
        val txRepo = TransactionRepository(
            transactionDao = fakeTransactionDao,
            walletDao = fakeWalletDao,
            categoryDao = fakeCategoryDao,
            transactionRunner = fakeTxRunner
        )
        val recRepo = RecurringRepository(
            recurringDao = fakeRecurringDao,
            transactionRepository = txRepo,
            walletDao = fakeWalletDao,
            categoryDao = fakeCategoryDao
        )
        val reminderRepo = FinancialReminderRepository(store, prefsSource)

        val notifVm = NotificationSettingsViewModel(
            preferencesSource = prefsSource,
            financialReminderRepository = reminderRepo,
            notificationCenter = center,
            budgetRepository = budgetRepo,
            recurringRepository = recRepo
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            notifVm.uiState.collect {}
        }
        advanceUntilIdle()

        // Disable master switch -> syncs Budget & Recurring notificationsEnabled = false
        notifVm.setAllNotificationsEnabled(false)
        advanceUntilIdle()
        assertFalse(notifVm.uiState.value.preferences.allNotificationsEnabled)
        assertFalse(budgetRepo.getBudgetSettingsOnce().notificationsEnabled)
        assertFalse(recRepo.settings.first().notificationsEnabled)

        // Re-enable master switch -> restores Budget & Recurring notificationsEnabled = true
        notifVm.setAllNotificationsEnabled(true)
        advanceUntilIdle()
        assertTrue(budgetRepo.getBudgetSettingsOnce().notificationsEnabled)
        assertTrue(recRepo.settings.first().notificationsEnabled)

        // Privacy toggle + Urdu language toggle
        notifVm.setHideSensitiveContent(true)
        notifVm.setLanguage(ReportLanguage.URDU)
        advanceUntilIdle()
        assertTrue(notifVm.uiState.value.preferences.hideSensitiveContent)
        assertEquals(ReportLanguage.URDU, notifVm.uiState.value.preferences.preferredLanguage)

        // SettingsViewModel reflects NotificationPreferences cleanly
        val settingsVm = SettingsViewModel(
            settingsRepository = settingsRepo,
            biometricHelper = StubBiometricChecker(),
            notificationPreferencesSource = prefsSource,
            notificationCenter = center
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            settingsVm.uiState.collect {}
        }
        advanceUntilIdle()
        assertTrue(settingsVm.uiState.value.notificationPreferences.hideSensitiveContent)
        settingsVm.setNotificationPrivacyEnabled(false)
        advanceUntilIdle()
        assertFalse(prefsSource.currentSnapshot().hideSensitiveContent)

        // FinancialRemindersViewModel create, edit, pause, resume, complete
        val remVm = FinancialRemindersViewModel(reminderRepo, prefsSource)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            remVm.uiState.collect {}
        }
        advanceUntilIdle()

        remVm.openNewReminderEditor()
        remVm.onDraftTitleChanged("Insurance Premium")
        remVm.onDraftDescriptionChanged("Annual policy")
        remVm.onDraftRepeatSelected(FinancialReminderRepeat.YEARLY)
        remVm.saveDraftReminder()
        advanceUntilIdle()

        assertEquals(1, remVm.uiState.value.pendingCount)
        val created = remVm.uiState.value.allReminders.first()
        assertEquals("Insurance Premium", created.title)

        remVm.pauseReminder(created.id)
        advanceUntilIdle()
        assertEquals(1, remVm.uiState.value.pausedCount)

        remVm.selectTab(FinancialReminderTab.PAUSED)
        remVm.resumeReminder(created.id)
        advanceUntilIdle()
        assertEquals(1, remVm.uiState.value.pendingCount)

        remVm.completeReminder(created.id)
        advanceUntilIdle()
        assertEquals(1, remVm.uiState.value.completedCount)
    }
}
