package com.hisabkitab.app.viewmodels

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hisabkitab.app.models.CategoryEntity
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.GeneratedReportHistoryEntity
import com.hisabkitab.app.models.IncomeSourceEntity
import com.hisabkitab.app.models.ReportComparisonMode
import com.hisabkitab.app.models.ReportExportFormat
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.ReportPeriodType
import com.hisabkitab.app.models.ReportPreferencesEntity
import com.hisabkitab.app.models.ReportRetentionPolicy
import com.hisabkitab.app.models.ReportScheduleFrequency
import com.hisabkitab.app.models.ReportSection
import com.hisabkitab.app.models.SavedReportConfigurationEntity
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.repositories.ReportRepository
import com.hisabkitab.app.repositories.ScheduledGenerationResult
import com.hisabkitab.app.utilities.BudgetCalculator
import com.hisabkitab.app.utilities.ReportExcelExporter
import com.hisabkitab.app.utilities.ReportExportOptions
import com.hisabkitab.app.utilities.ReportFilterState
import com.hisabkitab.app.utilities.ReportPdfExporter
import com.hisabkitab.app.workers.ReportScheduleManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class CustomReportBuilderUiState(
    val editingConfigId: Long? = null,
    val configName: String = "",
    val statementTitle: String = "HisabKitab Financial Statement",
    val personalName: String = "",
    val includePersonalDetails: Boolean = true,
    val selectedSections: Set<ReportSection> = ReportSection.entries.toSet(),
    val selectedWalletIds: Set<Long> = emptySet(),
    val selectedCategoryIds: Set<Long> = emptySet(),
    val selectedIncomeSourceIds: Set<Long> = emptySet(),
    val periodType: ReportPeriodType = ReportPeriodType.MONTHLY,
    val customStartMillis: Long? = null,
    val customEndMillis: Long? = null,
    val comparisonMode: ReportComparisonMode = ReportComparisonMode.PREVIOUS_PERIOD,
    val customCompareStartMillis: Long? = null,
    val customCompareEndMillis: Long? = null,
    val exportFormat: ReportExportFormat = ReportExportFormat.PDF,
    val reportLanguage: ReportLanguage = ReportLanguage.ENGLISH,
    val customLogoPath: String? = null,
    val savedConfigurations: List<SavedReportConfigurationEntity> = emptyList(),
    val wallets: List<WalletEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val incomeSources: List<IncomeSourceEntity> = emptyList(),
    val currency: CurrencyOption = CurrencyOption.PKR,
    val isGenerating: Boolean = false,
    val previewState: ExportPreviewState? = null,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

private data class BuilderDraft(
    val editingConfigId: Long? = null,
    val configName: String = "",
    val statementTitle: String = "HisabKitab Financial Statement",
    val personalName: String = "",
    val includePersonalDetails: Boolean = true,
    val selectedSections: Set<ReportSection> = ReportSection.entries.toSet(),
    val selectedWalletIds: Set<Long> = emptySet(),
    val selectedCategoryIds: Set<Long> = emptySet(),
    val selectedIncomeSourceIds: Set<Long> = emptySet(),
    val periodType: ReportPeriodType = ReportPeriodType.MONTHLY,
    val customStartMillis: Long? = null,
    val customEndMillis: Long? = null,
    val comparisonMode: ReportComparisonMode = ReportComparisonMode.PREVIOUS_PERIOD,
    val customCompareStartMillis: Long? = null,
    val customCompareEndMillis: Long? = null,
    val exportFormat: ReportExportFormat = ReportExportFormat.PDF,
    val reportLanguage: ReportLanguage = ReportLanguage.ENGLISH,
    val customLogoPath: String? = null,
    val isGenerating: Boolean = false,
    val previewState: ExportPreviewState? = null,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

class CustomReportBuilderViewModel(
    private val initialConfigId: Long?,
    private val reportRepository: ReportRepository
) : ViewModel() {

    private val draftFlow = MutableStateFlow(BuilderDraft(editingConfigId = initialConfigId))

    init {
        viewModelScope.launch {
            val prefs = reportRepository.reportPreferences.first()
            if (initialConfigId != null && initialConfigId > 0L) {
                val existing = reportRepository.getSavedConfiguration(initialConfigId)
                if (existing != null) {
                    applyConfigToDraft(existing, prefs)
                    return@launch
                }
            }
            draftFlow.update {
                it.copy(
                    statementTitle = prefs.defaultStatementTitle,
                    personalName = prefs.personalName,
                    includePersonalDetails = prefs.showPersonalDetailsByDefault,
                    reportLanguage = prefs.defaultLanguage,
                    customLogoPath = prefs.customLogoUri
                )
            }
        }
    }

    val uiState: StateFlow<CustomReportBuilderUiState> = combine(
        draftFlow,
        reportRepository.savedConfigurations,
        combine(
            reportRepository.allWallets,
            reportRepository.allCategories,
            reportRepository.allIncomeSources
        ) { wallets, categories, incomeSources ->
            Triple(wallets, categories, incomeSources)
        },
        reportRepository.userPreferences
    ) { draft, configs, (wallets, categories, incomeSources), userPrefs ->
        CustomReportBuilderUiState(
            editingConfigId = draft.editingConfigId,
            configName = draft.configName,
            statementTitle = draft.statementTitle,
            personalName = draft.personalName,
            includePersonalDetails = draft.includePersonalDetails,
            selectedSections = draft.selectedSections,
            selectedWalletIds = draft.selectedWalletIds,
            selectedCategoryIds = draft.selectedCategoryIds,
            selectedIncomeSourceIds = draft.selectedIncomeSourceIds,
            periodType = draft.periodType,
            customStartMillis = draft.customStartMillis,
            customEndMillis = draft.customEndMillis,
            comparisonMode = draft.comparisonMode,
            customCompareStartMillis = draft.customCompareStartMillis,
            customCompareEndMillis = draft.customCompareEndMillis,
            exportFormat = draft.exportFormat,
            reportLanguage = draft.reportLanguage,
            customLogoPath = draft.customLogoPath,
            savedConfigurations = configs,
            wallets = wallets,
            categories = categories,
            incomeSources = incomeSources,
            currency = CurrencyOption.fromCode(userPrefs.currencyCode),
            isGenerating = draft.isGenerating,
            previewState = draft.previewState,
            feedbackMessage = draft.feedbackMessage,
            errorMessage = draft.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CustomReportBuilderUiState()
    )

    fun onConfigNameChanged(name: String) = draftFlow.update { it.copy(configName = name, errorMessage = null) }
    fun onStatementTitleChanged(title: String) = draftFlow.update { it.copy(statementTitle = title) }
    fun onPersonalNameChanged(name: String) = draftFlow.update { it.copy(personalName = name) }
    fun onIncludePersonalDetailsChanged(include: Boolean) = draftFlow.update { it.copy(includePersonalDetails = include) }
    fun onPeriodTypeSelected(type: ReportPeriodType) = draftFlow.update { it.copy(periodType = type) }
    fun onCustomDateRangeSelected(startMillis: Long, endMillis: Long) = draftFlow.update {
        it.copy(
            periodType = ReportPeriodType.CUSTOM_RANGE,
            customStartMillis = minOf(startMillis, endMillis),
            customEndMillis = maxOf(startMillis, endMillis)
        )
    }
    fun onComparisonModeSelected(mode: ReportComparisonMode) = draftFlow.update { it.copy(comparisonMode = mode) }
    fun onCustomCompareRangeSelected(startMillis: Long, endMillis: Long) = draftFlow.update {
        it.copy(
            comparisonMode = ReportComparisonMode.CUSTOM_RANGE,
            customCompareStartMillis = minOf(startMillis, endMillis),
            customCompareEndMillis = maxOf(startMillis, endMillis)
        )
    }
    fun onExportFormatSelected(format: ReportExportFormat) = draftFlow.update { it.copy(exportFormat = format) }
    fun onLanguageSelected(language: ReportLanguage) = draftFlow.update { it.copy(reportLanguage = language) }

    fun toggleSection(section: ReportSection) {
        draftFlow.update { draft ->
            val next = draft.selectedSections.toMutableSet()
            if (section in next) {
                if (next.size > 1) next.remove(section)
            } else {
                next.add(section)
            }
            draft.copy(selectedSections = next)
        }
    }

    fun toggleWallet(walletId: Long) {
        draftFlow.update { draft ->
            val next = draft.selectedWalletIds.toMutableSet()
            if (!next.add(walletId)) next.remove(walletId)
            draft.copy(selectedWalletIds = next)
        }
    }

    fun toggleCategory(categoryId: Long) {
        draftFlow.update { draft ->
            val next = draft.selectedCategoryIds.toMutableSet()
            if (!next.add(categoryId)) next.remove(categoryId)
            draft.copy(selectedCategoryIds = next)
        }
    }

    fun toggleIncomeSource(sourceId: Long) {
        draftFlow.update { draft ->
            val next = draft.selectedIncomeSourceIds.toMutableSet()
            if (!next.add(sourceId)) next.remove(sourceId)
            draft.copy(selectedIncomeSourceIds = next)
        }
    }

    fun loadConfiguration(config: SavedReportConfigurationEntity) {
        viewModelScope.launch {
            val prefs = reportRepository.reportPreferences.first()
            applyConfigToDraft(config, prefs)
        }
    }

    fun resetDraft() {
        viewModelScope.launch {
            val prefs = reportRepository.reportPreferences.first()
            draftFlow.value = BuilderDraft(
                statementTitle = prefs.defaultStatementTitle,
                personalName = prefs.personalName,
                includePersonalDetails = prefs.showPersonalDetailsByDefault,
                reportLanguage = prefs.defaultLanguage,
                customLogoPath = prefs.customLogoUri
            )
        }
    }

    fun saveConfiguration() {
        val draft = draftFlow.value
        val trimmedName = draft.configName.trim()
        if (trimmedName.isEmpty()) {
            draftFlow.update { it.copy(errorMessage = "Enter a configuration name before saving.") }
            return
        }
        viewModelScope.launch {
            reportRepository.updateReportPreferences { prefs ->
                prefs.copy(
                    personalName = draft.personalName.trim(),
                    defaultStatementTitle = draft.statementTitle.trim().ifEmpty { prefs.defaultStatementTitle },
                    showPersonalDetailsByDefault = draft.includePersonalDetails
                )
            }
            val savedId = reportRepository.saveConfiguration(
                SavedReportConfigurationEntity(
                    id = draft.editingConfigId ?: 0L,
                    name = trimmedName,
                    sectionsCsv = ReportSection.toCsv(draft.selectedSections),
                    categoryIdsCsv = BudgetCalculator.toIdCsv(draft.selectedCategoryIds),
                    walletIdsCsv = BudgetCalculator.toIdCsv(draft.selectedWalletIds),
                    incomeSourceIdsCsv = BudgetCalculator.toIdCsv(draft.selectedIncomeSourceIds),
                    periodType = draft.periodType,
                    customStartMillis = draft.customStartMillis,
                    customEndMillis = draft.customEndMillis,
                    comparisonMode = draft.comparisonMode,
                    customCompareStartMillis = draft.customCompareStartMillis,
                    customCompareEndMillis = draft.customCompareEndMillis,
                    exportFormat = draft.exportFormat,
                    reportLanguage = draft.reportLanguage,
                    includePersonalDetails = draft.includePersonalDetails,
                    statementTitle = draft.statementTitle.trim()
                )
            )
            draftFlow.update {
                it.copy(
                    editingConfigId = savedId,
                    feedbackMessage = "Saved configuration \"$trimmedName\"."
                )
            }
        }
    }

    fun deleteConfiguration(configId: Long) {
        viewModelScope.launch {
            reportRepository.deleteConfiguration(configId)
            draftFlow.update {
                if (it.editingConfigId == configId) {
                    it.copy(editingConfigId = null, feedbackMessage = "Configuration deleted.")
                } else {
                    it.copy(feedbackMessage = "Configuration deleted.")
                }
            }
        }
    }

    fun importCustomLogo(context: Context, uri: Uri) {
        viewModelScope.launch {
            val savedPath = reportRepository.importCustomLogoFromUri(context, uri)
            if (savedPath != null) {
                draftFlow.update { it.copy(customLogoPath = savedPath, feedbackMessage = "Custom logo updated.") }
            } else {
                draftFlow.update { it.copy(errorMessage = "Could not load selected logo image.") }
            }
        }
    }

    fun clearCustomLogo() {
        viewModelScope.launch {
            reportRepository.clearCustomLogo()
            draftFlow.update { it.copy(customLogoPath = null, feedbackMessage = "Custom logo removed.") }
        }
    }

    fun generateCustomReport() {
        val draft = draftFlow.value
        if (draft.isGenerating) return
        viewModelScope.launch {
            draftFlow.update { it.copy(isGenerating = true, errorMessage = null, feedbackMessage = null) }
            try {
                reportRepository.updateReportPreferences { prefs ->
                    prefs.copy(
                        personalName = draft.personalName.trim(),
                        defaultStatementTitle = draft.statementTitle.trim().ifEmpty { prefs.defaultStatementTitle },
                        showPersonalDetailsByDefault = draft.includePersonalDetails
                    )
                }
                val filter = ReportFilterState(
                    periodType = draft.periodType,
                    customStartMillis = draft.customStartMillis,
                    customEndMillis = draft.customEndMillis,
                    comparisonMode = draft.comparisonMode,
                    customCompareStartMillis = draft.customCompareStartMillis,
                    customCompareEndMillis = draft.customCompareEndMillis,
                    selectedWalletIds = draft.selectedWalletIds,
                    selectedCategoryIds = draft.selectedCategoryIds,
                    selectedIncomeSourceIds = draft.selectedIncomeSourceIds,
                    reportLanguage = draft.reportLanguage
                )
                val entry = reportRepository.generateManualReport(
                    filter = filter,
                    format = draft.exportFormat,
                    language = draft.reportLanguage,
                    sections = draft.selectedSections,
                    title = draft.statementTitle,
                    personalName = draft.personalName,
                    showPersonalDetails = draft.includePersonalDetails,
                    configurationId = draft.editingConfigId
                )
                val file = entry.filePath?.let(::File)
                val bitmaps = if (draft.exportFormat == ReportExportFormat.PDF && file != null) {
                    withContext(Dispatchers.IO) { ReportPdfExporter.renderPdfPreviewBitmaps(file) }
                } else {
                    emptyList()
                }
                val sheets = if (draft.exportFormat == ReportExportFormat.EXCEL) {
                    val bundle = reportRepository.buildBundleOnce(filter)
                    val currency = uiState.value.currency
                    ReportExcelExporter.buildSheets(
                        bundle = bundle,
                        options = ReportExportOptions(
                            title = entry.title,
                            personalName = draft.personalName,
                            showPersonalDetails = draft.includePersonalDetails,
                            customLogoFilePath = draft.customLogoPath,
                            sections = draft.selectedSections,
                            language = draft.reportLanguage,
                            currency = currency
                        )
                    )
                } else {
                    emptyList()
                }

                draftFlow.update {
                    it.copy(
                        isGenerating = false,
                        previewState = ExportPreviewState(entry, file, bitmaps, sheets),
                        feedbackMessage = "Custom ${draft.exportFormat.label} generated."
                    )
                }
            } catch (e: Exception) {
                draftFlow.update {
                    it.copy(isGenerating = false, errorMessage = e.message ?: "Export failed.")
                }
            }
        }
    }

    fun dismissPreview() = draftFlow.update { it.copy(previewState = null) }
    fun clearFeedback() = draftFlow.update { it.copy(feedbackMessage = null, errorMessage = null) }

    private fun applyConfigToDraft(
        config: SavedReportConfigurationEntity,
        prefs: ReportPreferencesEntity
    ) {
        draftFlow.value = BuilderDraft(
            editingConfigId = config.id,
            configName = config.name,
            statementTitle = config.statementTitle ?: prefs.defaultStatementTitle,
            personalName = prefs.personalName,
            includePersonalDetails = config.includePersonalDetails,
            selectedSections = ReportSection.parseCsv(config.sectionsCsv),
            selectedWalletIds = BudgetCalculator.parseIdCsv(config.walletIdsCsv),
            selectedCategoryIds = BudgetCalculator.parseIdCsv(config.categoryIdsCsv),
            selectedIncomeSourceIds = BudgetCalculator.parseIdCsv(config.incomeSourceIdsCsv),
            periodType = config.periodType,
            customStartMillis = config.customStartMillis,
            customEndMillis = config.customEndMillis,
            comparisonMode = config.comparisonMode,
            customCompareStartMillis = config.customCompareStartMillis,
            customCompareEndMillis = config.customCompareEndMillis,
            exportFormat = config.exportFormat,
            reportLanguage = config.reportLanguage,
            customLogoPath = prefs.customLogoUri
        )
    }
}

data class ReportHistoryUiState(
    val historyEntries: List<GeneratedReportHistoryEntity> = emptyList(),
    val preferences: ReportPreferencesEntity = ReportPreferencesEntity(),
    val currency: CurrencyOption = CurrencyOption.PKR,
    val isBusy: Boolean = false,
    val previewState: ExportPreviewState? = null,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

class ReportHistoryViewModel(
    private val reportRepository: ReportRepository,
    private val scheduleManager: ReportScheduleManager? = null
) : ViewModel() {

    private val localMeta = MutableStateFlow(LocalHistoryMeta())

    private data class LocalHistoryMeta(
        val isBusy: Boolean = false,
        val previewState: ExportPreviewState? = null,
        val feedbackMessage: String? = null,
        val errorMessage: String? = null
    )

    val uiState: StateFlow<ReportHistoryUiState> = combine(
        reportRepository.reportHistory,
        reportRepository.reportPreferences,
        reportRepository.userPreferences,
        localMeta
    ) { history, reportPrefs, userPrefs, meta ->
        ReportHistoryUiState(
            historyEntries = history,
            preferences = reportPrefs,
            currency = CurrencyOption.fromCode(userPrefs.currencyCode),
            isBusy = meta.isBusy,
            previewState = meta.previewState,
            feedbackMessage = meta.feedbackMessage,
            errorMessage = meta.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReportHistoryUiState()
    )

    fun previewHistoryEntry(entry: GeneratedReportHistoryEntity) {
        viewModelScope.launch {
            localMeta.update { it.copy(isBusy = true, errorMessage = null) }
            try {
                val existingFile = entry.filePath?.let(::File)?.takeIf { it.exists() }
                val effectiveEntry: GeneratedReportHistoryEntity
                val effectiveFile: File?
                if (existingFile != null) {
                    effectiveEntry = entry
                    effectiveFile = existingFile
                } else {
                    // Auto-summary without file or cleaned file: generate fresh copy cleanly for preview/share
                    val regenerated = reportRepository.reExportHistoryEntry(
                        historyId = entry.id,
                        format = entry.exportFormat,
                        language = entry.reportLanguage
                    ) ?: entry
                    effectiveEntry = regenerated
                    effectiveFile = regenerated.filePath?.let(::File)?.takeIf { it.exists() }
                }

                val bitmaps = if (effectiveEntry.exportFormat == ReportExportFormat.PDF && effectiveFile != null) {
                    withContext(Dispatchers.IO) { ReportPdfExporter.renderPdfPreviewBitmaps(effectiveFile) }
                } else {
                    emptyList()
                }
                val sheets = if (effectiveEntry.exportFormat == ReportExportFormat.EXCEL) {
                    val prefs = reportRepository.getReportPreferencesOnce()
                    val filter = ReportFilterState(
                        periodType = ReportPeriodType.CUSTOM_RANGE,
                        referenceMillis = effectiveEntry.periodStartMillis,
                        customStartMillis = effectiveEntry.periodStartMillis,
                        customEndMillis = effectiveEntry.periodEndMillis,
                        reportLanguage = effectiveEntry.reportLanguage
                    )
                    val bundle = reportRepository.buildBundleOnce(filter)
                    ReportExcelExporter.buildSheets(
                        bundle = bundle,
                        options = ReportExportOptions(
                            title = effectiveEntry.title,
                            personalName = prefs.personalName,
                            showPersonalDetails = prefs.showPersonalDetailsByDefault,
                            customLogoFilePath = prefs.customLogoUri,
                            sections = ReportSection.parseCsv(effectiveEntry.sectionsCsv),
                            language = effectiveEntry.reportLanguage,
                            currency = uiState.value.currency
                        )
                    )
                } else {
                    emptyList()
                }
                localMeta.update {
                    it.copy(
                        isBusy = false,
                        previewState = ExportPreviewState(effectiveEntry, effectiveFile, bitmaps, sheets)
                    )
                }
            } catch (e: Exception) {
                localMeta.update { it.copy(isBusy = false, errorMessage = e.message ?: "Unable to preview report.") }
            }
        }
    }

    fun reExportEntry(
        historyId: Long,
        format: ReportExportFormat,
        language: ReportLanguage
    ) {
        viewModelScope.launch {
            localMeta.update { it.copy(isBusy = true, errorMessage = null, feedbackMessage = null) }
            try {
                val created = reportRepository.reExportHistoryEntry(historyId, format, language)
                localMeta.update {
                    it.copy(
                        isBusy = false,
                        feedbackMessage = if (created != null) "Re-exported ${format.label} (${language.label})." else null
                    )
                }
            } catch (e: Exception) {
                localMeta.update { it.copy(isBusy = false, errorMessage = e.message ?: "Re-export failed.") }
            }
        }
    }

    fun deleteHistoryEntry(historyId: Long) {
        viewModelScope.launch {
            val deleted = reportRepository.deleteHistoryEntry(historyId)
            localMeta.update {
                it.copy(
                    feedbackMessage = if (deleted) {
                        "Report removed from history (financial records untouched)."
                    } else {
                        "Report entry not found."
                    }
                )
            }
        }
    }

    fun updateRetentionPolicy(policy: ReportRetentionPolicy) {
        viewModelScope.launch {
            val removed = reportRepository.updateRetentionPolicy(policy)
            localMeta.update {
                it.copy(
                    feedbackMessage = if (removed > 0) {
                        "Retention updated to ${policy.label}. Cleaned $removed expired report(s)."
                    } else {
                        "Retention policy updated to ${policy.label}."
                    }
                )
            }
        }
    }

    fun updateSchedulePreferences(transform: (ReportPreferencesEntity) -> ReportPreferencesEntity) {
        viewModelScope.launch {
            val updated = reportRepository.updateReportPreferences(transform)
            scheduleManager?.syncSchedules(updated)
            localMeta.update { it.copy(feedbackMessage = "Automatic summary schedule updated.") }
        }
    }

    fun generateSummaryNow(frequency: ReportScheduleFrequency) {
        viewModelScope.launch {
            localMeta.update { it.copy(isBusy = true, errorMessage = null, feedbackMessage = null) }
            try {
                val result = reportRepository.generateScheduledSummaryIfNeeded(
                    frequency = frequency,
                    forceGenerate = true
                )
                val msg = when (result) {
                    is ScheduledGenerationResult.Generated ->
                        "${frequency.label} summary generated and added to history."
                    is ScheduledGenerationResult.AlreadyGenerated ->
                        "${frequency.label} summary for ${result.existingEntry.periodLabel} already exists."
                    ScheduledGenerationResult.SkippedDisabled,
                    ScheduledGenerationResult.SkippedScheduleNotDue ->
                        "Summary check complete."
                }
                localMeta.update { it.copy(isBusy = false, feedbackMessage = msg) }
            } catch (e: Exception) {
                localMeta.update { it.copy(isBusy = false, errorMessage = e.message ?: "Failed to generate summary.") }
            }
        }
    }

    fun dismissPreview() = localMeta.update { it.copy(previewState = null) }
    fun clearFeedback() = localMeta.update { it.copy(feedbackMessage = null, errorMessage = null) }
}
