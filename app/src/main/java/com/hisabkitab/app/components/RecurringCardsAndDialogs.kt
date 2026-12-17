package com.hisabkitab.app.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.NotificationDeliveryStatus
import com.hisabkitab.app.models.RecurringDashboardStats
import com.hisabkitab.app.models.RecurringExecutionEntity
import com.hisabkitab.app.models.RecurringExecutionStatus
import com.hisabkitab.app.models.RecurringFrequency
import com.hisabkitab.app.models.RecurringRecordingMethod
import com.hisabkitab.app.models.RecurringScheduleOverview
import com.hisabkitab.app.models.RecurringStatus
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.UpcomingRecurringItem
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.RecurringLocalizedLabels
import com.hisabkitab.app.utilities.RecurringScheduleCalculator
import com.hisabkitab.app.utilities.RecurringStrings

@Composable
fun RecurringSummaryHeroCard(
    stats: RecurringDashboardStats,
    currency: CurrencyOption,
    labels: RecurringLocalizedLabels,
    modifier: Modifier = Modifier
) {
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    Surface(
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = modifier.fillMaxWidth()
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
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${stats.activeCount} ${labels.activeSchedulesMetric} • ${stats.pausedCount} ${labels.pausedLabel}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = labels.scheduleSettingsNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
                val actionNeeded = stats.pendingRemindersCount + stats.overdueRemindersCount
                if (actionNeeded > 0) {
                    Surface(
                        color = if (stats.overdueRemindersCount > 0) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "$actionNeeded ${labels.pendingRemindersMetric}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (stats.overdueRemindersCount > 0) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricMiniBox(
                    label = labels.monthlyProjectedInflow,
                    value = CurrencyFormatter.formatRupees(stats.monthlyProjectedIncomeRupees, currency),
                    accentColor = themeColors.income,
                    modifier = Modifier.weight(1f)
                )
                MetricMiniBox(
                    label = labels.monthlyProjectedOutflow,
                    value = CurrencyFormatter.formatRupees(stats.monthlyProjectedExpenseRupees, currency),
                    accentColor = themeColors.expense,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MetricMiniBox(
    label: String,
    value: String,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecurringScheduleCard(
    overview: RecurringScheduleOverview,
    currency: CurrencyOption,
    labels: RecurringLocalizedLabels,
    onEditClick: () -> Unit,
    onTogglePauseResume: () -> Unit,
    onSwitchRecordingMethod: () -> Unit,
    onChangeNextDueClick: () -> Unit,
    onViewDetailsClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val schedule = overview.schedule
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    val isIncome = schedule.type == TransactionType.INCOME
    val amountColor = if (isIncome) themeColors.income else themeColors.expense
    val amountPrefix = if (isIncome) "+" else "-"
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        onClick = onViewDetailsClick,
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("recurring_card_${schedule.id}")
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
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = amountColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (schedule.recordingMethod == RecurringRecordingMethod.AUTOMATIC) {
                                    Icons.Rounded.Autorenew
                                } else {
                                    Icons.Rounded.Alarm
                                },
                                contentDescription = schedule.title,
                                tint = amountColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = schedule.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append(overview.categoryName)
                                if (!overview.incomeSourceName.isNullOrBlank()) {
                                    append(" (")
                                    append(overview.incomeSourceName)
                                    append(")")
                                }
                                append(" • ")
                                append(overview.walletName)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$amountPrefix${CurrencyFormatter.formatRupees(schedule.amountRupees, currency)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = amountColor
                    )
                    Text(
                        text = labels.statusLabel(schedule.status),
                        style = MaterialTheme.typography.labelSmall,
                        color = when (schedule.status) {
                            RecurringStatus.ACTIVE -> MaterialTheme.colorScheme.primary
                            RecurringStatus.PAUSED -> MaterialTheme.colorScheme.tertiary
                            RecurringStatus.COMPLETED -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BadgeChip(
                    text = formatScheduleFrequencySummary(schedule, labels),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
                BadgeChip(
                    text = labels.recordingMethodLabel(schedule.recordingMethod),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
                if (schedule.nextDueDateMillis != null && schedule.status != RecurringStatus.COMPLETED) {
                    BadgeChip(
                        text = "${labels.nextDueDateLabel}: ${DateTimeFormatter.formatDate(schedule.nextDueDateMillis)}",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (schedule.status != RecurringStatus.COMPLETED) {
                        OutlinedButton(
                            onClick = onTogglePauseResume,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(40.dp)
                                .testTag("recurring_toggle_pause_${schedule.id}")
                        ) {
                            Icon(
                                imageVector = if (schedule.status == RecurringStatus.ACTIVE) {
                                    Icons.Rounded.PauseCircleOutline
                                } else {
                                    Icons.Rounded.PlayCircleOutline
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(
                                text = if (schedule.status == RecurringStatus.ACTIVE) {
                                    labels.pauseLabel
                                } else {
                                    labels.resumeLabel
                                },
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onEditClick,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("recurring_edit_${schedule.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(labels.editLabel, style = MaterialTheme.typography.labelMedium)
                    }
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("recurring_more_${schedule.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "More schedule options"
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(labels.viewDetailsLabel) },
                            leadingIcon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onViewDetailsClick()
                            }
                        )
                        if (schedule.status != RecurringStatus.COMPLETED) {
                            DropdownMenuItem(
                                text = { Text(labels.switchMethodLabel) },
                                leadingIcon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onSwitchRecordingMethod()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text(labels.changeNextDueLabel) },
                                leadingIcon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onChangeNextDueClick()
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = {
                                Text(
                                    labels.deleteLabel,
                                    color = MaterialTheme.colorScheme.error
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDeleteClick()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RecurringReminderCard(
    execution: RecurringExecutionEntity,
    currency: CurrencyOption,
    labels: RecurringLocalizedLabels,
    isHighlighted: Boolean,
    onConfirmClick: () -> Unit,
    onSkipClick: () -> Unit,
    onSnoozeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    val isOverdue = execution.status == RecurringExecutionStatus.OVERDUE
    val amountColor = if (execution.typeSnapshot == TransactionType.INCOME) themeColors.income else themeColors.expense

    Surface(
        shape = appearance.cardShape,
        color = if (isOverdue || isHighlighted) {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        },
        border = BorderStroke(
            width = if (isHighlighted) 1.75.dp else 1.dp,
            color = if (isOverdue) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("recurring_reminder_${execution.id}")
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
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = execution.titleSnapshot,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${execution.categoryNameSnapshot} • ${execution.walletNameSnapshot}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${DateTimeFormatter.formatDate(execution.scheduledDateMillis)} • ${labels.executionStatusLabel(execution.status)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (execution.snoozedUntilMillis != null && execution.status == RecurringExecutionStatus.SNOOZED) {
                        Text(
                            text = "Snoozed until ${DateTimeFormatter.formatDate(execution.snoozedUntilMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = CurrencyFormatter.formatRupees(execution.amountRupeesSnapshot, currency),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = amountColor
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onConfirmClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(48.dp)
                        .testTag("confirm_reminder_${execution.id}")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(labels.confirmLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                OutlinedButton(
                    onClick = onSnoozeClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("snooze_reminder_${execution.id}")
                ) {
                    Icon(Icons.Rounded.Snooze, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(labels.snoozeLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                IconButton(
                    onClick = onSkipClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("skip_reminder_${execution.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = labels.skipLabel,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun UpcomingRecurringRow(
    item: UpcomingRecurringItem,
    currency: CurrencyOption,
    labels: RecurringLocalizedLabels,
    modifier: Modifier = Modifier
) {
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    val amountColor = if (item.type == TransactionType.INCOME) themeColors.income else themeColors.expense
    Surface(
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(appearance.cardPadding),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${DateTimeFormatter.formatDate(item.dueDateMillis)} • ${item.walletName} • ${labels.recordingMethodLabel(item.recordingMethod)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = CurrencyFormatter.formatRupees(item.amountRupees, currency),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = amountColor
            )
        }
    }
}

@Composable
fun RecurringExecutionHistoryCard(
    execution: RecurringExecutionEntity,
    currency: CurrencyOption,
    labels: RecurringLocalizedLabels,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    val amountColor = if (execution.typeSnapshot == TransactionType.INCOME) themeColors.income else themeColors.expense
    Surface(
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("execution_history_${execution.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(appearance.cardPadding),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = execution.titleSnapshot,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${DateTimeFormatter.formatDate(execution.scheduledDateMillis)} • ${execution.categoryNameSnapshot} • ${execution.walletNameSnapshot}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = CurrencyFormatter.formatRupees(execution.amountRupeesSnapshot, currency),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = amountColor
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BadgeChip(
                        text = labels.executionStatusLabel(execution.status),
                        containerColor = when (execution.status) {
                            RecurringExecutionStatus.AUTO_RECORDED,
                            RecurringExecutionStatus.CONFIRMED_RECORDED -> MaterialTheme.colorScheme.primaryContainer
                            RecurringExecutionStatus.OVERDUE,
                            RecurringExecutionStatus.FAILED -> MaterialTheme.colorScheme.errorContainer
                            else -> MaterialTheme.colorScheme.secondaryContainer
                        },
                        contentColor = when (execution.status) {
                            RecurringExecutionStatus.AUTO_RECORDED,
                            RecurringExecutionStatus.CONFIRMED_RECORDED -> MaterialTheme.colorScheme.onPrimaryContainer
                            RecurringExecutionStatus.OVERDUE,
                            RecurringExecutionStatus.FAILED -> MaterialTheme.colorScheme.onErrorContainer
                            else -> MaterialTheme.colorScheme.onSecondaryContainer
                        }
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (execution.notificationStatus == NotificationDeliveryStatus.POSTED) {
                                Icons.Rounded.NotificationsActive
                            } else {
                                Icons.Rounded.NotificationsOff
                            },
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = labels.notificationStatusLabel(execution.notificationStatus),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (execution.status == RecurringExecutionStatus.FAILED) {
                    TextButton(
                        onClick = onRetryClick,
                        modifier = Modifier.testTag("retry_execution_${execution.id}")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(labels.retryLabel)
                    }
                }
            }

            if (!execution.failureReason.isNullOrBlank()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = execution.failureReason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun BadgeChip(
    text: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun RecurringSnoozeDialog(
    labels: RecurringLocalizedLabels,
    onSnoozeSelected: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val options = listOf(15L to "15 minutes", 60L to "1 hour", 240L to "4 hours", 1440L to "Tomorrow (24h)")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(labels.snoozeDialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { (minutes, label) ->
                    OutlinedButton(
                        onClick = { onSnoozeSelected(minutes) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("snooze_option_$minutes")
                    ) {
                        Text(label)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(labels.cancelLabel)
            }
        }
    )
}

@Composable
fun RecurringDeleteConfirmDialog(
    scheduleTitle: String,
    labels: RecurringLocalizedLabels,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(labels.deleteWarningTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(scheduleTitle, fontWeight = FontWeight.SemiBold)
                Text(labels.deleteWarningBody, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.testTag("confirm_delete_recurring_button")
            ) {
                Text(labels.deleteLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(labels.cancelLabel)
            }
        }
    )
}

@Composable
fun RecurringScheduleDetailDialog(
    overview: RecurringScheduleOverview,
    currency: CurrencyOption,
    labels: RecurringLocalizedLabels,
    onEditClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val schedule = overview.schedule
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(schedule.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${CurrencyFormatter.formatRupees(schedule.amountRupees, currency)} • ${overview.categoryName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (!overview.incomeSourceName.isNullOrBlank()) {
                    Text(
                        text = "Income Source: ${overview.incomeSourceName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalHisabKitabColors.current.income
                    )
                }
                Text("${labels.walletLabel}: ${overview.walletName}", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "${labels.frequencyLabel}: ${formatScheduleFrequencySummary(schedule, labels)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "${labels.recordingMethodLabel}: ${labels.recordingMethodLabel(schedule.recordingMethod)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "${labels.reminderTimeLabel}: ${RecurringStrings.formatTime(schedule.reminderHour, schedule.reminderMinute)}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "${labels.startDateLabel}: ${DateTimeFormatter.formatDate(schedule.startDateMillis)}",
                    style = MaterialTheme.typography.bodySmall
                )
                if (schedule.endDateMillis != null) {
                    Text(
                        "${labels.endDateOptionalLabel}: ${DateTimeFormatter.formatDate(schedule.endDateMillis)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (overview.upcomingDatesMillis.isNotEmpty()) {
                    Text(
                        text = labels.upcomingOccurrencesTitle,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    overview.upcomingDatesMillis.forEach { dateMillis ->
                        Text(
                            text = "• ${DateTimeFormatter.formatDate(dateMillis)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onEditClick) {
                Text(labels.editLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(labels.cancelLabel)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringReminderTimeDialog(
    initialHour: Int,
    initialMinute: Int,
    onConfirm: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val state = rememberTimePickerState(
        initialHour = initialHour.coerceIn(0, 23),
        initialMinute = initialMinute.coerceIn(0, 59),
        is24Hour = false
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Reminder Time") },
        text = { TimePicker(state = state) },
        confirmButton = {
            Button(onClick = { onConfirm(state.hour, state.minute) }) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

fun formatScheduleFrequencySummary(
    schedule: com.hisabkitab.app.models.RecurringTransactionEntity,
    labels: RecurringLocalizedLabels
): String = when (schedule.frequency) {
    RecurringFrequency.DAILY -> labels.frequencyLabel(RecurringFrequency.DAILY)
    RecurringFrequency.WEEKLY -> {
        val days = RecurringScheduleCalculator.parseWeekdaysCsv(schedule.weekdaysCsv)
            .sorted()
            .joinToString(", ") { labels.weekdayShortLabel(it) }
        if (days.isNotEmpty()) "${labels.frequencyLabel(RecurringFrequency.WEEKLY)} ($days)"
        else labels.frequencyLabel(RecurringFrequency.WEEKLY)
    }
    RecurringFrequency.MONTHLY -> "${labels.frequencyLabel(RecurringFrequency.MONTHLY)} • Day ${schedule.dayOfMonth}"
    RecurringFrequency.YEARLY -> "${labels.frequencyLabel(RecurringFrequency.YEARLY)} • ${schedule.dayOfMonth}/${schedule.monthOfYear}"
    RecurringFrequency.CUSTOM -> "${labels.customIntervalLabel} ${schedule.customInterval} ${labels.customUnitLabel(schedule.customUnit)}"
}
