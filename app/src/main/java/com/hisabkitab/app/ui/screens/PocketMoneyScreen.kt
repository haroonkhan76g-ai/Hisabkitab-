package com.hisabkitab.app.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.components.PocketMoneyActivityCard
import com.hisabkitab.app.components.PocketMoneyHeroCard
import com.hisabkitab.app.components.PocketMoneyMonthlySummaryCard
import com.hisabkitab.app.components.PocketMoneySpendingBreakdownCard
import com.hisabkitab.app.components.PocketMoneySubWalletCard
import com.hisabkitab.app.components.SubWalletEditorDialog
import com.hisabkitab.app.components.SubWalletSafeDeleteDialog
import com.hisabkitab.app.models.PocketMoneySubWalletEntity
import com.hisabkitab.app.models.PocketMoneySubWalletIcon
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.repositories.SubWalletDeleteDisposition
import com.hisabkitab.app.utilities.PocketMoneyStrings
import com.hisabkitab.app.viewmodels.PocketMoneyActionMode
import com.hisabkitab.app.viewmodels.PocketMoneyDashboardUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PocketMoneyScreen(
    uiState: PocketMoneyDashboardUiState,
    onBackClick: () -> Unit,
    onLanguageSelected: (ReportLanguage) -> Unit,
    onOpenAction: (PocketMoneyActionMode, Long?) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenAutoRulesSettings: () -> Unit,
    onCreateSubWallet: (String, PocketMoneySubWalletIcon, WalletColor, Boolean) -> Unit,
    onUpdateSubWallet: (Long, String, PocketMoneySubWalletIcon, WalletColor, Boolean) -> Unit,
    onToggleSubWalletActive: (PocketMoneySubWalletEntity) -> Unit,
    onRequestDeleteSubWallet: (PocketMoneySubWalletEntity) -> Unit,
    onConfirmDeleteSubWallet: (Long, SubWalletDeleteDisposition) -> Unit,
    onDismissDeleteSubWallet: () -> Unit,
    onClearFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val labels = PocketMoneyStrings.forLanguage(uiState.language)
    val layoutDirection = if (uiState.language == ReportLanguage.URDU) LayoutDirection.Rtl else LayoutDirection.Ltr
    val snackbarHostState = remember { SnackbarHostState() }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingSubWallet by remember { mutableStateOf<PocketMoneySubWalletEntity?>(null) }

    val activeMessage = uiState.errorMessage ?: uiState.feedbackMessage
    LaunchedEffect(activeMessage) {
        if (activeMessage != null) {
            snackbarHostState.showSnackbar(activeMessage)
            onClearFeedback()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = labels.title,
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("pocket_money_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = labels.backContentDescription
                            )
                        }
                    },
                    actions = {
                        FilterChip(
                            selected = uiState.language == ReportLanguage.URDU,
                            onClick = {
                                val next = if (uiState.language == ReportLanguage.ENGLISH) {
                                    ReportLanguage.URDU
                                } else {
                                    ReportLanguage.ENGLISH
                                }
                                onLanguageSelected(next)
                            },
                            label = {
                                Text(
                                    text = if (uiState.language == ReportLanguage.ENGLISH) "اردو" else "EN",
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .testTag("pocket_money_language_toggle")
                        )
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
                        .widthIn(max = 700.dp),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        PocketMoneyHeroCard(
                            summary = uiState.summary,
                            currency = uiState.currency,
                            labels = labels
                        )
                    }

                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = labels.quickActionsTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    QuickActionChipButton(
                                        label = labels.allocateAction,
                                        icon = Icons.Rounded.Payments,
                                        testTag = "pm_action_allocate",
                                        onClick = { onOpenAction(PocketMoneyActionMode.ALLOCATE, null) }
                                    )
                                    QuickActionChipButton(
                                        label = labels.spendAction,
                                        icon = Icons.Rounded.ShoppingCart,
                                        testTag = "pm_action_spend",
                                        onClick = { onOpenAction(PocketMoneyActionMode.SPEND, null) }
                                    )
                                    QuickActionChipButton(
                                        label = labels.transferAction,
                                        icon = Icons.Rounded.SwapHoriz,
                                        testTag = "pm_action_transfer",
                                        onClick = { onOpenAction(PocketMoneyActionMode.TRANSFER, null) }
                                    )
                                    QuickActionChipButton(
                                        label = labels.returnAction,
                                        icon = Icons.AutoMirrored.Rounded.CallMade,
                                        testTag = "pm_action_return",
                                        onClick = { onOpenAction(PocketMoneyActionMode.RETURN, null) }
                                    )
                                    OutlinedButton(
                                        onClick = onOpenHistory,
                                        modifier = Modifier.testTag("pm_action_history")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.History,
                                            contentDescription = labels.historyAction,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.size(6.dp))
                                        Text(labels.historyAction)
                                    }
                                    OutlinedButton(
                                        onClick = onOpenAutoRulesSettings,
                                        modifier = Modifier.testTag("pm_action_auto_rules")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = labels.autoRulesAction,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.size(6.dp))
                                        Text(labels.autoRulesAction)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        PocketMoneyMonthlySummaryCard(
                            summary = uiState.summary,
                            currency = uiState.currency,
                            labels = labels
                        )
                    }

                    item {
                        PocketMoneySpendingBreakdownCard(
                            summaries = uiState.subWalletSummaries,
                            currency = uiState.currency,
                            labels = labels
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = labels.subWalletsSection,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            FilledTonalButton(
                                onClick = { showAddDialog = true },
                                modifier = Modifier.testTag("pm_add_sub_wallet_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = labels.addSubWalletLabel,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.size(6.dp))
                                Text(labels.addSubWalletLabel)
                            }
                        }
                    }

                    items(uiState.subWallets, key = { it.id }) { sub ->
                        val summary = uiState.subWalletSummaries.firstOrNull { !it.isMain && it.id == sub.id }
                        PocketMoneySubWalletCard(
                            subWallet = sub,
                            summary = summary,
                            currency = uiState.currency,
                            labels = labels,
                            onQuickSpendClick = { onOpenAction(PocketMoneyActionMode.SPEND, sub.id) },
                            onEditClick = { editingSubWallet = sub },
                            onToggleActive = { onToggleSubWalletActive(sub) },
                            onDeleteClick = { onRequestDeleteSubWallet(sub) }
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = labels.recentActivitiesTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(
                                onClick = onOpenHistory,
                                modifier = Modifier.testTag("pm_see_all_history_button")
                            ) {
                                Text(labels.seeAllLabel)
                            }
                        }
                    }

                    if (uiState.recentActivities.isEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = labels.noActivitiesTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = labels.noActivitiesBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(uiState.recentActivities, key = { it.id }) { activity ->
                            PocketMoneyActivityCard(
                                activity = activity,
                                currency = uiState.currency,
                                labels = labels
                            )
                        }
                    }
                }
            }
        }

        if (showAddDialog) {
            SubWalletEditorDialog(
                editingSubWallet = null,
                labels = labels,
                onDismiss = { showAddDialog = false },
                onSave = { name, icon, color, isActive ->
                    onCreateSubWallet(name, icon, color, isActive)
                    showAddDialog = false
                }
            )
        }

        editingSubWallet?.let { editing ->
            SubWalletEditorDialog(
                editingSubWallet = editing,
                labels = labels,
                onDismiss = { editingSubWallet = null },
                onSave = { name, icon, color, isActive ->
                    onUpdateSubWallet(editing.id, name, icon, color, isActive)
                    editingSubWallet = null
                }
            )
        }

        uiState.deleteDialogState?.let { deleteState ->
            SubWalletSafeDeleteDialog(
                state = deleteState,
                currency = uiState.currency,
                labels = labels,
                onConfirm = { disposition ->
                    onConfirmDeleteSubWallet(deleteState.subWallet.id, disposition)
                },
                onDismiss = onDismissDeleteSubWallet
            )
        }
    }
}

@Composable
private fun QuickActionChipButton(
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.size(6.dp))
        Text(label)
    }
}
