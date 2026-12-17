package com.hisabkitab.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.components.BackupDeleteHistoryDialog
import com.hisabkitab.app.components.BackupDetailsDialog
import com.hisabkitab.app.components.BackupRestoreConfirmationDialog
import com.hisabkitab.app.components.HisabKitabSymbolBadge
import com.hisabkitab.app.components.statusColor
import com.hisabkitab.app.models.BackupHistoryEntry
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.BackupLocalizedLabels
import com.hisabkitab.app.utilities.BackupStrings
import com.hisabkitab.app.viewmodels.BackupRestoreUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupRestoreScreen(
    uiState: BackupRestoreUiState,
    suggestedBackupFileName: () -> String,
    onBackClick: () -> Unit,
    onToggleLanguage: () -> Unit,
    onBackupDestinationPicked: (String) -> Unit,
    onRestoreSourcePicked: (String) -> Unit,
    onConfirmManualBackupBeforeRestore: () -> Unit,
    onConfirmRestore: () -> Unit,
    onDismissRestoreDialog: () -> Unit,
    onOpenHistoryScreen: () -> Unit,
    onVerifyHistoryEntry: (String) -> Unit,
    onOpenDetails: (BackupHistoryEntry) -> Unit,
    onDismissDetails: () -> Unit,
    onRequestDeleteHistory: (BackupHistoryEntry) -> Unit,
    onConfirmDeleteHistory: () -> Unit,
    onDismissDeleteHistory: () -> Unit,
    onShareEntry: (BackupHistoryEntry) -> Unit,
    onShareIntentLaunched: () -> Unit,
    onClearFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val labels = BackupStrings.forLanguage(uiState.language)
    val layoutDirection = if (uiState.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        if (uri != null) {
            onBackupDestinationPicked(uri.toString())
        }
    }

    val openRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            onRestoreSourcePicked(uri.toString())
        }
    }

    LaunchedEffect(uiState.pendingShareIntentUri) {
        val shareUriString = uiState.pendingShareIntentUri ?: return@LaunchedEffect
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = uiState.pendingShareMimeType
            putExtra(Intent.EXTRA_STREAM, Uri.parse(shareUriString))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendIntent, labels.shareAction).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
        onShareIntentLaunched()
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = labels.screenTitle,
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("backup_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = labels.backLabel
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onToggleLanguage,
                            modifier = Modifier.testTag("backup_language_toggle_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = labels.toggleLanguageLabel
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                val appearance = LocalHisabKitabAppearance.current
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(horizontal = appearance.screenPadding, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(appearance.listSpacing)
                ) {
                    if (uiState.isBusy) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                modifier = Modifier.testTag("backup_progress_banner")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val busyText = when {
                                        uiState.isCreatingBackup -> labels.createBackupInProgress
                                        uiState.isInspectingBackup -> labels.inspectingBackupInProgress
                                        else -> labels.restoringBackupInProgress
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.5.dp
                                        )
                                        Text(
                                            text = busyText,
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                                }
                            }
                        }
                    }

                    if (uiState.errorMessage != null) {
                        item {
                            BackupFeedbackBanner(
                                isError = true,
                                title = uiState.errorMessage,
                                detail = null,
                                onDismiss = onClearFeedback,
                                testTag = "backup_error_banner"
                            )
                        }
                    }

                    if (uiState.lastCreatedEntry != null) {
                        item {
                            val entry = uiState.lastCreatedEntry
                            BackupFeedbackBanner(
                                isError = false,
                                title = labels.backupCreatedTitle,
                                detail = "${entry.fileName} • ${BackupStrings.formatByteSize(entry.fileSizeBytes)} • ${
                                    BackupStrings.formatDateTime(entry.createdAtMillis)
                                }",
                                onDismiss = onClearFeedback,
                                testTag = "backup_created_banner"
                            )
                        }
                    }

                    if (uiState.lastRestoreSummary != null) {
                        item {
                            val summary = uiState.lastRestoreSummary
                            val note = buildString {
                                append("${summary.restoredRecordsCount} records restored (schema v${summary.manifest.sourceDatabaseVersion}).")
                                if (summary.securityReconfigurationNotice) {
                                    append(" Please review App Lock in Settings.")
                                }
                            }
                            BackupFeedbackBanner(
                                isError = false,
                                title = labels.restoreCompletedTitle,
                                detail = note,
                                onDismiss = onClearFeedback,
                                testTag = "backup_restored_banner"
                            )
                        }
                    }

                    // Manual-only & security honesty banner
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = labels.manualOnlyBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    HisabKitabSymbolBadge(
                                        size = 34.dp,
                                        cornerRadius = 10.dp,
                                        modifier = Modifier.testTag("backup_brand_badge")
                                    )
                                }
                                Text(
                                    text = labels.manualOnlyTitle,
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = labels.manualOnlyDescription,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Security,
                                            contentDescription = labels.securityNoticeTitle,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = labels.securityNoticeTitle,
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                            Text(
                                                text = labels.securityNoticeDescription,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Create Backup Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Backup,
                                                contentDescription = labels.createBackupTitle,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = labels.createBackupTitle,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = labels.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = labels.createBackupDescription,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        onClearFeedback()
                                        createBackupLauncher.launch(suggestedBackupFileName())
                                    },
                                    enabled = !uiState.isBusy,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("create_backup_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Backup,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(labels.createBackupButton)
                                }
                            }
                        }
                    }

                    // Restore Backup Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Restore,
                                                contentDescription = labels.restoreBackupTitle,
                                                tint = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = labels.restoreBackupTitle,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                    }
                                }
                                Text(
                                    text = labels.restoreBackupDescription,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = {
                                        onClearFeedback()
                                        openRestoreLauncher.launch(arrayOf("*/*"))
                                    },
                                    enabled = !uiState.isBusy,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("restore_backup_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Restore,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(labels.restoreBackupButton)
                                }
                            }
                        }
                    }

                    // Manual Google Drive Guide Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloudUpload,
                                    contentDescription = labels.driveGuideTitle,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = labels.driveGuideTitle,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = labels.driveGuideSteps,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Backup History Section Header
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = labels.historySectionTitle,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${labels.historySectionTitle} (${uiState.historyEntries.size})",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            if (uiState.historyEntries.isNotEmpty()) {
                                TextButton(
                                    onClick = onOpenHistoryScreen,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("view_all_backup_history_button")
                                ) {
                                    Text(labels.viewAllHistoryButton)
                                }
                            }
                        }
                    }

                    if (uiState.historyEntries.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.testTag("backup_history_empty_card")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = labels.emptyHistoryTitle,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = labels.emptyHistoryBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(
                            items = uiState.historyEntries.take(3),
                            key = { it.id }
                        ) { entry ->
                            BackupHistoryCard(
                                entry = entry,
                                labels = labels,
                                isVerifying = uiState.verifyingEntryId == entry.id,
                                onViewDetails = { onOpenDetails(entry) },
                                onVerify = { onVerifyHistoryEntry(entry.id) },
                                onShare = { onShareEntry(entry) },
                                onDelete = { onRequestDeleteHistory(entry) }
                            )
                        }
                    }
                }
            }
        }
    }

    val pendingRestore = uiState.pendingRestore
    if (pendingRestore != null) {
        BackupRestoreConfirmationDialog(
            pending = pendingRestore,
            labels = labels,
            onCreateBackupFirstClick = {
                onConfirmManualBackupBeforeRestore()
                createBackupLauncher.launch(suggestedBackupFileName())
            },
            onConfirmRestore = onConfirmRestore,
            onDismiss = onDismissRestoreDialog
        )
    }

    val detailsEntry = uiState.selectedDetailsEntry
    if (detailsEntry != null) {
        BackupDetailsDialog(
            entry = detailsEntry,
            labels = labels,
            onVerifyClick = { onVerifyHistoryEntry(detailsEntry.id) },
            onShareClick = { onShareEntry(detailsEntry) },
            onDismiss = onDismissDetails
        )
    }

    val deleteEntry = uiState.pendingDeleteEntry
    if (deleteEntry != null) {
        BackupDeleteHistoryDialog(
            entry = deleteEntry,
            labels = labels,
            onConfirm = onConfirmDeleteHistory,
            onDismiss = onDismissDeleteHistory
        )
    }
}

@Composable
private fun BackupFeedbackBanner(
    isError: Boolean,
    title: String,
    detail: String?,
    onDismiss: () -> Unit,
    testTag: String
) {
    val themeColors = LocalHisabKitabColors.current
    val bgColor = if (isError) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        themeColors.income.copy(alpha = 0.12f)
    }
    val fgColor = if (isError) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        themeColors.income
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, fgColor.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                contentDescription = title,
                tint = fgColor,
                modifier = Modifier.size(20.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = fgColor,
                    fontWeight = FontWeight.SemiBold
                )
                if (!detail.isNullOrBlank()) {
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) {
                Text("OK")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BackupHistoryCard(
    entry: BackupHistoryEntry,
    labels: BackupLocalizedLabels,
    isVerifying: Boolean,
    onViewDetails: () -> Unit,
    onVerify: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    val statusTint = statusColor(entry.verificationStatus)
    Surface(
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("backup_history_card_${entry.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(appearance.cardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = entry.fileName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${BackupStrings.formatDateTime(entry.createdAtMillis)} • ${BackupStrings.formatByteSize(entry.fileSizeBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${entry.destinationLabel} • Format v${entry.backupFormatVersion} • DB v${entry.sourceDatabaseVersion}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = statusTint.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = labels.verificationStatusLabel(entry.verificationStatus),
                        style = MaterialTheme.typography.labelSmall,
                        color = statusTint,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (!entry.statusMessage.isNullOrBlank()) {
                Text(
                    text = entry.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (statusTint == themeColors.income) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        statusTint
                    }
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = onViewDetails,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("backup_details_${entry.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(labels.detailsAction)
                }
                OutlinedButton(
                    onClick = onVerify,
                    enabled = !isVerifying,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("backup_verify_${entry.id}")
                ) {
                    if (isVerifying) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(labels.verifyAction)
                }
                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("backup_share_${entry.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(labels.shareAction)
                }
                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("backup_delete_${entry.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = themeColors.expense,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(labels.deleteAction, color = themeColors.expense)
                }
            }
        }
    }
}
