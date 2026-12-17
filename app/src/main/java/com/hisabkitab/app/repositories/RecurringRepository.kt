package com.hisabkitab.app.repositories

import com.hisabkitab.app.database.dao.CategoryDao
import com.hisabkitab.app.database.dao.IncomeSourceDao
import com.hisabkitab.app.database.dao.RecurringDao
import com.hisabkitab.app.database.dao.WalletDao
import com.hisabkitab.app.models.CategoryEntity
import com.hisabkitab.app.models.IncomeSourceEntity
import com.hisabkitab.app.models.NotificationDeliveryStatus
import com.hisabkitab.app.models.RecurringCustomUnit
import com.hisabkitab.app.models.RecurringExecutionEntity
import com.hisabkitab.app.models.RecurringExecutionStatus
import com.hisabkitab.app.models.RecurringFrequency
import com.hisabkitab.app.models.RecurringRecordingMethod
import com.hisabkitab.app.models.RecurringScheduleOverview
import com.hisabkitab.app.models.RecurringSettingsEntity
import com.hisabkitab.app.models.RecurringStatus
import com.hisabkitab.app.models.RecurringTransactionEntity
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.NoOpRecurringReminderDispatcher
import com.hisabkitab.app.utilities.RecurringReminderDispatcher
import com.hisabkitab.app.utilities.RecurringReminderPayload
import com.hisabkitab.app.utilities.RecurringScheduleCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface RecurringIncomeAllocationHook {
    suspend fun evaluateIncomeOnAutoRecord(transactionId: Long)

    companion object NoOp : RecurringIncomeAllocationHook {
        override suspend fun evaluateIncomeOnAutoRecord(transactionId: Long) = Unit
    }
}

sealed interface RecurringSaveResult {
    data class Success(val recurringId: Long) : RecurringSaveResult
    data class ValidationError(val message: String) : RecurringSaveResult
    data object NotFound : RecurringSaveResult
}

sealed interface RecurringActionResult {
    data class Success(val message: String, val transactionId: Long? = null) : RecurringActionResult
    data class ValidationError(val message: String) : RecurringActionResult
    data object NotFound : RecurringActionResult
}

data class RecurringReconcileSummary(
    val autoRecordedCount: Int = 0,
    val remindersQueuedCount: Int = 0,
    val notificationsPostedCount: Int = 0,
    val failedCount: Int = 0
)

class RecurringRepository(
    private val recurringDao: RecurringDao,
    private val transactionRepository: TransactionRepository,
    private val walletDao: WalletDao,
    private val categoryDao: CategoryDao,
    private val reminderDispatcher: RecurringReminderDispatcher = NoOpRecurringReminderDispatcher,
    private val incomeAllocationHook: RecurringIncomeAllocationHook = RecurringIncomeAllocationHook.NoOp,
    private val onSchedulesMutated: () -> Unit = {},
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val incomeSourceDao: IncomeSourceDao? = null
) {
    private val operationMutex = Mutex()

    fun currentTimeMillis(): Long = clock()

    val settings: Flow<RecurringSettingsEntity> = recurringDao.observeSettings()
        .map { it ?: RecurringSettingsEntity() }

    val allSchedules: Flow<List<RecurringTransactionEntity>> = recurringDao.observeAllSchedules()

    val recentExecutions: Flow<List<RecurringExecutionEntity>> = recurringDao.observeRecentExecutions(250)

    val wallets: Flow<List<WalletEntity>> = walletDao.observeAllWallets()

    val categories: Flow<List<CategoryEntity>> = categoryDao.observeAllCategories()

    val incomeSources: Flow<List<IncomeSourceEntity>> =
        incomeSourceDao?.observeAllIncomeSources() ?: flowOf(emptyList())

    val scheduleOverviews: Flow<List<RecurringScheduleOverview>> = combine(
        recurringDao.observeAllSchedules(),
        walletDao.observeAllWallets(),
        categoryDao.observeAllCategories(),
        incomeSources,
        recentExecutions
    ) { schedules, allWallets, allCategories, allSources, executions ->
        val walletMap = allWallets.associateBy { it.id }
        val categoryMap = allCategories.associateBy { it.id }
        val sourceMap = allSources.associateBy { it.id }
        val executionsBySchedule = executions.groupBy { it.recurringId }

        schedules.map { schedule ->
            val wallet = schedule.walletId?.let { walletMap[it] }
            val category = schedule.categoryId?.let { categoryMap[it] }
            val source = schedule.incomeSourceId?.let { sourceMap[it] }
            val scheduleExecs = executionsBySchedule[schedule.id].orEmpty()
            val pendingCount = scheduleExecs.count {
                it.status == RecurringExecutionStatus.PENDING_CONFIRMATION ||
                    it.status == RecurringExecutionStatus.OVERDUE ||
                    it.status == RecurringExecutionStatus.SNOOZED
            }
            val recordedCount = scheduleExecs.count {
                it.status == RecurringExecutionStatus.AUTO_RECORDED ||
                    it.status == RecurringExecutionStatus.CONFIRMED_RECORDED
            }

            RecurringScheduleOverview(
                schedule = schedule,
                walletName = wallet?.name ?: "Wallet unavailable",
                walletIcon = wallet?.icon,
                walletColor = wallet?.color,
                walletIsActive = wallet?.isActive == true,
                categoryName = category?.name ?: schedule.categoryNameSnapshot,
                categoryIconKey = category?.iconKey ?: "category",
                incomeSourceName = if (schedule.type == TransactionType.INCOME) {
                    source?.name ?: schedule.incomeSourceNameSnapshot
                } else {
                    null
                },
                pendingCount = pendingCount,
                recordedCount = recordedCount,
                upcomingDatesMillis = RecurringScheduleCalculator.previewUpcomingOccurrences(schedule, count = 4)
            )
        }
    }

    suspend fun getScheduleById(recurringId: Long): RecurringTransactionEntity? =
        recurringDao.getScheduleById(recurringId)

    suspend fun getSettings(): RecurringSettingsEntity =
        recurringDao.getSettings() ?: RecurringSettingsEntity()

    suspend fun getAllActiveWalletsOnce(): List<WalletEntity> =
        walletDao.getAllWalletsOnce().filter { it.isActive }

    suspend fun getAllCategoriesOnce(): List<CategoryEntity> {
        transactionRepository.ensureDefaultCategoriesSeeded()
        return categoryDao.observeAllCategories().first()
    }

    suspend fun getAllIncomeSourcesOnce(): List<IncomeSourceEntity> {
        transactionRepository.ensureDefaultIncomeSourcesSeeded()
        return incomeSourceDao?.getAllIncomeSourcesOnce().orEmpty()
    }

    suspend fun createRecurringTransaction(
        title: String,
        type: TransactionType,
        amountRupees: Long,
        walletId: Long?,
        categoryId: Long?,
        description: String?,
        frequency: RecurringFrequency,
        customInterval: Int = 1,
        customUnit: RecurringCustomUnit = RecurringCustomUnit.MONTHS,
        weekdaysCsv: String = "",
        dayOfMonth: Int = 1,
        monthOfYear: Int = 1,
        startDateMillis: Long,
        endDateMillis: Long? = null,
        recordingMethod: RecurringRecordingMethod,
        reminderEnabled: Boolean = true,
        reminderHour: Int = 9,
        reminderMinute: Int = 0,
        soundEnabled: Boolean = true,
        isPaused: Boolean = false,
        incomeSourceId: Long? = null
    ): RecurringSaveResult = operationMutex.withLock {
        val validationError = validateInputs(
            title = title,
            type = type,
            amountRupees = amountRupees,
            walletId = walletId,
            categoryId = categoryId,
            frequency = frequency,
            customInterval = customInterval,
            weekdaysCsv = weekdaysCsv,
            dayOfMonth = dayOfMonth,
            monthOfYear = monthOfYear,
            startDateMillis = startDateMillis,
            endDateMillis = endDateMillis
        )
        if (validationError != null) {
            return@withLock RecurringSaveResult.ValidationError(validationError)
        }

        transactionRepository.ensureDefaultCategoriesSeeded()
        val wallet = walletDao.getWalletById(walletId!!)
            ?: return@withLock RecurringSaveResult.ValidationError("Selected wallet was not found.")
        if (!wallet.isActive) {
            return@withLock RecurringSaveResult.ValidationError("Selected wallet is inactive. Choose an active wallet.")
        }
        val category = categoryDao.getCategoryById(categoryId!!)
            ?: return@withLock RecurringSaveResult.ValidationError("Selected category was not found.")
        if (category.type != type) {
            return@withLock RecurringSaveResult.ValidationError("Selected category does not match transaction type.")
        }
        if (!category.isActive) {
            return@withLock RecurringSaveResult.ValidationError("Selected category is inactive. Choose an active category.")
        }

        var resolvedSourceId: Long? = null
        var resolvedSourceName: String? = null
        if (type == TransactionType.INCOME && incomeSourceId != null) {
            val sourceDao = incomeSourceDao
                ?: return@withLock RecurringSaveResult.ValidationError("Income sources are unavailable.")
            val source = sourceDao.getIncomeSourceById(incomeSourceId)
                ?: return@withLock RecurringSaveResult.ValidationError("Selected income source was not found.")
            if (!source.isActive) {
                return@withLock RecurringSaveResult.ValidationError("Selected income source is inactive. Choose an active source.")
            }
            resolvedSourceId = source.id
            resolvedSourceName = source.name
        }

        val normalizedStart = DateTimeFormatter.startOfDayLocal(startDateMillis)
        val normalizedEnd = endDateMillis?.let { DateTimeFormatter.startOfDayLocal(it) }
        val normalizedWeekdays = normalizeWeekdaysForFrequency(frequency, weekdaysCsv)
        val initialNextDue = RecurringScheduleCalculator.computeInitialDueDateMillis(
            frequency = frequency,
            startDateMillis = normalizedStart,
            endDateMillis = normalizedEnd,
            weekdaysCsv = normalizedWeekdays,
            dayOfMonth = dayOfMonth.coerceIn(1, 31),
            monthOfYear = monthOfYear.coerceIn(1, 12)
        )

        val resolvedStatus = when {
            initialNextDue == null -> RecurringStatus.COMPLETED
            isPaused -> RecurringStatus.PAUSED
            else -> RecurringStatus.ACTIVE
        }

        val now = clock()
        val entity = RecurringTransactionEntity(
            title = title.trim(),
            type = type,
            amountRupees = amountRupees,
            walletId = wallet.id,
            categoryId = category.id,
            categoryNameSnapshot = category.name,
            incomeSourceId = resolvedSourceId,
            incomeSourceNameSnapshot = resolvedSourceName,
            description = description?.trim()?.takeIf { it.isNotEmpty() },
            frequency = frequency,
            customInterval = customInterval.coerceAtLeast(1),
            customUnit = customUnit,
            weekdaysCsv = normalizedWeekdays,
            dayOfMonth = dayOfMonth.coerceIn(1, 31),
            monthOfYear = monthOfYear.coerceIn(1, 12),
            startDateMillis = normalizedStart,
            endDateMillis = normalizedEnd,
            nextDueDateMillis = initialNextDue,
            recordingMethod = recordingMethod,
            reminderEnabled = reminderEnabled,
            reminderHour = reminderHour.coerceIn(0, 23),
            reminderMinute = reminderMinute.coerceIn(0, 59),
            soundEnabled = soundEnabled,
            status = resolvedStatus,
            lastProcessedDueMillis = null,
            createdAtMillis = now,
            updatedAtMillis = now
        )
        val id = recurringDao.insertSchedule(entity)
        onSchedulesMutated()
        RecurringSaveResult.Success(id)
    }

    suspend fun updateRecurringTransaction(
        recurringId: Long,
        title: String,
        type: TransactionType,
        amountRupees: Long,
        walletId: Long?,
        categoryId: Long?,
        description: String?,
        frequency: RecurringFrequency,
        customInterval: Int = 1,
        customUnit: RecurringCustomUnit = RecurringCustomUnit.MONTHS,
        weekdaysCsv: String = "",
        dayOfMonth: Int = 1,
        monthOfYear: Int = 1,
        startDateMillis: Long,
        endDateMillis: Long? = null,
        nextDueDateOverrideMillis: Long? = null,
        recordingMethod: RecurringRecordingMethod,
        reminderEnabled: Boolean = true,
        reminderHour: Int = 9,
        reminderMinute: Int = 0,
        soundEnabled: Boolean = true,
        isPaused: Boolean = false,
        incomeSourceId: Long? = null
    ): RecurringSaveResult = operationMutex.withLock {
        val existing = recurringDao.getScheduleById(recurringId)
            ?: return@withLock RecurringSaveResult.NotFound

        val validationError = validateInputs(
            title = title,
            type = type,
            amountRupees = amountRupees,
            walletId = walletId,
            categoryId = categoryId,
            frequency = frequency,
            customInterval = customInterval,
            weekdaysCsv = weekdaysCsv,
            dayOfMonth = dayOfMonth,
            monthOfYear = monthOfYear,
            startDateMillis = startDateMillis,
            endDateMillis = endDateMillis
        )
        if (validationError != null) {
            return@withLock RecurringSaveResult.ValidationError(validationError)
        }

        val wallet = walletDao.getWalletById(walletId!!)
            ?: return@withLock RecurringSaveResult.ValidationError("Selected wallet was not found.")
        if (!wallet.isActive) {
            return@withLock RecurringSaveResult.ValidationError("Selected wallet is inactive. Choose an active wallet.")
        }
        val category = categoryDao.getCategoryById(categoryId!!)
            ?: return@withLock RecurringSaveResult.ValidationError("Selected category was not found.")
        if (category.type != type) {
            return@withLock RecurringSaveResult.ValidationError("Selected category does not match transaction type.")
        }
        if (!category.isActive && existing.categoryId != category.id) {
            return@withLock RecurringSaveResult.ValidationError("Selected category is inactive. Choose an active category.")
        }

        var resolvedSourceId: Long? = null
        var resolvedSourceName: String? = null
        if (type == TransactionType.INCOME && incomeSourceId != null) {
            val sourceDao = incomeSourceDao
                ?: return@withLock RecurringSaveResult.ValidationError("Income sources are unavailable.")
            val source = sourceDao.getIncomeSourceById(incomeSourceId)
                ?: return@withLock RecurringSaveResult.ValidationError("Selected income source was not found.")
            if (!source.isActive && existing.incomeSourceId != source.id) {
                return@withLock RecurringSaveResult.ValidationError("Selected income source is inactive. Choose an active source.")
            }
            resolvedSourceId = source.id
            resolvedSourceName = source.name
        }

        val normalizedStart = DateTimeFormatter.startOfDayLocal(startDateMillis)
        val normalizedEnd = endDateMillis?.let { DateTimeFormatter.startOfDayLocal(it) }
        val normalizedWeekdays = normalizeWeekdaysForFrequency(frequency, weekdaysCsv)

        if (nextDueDateOverrideMillis != null) {
            val normalizedOverride = DateTimeFormatter.startOfDayLocal(nextDueDateOverrideMillis)
            if (normalizedOverride < normalizedStart) {
                return@withLock RecurringSaveResult.ValidationError("Next due date cannot be before start date.")
            }
            if (normalizedEnd != null && normalizedOverride > normalizedEnd) {
                return@withLock RecurringSaveResult.ValidationError("Next due date cannot be after end date.")
            }
        }

        val resolvedNextDue = if (nextDueDateOverrideMillis != null) {
            DateTimeFormatter.startOfDayLocal(nextDueDateOverrideMillis)
        } else {
            val scheduleChanged = existing.frequency != frequency ||
                existing.customInterval != customInterval.coerceAtLeast(1) ||
                existing.customUnit != customUnit ||
                existing.weekdaysCsv != normalizedWeekdays ||
                existing.dayOfMonth != dayOfMonth.coerceIn(1, 31) ||
                existing.monthOfYear != monthOfYear.coerceIn(1, 12) ||
                existing.startDateMillis != normalizedStart ||
                existing.endDateMillis != normalizedEnd

            if (scheduleChanged || existing.nextDueDateMillis == null) {
                var candidate = RecurringScheduleCalculator.computeInitialDueDateMillis(
                    frequency = frequency,
                    startDateMillis = normalizedStart,
                    endDateMillis = normalizedEnd,
                    weekdaysCsv = normalizedWeekdays,
                    dayOfMonth = dayOfMonth.coerceIn(1, 31),
                    monthOfYear = monthOfYear.coerceIn(1, 12)
                )
                val lastProcessed = existing.lastProcessedDueMillis
                val tempProbe = existing.copy(
                    frequency = frequency,
                    customInterval = customInterval.coerceAtLeast(1),
                    customUnit = customUnit,
                    weekdaysCsv = normalizedWeekdays,
                    dayOfMonth = dayOfMonth.coerceIn(1, 31),
                    monthOfYear = monthOfYear.coerceIn(1, 12),
                    startDateMillis = normalizedStart,
                    endDateMillis = normalizedEnd
                )
                var guard = 0
                while (candidate != null && lastProcessed != null && candidate <= lastProcessed && guard < 400) {
                    candidate = RecurringScheduleCalculator.computeNextOccurrenceAfter(tempProbe, candidate)
                    guard++
                }
                candidate
            } else {
                val cur = existing.nextDueDateMillis
                if (normalizedEnd != null && cur > normalizedEnd) null else cur
            }
        }

        val resolvedStatus = when {
            resolvedNextDue == null -> RecurringStatus.COMPLETED
            isPaused -> RecurringStatus.PAUSED
            else -> RecurringStatus.ACTIVE
        }

        val updated = existing.copy(
            title = title.trim(),
            type = type,
            amountRupees = amountRupees,
            walletId = wallet.id,
            categoryId = category.id,
            categoryNameSnapshot = category.name,
            incomeSourceId = resolvedSourceId,
            incomeSourceNameSnapshot = resolvedSourceName,
            description = description?.trim()?.takeIf { it.isNotEmpty() },
            frequency = frequency,
            customInterval = customInterval.coerceAtLeast(1),
            customUnit = customUnit,
            weekdaysCsv = normalizedWeekdays,
            dayOfMonth = dayOfMonth.coerceIn(1, 31),
            monthOfYear = monthOfYear.coerceIn(1, 12),
            startDateMillis = normalizedStart,
            endDateMillis = normalizedEnd,
            nextDueDateMillis = resolvedNextDue,
            recordingMethod = recordingMethod,
            reminderEnabled = reminderEnabled,
            reminderHour = reminderHour.coerceIn(0, 23),
            reminderMinute = reminderMinute.coerceIn(0, 59),
            soundEnabled = soundEnabled,
            status = resolvedStatus,
            updatedAtMillis = clock()
        )
        recurringDao.updateSchedule(updated)
        onSchedulesMutated()
        RecurringSaveResult.Success(recurringId)
    }

    suspend fun pauseSchedule(recurringId: Long): RecurringActionResult = operationMutex.withLock {
        val existing = recurringDao.getScheduleById(recurringId)
            ?: return@withLock RecurringActionResult.NotFound
        if (existing.status == RecurringStatus.COMPLETED) {
            return@withLock RecurringActionResult.ValidationError("Completed schedule cannot be paused.")
        }
        recurringDao.updateSchedule(
            existing.copy(
                status = RecurringStatus.PAUSED,
                updatedAtMillis = clock()
            )
        )
        onSchedulesMutated()
        RecurringActionResult.Success("Recurring transaction paused.")
    }

    suspend fun resumeSchedule(recurringId: Long): RecurringActionResult = operationMutex.withLock {
        val existing = recurringDao.getScheduleById(recurringId)
            ?: return@withLock RecurringActionResult.NotFound

        val todayStart = DateTimeFormatter.startOfDayLocal(clock())
        var cursor = existing.nextDueDateMillis
        var guard = 0
        while (cursor != null && cursor < todayStart && guard < 400) {
            cursor = RecurringScheduleCalculator.computeNextOccurrenceAfter(existing, cursor)
            guard++
        }
        val endLimit = existing.endDateMillis?.let { DateTimeFormatter.startOfDayLocal(it) }
        val resolvedNext = if (cursor != null && endLimit != null && cursor > endLimit) null else cursor

        val newStatus = if (resolvedNext == null) RecurringStatus.COMPLETED else RecurringStatus.ACTIVE
        recurringDao.updateSchedule(
            existing.copy(
                nextDueDateMillis = resolvedNext,
                status = newStatus,
                updatedAtMillis = clock()
            )
        )
        onSchedulesMutated()
        val msg = if (newStatus == RecurringStatus.COMPLETED) {
            "Schedule end date has already passed; marked completed."
        } else {
            "Recurring transaction resumed."
        }
        RecurringActionResult.Success(msg)
    }

    suspend fun updateRecordingMethod(
        recurringId: Long,
        recordingMethod: RecurringRecordingMethod
    ): RecurringActionResult = operationMutex.withLock {
        val existing = recurringDao.getScheduleById(recurringId)
            ?: return@withLock RecurringActionResult.NotFound
        recurringDao.updateSchedule(
            existing.copy(
                recordingMethod = recordingMethod,
                updatedAtMillis = clock()
            )
        )
        onSchedulesMutated()
        RecurringActionResult.Success("Recording method updated to ${recordingMethod.label}.")
    }

    suspend fun updateNextDueDate(
        recurringId: Long,
        newNextDueDateMillis: Long
    ): RecurringActionResult = operationMutex.withLock {
        val existing = recurringDao.getScheduleById(recurringId)
            ?: return@withLock RecurringActionResult.NotFound
        val normalized = DateTimeFormatter.startOfDayLocal(newNextDueDateMillis)
        if (normalized < DateTimeFormatter.startOfDayLocal(existing.startDateMillis)) {
            return@withLock RecurringActionResult.ValidationError("Next due date cannot be before start date.")
        }
        val endLimit = existing.endDateMillis?.let { DateTimeFormatter.startOfDayLocal(it) }
        if (endLimit != null && normalized > endLimit) {
            return@withLock RecurringActionResult.ValidationError("Next due date cannot be after end date.")
        }
        val newStatus = if (existing.status == RecurringStatus.COMPLETED) RecurringStatus.ACTIVE else existing.status
        recurringDao.updateSchedule(
            existing.copy(
                nextDueDateMillis = normalized,
                status = newStatus,
                updatedAtMillis = clock()
            )
        )
        onSchedulesMutated()
        RecurringActionResult.Success("Next due date updated to ${DateTimeFormatter.formatDate(normalized)}.")
    }

    suspend fun deleteSchedulePreservingTransactions(recurringId: Long): RecurringActionResult =
        operationMutex.withLock {
            val execIdsToCancel = recurringDao.observeExecutionsForSchedule(recurringId).first().map { it.id }
            val deleted = recurringDao.deleteScheduleById(recurringId)
            if (deleted == 0) {
                return@withLock RecurringActionResult.NotFound
            }
            execIdsToCancel.forEach { reminderDispatcher.cancelNotificationForExecution(it) }
            onSchedulesMutated()
            RecurringActionResult.Success("Recurring schedule deleted. Previously recorded transactions were preserved.")
        }

    suspend fun updateSettings(
        notificationsEnabled: Boolean,
        defaultReminderHour: Int,
        defaultReminderMinute: Int,
        soundEnabled: Boolean,
        preferredLanguage: ReportLanguage,
        catchUpAllMissed: Boolean = true
    ) = operationMutex.withLock {
        recurringDao.upsertSettings(
            RecurringSettingsEntity(
                id = RecurringSettingsEntity.SINGLETON_ID,
                notificationsEnabled = notificationsEnabled,
                defaultReminderHour = defaultReminderHour.coerceIn(0, 23),
                defaultReminderMinute = defaultReminderMinute.coerceIn(0, 59),
                soundEnabled = soundEnabled,
                preferredLanguage = preferredLanguage,
                catchUpAllMissed = catchUpAllMissed,
                updatedAtMillis = clock()
            )
        )
        onSchedulesMutated()
    }

    suspend fun setPreferredLanguage(language: ReportLanguage) = operationMutex.withLock {
        val current = recurringDao.getSettings() ?: RecurringSettingsEntity()
        recurringDao.upsertSettings(
            current.copy(
                id = RecurringSettingsEntity.SINGLETON_ID,
                preferredLanguage = language,
                updatedAtMillis = clock()
            )
        )
    }

    suspend fun reconcileDueSchedules(nowMillis: Long = clock()): RecurringReconcileSummary =
        operationMutex.withLock {
            val todayDayStart = DateTimeFormatter.startOfDayLocal(nowMillis)
            val globalSettings = recurringDao.getSettings() ?: RecurringSettingsEntity()
            val allWallets = walletDao.getAllWalletsOnce().associateBy { it.id }

            var autoRecordedCount = 0
            var remindersQueuedCount = 0
            var notificationsPostedCount = 0
            var failedCount = 0

            // 1. Wake up expired snoozes & promote past pending reminders to OVERDUE,
            // plus dispatch today's notifications once reminderHour:reminderMinute arrives.
            val existingOpenExecs = recurringDao.getExecutionsByStatusesOnce(
                listOf(
                    RecurringExecutionStatus.PENDING_CONFIRMATION,
                    RecurringExecutionStatus.OVERDUE,
                    RecurringExecutionStatus.SNOOZED
                )
            )
            val activeSchedulesMap = recurringDao.getAllSchedulesOnce().associateBy { it.id }

            existingOpenExecs.forEach { exec ->
                val parentSchedule = exec.recurringId?.let { activeSchedulesMap[it] }
                val isPastDay = exec.scheduledDateMillis < todayDayStart

                if (exec.status == RecurringExecutionStatus.SNOOZED) {
                    val snoozeUntil = exec.snoozedUntilMillis
                    if (snoozeUntil != null && snoozeUntil <= nowMillis) {
                        val wokenStatus = if (isPastDay) {
                            RecurringExecutionStatus.OVERDUE
                        } else {
                            RecurringExecutionStatus.PENDING_CONFIRMATION
                        }
                        val notifResult = dispatchNotificationIfEligible(
                            schedule = parentSchedule,
                            execution = exec,
                            globalSettings = globalSettings,
                            isOverdue = isPastDay,
                            isAutoRecordedNotice = false
                        )
                        if (notifResult == NotificationDeliveryStatus.POSTED) notificationsPostedCount++
                        recurringDao.updateExecution(
                            exec.copy(
                                status = wokenStatus,
                                snoozedUntilMillis = null,
                                notificationPostedAtMillis = if (notifResult == NotificationDeliveryStatus.POSTED) nowMillis else exec.notificationPostedAtMillis,
                                notificationStatus = notifResult,
                                updatedAtMillis = nowMillis
                            )
                        )
                    }
                } else {
                    var updatedStatus = exec.status
                    if (exec.status == RecurringExecutionStatus.PENDING_CONFIRMATION && isPastDay) {
                        updatedStatus = RecurringExecutionStatus.OVERDUE
                    }
                    var notifTime = exec.notificationPostedAtMillis
                    var notifStatus = exec.notificationStatus

                    if (notifTime == null && parentSchedule != null) {
                        val triggerAt = RecurringScheduleCalculator.dueReminderTimestampMillis(
                            dueDayStartMillis = exec.scheduledDateMillis,
                            reminderHour = parentSchedule.reminderHour,
                            reminderMinute = parentSchedule.reminderMinute
                        )
                        if (isPastDay || nowMillis >= triggerAt) {
                            notifStatus = dispatchNotificationIfEligible(
                                schedule = parentSchedule,
                                execution = exec,
                                globalSettings = globalSettings,
                                isOverdue = isPastDay,
                                isAutoRecordedNotice = false
                            )
                            if (notifStatus == NotificationDeliveryStatus.POSTED) {
                                notifTime = nowMillis
                                notificationsPostedCount++
                            }
                        }
                    }

                    if (updatedStatus != exec.status || notifTime != exec.notificationPostedAtMillis || notifStatus != exec.notificationStatus) {
                        recurringDao.updateExecution(
                            exec.copy(
                                status = updatedStatus,
                                notificationPostedAtMillis = notifTime,
                                notificationStatus = notifStatus,
                                updatedAtMillis = nowMillis
                            )
                        )
                    }
                }
            }

            // 2. Materialize newly due occurrences for ACTIVE schedules (supports catch-up after offline gap).
            val activeSchedules = recurringDao.getSchedulesByStatusOnce(RecurringStatus.ACTIVE)
            for (schedule in activeSchedules) {
                val endLimit = schedule.endDateMillis?.let { DateTimeFormatter.startOfDayLocal(it) }
                val currentNext = schedule.nextDueDateMillis?.let { DateTimeFormatter.startOfDayLocal(it) }
                if (currentNext == null || (endLimit != null && currentNext > endLimit)) {
                    recurringDao.updateSchedule(
                        schedule.copy(
                            status = RecurringStatus.COMPLETED,
                            nextDueDateMillis = null,
                            updatedAtMillis = nowMillis
                        )
                    )
                    continue
                }

                val (rawDueDates, remainingNextDue) = RecurringScheduleCalculator.collectDueOccurrencesUpTo(
                    schedule = schedule,
                    asOfDayStartMillis = todayDayStart
                )
                if (rawDueDates.isEmpty()) continue

                val dueDatesToProcess = if (globalSettings.catchUpAllMissed) {
                    rawDueDates
                } else {
                    listOf(rawDueDates.last())
                }

                val walletName = schedule.walletId?.let { allWallets[it]?.name } ?: "Wallet unavailable"

                for (dueDateMillis in dueDatesToProcess) {
                    val alreadyExists = recurringDao.getExecutionForOccurrence(schedule.id, dueDateMillis) != null
                    if (alreadyExists) continue

                    val isPastDay = dueDateMillis < todayDayStart
                    val initialStatus = when (schedule.recordingMethod) {
                        RecurringRecordingMethod.AUTOMATIC -> RecurringExecutionStatus.AUTO_RECORDED
                        RecurringRecordingMethod.REMINDER_CONFIRMATION ->
                            if (isPastDay) RecurringExecutionStatus.OVERDUE else RecurringExecutionStatus.PENDING_CONFIRMATION
                    }

                    val claimedRow = RecurringExecutionEntity(
                        recurringId = schedule.id,
                        scheduledDateMillis = dueDateMillis,
                        status = initialStatus,
                        recordingMethodSnapshot = schedule.recordingMethod,
                        transactionId = null,
                        amountRupeesSnapshot = schedule.amountRupees,
                        typeSnapshot = schedule.type,
                        titleSnapshot = schedule.title,
                        walletNameSnapshot = walletName,
                        categoryNameSnapshot = schedule.categoryNameSnapshot,
                        notificationPostedAtMillis = null,
                        notificationStatus = NotificationDeliveryStatus.NOT_APPLICABLE,
                        snoozedUntilMillis = null,
                        resolvedAtMillis = null,
                        failureReason = null,
                        createdAtMillis = nowMillis,
                        updatedAtMillis = nowMillis
                    )
                    val insertedExecId = recurringDao.insertExecutionIgnore(claimedRow)
                    if (insertedExecId <= 0L) {
                        // Unique occurrence constraint prevented duplicate execution.
                        continue
                    }

                    val claimedWithId = claimedRow.copy(id = insertedExecId)

                    if (schedule.recordingMethod == RecurringRecordingMethod.AUTOMATIC) {
                        val saveOutcome = transactionRepository.addTransaction(
                            type = schedule.type,
                            amountRupees = schedule.amountRupees,
                            walletId = schedule.walletId,
                            categoryId = schedule.categoryId,
                            transactionDateMillis = dueDateMillis,
                            description = buildAutoTransactionDescription(schedule),
                            allowNegativeBalance = true,
                            incomeSourceId = schedule.incomeSourceId,
                            allowInactiveCatalogReferences = true
                        )

                        when (saveOutcome) {
                            is TransactionSaveResult.Success -> {
                                autoRecordedCount++
                                if (schedule.type == TransactionType.INCOME) {
                                    incomeAllocationHook.evaluateIncomeOnAutoRecord(saveOutcome.transactionId)
                                }
                                val triggerAt = RecurringScheduleCalculator.dueReminderTimestampMillis(
                                    dueDayStartMillis = dueDateMillis,
                                    reminderHour = schedule.reminderHour,
                                    reminderMinute = schedule.reminderMinute
                                )
                                val shouldNotifyAuto = schedule.reminderEnabled &&
                                    globalSettings.notificationsEnabled &&
                                    (isPastDay || nowMillis >= triggerAt)
                                val notifStatus = if (shouldNotifyAuto) {
                                    dispatchNotificationIfEligible(
                                        schedule = schedule,
                                        execution = claimedWithId,
                                        globalSettings = globalSettings,
                                        isOverdue = false,
                                        isAutoRecordedNotice = true
                                    )
                                } else {
                                    NotificationDeliveryStatus.NOT_APPLICABLE
                                }
                                if (notifStatus == NotificationDeliveryStatus.POSTED) notificationsPostedCount++

                                recurringDao.updateExecution(
                                    claimedWithId.copy(
                                        status = RecurringExecutionStatus.AUTO_RECORDED,
                                        transactionId = saveOutcome.transactionId,
                                        notificationPostedAtMillis = if (notifStatus == NotificationDeliveryStatus.POSTED) nowMillis else null,
                                        notificationStatus = notifStatus,
                                        resolvedAtMillis = nowMillis,
                                        updatedAtMillis = nowMillis
                                    )
                                )
                            }

                            is TransactionSaveResult.ValidationError -> {
                                failedCount++
                                recurringDao.updateExecution(
                                    claimedWithId.copy(
                                        status = RecurringExecutionStatus.FAILED,
                                        failureReason = saveOutcome.message,
                                        resolvedAtMillis = nowMillis,
                                        updatedAtMillis = nowMillis
                                    )
                                )
                            }

                            is TransactionSaveResult.NegativeBalanceWarning,
                            TransactionSaveResult.NotFound -> {
                                failedCount++
                                recurringDao.updateExecution(
                                    claimedWithId.copy(
                                        status = RecurringExecutionStatus.FAILED,
                                        failureReason = "Unable to record transaction for wallet.",
                                        resolvedAtMillis = nowMillis,
                                        updatedAtMillis = nowMillis
                                    )
                                )
                            }
                        }
                    } else {
                        remindersQueuedCount++
                        val triggerAt = RecurringScheduleCalculator.dueReminderTimestampMillis(
                            dueDayStartMillis = dueDateMillis,
                            reminderHour = schedule.reminderHour,
                            reminderMinute = schedule.reminderMinute
                        )
                        val shouldNotifyNow = isPastDay || nowMillis >= triggerAt
                        val notifStatus = if (shouldNotifyNow) {
                            dispatchNotificationIfEligible(
                                schedule = schedule,
                                execution = claimedWithId,
                                globalSettings = globalSettings,
                                isOverdue = isPastDay,
                                isAutoRecordedNotice = false
                            )
                        } else {
                            NotificationDeliveryStatus.NOT_APPLICABLE
                        }
                        if (notifStatus == NotificationDeliveryStatus.POSTED) notificationsPostedCount++

                        recurringDao.updateExecution(
                            claimedWithId.copy(
                                notificationPostedAtMillis = if (notifStatus == NotificationDeliveryStatus.POSTED) nowMillis else null,
                                notificationStatus = notifStatus,
                                updatedAtMillis = nowMillis
                            )
                        )
                    }
                }

                val newStatus = if (remainingNextDue == null) RecurringStatus.COMPLETED else RecurringStatus.ACTIVE
                recurringDao.updateSchedule(
                    schedule.copy(
                        nextDueDateMillis = remainingNextDue,
                        lastProcessedDueMillis = rawDueDates.last(),
                        status = newStatus,
                        updatedAtMillis = nowMillis
                    )
                )
            }

            if (autoRecordedCount > 0 || remindersQueuedCount > 0 || notificationsPostedCount > 0) {
                onSchedulesMutated()
            }

            RecurringReconcileSummary(
                autoRecordedCount = autoRecordedCount,
                remindersQueuedCount = remindersQueuedCount,
                notificationsPostedCount = notificationsPostedCount,
                failedCount = failedCount
            )
        }

    suspend fun confirmExecution(
        executionId: Long,
        overrideDateMillis: Long? = null
    ): RecurringActionResult = operationMutex.withLock {
        val exec = recurringDao.getExecutionById(executionId)
            ?: return@withLock RecurringActionResult.NotFound

        if (exec.status == RecurringExecutionStatus.AUTO_RECORDED ||
            exec.status == RecurringExecutionStatus.CONFIRMED_RECORDED ||
            exec.transactionId != null
        ) {
            return@withLock RecurringActionResult.ValidationError("This occurrence has already been recorded.")
        }
        if (exec.status == RecurringExecutionStatus.SKIPPED) {
            return@withLock RecurringActionResult.ValidationError("Skipped occurrences cannot be confirmed.")
        }

        val schedule = exec.recurringId?.let { recurringDao.getScheduleById(it) }
            ?: return@withLock RecurringActionResult.ValidationError(
                "Original recurring schedule was deleted; create a manual transaction instead."
            )

        val recordDate = DateTimeFormatter.startOfDayLocal(overrideDateMillis ?: exec.scheduledDateMillis)
        val saveOutcome = transactionRepository.addTransaction(
            type = schedule.type,
            amountRupees = schedule.amountRupees,
            walletId = schedule.walletId,
            categoryId = schedule.categoryId,
            transactionDateMillis = recordDate,
            description = buildAutoTransactionDescription(schedule),
            allowNegativeBalance = true,
            incomeSourceId = schedule.incomeSourceId,
            allowInactiveCatalogReferences = true
        )

        return@withLock when (saveOutcome) {
            is TransactionSaveResult.Success -> {
                if (schedule.type == TransactionType.INCOME) {
                    incomeAllocationHook.evaluateIncomeOnAutoRecord(saveOutcome.transactionId)
                }
                val now = clock()
                recurringDao.updateExecution(
                    exec.copy(
                        status = RecurringExecutionStatus.CONFIRMED_RECORDED,
                        transactionId = saveOutcome.transactionId,
                        snoozedUntilMillis = null,
                        resolvedAtMillis = now,
                        failureReason = null,
                        updatedAtMillis = now
                    )
                )
                reminderDispatcher.cancelNotificationForExecution(executionId)
                RecurringActionResult.Success(
                    message = "Confirmed and recorded ${schedule.title}.",
                    transactionId = saveOutcome.transactionId
                )
            }

            is TransactionSaveResult.ValidationError ->
                RecurringActionResult.ValidationError(saveOutcome.message)

            is TransactionSaveResult.NegativeBalanceWarning,
            TransactionSaveResult.NotFound ->
                RecurringActionResult.ValidationError("Unable to record transaction for selected wallet.")
        }
    }

    suspend fun skipExecution(executionId: Long): RecurringActionResult = operationMutex.withLock {
        val exec = recurringDao.getExecutionById(executionId)
            ?: return@withLock RecurringActionResult.NotFound
        if (exec.status == RecurringExecutionStatus.AUTO_RECORDED ||
            exec.status == RecurringExecutionStatus.CONFIRMED_RECORDED ||
            exec.transactionId != null
        ) {
            return@withLock RecurringActionResult.ValidationError("Recorded occurrence cannot be skipped.")
        }
        val now = clock()
        recurringDao.updateExecution(
            exec.copy(
                status = RecurringExecutionStatus.SKIPPED,
                snoozedUntilMillis = null,
                resolvedAtMillis = now,
                updatedAtMillis = now
            )
        )
        reminderDispatcher.cancelNotificationForExecution(executionId)
        onSchedulesMutated()
        RecurringActionResult.Success("Occurrence skipped without recording a transaction.")
    }

    suspend fun snoozeExecution(
        executionId: Long,
        snoozeMinutes: Long
    ): RecurringActionResult = operationMutex.withLock {
        if (snoozeMinutes <= 0L) {
            return@withLock RecurringActionResult.ValidationError("Snooze duration must be greater than zero.")
        }
        val exec = recurringDao.getExecutionById(executionId)
            ?: return@withLock RecurringActionResult.NotFound
        if (exec.status == RecurringExecutionStatus.AUTO_RECORDED ||
            exec.status == RecurringExecutionStatus.CONFIRMED_RECORDED ||
            exec.status == RecurringExecutionStatus.SKIPPED ||
            exec.transactionId != null
        ) {
            return@withLock RecurringActionResult.ValidationError("Only pending reminders can be snoozed.")
        }
        val now = clock()
        val until = now + snoozeMinutes * 60_000L
        recurringDao.updateExecution(
            exec.copy(
                status = RecurringExecutionStatus.SNOOZED,
                snoozedUntilMillis = until,
                notificationPostedAtMillis = null,
                updatedAtMillis = now
            )
        )
        reminderDispatcher.cancelNotificationForExecution(executionId)
        onSchedulesMutated()
        RecurringActionResult.Success("Reminder snoozed for $snoozeMinutes minutes.")
    }

    suspend fun retryFailedExecution(executionId: Long): RecurringActionResult = operationMutex.withLock {
        val exec = recurringDao.getExecutionById(executionId)
            ?: return@withLock RecurringActionResult.NotFound
        if (exec.status != RecurringExecutionStatus.FAILED) {
            return@withLock RecurringActionResult.ValidationError("Only failed occurrences can be retried.")
        }
        val schedule = exec.recurringId?.let { recurringDao.getScheduleById(it) }
            ?: return@withLock RecurringActionResult.ValidationError("Original schedule was deleted.")

        val saveOutcome = transactionRepository.addTransaction(
            type = schedule.type,
            amountRupees = schedule.amountRupees,
            walletId = schedule.walletId,
            categoryId = schedule.categoryId,
            transactionDateMillis = exec.scheduledDateMillis,
            description = buildAutoTransactionDescription(schedule),
            allowNegativeBalance = true,
            incomeSourceId = schedule.incomeSourceId,
            allowInactiveCatalogReferences = true
        )
        return@withLock when (saveOutcome) {
            is TransactionSaveResult.Success -> {
                if (schedule.type == TransactionType.INCOME) {
                    incomeAllocationHook.evaluateIncomeOnAutoRecord(saveOutcome.transactionId)
                }
                val now = clock()
                recurringDao.updateExecution(
                    exec.copy(
                        status = RecurringExecutionStatus.AUTO_RECORDED,
                        transactionId = saveOutcome.transactionId,
                        failureReason = null,
                        resolvedAtMillis = now,
                        updatedAtMillis = now
                    )
                )
                RecurringActionResult.Success("Recorded ${schedule.title}.", saveOutcome.transactionId)
            }
            is TransactionSaveResult.ValidationError ->
                RecurringActionResult.ValidationError(saveOutcome.message)
            else ->
                RecurringActionResult.ValidationError("Retry failed: check wallet/category status.")
        }
    }

    suspend fun computeNextWakeupDelayMillis(nowMillis: Long = clock()): Long? {
        val activeSchedules = recurringDao.getSchedulesByStatusOnce(RecurringStatus.ACTIVE)
        val todayStart = DateTimeFormatter.startOfDayLocal(nowMillis)

        val candidateInstants = mutableListOf<Long>()
        activeSchedules.forEach { schedule ->
            val nextDue = schedule.nextDueDateMillis ?: return@forEach
            val instant = if (schedule.recordingMethod == RecurringRecordingMethod.AUTOMATIC) {
                if (nextDue <= todayStart) nowMillis + 1_000L else DateTimeFormatter.startOfDayLocal(nextDue)
            } else {
                RecurringScheduleCalculator.dueReminderTimestampMillis(
                    dueDayStartMillis = nextDue,
                    reminderHour = schedule.reminderHour,
                    reminderMinute = schedule.reminderMinute
                )
            }
            candidateInstants.add(instant)
        }

        val snoozedExecs = recurringDao.getExecutionsByStatusesOnce(listOf(RecurringExecutionStatus.SNOOZED))
        snoozedExecs.forEach { exec ->
            exec.snoozedUntilMillis?.let { candidateInstants.add(it) }
        }

        val earliest = candidateInstants.minOrNull() ?: return null
        return (earliest - nowMillis).coerceAtLeast(5_000L)
    }

    private fun dispatchNotificationIfEligible(
        schedule: RecurringTransactionEntity?,
        execution: RecurringExecutionEntity,
        globalSettings: RecurringSettingsEntity,
        isOverdue: Boolean,
        isAutoRecordedNotice: Boolean
    ): NotificationDeliveryStatus {
        if (!globalSettings.notificationsEnabled || (schedule != null && !schedule.reminderEnabled)) {
            return NotificationDeliveryStatus.SKIPPED_DISABLED
        }
        val sound = globalSettings.soundEnabled && (schedule?.soundEnabled ?: true)
        return reminderDispatcher.dispatchReminder(
            RecurringReminderPayload(
                recurringId = execution.recurringId ?: 0L,
                executionId = execution.id,
                title = execution.titleSnapshot,
                type = execution.typeSnapshot,
                amountRupees = execution.amountRupeesSnapshot,
                walletName = execution.walletNameSnapshot,
                categoryName = execution.categoryNameSnapshot,
                scheduledDateMillis = execution.scheduledDateMillis,
                isOverdue = isOverdue,
                isAutoRecordedNotice = isAutoRecordedNotice,
                soundEnabled = sound
            )
        )
    }

    private fun buildAutoTransactionDescription(schedule: RecurringTransactionEntity): String {
        val custom = schedule.description?.trim()?.takeIf { it.isNotEmpty() }
        return if (custom != null) {
            "${schedule.title} — $custom"
        } else {
            "${schedule.title} (Recurring)"
        }
    }

    private fun normalizeWeekdaysForFrequency(frequency: RecurringFrequency, weekdaysCsv: String): String {
        if (frequency != RecurringFrequency.WEEKLY) return ""
        return RecurringScheduleCalculator.formatWeekdaysCsv(
            RecurringScheduleCalculator.parseWeekdaysCsv(weekdaysCsv)
        )
    }

    private fun validateInputs(
        title: String,
        type: TransactionType,
        amountRupees: Long,
        walletId: Long?,
        categoryId: Long?,
        frequency: RecurringFrequency,
        customInterval: Int,
        weekdaysCsv: String,
        dayOfMonth: Int,
        monthOfYear: Int,
        startDateMillis: Long,
        endDateMillis: Long?
    ): String? {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return "Title cannot be empty."
        if (trimmedTitle.length > 60) return "Title must be 60 characters or fewer."
        if (type != TransactionType.INCOME && type != TransactionType.EXPENSE) {
            return "Recurring transaction type must be Income or Expense."
        }
        if (amountRupees <= 0L) return "Amount must be greater than zero."
        if (walletId == null || walletId <= 0L) return "Please select a wallet."
        if (categoryId == null || categoryId <= 0L) return "Please select a category."
        if (frequency == RecurringFrequency.WEEKLY &&
            RecurringScheduleCalculator.parseWeekdaysCsv(weekdaysCsv).isEmpty()
        ) {
            return "Select at least one weekday for weekly schedule."
        }
        if (dayOfMonth !in 1..31) return "Day of month must be between 1 and 31."
        if (monthOfYear !in 1..12) return "Month of year must be between 1 and 12."
        if (frequency == RecurringFrequency.CUSTOM && customInterval !in 1..3650) {
            return "Custom repeat interval must be between 1 and 3650."
        }
        if (endDateMillis != null &&
            DateTimeFormatter.startOfDayLocal(endDateMillis) < DateTimeFormatter.startOfDayLocal(startDateMillis)
        ) {
            return "End date cannot be earlier than start date."
        }
        return null
    }
}
