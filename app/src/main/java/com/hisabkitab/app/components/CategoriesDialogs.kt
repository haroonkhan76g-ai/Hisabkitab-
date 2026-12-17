package com.hisabkitab.app.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.repositories.CatalogSectionKind
import com.hisabkitab.app.utilities.CategoriesLocalizedLabels
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.viewmodels.CatalogEditorState
import com.hisabkitab.app.viewmodels.SafeDeleteDialogState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CatalogEditorDialog(
    editorState: CatalogEditorState,
    labels: CategoriesLocalizedLabels,
    onNameChanged: (String) -> Unit,
    onDescriptionChanged: (String) -> Unit,
    onIconSelected: (String) -> Unit,
    onColorSelected: (WalletColor) -> Unit,
    onActiveChanged: (Boolean) -> Unit,
    onSaveClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val isEditing = editorState.editingId != null
    val iconOptions = when (editorState.kind) {
        CatalogSectionKind.INCOME_CATEGORY -> SelectableIncomeCategoryIcons
        CatalogSectionKind.INCOME_SOURCE -> SelectableIncomeSourceIcons
        CatalogSectionKind.EXPENSE_CATEGORY -> SelectableExpenseCategoryIcons
    }
    val selectedAccent = editorState.color.toAccentColor()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isEditing) {
                    labels.editItemLabel(editorState.kind)
                } else {
                    labels.addItemLabel(editorState.kind)
                }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = editorState.name,
                    onValueChange = onNameChanged,
                    label = { Text(labels.nameFieldLabel) },
                    singleLine = true,
                    isError = editorState.validationError != null,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("catalog_editor_name_input")
                )

                if (editorState.kind == CatalogSectionKind.INCOME_SOURCE) {
                    OutlinedTextField(
                        value = editorState.description,
                        onValueChange = onDescriptionChanged,
                        label = { Text(labels.descriptionFieldLabel) },
                        placeholder = { Text(labels.descriptionHint) },
                        minLines = 2,
                        maxLines = 3,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("catalog_editor_description_input")
                    )
                }

                if (editorState.validationError != null) {
                    Text(
                        text = editorState.validationError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("catalog_editor_error")
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = labels.selectIconLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        iconOptions.forEach { option ->
                            val selected = editorState.iconKey == option.key
                            val iconVector = if (editorState.kind == CatalogSectionKind.INCOME_SOURCE) {
                                incomeSourceIconFor(option.key)
                            } else {
                                val txType = if (editorState.kind == CatalogSectionKind.INCOME_CATEGORY) {
                                    TransactionType.INCOME
                                } else {
                                    TransactionType.EXPENSE
                                }
                                categoryIconFor(option.key, txType)
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) {
                                    selectedAccent.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                border = BorderStroke(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) selectedAccent else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onIconSelected(option.key) }
                                    .testTag("catalog_icon_${option.key}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = iconVector,
                                        contentDescription = option.label,
                                        tint = if (selected) selectedAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = labels.selectColorLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WalletColor.entries.forEach { color ->
                            val selected = editorState.color == color
                            val accent = color.toAccentColor()
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { onColorSelected(color) }
                                    .testTag("catalog_color_${color.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                        .then(
                                            if (selected) {
                                                Modifier.border(
                                                    width = 2.5.dp,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    shape = CircleShape
                                                )
                                            } else {
                                                Modifier
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "${color.label} selected",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = labels.activeSwitchLabel,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = labels.activeSwitchHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = editorState.isActive,
                        onCheckedChange = onActiveChanged,
                        modifier = Modifier.testTag("catalog_editor_active_switch")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSaveClick,
                enabled = !editorState.isSaving,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("catalog_editor_save_button")
            ) {
                Text(labels.saveLabel)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("catalog_editor_cancel_button")
            ) {
                Text(labels.cancelLabel)
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CatalogSafeDeleteDialog(
    dialogState: SafeDeleteDialogState,
    currency: CurrencyOption,
    labels: CategoriesLocalizedLabels,
    onSelectReplacementTarget: (Long) -> Unit,
    onDeactivateInstead: () -> Unit,
    onReassignAndDelete: () -> Unit,
    onDeleteKeepingSnapshots: () -> Unit,
    onDismiss: () -> Unit
) {
    val preview = dialogState.preview
    val usage = preview.usage

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = if (preview.hasLinkedRecords) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
        },
        title = { Text("${labels.safeDeleteTitle}: ${preview.itemName}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (preview.hasLinkedRecords) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = labels.linkedUsageSummaryHeader,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = buildString {
                                    val parts = mutableListOf<String>()
                                    if (usage.transactionCount > 0) parts += labels.transactionsMetric(usage.transactionCount)
                                    if (usage.recurringCount > 0) parts += labels.recurringMetric(usage.recurringCount)
                                    if (usage.budgetCount > 0) parts += labels.budgetsMetric(usage.budgetCount)
                                    if (usage.pocketMoneyCount > 0) parts += labels.pocketMoneyMetric(usage.pocketMoneyCount)
                                    append(parts.joinToString(" • "))
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (usage.totalAmountRupees > 0L) {
                                Text(
                                    text = CurrencyFormatter.formatRupees(usage.totalAmountRupees, currency),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = labels.linkedWarningNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (dialogState.isCurrentActive) {
                        OutlinedButton(
                            onClick = onDeactivateInstead,
                            enabled = !dialogState.isDeleting,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("safe_delete_deactivate_button")
                        ) {
                            Icon(Icons.Rounded.PauseCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(labels.deactivateInsteadLabel)
                        }
                    }

                    if (preview.replacementOptions.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = labels.reassignSectionTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = labels.reassignHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                preview.replacementOptions.forEach { option ->
                                    FilterChip(
                                        selected = dialogState.selectedReplacementId == option.id,
                                        onClick = { onSelectReplacementTarget(option.id) },
                                        label = { Text(option.name) },
                                        modifier = Modifier.testTag("reassign_target_${option.id}")
                                    )
                                }
                            }
                            Button(
                                onClick = onReassignAndDelete,
                                enabled = !dialogState.isDeleting && dialogState.selectedReplacementId != null,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("safe_delete_reassign_button")
                            ) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(labels.reassignAndDeleteLabel)
                            }
                        }
                    }

                    Text(
                        text = labels.snapshotNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onDeleteKeepingSnapshots,
                        enabled = !dialogState.isDeleting,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("safe_delete_keep_snapshots_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(labels.keepSnapshotsDeleteLabel)
                    }
                } else {
                    Text(
                        text = labels.noLinkedRecordsNote,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (dialogState.isCurrentActive) {
                        OutlinedButton(
                            onClick = onDeactivateInstead,
                            enabled = !dialogState.isDeleting,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("safe_delete_deactivate_button")
                        ) {
                            Text(labels.deactivateInsteadLabel)
                        }
                    }
                    Button(
                        onClick = onDeleteKeepingSnapshots,
                        enabled = !dialogState.isDeleting,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("safe_delete_confirm_no_links_button")
                    ) {
                        Text(labels.confirmDeleteNoLinksLabel)
                    }
                }

                if (dialogState.error != null) {
                    Text(
                        text = dialogState.error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("safe_delete_cancel_button")
            ) {
                Text(labels.cancelLabel)
            }
        }
    )
}
