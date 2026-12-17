package com.hisabkitab.app.utilities

import com.hisabkitab.app.models.BackupConstants
import com.hisabkitab.app.models.BackupErrorReason
import com.hisabkitab.app.models.BackupInspectionResult
import com.hisabkitab.app.models.BackupManifest
import com.hisabkitab.app.models.BackupPayload
import com.hisabkitab.app.models.BackupSectionMetadata
import com.hisabkitab.app.models.BackupVerificationStatus
import com.hisabkitab.app.models.FinancialReminderStatus
import com.hisabkitab.app.models.PocketMoneyAccountEntity
import com.hisabkitab.app.models.RecurringSettingsEntity
import com.hisabkitab.app.models.ReportPreferencesEntity
import com.hisabkitab.app.models.SavingsSettingsEntity
import com.hisabkitab.app.models.BudgetSettingsEntity
import com.hisabkitab.app.models.PocketMoneySettingsEntity
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object BackupArchiveEngine {

    private data class SerializedSection(
        val path: String,
        val recordCount: Int,
        val bytes: ByteArray
    )

    fun writeBackupArchive(
        outputFile: File,
        payload: BackupPayload,
        appVersionName: String,
        appVersionCode: Int,
        createdAtMillis: Long,
        hadBiometricPreferenceEnabled: Boolean
    ): BackupManifest {
        val sections = buildSerializedSections(payload)
        val sectionMetadata = sections.map { sec ->
            BackupSectionMetadata(
                path = sec.path,
                recordCount = sec.recordCount,
                sha256 = sha256Hex(sec.bytes)
            )
        }
        val aggregateChecksum = computeAggregateChecksum(sectionMetadata)
        val manifest = BackupManifest(
            appId = BackupConstants.APP_ID,
            format = BackupConstants.FORMAT_IDENTIFIER,
            backupFormatVersion = BackupConstants.CURRENT_FORMAT_VERSION,
            appVersionName = appVersionName,
            appVersionCode = appVersionCode,
            sourceDatabaseVersion = BackupConstants.CURRENT_DATABASE_VERSION,
            createdAtMillis = createdAtMillis,
            encrypted = false,
            securityNote = "Unencrypted ZIP archive protected with SHA-256 integrity verification. No PINs or biometric templates are included.",
            hadBiometricPreferenceEnabled = hadBiometricPreferenceEnabled,
            payloadAggregateSha256 = aggregateChecksum,
            sections = sectionMetadata
        )
        val manifestBytes = BackupSerializer.encodeManifest(manifest).toByteArray(StandardCharsets.UTF_8)

        outputFile.parentFile?.mkdirs()
        ZipOutputStream(BufferedOutputStream(FileOutputStream(outputFile))).use { zos ->
            writeZipEntry(zos, BackupConstants.MANIFEST_ENTRY_NAME, manifestBytes, createdAtMillis)
            sections.forEach { sec ->
                writeZipEntry(zos, sec.path, sec.bytes, createdAtMillis)
            }
        }
        return manifest
    }

    fun inspectAndVerifyArchive(file: File): BackupInspectionResult {
        if (!file.exists() || !file.canRead()) {
            return BackupInspectionResult.Invalid(
                reason = BackupErrorReason.FILE_UNREADABLE,
                verificationStatus = BackupVerificationStatus.UNAVAILABLE,
                userMessage = "Backup file is missing or unreadable."
            )
        }
        return FileInputStream(file).use { stream ->
            inspectAndVerifyStream(stream, knownFileSizeBytes = file.length())
        }
    }

    fun inspectAndVerifyStream(
        inputStream: InputStream,
        knownFileSizeBytes: Long? = null
    ): BackupInspectionResult {
        val allowedEntries = (
            BackupConstants.REQUIRED_SECTIONS +
                BackupConstants.OPTIONAL_SECTIONS +
                BackupConstants.MANIFEST_ENTRY_NAME
            ).toSet()
        val entriesBytes = linkedMapOf<String, ByteArray>()
        var totalDecompressedBytes = 0L

        try {
            ZipInputStream(BufferedInputStream(inputStream)).use { zis ->
                while (true) {
                    val entry = zis.nextEntry ?: break
                    val name = entry.name ?: return invalidArchive(
                        BackupErrorReason.INVALID_ARCHIVE,
                        BackupVerificationStatus.CORRUPTED,
                        "Backup archive contains an unnamed entry."
                    )
                    if (entry.isDirectory) {
                        zis.closeEntry()
                        continue
                    }
                    if (!isSafeArchiveEntryPath(name) || name !in allowedEntries) {
                        return invalidArchive(
                            BackupErrorReason.INVALID_ARCHIVE,
                            BackupVerificationStatus.CORRUPTED,
                            "Backup archive contains an unexpected or unsafe entry: $name"
                        )
                    }
                    if (entriesBytes.containsKey(name)) {
                        return invalidArchive(
                            BackupErrorReason.INVALID_ARCHIVE,
                            BackupVerificationStatus.CORRUPTED,
                            "Backup archive contains duplicate entry: $name"
                        )
                    }

                    val baos = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    var entrySize = 0L
                    while (true) {
                        val read = zis.read(buffer)
                        if (read < 0) break
                        entrySize += read
                        totalDecompressedBytes += read
                        if (entrySize > BackupConstants.MAX_ENTRY_BYTES ||
                            totalDecompressedBytes > BackupConstants.MAX_TOTAL_DECOMPRESSED_BYTES
                        ) {
                            return invalidArchive(
                                BackupErrorReason.INVALID_ARCHIVE,
                                BackupVerificationStatus.CORRUPTED,
                                "Backup archive exceeds maximum safe size limits."
                            )
                        }
                        baos.write(buffer, 0, read)
                    }
                    zis.closeEntry()
                    entriesBytes[name] = baos.toByteArray()
                }
            }
        } catch (ex: Exception) {
            return invalidArchive(
                BackupErrorReason.INVALID_ARCHIVE,
                BackupVerificationStatus.CORRUPTED,
                "This file is not a valid ZIP backup or is truncated (${ex.message ?: "read error"})."
            )
        }

        if (entriesBytes.isEmpty()) {
            return invalidArchive(
                BackupErrorReason.INVALID_ARCHIVE,
                BackupVerificationStatus.CORRUPTED,
                "Backup archive is empty or not a valid HisabKitab ZIP archive."
            )
        }

        val manifestBytes = entriesBytes[BackupConstants.MANIFEST_ENTRY_NAME]
            ?: return invalidArchive(
                BackupErrorReason.MISSING_MANIFEST,
                BackupVerificationStatus.CORRUPTED,
                "Backup manifest (manifest.json) is missing."
            )

        val manifest = try {
            BackupSerializer.decodeManifest(manifestBytes.toString(StandardCharsets.UTF_8))
        } catch (ex: BackupParseException) {
            return invalidArchive(
                BackupErrorReason.MISSING_MANIFEST,
                BackupVerificationStatus.CORRUPTED,
                "Backup manifest is corrupted: ${ex.message}"
            )
        }

        if (manifest.appId != BackupConstants.APP_ID || manifest.format != BackupConstants.FORMAT_IDENTIFIER) {
            return invalidArchive(
                BackupErrorReason.INVALID_ARCHIVE,
                BackupVerificationStatus.CORRUPTED,
                "This backup was not created by HisabKitab (${manifest.format})."
            )
        }

        if (manifest.backupFormatVersion < BackupConstants.MIN_SUPPORTED_FORMAT_VERSION ||
            manifest.backupFormatVersion > BackupConstants.CURRENT_FORMAT_VERSION
        ) {
            return invalidArchive(
                BackupErrorReason.UNSUPPORTED_VERSION,
                BackupVerificationStatus.UNSUPPORTED_VERSION,
                "Backup format v${manifest.backupFormatVersion} is not supported by this version of HisabKitab (supports up to v${BackupConstants.CURRENT_FORMAT_VERSION})."
            )
        }

        if (manifest.sourceDatabaseVersion < BackupConstants.MIN_SUPPORTED_DATABASE_VERSION ||
            manifest.sourceDatabaseVersion > BackupConstants.CURRENT_DATABASE_VERSION
        ) {
            return invalidArchive(
                BackupErrorReason.UNSUPPORTED_VERSION,
                BackupVerificationStatus.UNSUPPORTED_VERSION,
                "Backup database schema v${manifest.sourceDatabaseVersion} requires a newer version of HisabKitab (current v${BackupConstants.CURRENT_DATABASE_VERSION})."
            )
        }

        val allowedPayloadSections = (BackupConstants.REQUIRED_SECTIONS + BackupConstants.OPTIONAL_SECTIONS).toSet()
        val manifestPaths = manifest.sections.map { it.path }
        if (manifestPaths.any { it !in allowedPayloadSections } || manifestPaths.toSet().size != manifestPaths.size) {
            return invalidArchive(
                BackupErrorReason.INVALID_ARCHIVE,
                BackupVerificationStatus.CORRUPTED,
                "Manifest contains duplicate or unsupported section paths."
            )
        }
        val manifestSectionsByPath = manifest.sections.associateBy { it.path }
        val missingFromManifest = BackupConstants.REQUIRED_SECTIONS.filterNot { it in manifestSectionsByPath }
        val missingFromZip = BackupConstants.REQUIRED_SECTIONS.filterNot { it in entriesBytes }
        if (missingFromManifest.isNotEmpty() || missingFromZip.isNotEmpty()) {
            val missing = (missingFromManifest + missingFromZip).distinct().joinToString(", ")
            return invalidArchive(
                BackupErrorReason.INCOMPLETE_BACKUP,
                BackupVerificationStatus.CORRUPTED,
                "Backup archive is incomplete; missing required section(s): $missing"
            )
        }

        val unmanifestedZipEntries = entriesBytes.keys
            .filterNot { it == BackupConstants.MANIFEST_ENTRY_NAME }
            .filterNot { it in manifestSectionsByPath }
        if (unmanifestedZipEntries.isNotEmpty()) {
            return invalidArchive(
                BackupErrorReason.INVALID_ARCHIVE,
                BackupVerificationStatus.CORRUPTED,
                "Backup archive contains section(s) omitted from manifest: ${unmanifestedZipEntries.joinToString(", ")}"
            )
        }

        // Verify aggregate checksum of ordered manifest sections
        val expectedAggregate = computeAggregateChecksum(manifest.sections)
        if (!expectedAggregate.equals(manifest.payloadAggregateSha256, ignoreCase = true)) {
            return invalidArchive(
                BackupErrorReason.CORRUPTED_CHECKSUM,
                BackupVerificationStatus.CORRUPTED,
                "Manifest aggregate checksum mismatch — archive may have been modified or corrupted."
            )
        }

        // Verify SHA-256 of every individual section file
        manifest.sections.forEach { sec ->
            val rawBytes = entriesBytes[sec.path]
                ?: return invalidArchive(
                    BackupErrorReason.INCOMPLETE_BACKUP,
                    BackupVerificationStatus.CORRUPTED,
                    "Missing section bytes for ${sec.path}."
                )
            val actualSha = sha256Hex(rawBytes)
            if (!actualSha.equals(sec.sha256, ignoreCase = true)) {
                return invalidArchive(
                    BackupErrorReason.CORRUPTED_CHECKSUM,
                    BackupVerificationStatus.CORRUPTED,
                    "Integrity check failed for ${sec.path}: SHA-256 checksum mismatch."
                )
            }
        }

        // Decode payload by format version
        val payload = try {
            when (manifest.backupFormatVersion) {
                1 -> decodeV1Payload(entriesBytes)
                else -> return invalidArchive(
                    BackupErrorReason.UNSUPPORTED_VERSION,
                    BackupVerificationStatus.UNSUPPORTED_VERSION,
                    "Unsupported backup format version ${manifest.backupFormatVersion}."
                )
            }
        } catch (ex: BackupParseException) {
            return invalidArchive(
                BackupErrorReason.SCHEMA_MISMATCH,
                BackupVerificationStatus.CORRUPTED,
                "Backup data failed schema validation: ${ex.message}"
            )
        }

        // Verify exact record counts match manifest declarations
        val actualCounts = sectionRecordCounts(payload)
        manifest.sections.forEach { sec ->
            val actualCount = actualCounts[sec.path]
            if (actualCount == null || actualCount != sec.recordCount) {
                return invalidArchive(
                    BackupErrorReason.CORRUPTED_CHECKSUM,
                    BackupVerificationStatus.CORRUPTED,
                    "Record count mismatch in ${sec.path}: expected ${sec.recordCount}, got $actualCount."
                )
            }
        }

        // Verify cross-entity foreign key and financial invariants
        val integrityError = validatePayloadIntegrity(payload)
        if (integrityError != null) {
            return invalidArchive(
                BackupErrorReason.INVALID_DATA_OR_FOREIGN_KEY,
                BackupVerificationStatus.CORRUPTED,
                integrityError
            )
        }

        val warnings = mutableListOf<String>()
        if (manifest.hadBiometricPreferenceEnabled) {
            warnings.add("Biometric lock preference is not transferred automatically; verify App Lock in Settings after restoring.")
        }
        val missingReportFiles = payload.generatedReportHistory.count { !it.filePath.isNullOrBlank() }
        if (missingReportFiles > 0) {
            warnings.add("Generated report metadata is preserved; local PDF/Excel files not present on this device can be re-exported anytime.")
        }
        if (manifest.sourceDatabaseVersion < BackupConstants.MIN_SUPPORTED_DATABASE_VERSION ||
            manifest.sourceDatabaseVersion > BackupConstants.CURRENT_DATABASE_VERSION
        ) {
            warnings.add("Backup database schema v${manifest.sourceDatabaseVersion} compatibility warning.")
        } else if (manifest.sourceDatabaseVersion < BackupConstants.CURRENT_DATABASE_VERSION) {
            warnings.add("Backup from older schema v${manifest.sourceDatabaseVersion} will be upgraded cleanly during restore.")
        }
        if (payload.financialReminders == null && payload.notificationPreferences == null) {
            warnings.add("This backup predates Financial Reminders & Notification Settings; existing reminder schedules and notification preferences on this device will be kept.")
        }

        val sizeBytes = knownFileSizeBytes ?: (manifestBytes.size + entriesBytes.values.sumOf { it.size.toLong() })
        return BackupInspectionResult.Valid(
            manifest = manifest,
            payload = payload,
            fileSizeBytes = sizeBytes,
            warnings = warnings
        )
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return buildString(digest.size * 2) {
            digest.forEach { byte ->
                val v = byte.toInt() and 0xFF
                append(HEX_CHARS[v ushr 4])
                append(HEX_CHARS[v and 0x0F])
            }
        }
    }

    fun computeAggregateChecksum(sections: List<BackupSectionMetadata>): String {
        val canonical = sections
            .sortedBy { it.path }
            .joinToString("\n") { "${it.path}|${it.recordCount}|${it.sha256.lowercase()}" }
        return sha256Hex(canonical.toByteArray(StandardCharsets.UTF_8))
    }

    private fun isSafeArchiveEntryPath(name: String): Boolean {
        if (name.isBlank()) return false
        if (name.startsWith("/") || name.startsWith("\\")) return false
        if (name.contains("\\")) return false
        if (name.split("/").any { it == ".." || it == "." || it.isEmpty() }) return false
        return true
    }

    private fun writeZipEntry(
        zos: ZipOutputStream,
        entryName: String,
        bytes: ByteArray,
        timestampMillis: Long
    ) {
        val entry = ZipEntry(entryName).apply {
            time = timestampMillis
            size = bytes.size.toLong()
        }
        zos.putNextEntry(entry)
        zos.write(bytes)
        zos.closeEntry()
    }

    private fun buildSerializedSections(payload: BackupPayload): List<SerializedSection> {
        fun sec(path: String, count: Int, json: String): SerializedSection =
            SerializedSection(path = path, recordCount = count, bytes = json.toByteArray(StandardCharsets.UTF_8))

        return buildList {
            add(sec(BackupConstants.SECTION_SETTINGS, 1, BackupSerializer.encodeUserSettings(payload.userSettings)))
            add(sec(BackupConstants.SECTION_WALLETS, payload.wallets.size, BackupSerializer.encodeWallets(payload.wallets)))
            add(sec(BackupConstants.SECTION_CATEGORIES, payload.categories.size, BackupSerializer.encodeCategories(payload.categories)))
            add(sec(BackupConstants.SECTION_INCOME_SOURCES, payload.incomeSources.size, BackupSerializer.encodeIncomeSources(payload.incomeSources)))
            add(sec(BackupConstants.SECTION_TRANSACTIONS, payload.transactions.size, BackupSerializer.encodeTransactions(payload.transactions)))
            add(sec(BackupConstants.SECTION_SAVINGS_GOALS, payload.savingsGoals.size, BackupSerializer.encodeSavingsGoals(payload.savingsGoals)))
            add(sec(BackupConstants.SECTION_SAVINGS_SETTINGS, if (payload.savingsSettings != null) 1 else 0, BackupSerializer.encodeSavingsSettings(payload.savingsSettings)))
            add(sec(BackupConstants.SECTION_SAVINGS_ACTIVITIES, payload.savingsActivities.size, BackupSerializer.encodeSavingsActivities(payload.savingsActivities)))
            add(sec(BackupConstants.SECTION_BUDGETS, payload.budgets.size, BackupSerializer.encodeBudgets(payload.budgets)))
            add(sec(BackupConstants.SECTION_BUDGET_PERIODS, payload.budgetPeriods.size, BackupSerializer.encodeBudgetPeriods(payload.budgetPeriods)))
            add(sec(BackupConstants.SECTION_BUDGET_SETTINGS, if (payload.budgetSettings != null) 1 else 0, BackupSerializer.encodeBudgetSettings(payload.budgetSettings)))
            add(sec(BackupConstants.SECTION_BUDGET_ALERT_LOGS, payload.budgetAlertLogs.size, BackupSerializer.encodeBudgetAlertLogs(payload.budgetAlertLogs)))
            add(sec(BackupConstants.SECTION_BUDGET_EXPENSE_ASSIGNMENTS, payload.budgetExpenseAssignments.size, BackupSerializer.encodeBudgetExpenseAssignments(payload.budgetExpenseAssignments)))
            add(sec(BackupConstants.SECTION_POCKET_MONEY_ACCOUNT, if (payload.pocketMoneyAccount != null) 1 else 0, BackupSerializer.encodePocketMoneyAccount(payload.pocketMoneyAccount)))
            add(sec(BackupConstants.SECTION_POCKET_MONEY_SUB_WALLETS, payload.pocketMoneySubWallets.size, BackupSerializer.encodePocketMoneySubWallets(payload.pocketMoneySubWallets)))
            add(sec(BackupConstants.SECTION_POCKET_MONEY_SETTINGS, if (payload.pocketMoneySettings != null) 1 else 0, BackupSerializer.encodePocketMoneySettings(payload.pocketMoneySettings)))
            add(sec(BackupConstants.SECTION_POCKET_MONEY_ACTIVITIES, payload.pocketMoneyActivities.size, BackupSerializer.encodePocketMoneyActivities(payload.pocketMoneyActivities)))
            add(sec(BackupConstants.SECTION_RECURRING_SCHEDULES, payload.recurringSchedules.size, BackupSerializer.encodeRecurringSchedules(payload.recurringSchedules)))
            add(sec(BackupConstants.SECTION_RECURRING_EXECUTIONS, payload.recurringExecutions.size, BackupSerializer.encodeRecurringExecutions(payload.recurringExecutions)))
            add(sec(BackupConstants.SECTION_RECURRING_SETTINGS, if (payload.recurringSettings != null) 1 else 0, BackupSerializer.encodeRecurringSettings(payload.recurringSettings)))
            add(sec(BackupConstants.SECTION_SAVED_REPORT_CONFIGS, payload.savedReportConfigurations.size, BackupSerializer.encodeSavedReportConfigurations(payload.savedReportConfigurations)))
            add(sec(BackupConstants.SECTION_GENERATED_REPORT_HISTORY, payload.generatedReportHistory.size, BackupSerializer.encodeGeneratedReportHistory(payload.generatedReportHistory)))
            add(sec(BackupConstants.SECTION_REPORT_PREFERENCES, if (payload.reportPreferences != null) 1 else 0, BackupSerializer.encodeReportPreferences(payload.reportPreferences)))
            payload.financialReminders?.let { reminders ->
                add(sec(BackupConstants.SECTION_FINANCIAL_REMINDERS, reminders.size, BackupSerializer.encodeFinancialReminders(reminders)))
            }
            payload.notificationPreferences?.let { notifPrefs ->
                add(sec(BackupConstants.SECTION_NOTIFICATION_PREFERENCES, 1, BackupSerializer.encodeNotificationPreferences(notifPrefs)))
            }
        }
    }

    private fun decodeV1Payload(entries: Map<String, ByteArray>): BackupPayload {
        fun text(path: String): String = entries.getValue(path).toString(StandardCharsets.UTF_8)
        fun optText(path: String): String? = entries[path]?.toString(StandardCharsets.UTF_8)
        return BackupPayload(
            userSettings = BackupSerializer.decodeUserSettings(text(BackupConstants.SECTION_SETTINGS)),
            wallets = BackupSerializer.decodeWallets(text(BackupConstants.SECTION_WALLETS)),
            categories = BackupSerializer.decodeCategories(text(BackupConstants.SECTION_CATEGORIES)),
            incomeSources = BackupSerializer.decodeIncomeSources(text(BackupConstants.SECTION_INCOME_SOURCES)),
            transactions = BackupSerializer.decodeTransactions(text(BackupConstants.SECTION_TRANSACTIONS)),
            savingsGoals = BackupSerializer.decodeSavingsGoals(text(BackupConstants.SECTION_SAVINGS_GOALS)),
            savingsSettings = BackupSerializer.decodeSavingsSettings(text(BackupConstants.SECTION_SAVINGS_SETTINGS)),
            savingsActivities = BackupSerializer.decodeSavingsActivities(text(BackupConstants.SECTION_SAVINGS_ACTIVITIES)),
            budgets = BackupSerializer.decodeBudgets(text(BackupConstants.SECTION_BUDGETS)),
            budgetPeriods = BackupSerializer.decodeBudgetPeriods(text(BackupConstants.SECTION_BUDGET_PERIODS)),
            budgetSettings = BackupSerializer.decodeBudgetSettings(text(BackupConstants.SECTION_BUDGET_SETTINGS)),
            budgetAlertLogs = BackupSerializer.decodeBudgetAlertLogs(text(BackupConstants.SECTION_BUDGET_ALERT_LOGS)),
            budgetExpenseAssignments = BackupSerializer.decodeBudgetExpenseAssignments(text(BackupConstants.SECTION_BUDGET_EXPENSE_ASSIGNMENTS)),
            pocketMoneyAccount = BackupSerializer.decodePocketMoneyAccount(text(BackupConstants.SECTION_POCKET_MONEY_ACCOUNT)),
            pocketMoneySubWallets = BackupSerializer.decodePocketMoneySubWallets(text(BackupConstants.SECTION_POCKET_MONEY_SUB_WALLETS)),
            pocketMoneySettings = BackupSerializer.decodePocketMoneySettings(text(BackupConstants.SECTION_POCKET_MONEY_SETTINGS)),
            pocketMoneyActivities = BackupSerializer.decodePocketMoneyActivities(text(BackupConstants.SECTION_POCKET_MONEY_ACTIVITIES)),
            recurringSchedules = BackupSerializer.decodeRecurringSchedules(text(BackupConstants.SECTION_RECURRING_SCHEDULES)),
            recurringExecutions = BackupSerializer.decodeRecurringExecutions(text(BackupConstants.SECTION_RECURRING_EXECUTIONS)),
            recurringSettings = BackupSerializer.decodeRecurringSettings(text(BackupConstants.SECTION_RECURRING_SETTINGS)),
            savedReportConfigurations = BackupSerializer.decodeSavedReportConfigurations(text(BackupConstants.SECTION_SAVED_REPORT_CONFIGS)),
            generatedReportHistory = BackupSerializer.decodeGeneratedReportHistory(text(BackupConstants.SECTION_GENERATED_REPORT_HISTORY)),
            reportPreferences = BackupSerializer.decodeReportPreferences(text(BackupConstants.SECTION_REPORT_PREFERENCES)),
            financialReminders = optText(BackupConstants.SECTION_FINANCIAL_REMINDERS)
                ?.let { BackupSerializer.decodeFinancialReminders(it) },
            notificationPreferences = optText(BackupConstants.SECTION_NOTIFICATION_PREFERENCES)
                ?.let { BackupSerializer.decodeNotificationPreferences(it) }
        )
    }

    private fun sectionRecordCounts(payload: BackupPayload): Map<String, Int> = buildMap {
        put(BackupConstants.SECTION_SETTINGS, 1)
        put(BackupConstants.SECTION_WALLETS, payload.wallets.size)
        put(BackupConstants.SECTION_CATEGORIES, payload.categories.size)
        put(BackupConstants.SECTION_INCOME_SOURCES, payload.incomeSources.size)
        put(BackupConstants.SECTION_TRANSACTIONS, payload.transactions.size)
        put(BackupConstants.SECTION_SAVINGS_GOALS, payload.savingsGoals.size)
        put(BackupConstants.SECTION_SAVINGS_SETTINGS, if (payload.savingsSettings != null) 1 else 0)
        put(BackupConstants.SECTION_SAVINGS_ACTIVITIES, payload.savingsActivities.size)
        put(BackupConstants.SECTION_BUDGETS, payload.budgets.size)
        put(BackupConstants.SECTION_BUDGET_PERIODS, payload.budgetPeriods.size)
        put(BackupConstants.SECTION_BUDGET_SETTINGS, if (payload.budgetSettings != null) 1 else 0)
        put(BackupConstants.SECTION_BUDGET_ALERT_LOGS, payload.budgetAlertLogs.size)
        put(BackupConstants.SECTION_BUDGET_EXPENSE_ASSIGNMENTS, payload.budgetExpenseAssignments.size)
        put(BackupConstants.SECTION_POCKET_MONEY_ACCOUNT, if (payload.pocketMoneyAccount != null) 1 else 0)
        put(BackupConstants.SECTION_POCKET_MONEY_SUB_WALLETS, payload.pocketMoneySubWallets.size)
        put(BackupConstants.SECTION_POCKET_MONEY_SETTINGS, if (payload.pocketMoneySettings != null) 1 else 0)
        put(BackupConstants.SECTION_POCKET_MONEY_ACTIVITIES, payload.pocketMoneyActivities.size)
        put(BackupConstants.SECTION_RECURRING_SCHEDULES, payload.recurringSchedules.size)
        put(BackupConstants.SECTION_RECURRING_EXECUTIONS, payload.recurringExecutions.size)
        put(BackupConstants.SECTION_RECURRING_SETTINGS, if (payload.recurringSettings != null) 1 else 0)
        put(BackupConstants.SECTION_SAVED_REPORT_CONFIGS, payload.savedReportConfigurations.size)
        put(BackupConstants.SECTION_GENERATED_REPORT_HISTORY, payload.generatedReportHistory.size)
        put(BackupConstants.SECTION_REPORT_PREFERENCES, if (payload.reportPreferences != null) 1 else 0)
        payload.financialReminders?.let { put(BackupConstants.SECTION_FINANCIAL_REMINDERS, it.size) }
        if (payload.notificationPreferences != null) {
            put(BackupConstants.SECTION_NOTIFICATION_PREFERENCES, 1)
        }
    }

    fun validatePayloadIntegrity(payload: BackupPayload): String? {
        if (payload.userSettings.financialYearStartMonth !in 1..12) {
            return "Invalid financial year start month: ${payload.userSettings.financialYearStartMonth}."
        }
        if (payload.userSettings.currencyCode.isBlank()) {
            return "Backup user settings contain a blank currency code."
        }
        if (payload.categories.isEmpty()) {
            return "Backup is missing required category catalog data."
        }

        val walletIds = payload.wallets.map { it.id }.toSet()
        if (walletIds.size != payload.wallets.size || walletIds.any { it <= 0L }) {
            return "Backup contains duplicate or invalid wallet IDs."
        }
        if (payload.wallets.any { it.name.isBlank() }) {
            return "Backup contains a wallet with a blank name."
        }

        val categoryIds = payload.categories.map { it.id }.toSet()
        if (categoryIds.size != payload.categories.size || categoryIds.any { it <= 0L }) {
            return "Backup contains duplicate or invalid category IDs."
        }
        if (payload.categories.any { it.name.isBlank() }) {
            return "Backup contains a category with a blank name."
        }

        val incomeSourceIds = payload.incomeSources.map { it.id }.toSet()
        if (incomeSourceIds.size != payload.incomeSources.size || incomeSourceIds.any { it <= 0L }) {
            return "Backup contains duplicate or invalid income source IDs."
        }
        if (payload.incomeSources.any { it.name.isBlank() }) {
            return "Backup contains an income source with a blank name."
        }

        val txIds = payload.transactions.map { it.id }.toSet()
        if (txIds.size != payload.transactions.size || txIds.any { it <= 0L }) {
            return "Backup contains duplicate or invalid transaction IDs."
        }
        payload.transactions.forEach { tx ->
            if (tx.amountRupees <= 0L) {
                return "Transaction #${tx.id} has invalid amount (${tx.amountRupees})."
            }
            if (tx.walletId !in walletIds) {
                return "Transaction #${tx.id} references missing wallet #${tx.walletId}."
            }
            if (tx.categoryId != null && tx.categoryId !in categoryIds) {
                return "Transaction #${tx.id} references missing category #${tx.categoryId}."
            }
            if (tx.incomeSourceId != null && tx.incomeSourceId !in incomeSourceIds) {
                return "Transaction #${tx.id} references missing income source #${tx.incomeSourceId}."
            }
        }

        val goalIds = payload.savingsGoals.map { it.id }.toSet()
        if (goalIds.size != payload.savingsGoals.size || goalIds.any { it <= 0L }) {
            return "Backup contains duplicate or invalid savings goal IDs."
        }
        payload.savingsGoals.forEach { goal ->
            if (goal.name.isBlank() || goal.targetAmountRupees <= 0L || goal.savedAmountRupees < 0L) {
                return "Savings goal #${goal.id} has invalid target or saved balance."
            }
        }
        payload.savingsSettings?.let { ss ->
            if (ss.id != SavingsSettingsEntity.SINGLETON_ID) {
                return "Savings settings singleton ID is invalid (${ss.id})."
            }
            if (ss.defaultGoalId != null && ss.defaultGoalId !in goalIds) {
                return "Savings settings references missing default goal #${ss.defaultGoalId}."
            }
        }
        val savingsActivityIds = payload.savingsActivities.map { it.id }.toSet()
        if (savingsActivityIds.size != payload.savingsActivities.size || savingsActivityIds.any { it <= 0L }) {
            return "Backup contains duplicate or invalid savings activity IDs."
        }
        payload.savingsActivities.forEach { act ->
            if (act.amountRupees <= 0L) {
                return "Savings activity #${act.id} has invalid amount (${act.amountRupees})."
            }
            if (act.sourceWalletId != null && act.sourceWalletId !in walletIds) {
                return "Savings activity #${act.id} references missing source wallet #${act.sourceWalletId}."
            }
            if (act.destinationWalletId != null && act.destinationWalletId !in walletIds) {
                return "Savings activity #${act.id} references missing destination wallet #${act.destinationWalletId}."
            }
            if (act.goalId != null && act.goalId !in goalIds) {
                return "Savings activity #${act.id} references missing goal #${act.goalId}."
            }
            if (act.sourceTransactionId != null && act.sourceTransactionId !in txIds) {
                return "Savings activity #${act.id} references missing transaction #${act.sourceTransactionId}."
            }
        }

        val budgetIds = payload.budgets.map { it.id }.toSet()
        if (budgetIds.size != payload.budgets.size || budgetIds.any { it <= 0L }) {
            return "Backup contains duplicate or invalid budget IDs."
        }
        payload.budgets.forEach { b ->
            if (b.name.isBlank() || b.amountRupees <= 0L) {
                return "Budget #${b.id} has blank name or invalid amount."
            }
        }
        payload.budgetSettings?.let { bs ->
            if (bs.id != BudgetSettingsEntity.SINGLETON_ID) {
                return "Budget settings singleton ID is invalid (${bs.id})."
            }
        }
        val periodIds = payload.budgetPeriods.map { it.id }.toSet()
        if (periodIds.size != payload.budgetPeriods.size || periodIds.any { it <= 0L }) {
            return "Backup contains duplicate or invalid budget period IDs."
        }
        payload.budgetPeriods.forEach { p ->
            if (p.budgetId !in budgetIds) {
                return "Budget period #${p.id} references missing budget #${p.budgetId}."
            }
        }
        val alertIds = payload.budgetAlertLogs.map { it.id }.toSet()
        if (alertIds.size != payload.budgetAlertLogs.size || alertIds.any { it <= 0L }) {
            return "Backup contains duplicate or invalid budget alert IDs."
        }
        payload.budgetAlertLogs.forEach { a ->
            if (a.budgetId !in budgetIds) {
                return "Budget alert #${a.id} references missing budget #${a.budgetId}."
            }
        }
        val assignedTxIds = payload.budgetExpenseAssignments.map { it.transactionId }.toSet()
        if (assignedTxIds.size != payload.budgetExpenseAssignments.size) {
            return "Backup contains duplicate budget expense assignment transaction IDs."
        }
        payload.budgetExpenseAssignments.forEach { asn ->
            if (asn.transactionId !in txIds) {
                return "Budget assignment references missing transaction #${asn.transactionId}."
            }
            if (asn.budgetId !in budgetIds) {
                return "Budget assignment references missing budget #${asn.budgetId}."
            }
        }

        payload.pocketMoneyAccount?.let { acc ->
            if (acc.id != PocketMoneyAccountEntity.SINGLETON_ID || acc.mainBalanceRupees < 0L) {
                return "Pocket Money account record is invalid."
            }
        }
        val subWalletIds = payload.pocketMoneySubWallets.map { it.id }.toSet()
        if (subWalletIds.size != payload.pocketMoneySubWallets.size || subWalletIds.any { it <= 0L }) {
            return "Backup contains duplicate or invalid Pocket Money sub-wallet IDs."
        }
        payload.pocketMoneySubWallets.forEach { sw ->
            if (sw.name.isBlank() || sw.balanceRupees < 0L) {
                return "Pocket Money sub-wallet #${sw.id} has invalid name or negative balance."
            }
        }
        payload.pocketMoneySettings?.let { pms ->
            if (pms.id != PocketMoneySettingsEntity.SINGLETON_ID) {
                return "Pocket Money settings singleton ID is invalid (${pms.id})."
            }
            if (pms.defaultSubWalletId != null && pms.defaultSubWalletId !in subWalletIds) {
                return "Pocket Money settings references missing sub-wallet #${pms.defaultSubWalletId}."
            }
        }
        val pmActIds = payload.pocketMoneyActivities.map { it.id }.toSet()
        if (pmActIds.size != payload.pocketMoneyActivities.size || pmActIds.any { it <= 0L }) {
            return "Backup contains duplicate or invalid Pocket Money activity IDs."
        }
        payload.pocketMoneyActivities.forEach { act ->
            if (act.amountRupees <= 0L) {
                return "Pocket Money activity #${act.id} has invalid amount."
            }
            if (act.sourceWalletId != null && act.sourceWalletId !in walletIds) {
                return "Pocket Money activity #${act.id} references missing wallet #${act.sourceWalletId}."
            }
            if (act.subWalletId != null && act.subWalletId !in subWalletIds) {
                return "Pocket Money activity #${act.id} references missing sub-wallet #${act.subWalletId}."
            }
            if (act.targetSubWalletId != null && act.targetSubWalletId !in subWalletIds) {
                return "Pocket Money activity #${act.id} references missing target sub-wallet #${act.targetSubWalletId}."
            }
            if (act.categoryId != null && act.categoryId !in categoryIds) {
                return "Pocket Money activity #${act.id} references missing category #${act.categoryId}."
            }
            if (act.sourceTransactionId != null && act.sourceTransactionId !in txIds) {
                return "Pocket Money activity #${act.id} references missing transaction #${act.sourceTransactionId}."
            }
        }

        val scheduleIds = payload.recurringSchedules.map { it.id }.toSet()
        if (scheduleIds.size != payload.recurringSchedules.size || scheduleIds.any { it <= 0L }) {
            return "Backup contains duplicate or invalid recurring schedule IDs."
        }
        payload.recurringSchedules.forEach { sch ->
            if (sch.title.isBlank() || sch.amountRupees <= 0L) {
                return "Recurring schedule #${sch.id} has blank title or invalid amount."
            }
            if (sch.walletId != null && sch.walletId !in walletIds) {
                return "Recurring schedule #${sch.id} references missing wallet #${sch.walletId}."
            }
            if (sch.categoryId != null && sch.categoryId !in categoryIds) {
                return "Recurring schedule #${sch.id} references missing category #${sch.categoryId}."
            }
            if (sch.incomeSourceId != null && sch.incomeSourceId !in incomeSourceIds) {
                return "Recurring schedule #${sch.id} references missing income source #${sch.incomeSourceId}."
            }
        }
        val execIds = payload.recurringExecutions.map { it.id }.toSet()
        if (execIds.size != payload.recurringExecutions.size || execIds.any { it <= 0L }) {
            return "Backup contains duplicate or invalid recurring execution IDs."
        }
        val execOccurrenceKeys = hashSetOf<Pair<Long, Long>>()
        payload.recurringExecutions.forEach { ex ->
            if (ex.recurringId != null) {
                if (ex.recurringId !in scheduleIds) {
                    return "Recurring execution #${ex.id} references missing schedule #${ex.recurringId}."
                }
                if (!execOccurrenceKeys.add(ex.recurringId to ex.scheduledDateMillis)) {
                    return "Duplicate recurring execution occurrence for schedule #${ex.recurringId}."
                }
            }
            if (ex.transactionId != null && ex.transactionId !in txIds) {
                return "Recurring execution #${ex.id} references missing transaction #${ex.transactionId}."
            }
        }
        payload.recurringSettings?.let { rs ->
            if (rs.id != RecurringSettingsEntity.SINGLETON_ID) {
                return "Recurring settings singleton ID is invalid (${rs.id})."
            }
        }

        val reportConfigIds = payload.savedReportConfigurations.map { it.id }.toSet()
        if (reportConfigIds.size != payload.savedReportConfigurations.size || reportConfigIds.any { it <= 0L }) {
            return "Backup contains duplicate or invalid saved report configuration IDs."
        }
        val reportHistoryIds = payload.generatedReportHistory.map { it.id }.toSet()
        if (reportHistoryIds.size != payload.generatedReportHistory.size || reportHistoryIds.any { it <= 0L }) {
            return "Backup contains duplicate or invalid report history IDs."
        }
        payload.generatedReportHistory.forEach { rh ->
            if (rh.configurationId != null && rh.configurationId !in reportConfigIds) {
                return "Report history #${rh.id} references missing configuration #${rh.configurationId}."
            }
        }
        payload.reportPreferences?.let { rp ->
            if (rp.id != ReportPreferencesEntity.SINGLETON_ID) {
                return "Report preferences singleton ID is invalid (${rp.id})."
            }
        }

        payload.financialReminders?.let { reminders ->
            val reminderIds = reminders.map { it.id }.toSet()
            if (reminderIds.size != reminders.size || reminderIds.any { it <= 0L }) {
                return "Backup contains duplicate or invalid financial reminder IDs."
            }
            reminders.forEach { rem ->
                if (rem.title.isBlank()) {
                    return "Financial reminder #${rem.id} has a blank title."
                }
                if (rem.scheduledAtMillis <= 0L) {
                    return "Financial reminder #${rem.id} has an invalid schedule timestamp."
                }
                if (rem.status == FinancialReminderStatus.SNOOZED &&
                    rem.snoozedUntilMillis != null &&
                    rem.snoozedUntilMillis <= 0L
                ) {
                    return "Financial reminder #${rem.id} has an invalid snooze timestamp."
                }
            }
        }

        payload.notificationPreferences?.let { np ->
            if (np.defaultSnoozeMinutes !in 1..10_080) {
                return "Notification preferences contain invalid snooze duration (${np.defaultSnoozeMinutes} min)."
            }
            if (np.defaultReminderHour !in 0..23 || np.defaultReminderMinute !in 0..59) {
                return "Notification preferences contain invalid default reminder time."
            }
        }

        return null
    }

    private fun invalidArchive(
        reason: BackupErrorReason,
        status: BackupVerificationStatus,
        message: String
    ): BackupInspectionResult.Invalid = BackupInspectionResult.Invalid(
        reason = reason,
        verificationStatus = status,
        userMessage = message
    )

    private const val HEX_CHARS = "0123456789abcdef"
}
