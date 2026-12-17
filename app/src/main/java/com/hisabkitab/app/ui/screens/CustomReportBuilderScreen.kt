package com.hisabkitab.app.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.components.ExportPreviewDialog
import com.hisabkitab.app.models.ReportComparisonMode
import com.hisabkitab.app.models.ReportExportFormat
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.ReportPeriodType
import com.hisabkitab.app.models.ReportSection
import com.hisabkitab.app.models.SavedReportConfigurationEntity
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.ReportStrings
import com.hisabkitab.app.viewmodels.CustomReportBuilderUiState
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CustomReportBuilderScreen(
    uiState: CustomReportBuilderUiState,
    onBackClick: () -> Unit,
    onConfigNameChanged: (String) -> Unit,
    onStatementTitleChanged: (String) -> Unit,
    onPersonalNameChanged: (String) -> Unit,
    onIncludePersonalDetailsChanged: (Boolean) -> Unit,
    onToggleSection: (ReportSection) -> Unit,
    onToggleWallet: (Long) -> Unit,
    onToggleCategory: (Long) -> Unit,
    onToggleIncomeSource: (Long) -> Unit = {},
    onPeriodTypeSelected: (ReportPeriodType) -> Unit,
    onCustomRangeSelected: (Long, Long) -> Unit,
    onComparisonModeSelected: (ReportComparisonMode) -> Unit,
    onExportFormatSelected: (ReportExportFormat) -> Unit,
    onLanguageSelected: (ReportLanguage) -> Unit,
    onLoadConfiguration: (SavedReportConfigurationEntity) -> Unit,
    onSaveConfiguration: () -> Unit,
    onDeleteConfiguration: (Long) -> Unit,
    onResetDraft: () -> Unit,
    onImportCustomLogo: (android.content.Context, android.net.Uri) -> Unit,
    onClearCustomLogo: () -> Unit,
    onGenerateReport: () -> Unit,
    onDismissPreview: () -> Unit,
    onClearFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val labels = ReportStrings.forLanguage(uiState.reportLanguage)
    var showDatePicker by remember { mutableStateOf(false) }
    val appearance = LocalHisabKitabAppearance.current

    val logoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onImportCustomLogo(context, uri)
        }
    }

    LaunchedEffect(uiState.feedbackMessage, uiState.errorMessage) {
        val msg = uiState.errorMessage ?: uiState.feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onClearFeedback()
        }
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (uiState.reportLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = { Text(labels.customBuilderLabel) },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = labels.backAction)
                        }
                    },
                    actions = {
                        IconButton(onClick = onResetDraft) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = labels.clearFilters)
                        }
                    }
                )
            }
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(
                    horizontal = appearance.screenPadding,
                    vertical = appearance.listSpacing
                ),
                verticalArrangement = Arrangement.spacedBy(appearance.listSpacing)
            ) {
                // Saved Configurations
                if (uiState.savedConfigurations.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(labels.savedTemplatesTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            uiState.savedConfigurations.forEach { cfg ->
                                Surface(
                                    shape = appearance.innerShape,
                                    color = if (uiState.editingConfigId == cfg.id) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLowest
                                    },
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(appearance.innerShape)
                                        .clickable { onLoadConfiguration(cfg) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(cfg.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                "${labels.formatLabel(cfg.exportFormat)} • ${cfg.reportLanguage.nativeLabel} • ${labels.periodTypeTitle(cfg.periodType)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onDeleteConfiguration(cfg.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = labels.deleteAction)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Template & Branding
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(labels.brandingTemplateTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = uiState.configName,
                                onValueChange = onConfigNameChanged,
                                label = { Text(labels.templateNameLabel) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("builder_config_name")
                            )
                            OutlinedTextField(
                                value = uiState.statementTitle,
                                onValueChange = onStatementTitleChanged,
                                label = { Text(labels.statementTitleLabel) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = uiState.personalName,
                                onValueChange = onPersonalNameChanged,
                                label = { Text(labels.personalNameLabel) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(labels.includePersonalDetailsLabel, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = uiState.includePersonalDetails,
                                    onCheckedChange = onIncludePersonalDetailsChanged
                                )
                            }

                            // Custom Logo using zero-permission Android Photo Picker
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val logoBmp = remember(uiState.customLogoPath) {
                                    uiState.customLogoPath?.let { path ->
                                        val file = File(path)
                                        if (file.exists()) runCatching { BitmapFactory.decodeFile(path) }.getOrNull() else null
                                    }
                                }
                                if (logoBmp != null) {
                                    Image(
                                        bitmap = logoBmp.asImageBitmap(),
                                        contentDescription = "Custom report logo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        logoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Image, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (logoBmp != null) labels.changeLogoLabel else labels.addCustomLogoLabel)
                                }
                                if (uiState.customLogoPath != null) {
                                    TextButton(onClick = onClearCustomLogo) { Text(labels.removeAction) }
                                }
                            }
                        }
                    }
                }

                // Format & Language
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(labels.formatAndLanguageTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ReportExportFormat.entries.forEach { fmt ->
                                    FilterChip(
                                        selected = uiState.exportFormat == fmt,
                                        onClick = { onExportFormatSelected(fmt) },
                                        label = { Text(labels.formatLabel(fmt)) }
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ReportLanguage.entries.forEach { lang ->
                                    FilterChip(
                                        selected = uiState.reportLanguage == lang,
                                        onClick = { onLanguageSelected(lang) },
                                        label = { Text("${lang.label} (${lang.nativeLabel})") }
                                    )
                                }
                            }
                        }
                    }
                }

                // Period & Comparison
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("${labels.periodLabel} & ${labels.compareLabel}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ReportPeriodType.entries.forEach { type ->
                                    FilterChip(
                                        selected = uiState.periodType == type,
                                        onClick = {
                                            if (type == ReportPeriodType.CUSTOM_RANGE) showDatePicker = true else onPeriodTypeSelected(type)
                                        },
                                        label = { Text(labels.periodTypeTitle(type)) }
                                    )
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(ReportComparisonMode.NONE, ReportComparisonMode.PREVIOUS_PERIOD).forEach { mode ->
                                    FilterChip(
                                        selected = uiState.comparisonMode == mode,
                                        onClick = { onComparisonModeSelected(mode) },
                                        label = { Text(labels.comparisonModeTitle(mode)) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Sections Selector
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(labels.includedSectionsTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ReportSection.entries.forEach { sec ->
                                    FilterChip(
                                        selected = sec in uiState.selectedSections,
                                        onClick = { onToggleSection(sec) },
                                        label = { Text(labels.sectionTitle(sec)) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Wallet, Category & Income Source Filters
                if (uiState.wallets.isNotEmpty() || uiState.categories.isNotEmpty() || uiState.incomeSources.isNotEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                        ) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(labels.optionalFiltersLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (uiState.wallets.isNotEmpty()) {
                                    Text(labels.walletHeader, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        uiState.wallets.forEach { w ->
                                            FilterChip(
                                                selected = w.id in uiState.selectedWalletIds,
                                                onClick = { onToggleWallet(w.id) },
                                                label = { Text(w.name) }
                                            )
                                        }
                                    }
                                }
                                if (uiState.categories.isNotEmpty()) {
                                    Text(labels.categoryHeader, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        uiState.categories.forEach { c ->
                                            FilterChip(
                                                selected = c.id in uiState.selectedCategoryIds,
                                                onClick = { onToggleCategory(c.id) },
                                                label = { Text(c.name) }
                                            )
                                        }
                                    }
                                }
                                if (uiState.incomeSources.isNotEmpty()) {
                                    Text(labels.incomeSourceHeader, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        uiState.incomeSources.forEach { src ->
                                            FilterChip(
                                                selected = src.id in uiState.selectedIncomeSourceIds,
                                                onClick = { onToggleIncomeSource(src.id) },
                                                label = { Text(src.name) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Actions
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSaveConfiguration,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_config_button")
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(labels.saveTemplateButton)
                        }
                        Button(
                            onClick = onGenerateReport,
                            enabled = !uiState.isGenerating,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("generate_custom_report_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(labels.generateButton)
                        }
                    }
                }
            }

            if (showDatePicker) {
                val pickerState = rememberDateRangePickerState(
                    initialSelectedStartDateMillis = uiState.customStartMillis?.let(DateTimeFormatter::localStartOfDayToUtcPickerMillis),
                    initialSelectedEndDateMillis = uiState.customEndMillis?.let(DateTimeFormatter::localStartOfDayToUtcPickerMillis)
                )
                DatePickerDialog(
                    onDismissRequest = { showDatePicker = false },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                val s = pickerState.selectedStartDateMillis?.let(DateTimeFormatter::utcPickerMillisToLocalStartOfDay)
                                val e = pickerState.selectedEndDateMillis?.let(DateTimeFormatter::utcPickerMillisToLocalStartOfDay) ?: s
                                if (s != null && e != null) onCustomRangeSelected(s, e)
                                showDatePicker = false
                            }
                        ) { Text(labels.applyAction) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDatePicker = false }) { Text(labels.cancelAction) }
                    }
                ) {
                    DateRangePicker(state = pickerState, modifier = Modifier.height(420.dp))
                }
            }

            uiState.previewState?.let { preview ->
                ExportPreviewDialog(
                    previewState = preview,
                    currency = uiState.currency,
                    onDismiss = onDismissPreview
                )
            }
        }
    }
}
