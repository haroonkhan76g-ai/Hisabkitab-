package com.hisabkitab.app.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.PocketMoneySubWalletEntity
import com.hisabkitab.app.models.PocketMoneySubWalletIcon
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.repositories.PocketMoneyActionPreview
import com.hisabkitab.app.repositories.SubWalletDeleteDisposition
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.PocketMoneyLocalizedLabels
import com.hisabkitab.app.utilities.PocketMoneyStrings
import com.hisabkitab.app.viewmodels.SubWalletDeleteDialogState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubWalletEditorDialog(
    editingSubWallet: PocketMoneySubWalletEntity?,
    labels: PocketMoneyLocalizedLabels,
    onDismiss: () -> Unit,
    onSave: (name: String, icon: PocketMoneySubWalletIcon, color: WalletColor, isActive: Boolean) -> Unit
) {
    var name by remember(editingSubWallet?.id) { mutableStateOf(editingSubWallet?.name ?: "") }
    var icon by remember(editingSubWallet?.id) {
        mutableStateOf(editingSubWallet?.icon ?: PocketMoneySubWalletIcon.WALLET)
    }
    var color by remember(editingSubWallet?.id) {
        mutableStateOf(editingSubWallet?.color ?: WalletColor.EMERALD)
    }
    var isActive by remember(editingSubWallet?.id) {
        mutableStateOf(editingSubWallet?.isActive ?: true)
    }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (editingSubWallet == null) labels.addSubWalletLabel else labels.editSubWalletLabel)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(40)
                        localError = null
                    },
                    label = { Text(labels.subWalletsSection) },
                    singleLine = true,
                    isError = localError != null,
                    supportingText = localError?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sub_wallet_name_input")
                )

                Text(
                    text = "Icon",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PocketMoneySubWalletIcon.entries.forEach { option ->
                        FilterChip(
                            selected = icon == option,
                            onClick = { icon = option },
                            leadingIcon = {
                                Icon(
                                    imageVector = option.toImageVector(),
                                    contentDescription = option.label,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text(option.label) }
                        )
                    }
                }

                Text(
                    text = "Color",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WalletColor.entries.forEach { option ->
                        FilterChip(
                            selected = color == option,
                            onClick = { color = option },
                            label = {
                                Text(
                                    text = option.label,
                                    color = option.toAccentColor(),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = labels.activeLabel,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = isActive,
                        onCheckedChange = { isActive = it },
                        modifier = Modifier.testTag("sub_wallet_dialog_active_switch")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        localError = "Name cannot be empty."
                    } else {
                        onSave(trimmed, icon, color, isActive)
                    }
                },
                modifier = Modifier.testTag("sub_wallet_save_button")
            ) {
                Text(labels.saveButtonLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(labels.cancelButtonLabel)
            }
        }
    )
}

@Composable
fun SubWalletSafeDeleteDialog(
    state: SubWalletDeleteDialogState,
    currency: CurrencyOption,
    labels: PocketMoneyLocalizedLabels,
    onConfirm: (SubWalletDeleteDisposition) -> Unit,
    onDismiss: () -> Unit
) {
    val sub = state.subWallet
    val lang = labels.language
    val hasBalance = sub.balanceRupees > 0L
    var useReturnToWallet by remember(sub.id) { mutableStateOf(false) }
    var selectedWalletId by remember(sub.id, state.availableWallets) {
        mutableStateOf(state.availableWallets.firstOrNull()?.id)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(labels.deleteSubWalletLabel) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val formattedBal = PocketMoneyStrings.formatRupees(sub.balanceRupees, currency, lang)
                Text(
                    text = if (hasBalance) {
                        "${sub.name} still has $formattedBal. Choose what to do with the remaining balance before deleting it (activity history will remain preserved):"
                    } else {
                        "Delete \"${sub.name}\"? Existing Pocket Money activity records will remain preserved in history."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )

                if (hasBalance) {
                    Surface(
                        onClick = { useReturnToWallet = false },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = !useReturnToWallet,
                                onClick = { useReturnToWallet = false }
                            )
                            Text(
                                text = "Transfer $formattedBal to ${labels.mainPocketMoney}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    if (state.availableWallets.isNotEmpty()) {
                        Surface(
                            onClick = { useReturnToWallet = true },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(
                                        selected = useReturnToWallet,
                                        onClick = { useReturnToWallet = true }
                                    )
                                    Text(
                                        text = "Return $formattedBal to an Available Wallet",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                if (useReturnToWallet) {
                                    state.availableWallets.forEach { wallet ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 16.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(
                                                selected = selectedWalletId == wallet.id,
                                                onClick = { selectedWalletId = wallet.id }
                                            )
                                            Text(
                                                text = wallet.name,
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                state.errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalHisabKitabColors.current.expense
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val disposition = when {
                        !hasBalance -> SubWalletDeleteDisposition.BlockIfNonZero
                        useReturnToWallet && selectedWalletId != null ->
                            SubWalletDeleteDisposition.ReturnToAvailableWallet(selectedWalletId!!)
                        else -> SubWalletDeleteDisposition.TransferToMain
                    }
                    onConfirm(disposition)
                },
                enabled = !state.isDeleting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("confirm_delete_sub_wallet_button")
            ) {
                Text(labels.deleteButtonLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.isDeleting) {
                Text(labels.cancelButtonLabel)
            }
        }
    )
}

@Composable
fun PocketMoneyActionConfirmationDialog(
    preview: PocketMoneyActionPreview,
    currency: CurrencyOption,
    labels: PocketMoneyLocalizedLabels,
    isSubmitting: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = labels.language
    val themeColors = LocalHisabKitabColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.SwapHoriz,
                contentDescription = labels.confirmTitle,
                tint = themeColors.income
            )
        },
        title = { Text(labels.confirmTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "${preview.fromLabel} → ${preview.toLabel}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${labels.amountLabel}: ${PocketMoneyStrings.formatRupees(preview.amountRupees, currency, lang)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = themeColors.income
                )
                Text(
                    text = "${labels.dateLabel}: ${DateTimeFormatter.formatDate(preview.dateMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider()
                PreviewBalanceRow(
                    title = preview.fromLabel,
                    before = PocketMoneyStrings.formatRupees(preview.fromBeforeRupees, currency, lang),
                    after = PocketMoneyStrings.formatRupees(preview.fromAfterRupees, currency, lang),
                    labels = labels
                )
                PreviewBalanceRow(
                    title = preview.toLabel,
                    before = PocketMoneyStrings.formatRupees(preview.toBeforeRupees, currency, lang),
                    after = PocketMoneyStrings.formatRupees(preview.toAfterRupees, currency, lang),
                    labels = labels
                )
                Text(
                    text = labels.internalMovementNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isSubmitting,
                modifier = Modifier.testTag("pm_confirm_preview_button")
            ) {
                Text(labels.confirmButtonLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text(labels.cancelButtonLabel)
            }
        }
    )
}

@Composable
private fun PreviewBalanceRow(
    title: String,
    before: String,
    after: String,
    labels: PocketMoneyLocalizedLabels
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "${labels.beforeBalanceLabel}: $before  →  ${labels.afterBalanceLabel}: $after",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
