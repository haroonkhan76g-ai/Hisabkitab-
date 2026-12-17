package com.hisabkitab.app.repositories

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.hisabkitab.app.BuildConfig
import com.hisabkitab.app.database.DatabaseTransactionRunner
import com.hisabkitab.app.database.HisabKitabDatabase
import com.hisabkitab.app.database.dao.BudgetDao
import com.hisabkitab.app.database.dao.CategoryDao
import com.hisabkitab.app.database.dao.IncomeSourceDao
import com.hisabkitab.app.database.dao.PocketMoneyDao
import com.hisabkitab.app.database.dao.RecurringDao
import com.hisabkitab.app.database.dao.ReportDao
import com.hisabkitab.app.database.dao.SavingsDao
import com.hisabkitab.app.database.dao.SavingsGoalDao
import com.hisabkitab.app.database.dao.TransactionDao
import com.hisabkitab.app.database.dao.WalletDao
import com.hisabkitab.app.models.BackupConstants
import com.hisabkitab.app.models.BackupCreateOutcome
import com.hisabkitab.app.models.BackupErrorReason
import com.hisabkitab.app.models.BackupHistoryEntry
import com.hisabkitab.app.models.BackupInspectionResult
import com.hisabkitab.app.models.BackupManifest
import com.hisabkitab.app.models.BackupPayload
import com.hisabkitab.app.models.BackupRestoreOutcome
import com.hisabkitab.app.models.BackupUserSettingsSnapshot
import com.hisabkitab.app.models.BackupVerificationStatus
import com.hisabkitab.app.models.BudgetSettingsEntity
import com.hisabkitab.app.models.GeneratedReportHistoryEntity
import com.hisabkitab.app.models.PocketMoneyAccountEntity
import com.hisabkitab.app.models.PocketMoneySettingsEntity
import com.hisabkitab.app.models.RecurringSettingsEntity
import com.hisabkitab.app.models.ReportPreferencesEntity
import com.hisabkitab.app.models.SavingsSettingsEntity
import com.hisabkitab.app.settings.BackupHistorySource
import com.hisabkitab.app.settings.FinancialReminderStorage
import com.hisabkitab.app.settings.NotificationPreferencesSource
import com.hisabkitab.app.utilities.BackupArchiveEngine
import com.hisabkitab.app.utilities.HisabKitabNotificationCenter
import com.hisabkitab.app.workers.FinancialReminderWorkScheduler
import com.hisabkitab.app.workers.RecurringWorkScheduler
import com.hisabkitab.app.workers.ReportScheduleManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

interface BackupDocumentGateway {
    fun openInputStream(uriString: String): InputStream?
    fun openOutputStream(uriString: String): OutputStream?
    fun persistReadPermissionBestEffort(uriString: String)
    fun resolveDisplayName(uriString: String): String
    fun resolveDestinationLabel(uriString: String): String
    fun resolveFileSizeBytes(uriString: String): Long?
    fun prepareFileProviderShareUri(sourceInputStream: InputStream, fileName: String): String?
    fun doesLocalPathExist(pathOrUri: String?): Boolean
}

interface BackupDatabaseIntegrityChecker {
    fun verifyDatabaseReadable()
    fun verifyNoForeignKeyViolations()
}

interface BackupPostRestoreSynchronizer {
    suspend fun resyncAfterRestore(reportPreferences: ReportPreferencesEntity?)
}

class AndroidBackupDocumentGateway(
    private val context: Context
) : BackupDocumentGateway {

    override fun openInputStream(uriString: String): InputStream? =
        runCatching {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                val file = File(uri.path!!)
                if (file.exists() && file.canRead()) FileInputStream(file) else null
            } else {
                context.contentResolver.openInputStream(uri)
            }
        }.getOrNull()

    override fun openOutputStream(uriString: String): OutputStream? =
        runCatching {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                val file = File(uri.path!!)
                file.parentFile?.mkdirs()
                FileOutputStream(file, false)
            } else {
                context.contentResolver.openOutputStream(uri, "wt")
                    ?: context.contentResolver.openOutputStream(uri, "w")
                    ?: context.contentResolver.openOutputStream(uri)
            }
        }.getOrNull()

    override fun persistReadPermissionBestEffort(uriString: String) {
        runCatching {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "content") {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
        }
    }

    override fun resolveDisplayName(uriString: String): String {
        val uri = Uri.parse(uriString)
        if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
            return File(uri.path!!).name
        }
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        val name = cursor.getString(idx)
                        if (!name.isNullOrBlank()) return name
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "HisabKitab_Backup.zip"
    }

    override fun resolveDestinationLabel(uriString: String): String {
        val uri = Uri.parse(uriString)
        if (uri.scheme == "file") return "Device Storage"
        val authority = uri.authority.orEmpty().lowercase(Locale.ROOT)
        return when {
            "docs.storage" in authority || "google" in authority && "drive" in authority ->
                "Google Drive (Document Provider)"
            "downloads" in authority -> "Downloads Folder"
            "externalstorage" in authority -> "Device / SD Storage"
            else -> "Selected Storage Provider"
        }
    }

    override fun resolveFileSizeBytes(uriString: String): Long? {
        val uri = Uri.parse(uriString)
        if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
            val f = File(uri.path!!)
            return if (f.exists()) f.length() else null
        }
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !cursor.isNull(idx)) {
                        val size = cursor.getLong(idx)
                        if (size > 0L) return size
                    }
                }
            }
        }
        return null
    }

    override fun prepareFileProviderShareUri(sourceInputStream: InputStream, fileName: String): String? =
        runCatching {
            val shareDir = File(context.cacheDir, "backups").apply { mkdirs() }
            // Clean older cached share copies before placing the current one
            shareDir.listFiles()?.forEach { old -> old.delete() }
            val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                .ifBlank { "HisabKitab_Backup.zip" }
            val target = File(shareDir, safeName)
            sourceInputStream.use { input ->
                FileOutputStream(target).use { output ->
                    input.copyTo(output)
                }
            }
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                target
            ).toString()
        }.getOrNull()

    override fun doesLocalPathExist(pathOrUri: String?): Boolean {
        if (pathOrUri.isNullOrBlank()) return false
        return if (pathOrUri.startsWith("content://") || pathOrUri.startsWith("file://")) {
            openInputStream(pathOrUri)?.use { true } ?: false
        } else {
            val file = File(pathOrUri)
            file.exists() && file.canRead()
        }
    }
}

class RoomBackupDatabaseIntegrityChecker(
    private val database: HisabKitabDatabase
) : BackupDatabaseIntegrityChecker {

    override fun verifyDatabaseReadable() {
        database.openHelper.readableDatabase.query("SELECT 1").use { cursor ->
            check(cursor.moveToFirst()) { "Ledger database is not readable." }
        }
    }

    override fun verifyNoForeignKeyViolations() {
        database.openHelper.writableDatabase.query("PRAGMA foreign_key_check").use { cursor ->
            if (cursor.moveToFirst()) {
                val table = cursor.getString(0)
                val rowId = cursor.getLong(1)
                val parent = cursor.getString(2)
                throw IllegalStateException(
                    "Foreign key integrity violation in '$table' (row $rowId -> $parent)."
                )
            }
        }
    }
}

class BackupRestoreRepository(
    private val transactionRunner: DatabaseTransactionRunner,
    private val walletDao: WalletDao,
    private val categoryDao: CategoryDao,
    private val incomeSourceDao: IncomeSourceDao,
    private val transactionDao: TransactionDao,
    private val savingsGoalDao: SavingsGoalDao,
    private val savingsDao: SavingsDao,
    private val budgetDao: BudgetDao,
    private val pocketMoneyDao: PocketMoneyDao,
    private val recurringDao: RecurringDao,
    private val reportDao: ReportDao,
    private val settingsRepository: SettingsRepository,
    private val historyStore: BackupHistorySource,
    private val documentGateway: BackupDocumentGateway,
    private val stagingCacheDir: File,
    private val integrityChecker: BackupDatabaseIntegrityChecker? = null,
    private val recurringRepository: RecurringRepository? = null,
    private val recurringWorkScheduler: RecurringWorkScheduler? = null,
    private val reportScheduleManager: ReportScheduleManager? = null,
    private val financialReminderStorage: FinancialReminderStorage? = null,
    private val financialReminderRepository: FinancialReminderRepository? = null,
    private val financialReminderWorkScheduler: FinancialReminderWorkScheduler? = null,
    private val notificationPreferencesSource: NotificationPreferencesSource? = null,
    private val notificationCenter: HisabKitabNotificationCenter? = null,
    private val appVersionName: String = BuildConfig.VERSION_NAME,
    private val appVersionCode: Int = BuildConfig.VERSION_CODE
) {
    private val operationMutex = Mutex()

    val backupHistory: Flow<List<BackupHistoryEntry>> = historyStore.historyEntries

    suspend fun createManualBackup(destinationUriString: String): BackupCreateOutcome =
        withContext(Dispatchers.IO) {
            operationMutex.withLock {
                val createdAtMillis = System.currentTimeMillis()
                val stagingDir = File(stagingCacheDir, "backups_tmp").apply { mkdirs() }
                val stagedFile = File(stagingDir, "stage_${UUID.randomUUID()}.zip")
                try {
                    // 1. Verify DB accessibility
                    runCatching { integrityChecker?.verifyDatabaseReadable() }
                        .onFailure { ex ->
                            return@withLock BackupCreateOutcome.Failure(
                                BackupErrorReason.DATABASE_FAILURE,
                                "Cannot access financial database for backup: ${ex.message}"
                            )
                        }

                    // 2. Capture consistent transaction snapshot across all 22 tables & preferences
                    val (payload, hadBiometricPref) = captureConsistentSnapshot()

                    // 3. Stage verified ZIP archive locally before streaming to SAF URI
                    val manifest = BackupArchiveEngine.writeBackupArchive(
                        outputFile = stagedFile,
                        payload = payload,
                        appVersionName = appVersionName,
                        appVersionCode = appVersionCode,
                        createdAtMillis = createdAtMillis,
                        hadBiometricPreferenceEnabled = hadBiometricPref
                    )

                    // 4. Verify staged file integrity strictly before writing out
                    val stagedVerify = BackupArchiveEngine.inspectAndVerifyArchive(stagedFile)
                    if (stagedVerify is BackupInspectionResult.Invalid) {
                        return@withLock BackupCreateOutcome.Failure(
                            stagedVerify.reason,
                            "Staged backup failed verification: ${stagedVerify.userMessage}"
                        )
                    }

                    // 5. Write staged archive to user-selected SAF destination
                    val outputStream = documentGateway.openOutputStream(destinationUriString)
                        ?: return@withLock BackupCreateOutcome.Failure(
                            BackupErrorReason.WRITE_FAILED,
                            "Could not open destination file for writing. Please choose another location."
                        )
                    outputStream.use { out ->
                        FileInputStream(stagedFile).use { input ->
                            input.copyTo(out)
                        }
                        out.flush()
                    }

                    documentGateway.persistReadPermissionBestEffort(destinationUriString)

                    // 6. Re-read & verify written destination file
                    val readBackStream = documentGateway.openInputStream(destinationUriString)
                        ?: return@withLock BackupCreateOutcome.Failure(
                            BackupErrorReason.FILE_UNREADABLE,
                            "Backup was written but could not be re-opened for integrity verification."
                        )
                    val verifyResult = readBackStream.use { stream ->
                        BackupArchiveEngine.inspectAndVerifyStream(
                            inputStream = stream,
                            knownFileSizeBytes = documentGateway.resolveFileSizeBytes(destinationUriString)
                                ?: stagedFile.length()
                        )
                    }
                    if (verifyResult is BackupInspectionResult.Invalid) {
                        return@withLock BackupCreateOutcome.Failure(
                            verifyResult.reason,
                            "Written backup failed verification: ${verifyResult.userMessage}"
                        )
                    }
                    val validInspection = verifyResult as BackupInspectionResult.Valid

                    // 7. Record verified backup history entry ONLY after verification passes
                    val entry = BackupHistoryEntry(
                        id = UUID.randomUUID().toString(),
                        fileName = documentGateway.resolveDisplayName(destinationUriString),
                        destinationUri = destinationUriString,
                        destinationLabel = documentGateway.resolveDestinationLabel(destinationUriString),
                        createdAtMillis = manifest.createdAtMillis,
                        fileSizeBytes = validInspection.fileSizeBytes,
                        backupFormatVersion = manifest.backupFormatVersion,
                        sourceDatabaseVersion = manifest.sourceDatabaseVersion,
                        appVersionName = manifest.appVersionName,
                        payloadAggregateSha256 = manifest.payloadAggregateSha256,
                        totalRecordCount = manifest.totalRecordCount,
                        walletCount = payload.wallets.size,
                        transactionCount = payload.transactions.count { !it.isDeleted },
                        savingsGoalCount = payload.savingsGoals.size,
                        budgetCount = payload.budgets.size,
                        recurringScheduleCount = payload.recurringSchedules.size,
                        financialReminderCount = payload.financialReminders?.size ?: 0,
                        encrypted = manifest.encrypted,
                        verificationStatus = BackupVerificationStatus.VERIFIED,
                        lastVerifiedAtMillis = System.currentTimeMillis(),
                        statusMessage = "SHA-256 checksum and all ${manifest.sections.size} sections verified."
                    )
                    historyStore.addOrUpdate(entry)
                    BackupCreateOutcome.Success(entry = entry, manifest = manifest)
                } catch (ex: Exception) {
                    BackupCreateOutcome.Failure(
                        BackupErrorReason.WRITE_FAILED,
                        "Backup creation failed: ${ex.message ?: "unexpected I/O error"}"
                    )
                } finally {
                    stagedFile.delete()
                }
            }
        }

    suspend fun inspectBackupUri(uriString: String): BackupInspectionResult =
        withContext(Dispatchers.IO) {
            val stream = documentGateway.openInputStream(uriString)
                ?: return@withContext BackupInspectionResult.Invalid(
                    reason = BackupErrorReason.FILE_UNREADABLE,
                    verificationStatus = BackupVerificationStatus.UNAVAILABLE,
                    userMessage = "Selected backup file could not be opened or permission was denied."
                )
            stream.use {
                BackupArchiveEngine.inspectAndVerifyStream(
                    inputStream = it,
                    knownFileSizeBytes = documentGateway.resolveFileSizeBytes(uriString)
                )
            }
        }

    suspend fun inspectBackupFile(file: File): BackupInspectionResult =
        withContext(Dispatchers.IO) {
            BackupArchiveEngine.inspectAndVerifyArchive(file)
        }

    suspend fun restoreFromUri(uriString: String): BackupRestoreOutcome =
        withContext(Dispatchers.IO) {
            operationMutex.withLock {
                val inspection = inspectBackupUriInternal(uriString)
                if (inspection is BackupInspectionResult.Invalid) {
                    return@withLock BackupRestoreOutcome.Failure(
                        reason = inspection.reason,
                        userMessage = inspection.userMessage
                    )
                }
                val valid = inspection as BackupInspectionResult.Valid
                executeAtomicRestore(valid)
            }
        }

    suspend fun restoreFromFile(file: File): BackupRestoreOutcome =
        withContext(Dispatchers.IO) {
            operationMutex.withLock {
                val inspection = BackupArchiveEngine.inspectAndVerifyArchive(file)
                if (inspection is BackupInspectionResult.Invalid) {
                    return@withLock BackupRestoreOutcome.Failure(
                        reason = inspection.reason,
                        userMessage = inspection.userMessage
                    )
                }
                val valid = inspection as BackupInspectionResult.Valid
                executeAtomicRestore(valid)
            }
        }

    suspend fun reverifyHistoryEntry(entryId: String): BackupHistoryEntry? =
        withContext(Dispatchers.IO) {
            operationMutex.withLock {
                val existing = historyStore.getAllOnce().firstOrNull { it.id == entryId }
                    ?: return@withLock null
                val now = System.currentTimeMillis()
                val inspection = inspectBackupUriInternal(existing.destinationUri)
                val updated = when (inspection) {
                    is BackupInspectionResult.Valid -> {
                        if (!inspection.manifest.payloadAggregateSha256.equals(
                                existing.payloadAggregateSha256,
                                ignoreCase = true
                            )
                        ) {
                            existing.copy(
                                verificationStatus = BackupVerificationStatus.CORRUPTED,
                                lastVerifiedAtMillis = now,
                                statusMessage = "File at this URI no longer matches original backup checksum."
                            )
                        } else {
                            existing.copy(
                                fileSizeBytes = inspection.fileSizeBytes,
                                verificationStatus = BackupVerificationStatus.VERIFIED,
                                lastVerifiedAtMillis = now,
                                statusMessage = "Verified intact (${inspection.manifest.totalRecordCount} records)."
                            )
                        }
                    }

                    is BackupInspectionResult.Invalid -> {
                        existing.copy(
                            verificationStatus = inspection.verificationStatus,
                            lastVerifiedAtMillis = now,
                            statusMessage = inspection.userMessage
                        )
                    }
                }
                historyStore.addOrUpdate(updated)
                updated
            }
        }

    suspend fun deleteHistoryEntry(entryId: String) {
        withContext(Dispatchers.IO) {
            historyStore.removeById(entryId)
        }
    }

    suspend fun prepareShareableUri(entry: BackupHistoryEntry): Result<String> =
        withContext(Dispatchers.IO) {
            val stream = documentGateway.openInputStream(entry.destinationUri)
                ?: return@withContext Result.failure(
                    IllegalStateException("Backup file is no longer accessible at its saved location.")
                )
            val sharedUri = stream.use { input ->
                documentGateway.prepareFileProviderShareUri(input, entry.fileName)
            }
            if (sharedUri.isNullOrBlank()) {
                Result.failure(IllegalStateException("Unable to prepare backup file for sharing."))
            } else {
                Result.success(sharedUri)
            }
        }

    private fun inspectBackupUriInternal(uriString: String): BackupInspectionResult {
        val stream = documentGateway.openInputStream(uriString)
            ?: return BackupInspectionResult.Invalid(
                reason = BackupErrorReason.FILE_UNREADABLE,
                verificationStatus = BackupVerificationStatus.UNAVAILABLE,
                userMessage = "Backup file cannot be accessed at its saved location."
            )
        return stream.use {
            BackupArchiveEngine.inspectAndVerifyStream(
                inputStream = it,
                knownFileSizeBytes = documentGateway.resolveFileSizeBytes(uriString)
            )
        }
    }

    private suspend fun captureConsistentSnapshot(): Pair<BackupPayload, Boolean> {
        val (dbPayload, biometricEnabled) = transactionRunner.runInTransaction {
            val prefs = settingsRepository.userPreferences.first()
            val settingsSnapshot = BackupUserSettingsSnapshot(
                hasCompletedOnboarding = prefs.hasCompletedOnboarding,
                themePreference = prefs.themePreference,
                currencyCode = prefs.currencyCode,
                financialYearStartMonth = prefs.financialYearStartMonth,
                biometricPreferenceExcluded = true,
                dateFormatPreference = prefs.dateFormatPreference,
                appearanceMode = prefs.appearanceMode,
                textSizePreference = prefs.textSizePreference,
                interfaceDensity = prefs.interfaceDensity,
                reducedAnimations = prefs.reducedAnimations
            )
            captureRoomPayloadInTransaction(settingsSnapshot) to prefs.biometricLockEnabled
        }

        // Capture Module 11 financial reminders (excluding device-local notification delivery history)
        // and non-secret notification preferences.
        val remindersSnapshot = financialReminderStorage?.readSnapshot()
            ?.reminders
            ?.sortedBy { it.id }
        val notificationPrefsSnapshot = notificationPreferencesSource?.preferences?.first()

        val fullPayload = dbPayload.copy(
            financialReminders = remindersSnapshot,
            notificationPreferences = notificationPrefsSnapshot
        )
        return fullPayload to biometricEnabled
    }

    private suspend fun captureRoomPayloadInTransaction(
        settingsSnapshot: BackupUserSettingsSnapshot
    ): BackupPayload = BackupPayload(
        userSettings = settingsSnapshot,
        wallets = walletDao.getAllWalletsOnce().sortedBy { it.id },
        categories = categoryDao.getAllCategoriesOnce().sortedBy { it.id },
        incomeSources = incomeSourceDao.getAllIncomeSourcesOnce().sortedBy { it.id },
        transactions = transactionDao.getAllTransactionsIncludingDeletedOnce().sortedBy { it.id },
        savingsGoals = savingsGoalDao.getAllGoalsOnce().sortedBy { it.id },
        savingsSettings = savingsDao.getSavingsSettings(),
        savingsActivities = savingsDao.getAllSavingsActivitiesOnce().sortedBy { it.id },
        budgets = budgetDao.getAllBudgetsOnce().sortedBy { it.id },
        budgetPeriods = budgetDao.getAllPeriodsOnce().sortedBy { it.id },
        budgetSettings = budgetDao.getBudgetSettings(),
        budgetAlertLogs = budgetDao.getAllAlertsOnce().sortedBy { it.id },
        budgetExpenseAssignments = budgetDao.getExpenseAssignmentsOnce()
            .sortedBy { it.transactionId },
        pocketMoneyAccount = pocketMoneyDao.getAccount(),
        pocketMoneySubWallets = pocketMoneyDao.getAllSubWalletsOnce().sortedBy { it.id },
        pocketMoneySettings = pocketMoneyDao.getSettings(),
        pocketMoneyActivities = pocketMoneyDao.getAllActivitiesOnce().sortedBy { it.id },
        recurringSchedules = recurringDao.getAllSchedulesOnce().sortedBy { it.id },
        recurringExecutions = recurringDao.getAllExecutionsOnce().sortedBy { it.id },
        recurringSettings = recurringDao.getSettings(),
        savedReportConfigurations = reportDao.getAllConfigurationsOnce().sortedBy { it.id },
        generatedReportHistory = reportDao.getAllReportHistoryOnce().sortedBy { it.id },
        reportPreferences = reportDao.getReportPreferences()
    )

    private suspend fun applyRoomSnapshotInTransaction(
        payload: BackupPayload,
        reportHistory: List<GeneratedReportHistoryEntity>,
        reportPreferences: ReportPreferencesEntity
    ) {
        // 1. Delete children before parents (strict reverse FK dependency order)
        budgetDao.deleteAllExpenseAssignments()
        budgetDao.deleteAllAlertLogs()
        budgetDao.deleteAllPeriods()
        savingsDao.deleteAllActivities()
        pocketMoneyDao.deleteAllActivities()
        recurringDao.deleteAllExecutions()
        transactionDao.deleteAllTransactions()

        savingsDao.deleteAllSettings()
        budgetDao.deleteAllBudgetSettings()
        pocketMoneyDao.deleteAllSettings()
        recurringDao.deleteAllSettings()
        reportDao.deleteAllReportHistory()
        reportDao.deleteAllReportPreferences()

        recurringDao.deleteAllSchedules()
        budgetDao.deleteAllBudgets()
        savingsGoalDao.deleteAllGoals()
        reportDao.deleteAllConfigurations()
        pocketMoneyDao.deleteAllSubWallets()
        pocketMoneyDao.deleteAllAccount()
        incomeSourceDao.deleteAllIncomeSources()
        categoryDao.deleteAllCategories()
        walletDao.deleteAllWallets()

        // 2. Insert parents before children, preserving exact IDs and snapshots
        walletDao.insertWalletsReplace(payload.wallets)
        categoryDao.insertCategoriesReplace(payload.categories)
        incomeSourceDao.insertIncomeSourcesReplace(payload.incomeSources)
        savingsGoalDao.insertGoalsReplace(payload.savingsGoals)
        budgetDao.insertBudgetsReplace(payload.budgets)
        reportDao.insertConfigurationsReplace(payload.savedReportConfigurations)

        pocketMoneyDao.upsertAccount(payload.pocketMoneyAccount ?: PocketMoneyAccountEntity())
        pocketMoneyDao.insertSubWalletsReplace(payload.pocketMoneySubWallets)

        transactionDao.insertTransactionsReplace(payload.transactions)

        savingsDao.upsertSavingsSettings(payload.savingsSettings ?: SavingsSettingsEntity())
        savingsDao.insertActivitiesReplace(payload.savingsActivities)

        budgetDao.upsertBudgetSettings(payload.budgetSettings ?: BudgetSettingsEntity())
        budgetDao.insertPeriodsReplace(payload.budgetPeriods)
        budgetDao.insertAlertLogsReplace(payload.budgetAlertLogs)
        budgetDao.insertExpenseAssignmentsReplace(payload.budgetExpenseAssignments)

        pocketMoneyDao.upsertSettings(payload.pocketMoneySettings ?: PocketMoneySettingsEntity())
        pocketMoneyDao.insertActivitiesReplace(payload.pocketMoneyActivities)

        recurringDao.insertSchedulesReplace(payload.recurringSchedules)
        recurringDao.insertExecutionsReplace(payload.recurringExecutions)
        recurringDao.upsertSettings(payload.recurringSettings ?: RecurringSettingsEntity())

        reportDao.upsertReportPreferences(reportPreferences)
        reportDao.insertReportHistoryReplace(reportHistory)

        // 3. Verify SQLite FK constraints inside the transaction before commit
        integrityChecker?.verifyNoForeignKeyViolations()
    }

    private suspend fun executeAtomicRestore(valid: BackupInspectionResult.Valid): BackupRestoreOutcome {
        val payload = valid.payload
        val manifest = valid.manifest
        val warnings = valid.warnings.toMutableList()

        // Stage & sanitize device-dependent external file paths before DB mutation
        val sanitizedReportHistory = payload.generatedReportHistory.map { history ->
            val path = history.filePath
            if (!path.isNullOrBlank() && !documentGateway.doesLocalPathExist(path)) {
                history.copy(filePath = null)
            } else {
                history
            }
        }
        val sanitizedReportPrefs = (payload.reportPreferences ?: ReportPreferencesEntity()).let { rp ->
            if (!rp.customLogoUri.isNullOrBlank() && !documentGateway.doesLocalPathExist(rp.customLogoUri)) {
                warnings.add("Custom report logo file was not found on this device and was cleared.")
                rp.copy(customLogoUri = null)
            } else {
                rp
            }
        }

        // Capture pre-restore store & Room snapshots before mutating Room so any post-DB failure rolls back completely
        val previousUserPrefs = settingsRepository.userPreferences.first()
        val previousNotificationPrefs = notificationPreferencesSource?.preferences?.first()
        val previousReminderSnapshot = financialReminderStorage?.readSnapshot()
        val previousRoomPayload = try {
            transactionRunner.runInTransaction {
                captureRoomPayloadInTransaction(
                    BackupUserSettingsSnapshot(
                        hasCompletedOnboarding = previousUserPrefs.hasCompletedOnboarding,
                        themePreference = previousUserPrefs.themePreference,
                        currencyCode = previousUserPrefs.currencyCode,
                        financialYearStartMonth = previousUserPrefs.financialYearStartMonth,
                        biometricPreferenceExcluded = true,
                        dateFormatPreference = previousUserPrefs.dateFormatPreference,
                        appearanceMode = previousUserPrefs.appearanceMode,
                        textSizePreference = previousUserPrefs.textSizePreference,
                        interfaceDensity = previousUserPrefs.interfaceDensity,
                        reducedAnimations = previousUserPrefs.reducedAnimations
                    )
                )
            }
        } catch (ex: Exception) {
            return BackupRestoreOutcome.Failure(
                reason = BackupErrorReason.DATABASE_FAILURE,
                userMessage = "Unable to prepare rollback snapshot before restore (${ex.message ?: "database error"})."
            )
        }

        // Atomic all-or-nothing SQLite transaction across all 22 tables
        try {
            transactionRunner.runInTransaction {
                applyRoomSnapshotInTransaction(
                    payload = payload,
                    reportHistory = sanitizedReportHistory,
                    reportPreferences = sanitizedReportPrefs
                )
            }
        } catch (ex: Exception) {
            return BackupRestoreOutcome.Failure(
                reason = BackupErrorReason.DATABASE_FAILURE,
                userMessage = "Restore rolled back safely; existing data was not changed (${ex.message ?: "database error"})."
            )
        }

        // 4. Update non-secret DataStore preferences & Financial Reminders AFTER successful DB commit
        // Never touches target-device SecurityCredentialStore (PIN verifiers, Keystore keys, or biometric credentials).
        try {
            settingsRepository.setOnboardingCompleted(payload.userSettings.hasCompletedOnboarding)
            settingsRepository.setThemePreference(payload.userSettings.themePreference)
            settingsRepository.setCurrencyCode(payload.userSettings.currencyCode)
            settingsRepository.setFinancialYearStartMonth(payload.userSettings.financialYearStartMonth)
            settingsRepository.setDateFormatPreference(payload.userSettings.dateFormatPreference)
            settingsRepository.setAppearanceMode(payload.userSettings.appearanceMode)
            settingsRepository.setTextSizePreference(payload.userSettings.textSizePreference)
            settingsRepository.setInterfaceDensity(payload.userSettings.interfaceDensity)
            settingsRepository.setReducedAnimations(payload.userSettings.reducedAnimations)

            payload.notificationPreferences?.let { importedNotifPrefs ->
                notificationPreferencesSource?.update { importedNotifPrefs }
            }

            payload.financialReminders?.let { importedReminders ->
                val sorted = importedReminders.sortedBy { it.id }
                val nextReminderId = ((sorted.maxOfOrNull { it.id } ?: 0L) + 1L).coerceAtLeast(1L)
                financialReminderStorage?.mutateSnapshot { current ->
                    current.copy(
                        nextReminderId = nextReminderId,
                        reminders = sorted
                    )
                }
                previousReminderSnapshot?.reminders?.forEach { oldRem ->
                    notificationCenter?.cancelNotification(
                        HisabKitabNotificationCenter.financialReminderNotificationId(oldRem.id)
                    )
                }
            }
        } catch (ex: Exception) {
            // Roll back non-DB stores AND Room DB cleanly if preference/reminder store write fails
            runCatching {
                transactionRunner.runInTransaction {
                    applyRoomSnapshotInTransaction(
                        payload = previousRoomPayload,
                        reportHistory = previousRoomPayload.generatedReportHistory,
                        reportPreferences = previousRoomPayload.reportPreferences ?: ReportPreferencesEntity()
                    )
                }
                settingsRepository.setOnboardingCompleted(previousUserPrefs.hasCompletedOnboarding)
                settingsRepository.setThemePreference(previousUserPrefs.themePreference)
                settingsRepository.setCurrencyCode(previousUserPrefs.currencyCode)
                settingsRepository.setFinancialYearStartMonth(previousUserPrefs.financialYearStartMonth)
                settingsRepository.setDateFormatPreference(previousUserPrefs.dateFormatPreference)
                settingsRepository.setAppearanceMode(previousUserPrefs.appearanceMode)
                settingsRepository.setTextSizePreference(previousUserPrefs.textSizePreference)
                settingsRepository.setInterfaceDensity(previousUserPrefs.interfaceDensity)
                settingsRepository.setReducedAnimations(previousUserPrefs.reducedAnimations)
                if (previousNotificationPrefs != null) {
                    notificationPreferencesSource?.update { previousNotificationPrefs }
                }
                if (previousReminderSnapshot != null) {
                    financialReminderStorage?.mutateSnapshot { previousReminderSnapshot }
                }
            }
            return BackupRestoreOutcome.Failure(
                reason = BackupErrorReason.WRITE_FAILED,
                userMessage = "Failed to restore notification & reminder settings cleanly (${ex.message ?: "storage error"})."
            )
        }

        val securityNotice = manifest.hadBiometricPreferenceEnabled && !previousUserPrefs.biometricLockEnabled

        // 5. Resync background schedulers & standardized channels cleanly without creating duplicate executions
        runCatching {
            notificationCenter?.ensureStandardizedChannels()
            if (recurringRepository != null && recurringWorkScheduler != null) {
                val nextDelay = recurringRepository.computeNextWakeupDelayMillis()
                recurringWorkScheduler.ensurePeriodicSyncScheduled()
                recurringWorkScheduler.syncNextTrigger(nextDelay)
            }
            if (financialReminderRepository != null && financialReminderWorkScheduler != null) {
                val nextReminderDelay = financialReminderRepository.computeNextWakeupDelayMillis()
                financialReminderWorkScheduler.ensurePeriodicSyncScheduled()
                financialReminderWorkScheduler.syncNextTrigger(nextReminderDelay)
            }
            reportScheduleManager?.syncSchedules(sanitizedReportPrefs)
        }

        return BackupRestoreOutcome.Success(
            manifest = manifest,
            restoredRecordsCount = manifest.totalRecordCount,
            warnings = warnings.distinct(),
            securityReconfigurationNotice = securityNotice
        )
    }

    companion object {
        fun defaultBackupFileName(timestampMillis: Long = System.currentTimeMillis()): String {
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(timestampMillis))
            return "HisabKitab_Backup_$stamp.${BackupConstants.BACKUP_FILE_EXTENSION}"
        }
    }
}
