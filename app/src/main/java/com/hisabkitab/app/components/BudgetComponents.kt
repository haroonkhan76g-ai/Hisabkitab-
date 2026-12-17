package com.hisabkitab.app.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalDining
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Theaters
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.models.BudgetAlertLogEntity
import com.hisabkitab.app.models.BudgetIcon
import com.hisabkitab.app.models.BudgetRolloverMode
import com.hisabkitab.app.models.BudgetStatus
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.BudgetProgressSnapshot
import com.hisabkitab.app.utilities.CategorySpendingBreakdown
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.DateTimeFormatter

fun BudgetIcon.toImageVector(): ImageVector = when (this) {
    BudgetIcon.PIE_CHART -> Icons.Rounded.PieChart
    BudgetIcon.WALLET -> Icons.Rounded.AccountBalanceWallet
    BudgetIcon.GROCERIES -> Icons.Rounded.ShoppingCart
    BudgetIcon.BILLS -> Icons.AutoMirrored.Rounded.ReceiptLong
    BudgetIcon.TRANSPORT -> Icons.Rounded.DirectionsCar
    BudgetIcon.HOME -> Icons.Rounded.Home
    BudgetIcon.HEALTH -> Icons.Rounded.MedicalServices
    BudgetIcon.SHOPPING -> Icons.Rounded.ShoppingBag
    BudgetIcon.EDUCATION -> Icons.Rounded.School
    BudgetIcon.DINING -> Icons.Rounded.LocalDining
    BudgetIcon.ENTERTAINMENT -> Icons.Rounded.Theaters
    BudgetIcon.PERSONAL_CARE -> Icons.Rounded.Spa
    BudgetIcon.STAR -> Icons.Rounded.Star
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetSnapshotCard(
    snapshot: BudgetProgressSnapshot,
    currency: CurrencyOption,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val budget = snapshot.budget
    val accent = budget.color.toAccentColor()
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    val progressColor = when {
        budget.status == BudgetStatus.PAUSED -> MaterialTheme.colorScheme.outline
        snapshot.isExceeded -> themeColors.expense
        snapshot.isApproachingLimit -> themeColors.warning
        else -> accent
    }
    val progressFraction = if (snapshot.effectiveLimitRupees <= 0L) {
        if (snapshot.spentRupees > 0L) 1f else 0f
    } else {
        (snapshot.spentRupees.toFloat() / snapshot.effectiveLimitRupees.toFloat()).coerceIn(0f, 1f)
    }

    Surface(
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                snapshot.isExceeded && budget.status == BudgetStatus.ACTIVE -> themeColors.expense.copy(alpha = 0.45f)
                snapshot.isApproachingLimit && budget.status == BudgetStatus.ACTIVE -> themeColors.warning.copy(alpha = 0.45f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(appearance.cardShape)
            .clickable(onClick = onClick)
            .testTag("budget_card_${budget.id}")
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
                                imageVector = budget.icon.toImageVector(),
                                contentDescription = budget.name,
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = budget.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${budget.budgetType.label} • ${snapshot.periodWindow.periodLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (trailingAction != null) {
                    trailingAction()
                } else {
                    BudgetStatusBadge(snapshot = snapshot)
                }
            }

            LinearProgressIndicator(
                progress = { progressFraction },
                color = progressColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeCap = StrokeCap.Round,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(6.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Spent ${CurrencyFormatter.formatRupees(snapshot.spentRupees, currency)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (snapshot.isExceeded) themeColors.expense else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (snapshot.carriedForwardRupees != 0L) {
                            val sign = if (snapshot.carriedForwardRupees > 0L) "+" else "-"
                            val absCarry = kotlin.math.abs(snapshot.carriedForwardRupees)
                            "Limit ${CurrencyFormatter.formatRupees(snapshot.effectiveLimitRupees, currency)} (incl. $sign${CurrencyFormatter.formatRupees(absCarry, currency)} rollover)"
                        } else {
                            "Limit ${CurrencyFormatter.formatRupees(snapshot.effectiveLimitRupees, currency)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "${snapshot.percentageUsed}%",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = progressColor
                    )
                    Text(
                        text = if (snapshot.overspentRupees > 0L) {
                            "Over by ${CurrencyFormatter.formatRupees(snapshot.overspentRupees, currency)}"
                        } else {
                            "${CurrencyFormatter.formatRupees(snapshot.remainingRupees, currency)} left"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = if (snapshot.overspentRupees > 0L) themeColors.expense else themeColors.income
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SmallBudgetMetaPill(text = budget.periodType.label)
                if (budget.rolloverMode == BudgetRolloverMode.CARRY_FORWARD) {
                    SmallBudgetMetaPill(text = "Carry Forward")
                }
                if (snapshot.overlappingTransactions.isNotEmpty()) {
                    SmallBudgetMetaPill(text = "${snapshot.overlappingTransactions.size} overlapping")
                }
                if (trailingAction != null) {
                    BudgetStatusBadge(snapshot = snapshot)
                }
            }
        }
    }
}

@Composable
fun BudgetStatusBadge(snapshot: BudgetProgressSnapshot) {
    val budget = snapshot.budget
    val themeColors = LocalHisabKitabColors.current
    val (label, container, contentColor, icon) = when {
        budget.status == BudgetStatus.PAUSED -> StatusStyle(
            "Paused",
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Rounded.PauseCircle
        )
        budget.status == BudgetStatus.COMPLETED -> StatusStyle(
            "Completed",
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Rounded.PieChart
        )
        snapshot.isExceeded -> StatusStyle(
            "Exceeded",
            themeColors.expenseContainer,
            themeColors.expense,
            Icons.Rounded.ErrorOutline
        )
        snapshot.isApproachingLimit -> StatusStyle(
            "Near Limit",
            themeColors.warningContainer,
            themeColors.warning,
            Icons.Rounded.WarningAmber
        )
        else -> StatusStyle(
            "On Track",
            themeColors.incomeContainer,
            themeColors.income,
            null
        )
    }

    Surface(
        color = container,
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = contentColor
            )
        }
    }
}

@Composable
private fun SmallBudgetMetaPill(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(8.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

private data class StatusStyle(
    val label: String,
    val containerColor: Color,
    val contentColor: Color,
    val icon: ImageVector?
)

@Composable
fun CategorySpendingBreakdownRow(
    item: CategorySpendingBreakdown,
    currency: CurrencyOption,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${item.categoryName} (${item.transactionCount})",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            Text(
                text = "${CurrencyFormatter.formatRupees(item.spentRupees, currency)} • ${item.sharePercentage}%",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        LinearProgressIndicator(
            progress = { (item.sharePercentage / 100f).coerceIn(0f, 1f) },
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            strokeCap = StrokeCap.Round,
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
fun BudgetAlertLogRow(
    alert: BudgetAlertLogEntity,
    onMarkRead: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val themeColors = LocalHisabKitabColors.current
    val isExceeded = alert.thresholdPercent > 100
    val tint = if (isExceeded) themeColors.expense else themeColors.warning
    Surface(
        shape = LocalHisabKitabAppearance.current.innerShape,
        color = if (alert.isRead) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            tint.copy(alpha = 0.10f)
        },
        border = BorderStroke(1.dp, tint.copy(alpha = if (alert.isRead) 0.18f else 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .then(if (onMarkRead != null && !alert.isRead) Modifier.clickable(onClick = onMarkRead) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = if (isExceeded) Icons.Rounded.ErrorOutline else Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = alert.message,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (alert.isRead) FontWeight.Normal else FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${alert.periodKey} • ${DateTimeFormatter.formatDate(alert.triggeredAtMillis)}" +
                        if (!alert.isRead) " • Unread" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun DeleteBudgetConfirmationDialog(
    budgetName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val themeColors = LocalHisabKitabColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = themeColors.expense
            )
        },
        title = {
            Text("Delete Budget?")
        },
        text = {
            Text(
                "Delete \"$budgetName\"? Your wallets and recorded expenses will not be changed, and only this budget tracking rule and its history will be removed."
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("confirm_delete_budget_button")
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
