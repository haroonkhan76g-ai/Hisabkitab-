package com.hisabkitab.app.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.SavingsActivityEntity
import com.hisabkitab.app.models.SavingsActivityType
import com.hisabkitab.app.models.SavingsGoalEntity
import com.hisabkitab.app.models.SavingsGoalIcon
import com.hisabkitab.app.models.SavingsGoalStatus
import com.hisabkitab.app.repositories.IncomeAllocationSuggestion
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.SavingsCalculator
import com.hisabkitab.app.viewmodels.GoalDeleteDialogState
import com.hisabkitab.app.viewmodels.SavingsTransferSummary
import kotlin.math.max

fun SavingsGoalIcon.toImageVector(): ImageVector = when (this) {
    SavingsGoalIcon.SAVINGS -> Icons.Rounded.Savings
    SavingsGoalIcon.PHONE -> Icons.Rounded.Smartphone
    SavingsGoalIcon.LAPTOP -> Icons.Rounded.Laptop
    SavingsGoalIcon.EDUCATION -> Icons.AutoMirrored.Rounded.MenuBook
    SavingsGoalIcon.EMERGENCY -> Icons.Rounded.LocalHospital
    SavingsGoalIcon.TRAVEL -> Icons.Rounded.Flight
    SavingsGoalIcon.SHOPPING -> Icons.Rounded.ShoppingBag
    SavingsGoalIcon.HOME -> Icons.Rounded.Home
    SavingsGoalIcon.VEHICLE -> Icons.Rounded.DirectionsCar
}

@Composable
fun SavingsGoalProgressCard(
    goal: SavingsGoalEntity,
    currency: CurrencyOption,
    onGoalClick: () -> Unit,
    onContributeClick: (() -> Unit)? = null,
    onTogglePauseClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    val accent = goal.color.toAccentColor()
    val progress = SavingsCalculator.computeGoalProgressFraction(goal)
    val percent = SavingsCalculator.computeGoalProgressPercent(goal)
    val remaining = max(0L, goal.targetAmountRupees - goal.savedAmountRupees)

    val (statusColor, statusBg) = when (goal.status) {
        SavingsGoalStatus.ACTIVE -> themeColors.income to themeColors.incomeContainer
        SavingsGoalStatus.PAUSED -> themeColors.warning to themeColors.warningContainer
        SavingsGoalStatus.COMPLETED -> MaterialTheme.colorScheme.secondary to MaterialTheme.colorScheme.secondaryContainer
    }

    Surface(
        onClick = onGoalClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("savings_goal_card_${goal.id}"),
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(appearance.cardPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = accent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = goal.icon.toImageVector(),
                                contentDescription = goal.name,
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = goal.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val deadlineText = goal.deadlineMillis?.let {
                            "Target date: ${DateTimeFormatter.formatDate(it)}"
                        } ?: "No target date"
                        Text(
                            text = deadlineText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    color = statusBg,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = goal.status.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${CurrencyFormatter.formatRupees(goal.savedAmountRupees, currency)} saved",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    Text(
                        text = "of ${CurrencyFormatter.formatRupees(goal.targetAmountRupees, currency)} ($percent%)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = accent,
                    trackColor = accent.copy(alpha = 0.16f),
                    strokeCap = StrokeCap.Round
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (remaining == 0L) {
                            "Target reached!"
                        } else {
                            "${CurrencyFormatter.formatRupees(remaining, currency)} remaining"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (remaining == 0L) themeColors.income else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (onContributeClick != null || onTogglePauseClick != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onContributeClick != null && goal.status == SavingsGoalStatus.ACTIVE) {
                        Button(
                            onClick = onContributeClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("goal_contribute_${goal.id}")
                        ) {
                            Text("Contribute", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    if (onTogglePauseClick != null && goal.status != SavingsGoalStatus.COMPLETED) {
                        OutlinedButton(
                            onClick = onTogglePauseClick,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("goal_toggle_pause_${goal.id}")
                        ) {
                            Icon(
                                imageVector = if (goal.status == SavingsGoalStatus.PAUSED) {
                                    Icons.Rounded.PlayArrow
                                } else {
                                    Icons.Rounded.Pause
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(
                                text = if (goal.status == SavingsGoalStatus.PAUSED) "Resume" else "Pause",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SavingsActivityCard(
    activity: SavingsActivityEntity,
    currency: CurrencyOption,
    modifier: Modifier = Modifier
) {
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    val isDeposit = activity.activityType == SavingsActivityType.MANUAL_CONTRIBUTION ||
        activity.activityType == SavingsActivityType.AUTO_ALLOCATION
    val isOutflow = activity.activityType == SavingsActivityType.WITHDRAWAL ||
        activity.activityType == SavingsActivityType.ALLOCATION_REVERSAL

    val accentColor = when {
        isDeposit -> themeColors.income
        isOutflow -> themeColors.expense
        else -> MaterialTheme.colorScheme.tertiary
    }

    val icon = when (activity.activityType) {
        SavingsActivityType.MANUAL_CONTRIBUTION -> Icons.Rounded.Savings
        SavingsActivityType.AUTO_ALLOCATION -> Icons.Rounded.AutoAwesome
        SavingsActivityType.GOAL_ALLOCATION -> Icons.Rounded.Flag
        SavingsActivityType.GOAL_RELEASE -> Icons.Rounded.SwapHoriz
        SavingsActivityType.WITHDRAWAL -> Icons.AutoMirrored.Rounded.CallMade
        SavingsActivityType.ALLOCATION_REVERSAL -> Icons.Rounded.Replay
    }

    val signedAmount = when {
        isDeposit -> "+${CurrencyFormatter.formatRupees(activity.amountRupees, currency)}"
        isOutflow -> "-${CurrencyFormatter.formatRupees(activity.amountRupees, currency)}"
        else -> CurrencyFormatter.formatRupees(activity.amountRupees, currency)
    }

    val flowText = listOfNotNull(
        activity.sourceWalletName?.takeIf { it.isNotBlank() },
        activity.destinationWalletName?.takeIf { it.isNotBlank() }
    ).joinToString(" -> ")

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("savings_activity_${activity.id}"),
        shape = appearance.innerShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = accentColor.copy(alpha = 0.12f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = activity.activityType.label,
                        tint = accentColor,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = activity.activityType.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val subtitle = if (flowText.isNotBlank()) {
                    "$flowText • ${DateTimeFormatter.formatDate(activity.activityDateMillis)}"
                } else {
                    DateTimeFormatter.formatDate(activity.activityDateMillis)
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (!activity.description.isNullOrBlank()) {
                    Text(
                        text = activity.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Text(
                text = signedAmount,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
        }
    }
}

@Composable
fun EditOverallTargetDialog(
    initialTargetRupees: Long,
    currency: CurrencyOption,
    error: String?,
    onClearError: () -> Unit,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var inputText by remember(initialTargetRupees) {
        mutableStateOf(if (initialTargetRupees > 0L) initialTargetRupees.toString() else "")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Overall Savings Target") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Set an overall target for your combined Savings Wallet balance. Enter 0 to clear the target.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = inputText,
                    onValueChange = {
                        inputText = it
                        onClearError()
                    },
                    label = { Text("Target Amount (${currency.code})") },
                    prefix = { Text("${currency.symbol} ") },
                    placeholder = { Text("0") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = {
                        if (error != null) {
                            Text(error)
                        } else {
                            Text("Whole rupees only")
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("overall_target_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(inputText.ifBlank { "0" }) },
                modifier = Modifier.testTag("save_overall_target_button")
            ) {
                Text("Save Target")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun GoalDeleteConfirmationDialog(
    state: GoalDeleteDialogState,
    currency: CurrencyOption,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    when (state) {
        GoalDeleteDialogState.Hidden -> Unit
        is GoalDeleteDialogState.ConfirmEmpty -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Delete Savings Goal?") },
                text = {
                    Text(
                        text = "Are you sure you want to delete \"${state.goalName}\"? Past savings records will keep their snapshots.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    Button(
                        onClick = onConfirm,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier.testTag("confirm_delete_goal_button")
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                }
            )
        }
        is GoalDeleteDialogState.ConfirmReleaseAndDelete -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text("Release Goal Funds & Delete?") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "\"${state.goalName}\" currently holds ${
                                CurrencyFormatter.formatRupees(state.allocatedRupees, currency)
                            } allocated inside your Savings Wallet.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "Deleting this goal will move those funds back into General Savings without altering your total Savings Wallet balance.",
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
                        modifier = Modifier.testTag("confirm_release_delete_goal_button")
                    ) {
                        Text("Release & Delete")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
fun TransferConfirmationDialog(
    title: String,
    summary: SavingsTransferSummary,
    currency: CurrencyOption,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Transfer Amount",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = CurrencyFormatter.formatRupees(summary.amountRupees, currency),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${summary.fromLabel} -> ${summary.toLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = DateTimeFormatter.formatDate(summary.dateMillis),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!summary.description.isNullOrBlank()) {
                            Text(
                                text = summary.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${summary.fromLabel}: ${
                                CurrencyFormatter.formatRupees(summary.fromCurrentBalanceRupees, currency)
                            } -> ${
                                CurrencyFormatter.formatRupees(summary.fromProjectedBalanceRupees, currency)
                            }",
                            style = MaterialTheme.typography.bodySmall
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        Text(
                            text = "${summary.toLabel}: ${
                                CurrencyFormatter.formatRupees(summary.toCurrentBalanceRupees, currency)
                            } -> ${
                                CurrencyFormatter.formatRupees(summary.toProjectedBalanceRupees, currency)
                            }",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_savings_transfer_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun IncomeAllocationSuggestionDialog(
    suggestion: IncomeAllocationSuggestion,
    currency: CurrencyOption,
    onConfirm: () -> Unit,
    onSkip: () -> Unit
) {
    val destinationLabel = suggestion.goalName ?: "General Savings"
    AlertDialog(
        onDismissRequest = onSkip,
        icon = {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Save Part of This Income?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Based on your savings rule (${suggestion.calculationSummary}), allocate ${
                        CurrencyFormatter.formatRupees(suggestion.suggestedAmountRupees, currency)
                    } from ${suggestion.sourceWalletName} into $destinationLabel?",
                    style = MaterialTheme.typography.bodyMedium
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Income Recorded: ${
                                CurrencyFormatter.formatRupees(suggestion.incomeAmountRupees, currency)
                            }",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Suggested Savings: ${
                                CurrencyFormatter.formatRupees(suggestion.suggestedAmountRupees, currency)
                            } -> $destinationLabel",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_income_allocation_button")
            ) {
                Text("Save to Savings")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onSkip,
                modifier = Modifier.testTag("skip_income_allocation_button")
            ) {
                Text("Skip")
            }
        }
    )
}

@Composable
fun AutoAllocationResultDialog(
    message: String,
    onDismiss: () -> Unit
) {
    val incomeColor = LocalHisabKitabColors.current.income
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = incomeColor
            )
        },
        title = { Text("Savings Updated") },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_auto_allocation_button")
            ) {
                Text("OK")
            }
        }
    )
}
