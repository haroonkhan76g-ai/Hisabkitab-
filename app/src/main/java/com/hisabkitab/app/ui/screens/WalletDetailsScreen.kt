package com.hisabkitab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.components.toAccentColor
import com.hisabkitab.app.components.toImageVector
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.viewmodels.WalletDeleteDialogState
import com.hisabkitab.app.viewmodels.WalletDetailsUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletDetailsScreen(
    uiState: WalletDetailsUiState,
    deleteDialogState: WalletDeleteDialogState,
    onBackClick: () -> Unit,
    onEditClick: (Long) -> Unit,
    onToggleActive: (Boolean) -> Unit,
    onDeleteRequest: (String) -> Unit,
    onDeleteConfirm: (String) -> Unit,
    onDeleteDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Wallet Details",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("wallet_details_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (uiState is WalletDetailsUiState.Ready) {
                        IconButton(
                            onClick = { onEditClick(uiState.wallet.id) },
                            modifier = Modifier.testTag("wallet_details_edit_icon")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit wallet"
                            )
                        }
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
            when (uiState) {
                WalletDetailsUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }

                WalletDetailsUiState.NotFound -> {
                    Column(
                        modifier = Modifier
                            .padding(24.dp)
                            .widthIn(max = 520.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Wallet Not Found",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Text(
                            text = "This wallet may have been removed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = onBackClick) {
                            Text("Return to Wallets")
                        }
                    }
                }

                is WalletDetailsUiState.Ready -> {
                    val wallet = uiState.wallet
                    val accentColor = wallet.color.toAccentColor()
                    val isDark = LocalHisabKitabColors.current.isDark
                    val appearance = LocalHisabKitabAppearance.current
                    val headerBrush = if (isDark) {
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                        )
                    } else {
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                MaterialTheme.colorScheme.tertiary
                            )
                        )
                    }
                    val heroText = if (isDark) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimary
                    }
                    val heroPillBg = if (isDark) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f)
                    } else {
                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 640.dp),
                        contentPadding = PaddingValues(
                            horizontal = appearance.screenPadding,
                            vertical = appearance.listSpacing
                        ),
                        verticalArrangement = Arrangement.spacedBy(appearance.listSpacing)
                    ) {
                        item {
                            Surface(
                                shape = appearance.cardShape,
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
                                shadowElevation = 5.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(headerBrush)
                                        .padding(appearance.cardPadding)
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                color = heroPillBg,
                                                shape = appearance.innerShape,
                                                modifier = Modifier.size(50.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = wallet.icon.toImageVector(),
                                                        contentDescription = wallet.name,
                                                        tint = heroText,
                                                        modifier = Modifier.size(26.dp)
                                                    )
                                                }
                                            }

                                            Surface(
                                                color = heroPillBg,
                                                shape = CircleShape
                                            ) {
                                                Text(
                                                    text = if (wallet.isActive) "Active" else "Inactive",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = heroText,
                                                    modifier = Modifier.padding(
                                                        horizontal = 12.dp,
                                                        vertical = 5.dp
                                                    )
                                                )
                                            }
                                        }

                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = wallet.name,
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = heroText
                                            )
                                            Text(
                                                text = wallet.walletType.displayName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = heroText.copy(alpha = 0.82f)
                                            )
                                        }

                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "Current Balance",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = heroText.copy(alpha = 0.82f)
                                            )
                                            Text(
                                                text = CurrencyFormatter.formatMinorUnits(
                                                    wallet.balanceMinor,
                                                    uiState.currency
                                                ),
                                                style = MaterialTheme.typography.displaySmall,
                                                fontWeight = FontWeight.Bold,
                                                color = heroText,
                                                modifier = Modifier.testTag("wallet_details_balance")
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "Wallet Metadata",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    DetailMetadataRow(
                                        label = "Wallet ID",
                                        value = "#${wallet.id}"
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                    DetailMetadataRow(
                                        label = "Opening Balance",
                                        value = CurrencyFormatter.formatMinorUnits(
                                            wallet.openingBalanceMinor,
                                            uiState.currency
                                        ),
                                        helper = "Existing funds (not counted as income)"
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                    DetailMetadataRow(
                                        label = "Created On",
                                        value = DateTimeFormatter.formatDate(wallet.createdAtMillis)
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                    DetailMetadataRow(
                                        label = "Linked Financial Records",
                                        value = "${uiState.linkedTransactionCount} record(s)"
                                    )
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "Active Status",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = if (wallet.isActive) {
                                                    "Enabled for everyday wallet operations"
                                                } else {
                                                    "Marked inactive (balance still preserved)"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = wallet.isActive,
                                            onCheckedChange = onToggleActive,
                                            modifier = Modifier.testTag("wallet_details_active_switch")
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Button(
                                    onClick = { onEditClick(wallet.id) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("wallet_details_edit_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text("Edit Wallet")
                                }

                                OutlinedButton(
                                    onClick = { onDeleteRequest(wallet.name) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(52.dp)
                                        .testTag("wallet_details_delete_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text("Delete")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    when (deleteDialogState) {
        WalletDeleteDialogState.Hidden -> Unit

        is WalletDeleteDialogState.Confirm -> {
            AlertDialog(
                onDismissRequest = onDeleteDismiss,
                title = { Text("Delete Wallet?") },
                text = {
                    Text(
                        "Are you sure you want to delete \"${deleteDialogState.walletName}\"? This action cannot be undone."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = { onDeleteConfirm(deleteDialogState.walletName) },
                        modifier = Modifier.testTag("confirm_delete_wallet_button")
                    ) {
                        Text(
                            text = "Delete",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDeleteDismiss) {
                        Text("Cancel")
                    }
                }
            )
        }

        is WalletDeleteDialogState.Blocked -> {
            AlertDialog(
                onDismissRequest = onDeleteDismiss,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                },
                title = { Text("Deletion Blocked") },
                text = {
                    Text(
                        "Cannot delete \"${deleteDialogState.walletName}\" because it currently contains ${deleteDialogState.transactionCount} recorded financial transaction(s). Remove or reassign those records first, or switch this wallet to Inactive."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onToggleActive(false)
                            onDeleteDismiss()
                        }
                    ) {
                        Text("Mark Inactive")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDeleteDismiss) {
                        Text("Understood")
                    }
                }
            )
        }
    }
}

@Composable
private fun DetailMetadataRow(
    label: String,
    value: String,
    helper: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier.weight(1f).padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (helper != null) {
                Text(
                    text = helper,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
