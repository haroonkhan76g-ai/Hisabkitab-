package com.hisabkitab.app.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.models.BackupHistoryEntry
import com.hisabkitab.app.models.BackupVerificationStatus
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.BackupLocalizedLabels
import com.hisabkitab.app.utilities.BackupStrings
import com.hisabkitab.app.viewmodels.PendingRestoreConfirmation

@Composable
fun BackupRestoreConfirmationDialog(
    pending: PendingRestoreConfirmation,
    labels: BackupLocalizedLabels,
    onCreateBackupFirstClick: () -> Unit,
    onConfirmRestore: () -> Unit,
    onDismiss: () -> Unit
) {
    val themeColors = LocalHisabKitabColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = labels.restoreDialogTitle,
                tint = themeColors.warning,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = labels.restoreDialogTitle,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = labels.restoreDialogWarning,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = labels.restoreDialogRecommendation,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        OutlinedButton(
                            onClick = onCreateBackupFirstClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("restore_dialog_backup_first_button")
                        ) {
                            Text(labels.createManualBackupFirstButton)
                        }
                    }
                }

                HorizontalDivider()

                DetailRow(labels.createdAtLabel, BackupStrings.formatDateTime(pending.manifest.createdAtMillis))
                DetailRow(labels.fileSizeLabel, BackupStrings.formatByteSize(pending.fileSizeBytes))
                DetailRow(labels.appVersionLabel, pending.manifest.appVersionName)
                DetailRow(
                    labels.databaseVersionLabel,
                    "v${pending.manifest.sourceDatabaseVersion} (Format v${pending.manifest.backupFormatVersion})"
                )
                DetailRow(labels.walletsCountLabel, pending.payload.wallets.size.toString())
                DetailRow(
                    labels.transactionsCountLabel,
                    pending.payload.transactions.count { !it.isDeleted }.toString()
                )
                DetailRow(labels.goalsCountLabel, pending.payload.savingsGoals.size.toString())
                DetailRow(labels.budgetsCountLabel, pending.payload.budgets.size.toString())
                DetailRow(labels.recurringCountLabel, pending.payload.recurringSchedules.size.toString())
                DetailRow(labels.remindersCountLabel, (pending.payload.financialReminders?.size ?: 0).toString())
                DetailRow(labels.totalRecordsLabel, pending.manifest.totalRecordCount.toString())

                if (pending.warnings.isNotEmpty()) {
                    HorizontalDivider()
                    pending.warnings.forEach { warning ->
                        Text(
                            text = "• $warning",
                            style = MaterialTheme.typography.bodySmall,
                            color = themeColors.warning
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmRestore,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("restore_dialog_confirm_button")
            ) {
                Text(labels.confirmRestoreButton)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("restore_dialog_cancel_button")
            ) {
                Text(labels.cancelLabel)
            }
        }
    )
}

@Composable
fun BackupDetailsDialog(
    entry: BackupHistoryEntry,
    labels: BackupLocalizedLabels,
    onVerifyClick: () -> Unit,
    onShareClick: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.VerifiedUser,
                contentDescription = labels.detailsDialogTitle,
                tint = statusColor(entry.verificationStatus),
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = labels.detailsDialogTitle,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DetailRow(labels.fileNameLabel, entry.fileName)
                DetailRow(labels.locationLabel, entry.destinationLabel)
                DetailRow(labels.createdAtLabel, BackupStrings.formatDateTime(entry.createdAtMillis))
                DetailRow(labels.fileSizeLabel, BackupStrings.formatByteSize(entry.fileSizeBytes))
                DetailRow(labels.formatVersionLabel, "v${entry.backupFormatVersion}")
                DetailRow(labels.databaseVersionLabel, "v${entry.sourceDatabaseVersion}")
                DetailRow(labels.appVersionLabel, entry.appVersionName)
                DetailRow(labels.encryptionLabel, labels.unencryptedWithShaValue)
                DetailRow(labels.lastVerifiedLabel, BackupStrings.formatDateTime(entry.lastVerifiedAtMillis))
                DetailRow(labels.walletsCountLabel, entry.walletCount.toString())
                DetailRow(labels.transactionsCountLabel, entry.transactionCount.toString())
                DetailRow(labels.goalsCountLabel, entry.savingsGoalCount.toString())
                DetailRow(labels.budgetsCountLabel, entry.budgetCount.toString())
                DetailRow(labels.recurringCountLabel, entry.recurringScheduleCount.toString())
                DetailRow(labels.remindersCountLabel, entry.financialReminderCount.toString())
                DetailRow(labels.totalRecordsLabel, entry.totalRecordCount.toString())

                HorizontalDivider()
                Text(
                    text = labels.checksumLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = entry.payloadAggregateSha256,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (!entry.statusMessage.isNullOrBlank()) {
                    Text(
                        text = entry.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = statusColor(entry.verificationStatus)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onVerifyClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("details_verify_backup_button")
                    ) {
                        Text(labels.verifyAction)
                    }
                    OutlinedButton(
                        onClick = onShareClick,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("details_share_backup_button")
                    ) {
                        Text(labels.shareAction)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("details_close_button")
            ) {
                Text(labels.closeLabel)
            }
        }
    )
}

@Composable
fun BackupDeleteHistoryDialog(
    entry: BackupHistoryEntry,
    labels: BackupLocalizedLabels,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(labels.deleteDialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = entry.fileName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = labels.deleteDialogMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("delete_history_confirm_button")
            ) {
                Text(labels.confirmDeleteLabel)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("delete_history_cancel_button")
            ) {
                Text(labels.cancelLabel)
            }
        }
    )
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun statusColor(status: BackupVerificationStatus) = when (status) {
    BackupVerificationStatus.VERIFIED -> LocalHisabKitabColors.current.income
    BackupVerificationStatus.UNAVAILABLE,
    BackupVerificationStatus.UNSUPPORTED_VERSION -> LocalHisabKitabColors.current.warning
    BackupVerificationStatus.CORRUPTED,
    BackupVerificationStatus.FAILED -> LocalHisabKitabColors.current.expense
}
