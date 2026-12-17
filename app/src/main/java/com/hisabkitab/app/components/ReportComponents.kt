package com.hisabkitab.app.components

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.ReportComparisonMode
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.ReportPeriodType
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.ExcelCell
import com.hisabkitab.app.utilities.FinancialHealthScoreResult
import com.hisabkitab.app.utilities.HealthScoreAvailability
import com.hisabkitab.app.utilities.MetricComparison
import com.hisabkitab.app.utilities.ReportDateWindow
import com.hisabkitab.app.utilities.ReportFilterState
import com.hisabkitab.app.utilities.ReportStrings
import com.hisabkitab.app.viewmodels.ExportPreviewState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.FileInputStream

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ReportPeriodAndLanguageCard(
    filter: ReportFilterState,
    window: ReportDateWindow?,
    comparisonWindow: ReportDateWindow?,
    onPeriodTypeSelected: (ReportPeriodType) -> Unit,
    onStepPeriod: (Int) -> Unit,
    onCustomRangeSelected: (Long, Long) -> Unit,
    onComparisonModeSelected: (ReportComparisonMode) -> Unit,
    onCustomComparisonSelected: (Long, Long) -> Unit,
    onLanguageSelected: (ReportLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    val labels = ReportStrings.forLanguage(filter.reportLanguage)
    val appearance = LocalHisabKitabAppearance.current
    var showPrimaryDatePicker by remember { mutableStateOf(false) }
    var showCompareDatePicker by remember { mutableStateOf(false) }

    Surface(
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(appearance.cardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DateRange,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = labels.periodLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Scoped Report Language Switcher (does not alter global app language)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = labels.reportLanguageLabel,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    ReportLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = filter.reportLanguage == lang,
                            onClick = { onLanguageSelected(lang) },
                            label = { Text(lang.nativeLabel, style = MaterialTheme.typography.labelMedium) },
                            modifier = Modifier.testTag("report_lang_${lang.name.lowercase()}")
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReportPeriodType.entries.forEach { type ->
                    FilterChip(
                        selected = filter.periodType == type,
                        onClick = {
                            if (type == ReportPeriodType.CUSTOM_RANGE) {
                                showPrimaryDatePicker = true
                            } else {
                                onPeriodTypeSelected(type)
                            }
                        },
                        label = { Text(labels.periodTypeTitle(type), style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.testTag("period_chip_${type.name.lowercase()}")
                    )
                }
            }

            window?.let { w ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (filter.periodType != ReportPeriodType.CUSTOM_RANGE) {
                            IconButton(
                                onClick = { onStepPeriod(-1) },
                                modifier = Modifier.testTag("period_prev_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = labels.previousPeriodAction
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .weight(1f)
                                .clickable(enabled = filter.periodType == ReportPeriodType.CUSTOM_RANGE) {
                                    showPrimaryDatePicker = true
                                }
                        ) {
                            Text(
                                text = w.periodLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            comparisonWindow?.let { cmp ->
                                Text(
                                    text = "${labels.compareLabel}: ${cmp.periodLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (filter.periodType != ReportPeriodType.CUSTOM_RANGE) {
                            IconButton(
                                onClick = { onStepPeriod(1) },
                                modifier = Modifier.testTag("period_next_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = labels.nextPeriodAction
                                )
                            }
                        } else {
                            TextButton(onClick = { showPrimaryDatePicker = true }) {
                                Text(labels.changeAction)
                            }
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReportComparisonMode.entries.forEach { mode ->
                    FilterChip(
                        selected = filter.comparisonMode == mode,
                        onClick = {
                            if (mode == ReportComparisonMode.CUSTOM_RANGE) {
                                showCompareDatePicker = true
                            } else {
                                onComparisonModeSelected(mode)
                            }
                        },
                        label = { Text(labels.comparisonModeTitle(mode), style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
    }

    if (showPrimaryDatePicker) {
        val pickerState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = filter.customStartMillis?.let(DateTimeFormatter::localStartOfDayToUtcPickerMillis),
            initialSelectedEndDateMillis = filter.customEndMillis?.let(DateTimeFormatter::localStartOfDayToUtcPickerMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showPrimaryDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val s = pickerState.selectedStartDateMillis?.let(DateTimeFormatter::utcPickerMillisToLocalStartOfDay)
                        val e = pickerState.selectedEndDateMillis?.let(DateTimeFormatter::utcPickerMillisToLocalStartOfDay) ?: s
                        if (s != null && e != null) {
                            onCustomRangeSelected(s, e)
                        }
                        showPrimaryDatePicker = false
                    }
                ) { Text(labels.applyAction) }
            },
            dismissButton = {
                TextButton(onClick = { showPrimaryDatePicker = false }) { Text(labels.cancelAction) }
            }
        ) {
            DateRangePicker(state = pickerState, modifier = Modifier.height(420.dp))
        }
    }

    if (showCompareDatePicker) {
        val pickerState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = filter.customCompareStartMillis?.let(DateTimeFormatter::localStartOfDayToUtcPickerMillis),
            initialSelectedEndDateMillis = filter.customCompareEndMillis?.let(DateTimeFormatter::localStartOfDayToUtcPickerMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showCompareDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val s = pickerState.selectedStartDateMillis?.let(DateTimeFormatter::utcPickerMillisToLocalStartOfDay)
                        val e = pickerState.selectedEndDateMillis?.let(DateTimeFormatter::utcPickerMillisToLocalStartOfDay) ?: s
                        if (s != null && e != null) {
                            onCustomComparisonSelected(s, e)
                        }
                        showCompareDatePicker = false
                    }
                ) { Text(labels.applyAction) }
            },
            dismissButton = {
                TextButton(onClick = { showCompareDatePicker = false }) { Text(labels.cancelAction) }
            }
        ) {
            DateRangePicker(state = pickerState, modifier = Modifier.height(420.dp))
        }
    }
}

@Composable
fun ReportKpiTile(
    label: String,
    amountRupees: Long,
    currency: CurrencyOption,
    language: ReportLanguage,
    accentColor: Color,
    comparison: MetricComparison? = null,
    invertDeltaColor: Boolean = false,
    modifier: Modifier = Modifier
) {
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    Surface(
        shape = appearance.innerShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = ReportStrings.formatRupees(amountRupees, currency, language),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (comparison != null && comparison.hasComparison) {
                val isPositive = comparison.deltaRupees > 0L
                val isGood = if (invertDeltaColor) comparison.deltaRupees <= 0L else isPositive
                val badgeColor = when {
                    comparison.deltaRupees == 0L -> MaterialTheme.colorScheme.onSurfaceVariant
                    isGood -> themeColors.income
                    else -> themeColors.expense
                }
                Text(
                    text = ReportStrings.formatSignedDelta(
                        comparison.deltaRupees,
                        comparison.deltaPercent,
                        currency,
                        language
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = badgeColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun FinancialHealthScoreCard(
    scoreResult: FinancialHealthScoreResult,
    language: ReportLanguage,
    onOpenDetailClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val labels = ReportStrings.forLanguage(language)
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    var showMethodologyDialog by remember { mutableStateOf(false) }

    val badgeText = when (scoreResult.availability) {
        HealthScoreAvailability.INSUFFICIENT_DATA -> labels.insufficientDataBadge
        HealthScoreAvailability.PROVISIONAL -> labels.provisionalBadge
        HealthScoreAvailability.FULL -> labels.fullScoreBadge
    }
    val scoreColor = when {
        scoreResult.score == null -> MaterialTheme.colorScheme.outline
        scoreResult.score >= 75 -> themeColors.income
        scoreResult.score >= 50 -> themeColors.warning
        else -> themeColors.expense
    }

    Surface(
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("financial_health_card")
    ) {
        Column(
            modifier = Modifier.padding(appearance.cardPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = labels.financialHealthScoreTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${labels.dataAvailabilityLabel}: ${scoreResult.dataAvailabilityPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = scoreColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = scoreColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                Box(
                    modifier = Modifier.size(92.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(86.dp)) {
                        val stroke = 10.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = 135f,
                            sweepAngle = 270f,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        scoreResult.score?.let { s ->
                            drawArc(
                                color = scoreColor,
                                startAngle = 135f,
                                sweepAngle = (s.coerceIn(0, 100) / 100f) * 270f,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = scoreResult.score?.toString() ?: "—",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = scoreColor
                        )
                        Text(
                            text = "/ 100",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    scoreResult.pillarScores.forEach { pillar ->
                        val frac = if (pillar.maxScore > 0) {
                            (pillar.score.toFloat() / pillar.maxScore.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = pillar.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${pillar.score}/${pillar.maxScore}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (pillar.hasSufficientEvidence) scoreColor else MaterialTheme.colorScheme.outline
                                )
                            }
                            LinearProgressIndicator(
                                progress = { frac },
                                color = if (pillar.hasSufficientEvidence) scoreColor else MaterialTheme.colorScheme.outline,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }

            if (scoreResult.strengths.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = themeColors.income, modifier = Modifier.size(16.dp))
                    Text(
                        text = scoreResult.strengths.first(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            if (scoreResult.attentionAreas.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.WarningAmber, null, tint = themeColors.warning, modifier = Modifier.size(16.dp))
                    Text(
                        text = scoreResult.attentionAreas.first(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = labels.notCreditScoreDisclaimer,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { showMethodologyDialog = true }) {
                    Text(labels.scoringMethodologyTitle)
                }
                if (onOpenDetailClick != null) {
                    OutlinedButton(onClick = onOpenDetailClick) {
                        Text(labels.viewDetailedReport)
                    }
                }
            }
        }
    }

    if (showMethodologyDialog) {
        AlertDialog(
            onDismissRequest = { showMethodologyDialog = false },
            title = { Text(labels.scoringMethodologyTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    scoreResult.methodologySteps.forEach { step ->
                        Text(text = "• $step", style = MaterialTheme.typography.bodySmall)
                    }
                    if (scoreResult.missingDimensions.isNotEmpty()) {
                        HorizontalDivider()
                        Text(
                            text = "${labels.missingSignalsPrefix}: ${scoreResult.missingDimensions.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = themeColors.warning
                        )
                    }
                    HorizontalDivider()
                    Text(
                        text = labels.notCreditScoreDisclaimer,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showMethodologyDialog = false }) { Text(labels.closeAction) }
            }
        )
    }
}

@Composable
fun ExportPreviewDialog(
    previewState: ExportPreviewState,
    currency: CurrencyOption = CurrencyOption.PKR,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val entry = previewState.historyEntry
    val labels = ReportStrings.forLanguage(entry.reportLanguage)
    val isRtl = entry.reportLanguage.isRtl
    var saveResultMessage by remember { mutableStateOf<String?>(null) }

    val saveCopyLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(entry.exportFormat.mimeType)
    ) { targetUri ->
        val sourceFile = previewState.file
        if (targetUri != null && sourceFile != null && sourceFile.exists()) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val out = context.contentResolver.openOutputStream(targetUri) ?: return@runCatching false
                        out.use { stream ->
                            FileInputStream(sourceFile).use { input ->
                                input.copyTo(stream)
                            }
                            stream.flush()
                        }
                        true
                    }.getOrDefault(false)
                }
                saveResultMessage = if (ok) labels.saveCopySuccess else labels.saveCopyFailed
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(
            LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .heightIn(max = 680.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${labels.formatLabel(entry.exportFormat)} • ${entry.periodLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = labels.closePreviewDescription)
                        }
                    }

                    val themeColors = LocalHisabKitabColors.current
                    saveResultMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (msg == labels.saveCopySuccess) themeColors.income else themeColors.expense
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth()
                            .heightIn(min = 200.dp, max = 440.dp)
                    ) {
                        if (previewState.pdfBitmaps.isNotEmpty()) {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                itemsIndexed(previewState.pdfBitmaps) { idx, bmp ->
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "${labels.pageWord} ${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                        ) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "${labels.pageWord} ${idx + 1}",
                                                contentScale = ContentScale.FillWidth,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(bmp.width.toFloat() / bmp.height.toFloat())
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (previewState.excelSheets.isNotEmpty()) {
                            var selectedTab by remember { mutableIntStateOf(0) }
                            val safeIdx = selectedTab.coerceIn(0, previewState.excelSheets.lastIndex)
                            val activeSheet = previewState.excelSheets[safeIdx]
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    previewState.excelSheets.forEachIndexed { idx, sheet ->
                                        FilterChip(
                                            selected = idx == safeIdx,
                                            onClick = { selectedTab = idx },
                                            label = { Text(sheet.name, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    item {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                                .padding(8.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            activeSheet.headers.take(4).forEach { h ->
                                                Text(
                                                    text = h,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                    itemsIndexed(activeSheet.rows.take(25)) { _, row ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            row.take(4).forEach { cell ->
                                                val textVal = when (cell) {
                                                    is ExcelCell.Text -> cell.value
                                                    is ExcelCell.CurrencyRupees -> ReportStrings.formatRupees(
                                                        cell.value,
                                                        currency,
                                                        entry.reportLanguage
                                                    )
                                                    is ExcelCell.WholeNumber -> cell.value.toString()
                                                }
                                                Text(
                                                    text = textVal,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = entry.summaryNote,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val fileName = previewState.file?.name
                                    ?: "hisabkitab_report.${entry.exportFormat.extension}"
                                saveCopyLauncher.launch(fileName)
                            },
                            enabled = previewState.file?.exists() == true,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(labels.saveCopyLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        Button(
                            onClick = {
                                val file = previewState.file ?: return@Button
                                if (!file.exists()) return@Button
                                runCatching {
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "com.hisabkitab.app.fileprovider",
                                        file
                                    )
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = entry.exportFormat.mimeType
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        putExtra(Intent.EXTRA_SUBJECT, entry.title)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(shareIntent, labels.shareLabel)
                                    )
                                }.onFailure {
                                    saveResultMessage = labels.shareUnavailable
                                }
                            },
                            enabled = previewState.file?.exists() == true,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_report_button")
                        ) {
                            Icon(Icons.Rounded.Share, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(labels.shareLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
