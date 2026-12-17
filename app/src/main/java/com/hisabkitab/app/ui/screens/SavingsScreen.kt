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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.components.EditOverallTargetDialog
import com.hisabkitab.app.components.GoalDeleteConfirmationDialog
import com.hisabkitab.app.components.SavingsActivityCard
import com.hisabkitab.app.components.SavingsGoalProgressCard
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.SavingsGoalEntity
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.SavingsOverviewSummary
import com.hisabkitab.app.viewmodels.GoalDeleteDialogState
import com.hisabkitab.app.viewmodels.SavingsDashboardUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsScreen(
    uiState: SavingsDashboardUiState,
    deleteDialogState: GoalDeleteDialogState,
    onBackClick: () -> Unit,
    onEnsureSavingsWalletClick: () -> Unit,
    onAddSavingsClick: (Long?) -> Unit,
    onWithdrawClick: (Long?) -> Unit,
    onCreateGoalClick: () -> Unit,
    onGoalClick: (Long) -> Unit,
    onTogglePauseGoal: (SavingsGoalEntity) -> Unit,
    onUpdateOverallTarget: (String, () -> Unit) -> Unit,
    onClearTargetError: () -> Unit,
    onClearStatusMessage: () -> Unit,
    onOpenHistoryClick: () -> Unit,
    onOpenAutoSaveSettingsClick: () -> Unit,
    onConfirmDeleteGoal: () -> Unit,
    onDismissDeleteGoal: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showTargetDialog by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            onClearStatusMessage()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Savings",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("savings_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenHistoryClick,
                        modifier = Modifier.testTag("savings_history_icon_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = "Savings History"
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
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        SavingsHeroDashboardCard(
                            summary = uiState.summary,
                            currency = uiState.currency,
                            onEditTargetClick = { showTargetDialog = true }
                        )
                    }

                    if (uiState.savingsWallets.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "Savings Wallet Not Created Yet",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Create your Savings Wallet to separate saved funds from everyday spending, or make your first contribution to create one automatically.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = onEnsureSavingsWalletClick,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("create_savings_wallet_button")
                                    ) {
                                        Text("Initialize Savings Wallet")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onAddSavingsClick(null) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("savings_add_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Add Savings")
                                }

                                OutlinedButton(
                                    onClick = { onWithdrawClick(null) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("savings_withdraw_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.CallMade,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Withdraw")
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onCreateGoalClick,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .testTag("savings_create_goal_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Flag,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Create Goal")
                                }

                                OutlinedButton(
                                    onClick = onOpenAutoSaveSettingsClick,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .testTag("savings_auto_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = if (uiState.settings.autoAllocationEnabled) {
                                            "Auto-Save: On"
                                        } else {
                                            "Auto-Save: Off"
                                        }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        SectionHeaderRow(
                            title = "Active Savings Goals (${uiState.activeGoals.size})",
                            actionText = "New Goal",
                            onActionClick = onCreateGoalClick
                        )
                    }

                    if (uiState.activeGoals.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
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
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "No active savings goals yet",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Create specific goals like Emergency Fund, New Laptop, or Tuition while keeping unallocated funds in General Savings.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(
                            items = uiState.activeGoals,
                            key = { "active_goal_${it.id}" }
                        ) { goal ->
                            SavingsGoalProgressCard(
                                goal = goal,
                                currency = uiState.currency,
                                onGoalClick = { onGoalClick(goal.id) },
                                onContributeClick = { onAddSavingsClick(goal.id) },
                                onTogglePauseClick = { onTogglePauseGoal(goal) }
                            )
                        }
                    }

                    if (uiState.pausedGoals.isNotEmpty()) {
                        item {
                            Text(
                                text = "Paused Goals (${uiState.pausedGoals.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        items(
                            items = uiState.pausedGoals,
                            key = { "paused_goal_${it.id}" }
                        ) { goal ->
                            SavingsGoalProgressCard(
                                goal = goal,
                                currency = uiState.currency,
                                onGoalClick = { onGoalClick(goal.id) },
                                onContributeClick = null,
                                onTogglePauseClick = { onTogglePauseGoal(goal) }
                            )
                        }
                    }

                    if (uiState.completedGoals.isNotEmpty()) {
                        item {
                            Text(
                                text = "Completed Goals (${uiState.completedGoals.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        items(
                            items = uiState.completedGoals,
                            key = { "completed_goal_${it.id}" }
                        ) { goal ->
                            SavingsGoalProgressCard(
                                goal = goal,
                                currency = uiState.currency,
                                onGoalClick = { onGoalClick(goal.id) }
                            )
                        }
                    }

                    item {
                        SectionHeaderRow(
                            title = "Recent Savings Activity",
                            actionText = "See All",
                            onActionClick = onOpenHistoryClick,
                            actionTag = "savings_see_all_history"
                        )
                    }

                    if (uiState.recentActivities.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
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
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "No savings activity recorded yet",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = "Contributions, automatic income allocations, goal transfers, and withdrawals will appear here.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(
                            items = uiState.recentActivities,
                            key = { "recent_savings_${it.id}" }
                        ) { activity ->
                            SavingsActivityCard(
                                activity = activity,
                                currency = uiState.currency
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTargetDialog) {
        EditOverallTargetDialog(
            initialTargetRupees = uiState.summary.overallTargetRupees,
            currency = uiState.currency,
            error = uiState.targetError,
            onClearError = onClearTargetError,
            onSave = { raw ->
                onUpdateOverallTarget(raw) {
                    showTargetDialog = false
                }
            },
            onDismiss = {
                onClearTargetError()
                showTargetDialog = false
            }
        )
    }

    GoalDeleteConfirmationDialog(
        state = deleteDialogState,
        currency = uiState.currency,
        onConfirm = onConfirmDeleteGoal,
        onDismiss = onDismissDeleteGoal
    )
}

@Composable
private fun SavingsHeroDashboardCard(
    summary: SavingsOverviewSummary,
    currency: CurrencyOption,
    onEditTargetClick: () -> Unit
) {
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    val isDark = themeColors.isDark
    val brush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                MaterialTheme.colorScheme.primaryContainer,
                MaterialTheme.colorScheme.surfaceContainerHigh,
                MaterialTheme.colorScheme.tertiaryContainer
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                MaterialTheme.colorScheme.primary,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                MaterialTheme.colorScheme.tertiary
            )
        )
    }
    val heroText = if (isDark) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onPrimary
    }
    val heroAccent = if (isDark) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val heroPillBg = if (isDark) {
        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.11f)
    } else {
        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("savings_hero_card"),
        shape = appearance.cardShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .background(brush)
                .padding(appearance.cardPadding)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Savings,
                            contentDescription = null,
                            tint = heroAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Total Savings",
                            style = MaterialTheme.typography.labelLarge,
                            color = heroText.copy(alpha = 0.9f)
                        )
                    }

                    Surface(
                        onClick = onEditTargetClick,
                        color = heroPillBg,
                        shape = CircleShape,
                        modifier = Modifier.testTag("edit_overall_target_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit overall target",
                                tint = heroAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (summary.overallTargetRupees > 0L) "Edit Target" else "Set Target",
                                style = MaterialTheme.typography.labelSmall,
                                color = heroText
                            )
                        }
                    }
                }

                Text(
                    text = CurrencyFormatter.formatRupees(summary.totalSavingsRupees, currency),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = heroText,
                    modifier = Modifier.testTag("savings_total_balance_text")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroPoolMetric(
                        label = "General Savings",
                        value = CurrencyFormatter.formatRupees(summary.generalSavingsRupees, currency),
                        pillBackground = heroPillBg,
                        textColor = heroText,
                        shape = appearance.innerShape,
                        modifier = Modifier.weight(1f)
                    )
                    HeroPoolMetric(
                        label = "In Goals",
                        value = CurrencyFormatter.formatRupees(summary.allocatedToGoalsRupees, currency),
                        pillBackground = heroPillBg,
                        textColor = heroText,
                        shape = appearance.innerShape,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (summary.overallTargetRupees > 0L) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(appearance.innerShape)
                            .background(heroPillBg)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Overall Target: ${
                                    CurrencyFormatter.formatRupees(summary.overallTargetRupees, currency)
                                }",
                                style = MaterialTheme.typography.labelMedium,
                                color = heroText
                            )
                            Text(
                                text = "${summary.overallProgressPercent}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = heroAccent
                            )
                        }

                        LinearProgressIndicator(
                            progress = { summary.overallProgressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = heroAccent,
                            trackColor = heroText.copy(alpha = 0.2f),
                            strokeCap = StrokeCap.Round
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (summary.isOverallTargetReached) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = themeColors.income,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = if (summary.isOverallTargetReached) {
                                    "Overall savings target completed!"
                                } else {
                                    "Remaining to target: ${
                                        CurrencyFormatter.formatRupees(summary.remainingTargetRupees, currency)
                                    }"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = heroText.copy(alpha = 0.88f)
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Available Spending Balance: ${
                            CurrencyFormatter.formatRupees(summary.availableSpendingBalanceRupees, currency)
                        } (kept separate from savings)",
                        style = MaterialTheme.typography.bodySmall,
                        color = heroText.copy(alpha = 0.82f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroPoolMetric(
    label: String,
    value: String,
    pillBackground: Color,
    textColor: Color,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(shape)
            .background(pillBackground)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor.copy(alpha = 0.82f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionText: String,
    onActionClick: () -> Unit,
    actionTag: String? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        TextButton(
            onClick = onActionClick,
            modifier = if (actionTag != null) Modifier.testTag(actionTag) else Modifier
        ) {
            Text(actionText)
        }
    }
}
