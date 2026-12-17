package com.hisabkitab.app.viewmodels

import android.graphics.Bitmap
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
import com.hisabkitab.app.models.ReportSection
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.repositories.ReportRepository
import com.hisabkitab.app.utilities.CategoryReportItem
import com.hisabkitab.app.utilities.CompleteReportBundle
import com.hisabkitab.app.utilities.ExcelSheetData
import com.hisabkitab.app.utilities.IncomeSourceReportItem
import com.hisabkitab.app.utilities.ReportExcelExporter
import com.hisabkitab.app.utilities.ReportExportOptions
import com.hisabkitab.app.utilities.ReportFilterState
import com.hisabkitab.app.utilities.ReportPdfExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar

data class ExportPreviewState(
    val historyEntry: GeneratedReportHistoryEntity,
    val file: File?,
    val pdfBitmaps: List<Bitmap> = emptyList(),
    val excelSheets: List<ExcelSheetData> = emptyList()
)

data class ReportsUiState(
    val isLoading: Boolean = true,
    val filter: ReportFilterState = ReportFilterState(),
    val bundle: CompleteReportBundle? = null,
    val currency: CurrencyOption = CurrencyOption.PKR,
    val preferences: ReportPreferencesEntity = ReportPreferencesEntity(),
    val wallets: List<WalletEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val incomeSources: List<IncomeSourceEntity> = emptyList(),
    val selectedChartBucketKey: String? = null,
    val selectedCategoryDrilldown: CategoryReportItem? = null,
    val selectedIncomeSourceDrilldown: IncomeSourceReportItem? = null,
    val isExporting: Boolean = false,
    val previewState: ExportPreviewState? = null,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

private data class ReportsMetaState(
    val selectedBucketKey: String? = null,
    val selectedCategory: CategoryReportItem? = null,
    val selectedIncomeSource: IncomeSourceReportItem? = null,
    val isExporting: Boolean = false,
    val previewState: ExportPreviewState? = null,
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModel(
    private val reportRepository: ReportRepository
) : ViewModel() {

    private val filterFlow = MutableStateFlow(ReportFilterState())
    private val metaStateFlow = MutableStateFlow(ReportsMetaState())
    private var hasSyncedDefaultLanguage = false

    init {
        viewModelScope.launch {
            reportRepository.reportPreferences.collect { prefs ->
                if (!hasSyncedDefaultLanguage) {
                    hasSyncedDefaultLanguage = true
                    filterFlow.update { it.copy(reportLanguage = prefs.defaultLanguage) }
                }
            }
        }
    }

    val uiState: StateFlow<ReportsUiState> = combine(
        filterFlow,
        reportRepository.observeReportBundle(filterFlow),
        combine(
            reportRepository.reportPreferences,
            reportRepository.userPreferences,
            reportRepository.allWallets,
            reportRepository.allCategories,
            reportRepository.allIncomeSources
        ) { reportPrefs, userPrefs, wallets, categories, incomeSources ->
            ReportsEnvData(reportPrefs, userPrefs, wallets, categories, incomeSources)
        },
        metaStateFlow
    ) { filter, bundle, env, meta ->
        ReportsUiState(
            isLoading = false,
            filter = filter,
            bundle = bundle,
            currency = CurrencyOption.fromCode(env.userPrefs.currencyCode),
            preferences = env.reportPrefs,
            wallets = env.wallets,
            categories = env.categories,
            incomeSources = env.incomeSources,
            selectedChartBucketKey = meta.selectedBucketKey,
            selectedCategoryDrilldown = meta.selectedCategory,
            selectedIncomeSourceDrilldown = meta.selectedIncomeSource,
            isExporting = meta.isExporting,
            previewState = meta.previewState,
            feedbackMessage = meta.feedbackMessage,
            errorMessage = meta.errorMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReportsUiState()
    )

    fun setPeriodType(periodType: ReportPeriodType) {
        metaStateFlow.update { it.copy(selectedBucketKey = null, selectedCategory = null) }
        filterFlow.update { it.copy(periodType = periodType) }
    }

    fun stepPeriod(direction: Int) {
        val current = filterFlow.value
        val cal = Calendar.getInstance().apply { timeInMillis = current.referenceMillis }
        when (current.periodType) {
            ReportPeriodType.DAILY -> cal.add(Calendar.DAY_OF_YEAR, direction)
            ReportPeriodType.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, direction)
            ReportPeriodType.MONTHLY -> cal.add(Calendar.MONTH, direction)
            ReportPeriodType.YEARLY -> cal.add(Calendar.YEAR, direction)
            ReportPeriodType.CUSTOM_RANGE -> return
        }
        metaStateFlow.update { it.copy(selectedBucketKey = null, selectedCategory = null) }
        filterFlow.update { it.copy(referenceMillis = cal.timeInMillis) }
    }

    fun setCustomDateRange(startMillis: Long, endMillis: Long) {
        metaStateFlow.update { it.copy(selectedBucketKey = null, selectedCategory = null) }
        filterFlow.update {
            it.copy(
                periodType = ReportPeriodType.CUSTOM_RANGE,
                customStartMillis = minOf(startMillis, endMillis),
                customEndMillis = maxOf(startMillis, endMillis)
            )
        }
    }

    fun setComparisonMode(mode: ReportComparisonMode) {
        filterFlow.update { it.copy(comparisonMode = mode) }
    }

    fun setCustomComparisonRange(startMillis: Long, endMillis: Long) {
        filterFlow.update {
            it.copy(
                comparisonMode = ReportComparisonMode.CUSTOM_RANGE,
                customCompareStartMillis = minOf(startMillis, endMillis),
                customCompareEndMillis = maxOf(startMillis, endMillis)
            )
        }
    }

    fun toggleWalletFilter(walletId: Long) {
        filterFlow.update { current ->
            val updated = current.selectedWalletIds.toMutableSet()
            if (!updated.add(walletId)) updated.remove(walletId)
            current.copy(selectedWalletIds = updated)
        }
    }

    fun toggleCategoryFilter(categoryId: Long) {
        filterFlow.update { current ->
            val updated = current.selectedCategoryIds.toMutableSet()
            if (!updated.add(categoryId)) updated.remove(categoryId)
            current.copy(selectedCategoryIds = updated)
        }
    }

    fun toggleIncomeSourceFilter(sourceId: Long) {
        filterFlow.update { current ->
            val updated = current.selectedIncomeSourceIds.toMutableSet()
            if (!updated.add(sourceId)) updated.remove(sourceId)
            current.copy(selectedIncomeSourceIds = updated)
        }
    }

    fun clearWalletAndCategoryFilters() {
        filterFlow.update {
            it.copy(
                selectedWalletIds = emptySet(),
                selectedCategoryIds = emptySet(),
                selectedIncomeSourceIds = emptySet()
            )
        }
    }

    fun setReportLanguage(language: ReportLanguage) {
        filterFlow.update { it.copy(reportLanguage = language) }
        viewModelScope.launch {
            reportRepository.updateReportPreferences { it.copy(defaultLanguage = language) }
        }
    }

    fun selectChartBucket(key: String?) {
        metaStateFlow.update {
            it.copy(selectedBucketKey = if (it.selectedBucketKey == key) null else key)
        }
    }

    fun selectCategoryDrilldown(item: CategoryReportItem?) {
        metaStateFlow.update {
            it.copy(selectedCategory = if (it.selectedCategory == item) null else item)
        }
    }

    fun selectIncomeSourceDrilldown(item: IncomeSourceReportItem?) {
        metaStateFlow.update {
            it.copy(selectedIncomeSource = if (it.selectedIncomeSource == item) null else item)
        }
    }

    fun refreshAnalytics() {
        filterFlow.update { it.copy(referenceMillis = System.currentTimeMillis()) }
    }

    fun exportReport(
        format: ReportExportFormat,
        sections: Set<ReportSection>,
        customTitle: String? = null
    ) {
        if (metaStateFlow.value.isExporting) return
        viewModelScope.launch {
            metaStateFlow.update { it.copy(isExporting = true, errorMessage = null, feedbackMessage = null) }
            try {
                val state = uiState.value
                val prefs = state.preferences
                val title = customTitle?.takeIf { it.isNotBlank() } ?: prefs.defaultStatementTitle
                val historyEntry = reportRepository.generateManualReport(
                    filter = state.filter,
                    format = format,
                    language = state.filter.reportLanguage,
                    sections = sections,
                    title = title,
                    personalName = prefs.personalName,
                    showPersonalDetails = prefs.showPersonalDetailsByDefault
                )
                val file = historyEntry.filePath?.let(::File)
                val bitmaps = if (format == ReportExportFormat.PDF && file != null) {
                    withContext(Dispatchers.IO) { ReportPdfExporter.renderPdfPreviewBitmaps(file) }
                } else {
                    emptyList()
                }
                val sheets = if (format == ReportExportFormat.EXCEL && state.bundle != null) {
                    ReportExcelExporter.buildSheets(
                        bundle = state.bundle,
                        options = ReportExportOptions(
                            title = title,
                            personalName = prefs.personalName,
                            showPersonalDetails = prefs.showPersonalDetailsByDefault,
                            customLogoFilePath = prefs.customLogoUri,
                            sections = sections,
                            language = state.filter.reportLanguage,
                            currency = state.currency
                        )
                    )
                } else {
                    emptyList()
                }

                metaStateFlow.update {
                    it.copy(
                        isExporting = false,
                        previewState = ExportPreviewState(
                            historyEntry = historyEntry,
                            file = file,
                            pdfBitmaps = bitmaps,
                            excelSheets = sheets
                        ),
                        feedbackMessage = "${format.label} generated and saved to Report History."
                    )
                }
            } catch (e: Exception) {
                metaStateFlow.update {
                    it.copy(
                        isExporting = false,
                        errorMessage = e.message ?: "Unable to export report."
                    )
                }
            }
        }
    }

    fun dismissPreview() {
        metaStateFlow.update { it.copy(previewState = null) }
    }

    fun clearFeedback() {
        metaStateFlow.update { it.copy(feedbackMessage = null, errorMessage = null) }
    }

    private data class ReportsEnvData(
        val reportPrefs: ReportPreferencesEntity,
        val userPrefs: com.hisabkitab.app.settings.UserPreferences,
        val wallets: List<WalletEntity>,
        val categories: List<CategoryEntity>,
        val incomeSources: List<IncomeSourceEntity>
    )
}
