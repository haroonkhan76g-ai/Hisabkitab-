package com.hisabkitab.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.components.BackupDeleteHistoryDialog
import com.hisabkitab.app.components.BackupDetailsDialog
import com.hisabkitab.app.models.BackupHistoryEntry
import com.hisabkitab.app.utilities.BackupStrings
import com.hisabkitab.app.viewmodels.BackupRestoreUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupHistoryScreen(
    uiState: BackupRestoreUiState,
    suggestedBackupFileName: () -> String,
    onBackClick: () -> Unit,
    onToggleLanguage: () -> Unit,
    onBackupDestinationPicked: (String) -> Unit,
    onVerifyHistoryEntry: (String) -> Unit,
    onOpenDetails: (BackupHistoryEntry) -> Unit,
    onDismissDetails: () -> Unit,
    onRequestDeleteHistory: (BackupHistoryEntry) -> Unit,
    onConfirmDeleteHistory: () -> Unit,
    onDismissDeleteHistory: () -> Unit,
    onShareEntry: (BackupHistoryEntry) -> Unit,
    onShareIntentLaunched: () -> Unit,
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
                        Text(
                            text = labels.historyScreenTitle,
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("backup_history_back_button")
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
                            modifier = Modifier.testTag("backup_history_language_toggle")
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
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = labels.historySubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { createBackupLauncher.launch(suggestedBackupFileName()) },
                                enabled = !uiState.isBusy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("history_create_backup_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Backup,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(labels.createAnotherBackupButton)
                            }
                            if (uiState.isCreatingBackup) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }

                    if (uiState.historyEntries.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow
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
                        items(items = uiState.historyEntries, key = { it.id }) { entry ->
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
