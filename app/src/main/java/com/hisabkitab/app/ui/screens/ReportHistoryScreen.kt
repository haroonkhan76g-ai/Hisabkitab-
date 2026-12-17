package com.hisabkitab.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.hisabkitab.app.components.ExportPreviewDialog
import com.hisabkitab.app.models.GeneratedReportHistoryEntity
import com.hisabkitab.app.models.ReportExportFormat
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.ReportPreferencesEntity
import com.hisabkitab.app.models.ReportRetentionPolicy
import com.hisabkitab.app.models.ReportScheduleFrequency
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.ReportStrings
import com.hisabkitab.app.viewmodels.ReportHistoryUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReportHistoryScreen(
    uiState: ReportHistoryUiState,
    onBackClick: () -> Unit,
    onPreviewEntry: (GeneratedReportHistoryEntity) -> Unit,
    onReExportEntry: (Long, ReportExportFormat, ReportLanguage) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onUpdateRetentionPolicy: (ReportRetentionPolicy) -> Unit,
    onUpdateSchedulePreferences: ((ReportPreferencesEntity) -> ReportPreferencesEntity) -> Unit,
    onGenerateSummaryNow: (ReportScheduleFrequency) -> Unit,
    onDismissPreview: () -> Unit,
    onClearFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val prefs = uiState.preferences
    val labels = ReportStrings.forLanguage(prefs.defaultLanguage)
    var pendingDeleteEntry by remember { mutableStateOf<GeneratedReportHistoryEntity?>(null) }
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Granted or denied handled gracefully by dispatcher */ }

    fun ensureNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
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
        LocalLayoutDirection provides if (prefs.defaultLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    ) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = { Text(labels.reportHistoryLabel) },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = labels.backAction)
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
                // Automatic Summaries & Schedule Preferences
                item {
                    Surface(
                        shape = appearance.cardShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                    ) {
                        Column(Modifier.padding(appearance.cardPadding), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Schedule, null, tint = MaterialTheme.colorScheme.primary)
                                Text(labels.automaticSummariesTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }

                            ScheduleToggleRow(
                                title = "${labels.dailySummaryLabel} (${formatClock(prefs.dailyHour, prefs.dailyMinute)})",
                                checked = prefs.dailySummaryEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) ensureNotificationPermissionIfNeeded()
                                    onUpdateSchedulePreferences { it.copy(dailySummaryEnabled = enabled) }
                                },
                                onRunNow = { onGenerateSummaryNow(ReportScheduleFrequency.DAILY) }
                            )
                            ScheduleToggleRow(
                                title = "${labels.weeklySummaryLabel} (${formatClock(prefs.weeklyHour, prefs.weeklyMinute)})",
                                checked = prefs.weeklySummaryEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) ensureNotificationPermissionIfNeeded()
                                    onUpdateSchedulePreferences { it.copy(weeklySummaryEnabled = enabled) }
                                },
                                onRunNow = { onGenerateSummaryNow(ReportScheduleFrequency.WEEKLY) }
                            )
                            ScheduleToggleRow(
                                title = "${labels.monthlySummaryLabel} (${labels.dayWord} ${prefs.monthlyDayOfMonth} • ${formatClock(prefs.monthlyHour, prefs.monthlyMinute)})",
                                checked = prefs.monthlySummaryEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) ensureNotificationPermissionIfNeeded()
                                    onUpdateSchedulePreferences { it.copy(monthlySummaryEnabled = enabled) }
                                },
                                onRunNow = { onGenerateSummaryNow(ReportScheduleFrequency.MONTHLY) }
                            )
                            ScheduleToggleRow(
                                title = "${labels.yearlySummaryLabel} (${formatClock(prefs.yearlyHour, prefs.yearlyMinute)})",
                                checked = prefs.yearlySummaryEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled) ensureNotificationPermissionIfNeeded()
                                    onUpdateSchedulePreferences { it.copy(yearlySummaryEnabled = enabled) }
                                },
                                onRunNow = { onGenerateSummaryNow(ReportScheduleFrequency.YEARLY) }
                            )

                            HorizontalDivider()
                            Text(labels.autoExportFormatLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = prefs.autoExportFormat == null,
                                    onClick = { onUpdateSchedulePreferences { it.copy(autoExportFormat = null) } },
                                    label = { Text(labels.summaryOnlyLabel) }
                                )
                                ReportExportFormat.entries.forEach { fmt ->
                                    FilterChip(
                                        selected = prefs.autoExportFormat == fmt,
                                        onClick = { onUpdateSchedulePreferences { it.copy(autoExportFormat = fmt) } },
                                        label = { Text(labels.formatLabel(fmt)) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Retention Policy
                item {
                    Surface(
                        shape = appearance.cardShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
                    ) {
                        Column(Modifier.padding(appearance.cardPadding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(labels.retentionPolicyTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ReportRetentionPolicy.entries.forEach { policy ->
                                    FilterChip(
                                        selected = prefs.retentionPolicy == policy,
                                        onClick = { onUpdateRetentionPolicy(policy) },
                                        label = { Text(labels.retentionLabel(policy)) },
                                        modifier = Modifier.testTag("retention_${policy.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }

                // History Header
                item {
                    Text(
                        text = "${labels.generatedReportsWord} (${uiState.historyEntries.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (uiState.historyEntries.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(labels.noGeneratedReportsTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    labels.noGeneratedReportsBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(uiState.historyEntries, key = { it.id }) { entry ->
                        Surface(
                            shape = appearance.cardShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("history_item_${entry.id}")
                        ) {
                            Column(Modifier.padding(appearance.cardPadding), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = entry.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${entry.periodLabel} • ${DateTimeFormatter.formatDate(entry.generatedAtMillis)} • ${entry.reportLanguage.nativeLabel}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                    ) {
                                        Text(
                                            text = if (entry.isAutoGenerated) {
                                                "${labels.autoBadgeWord} ${labels.scheduleLabel(entry.scheduleFrequency)}"
                                            } else {
                                                entry.exportFormat.extension.uppercase()
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                if (entry.summaryNote.isNotBlank()) {
                                    Text(
                                        text = entry.summaryNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { onPreviewEntry(entry) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Preview, null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(labels.previewLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    IconButton(
                                        onClick = {
                                            val nextFormat = if (entry.exportFormat == ReportExportFormat.PDF) {
                                                ReportExportFormat.EXCEL
                                            } else {
                                                ReportExportFormat.PDF
                                            }
                                            onReExportEntry(entry.id, nextFormat, entry.reportLanguage)
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (entry.exportFormat == ReportExportFormat.PDF) {
                                                Icons.Rounded.TableChart
                                            } else {
                                                Icons.Rounded.PictureAsPdf
                                            },
                                            contentDescription = labels.exportExcelLabel
                                        )
                                    }
                                    IconButton(onClick = { pendingDeleteEntry = entry }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = labels.deleteAction,
                                            tint = themeColors.expense
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            pendingDeleteEntry?.let { entry ->
                AlertDialog(
                    onDismissRequest = { pendingDeleteEntry = null },
                    title = { Text(labels.removeHistoryDialogTitle) },
                    text = {
                        Text(labels.removeHistoryDialogBody(entry.title))
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                onDeleteEntry(entry.id)
                                pendingDeleteEntry = null
                            }
                        ) { Text(labels.deleteAction, color = MaterialTheme.colorScheme.error) }
                    },
                    dismissButton = {
                        TextButton(onClick = { pendingDeleteEntry = null }) { Text(labels.cancelAction) }
                    }
                )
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

@Composable
private fun ScheduleToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onRunNow: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Rounded.NotificationsActive, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
            Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        }
        IconButton(onClick = onRunNow) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = "Run summary now")
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun formatClock(hour: Int, minute: Int): String =
    String.format("%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
