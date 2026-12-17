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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.PocketMoneyActivityEntity
import com.hisabkitab.app.models.PocketMoneyActivityType
import com.hisabkitab.app.models.PocketMoneySubWalletEntity
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.PocketMoneyLocalizedLabels
import com.hisabkitab.app.utilities.PocketMoneyStrings
import com.hisabkitab.app.utilities.PocketMoneySubWalletSpendingSummary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PocketMoneySubWalletCard(
    subWallet: PocketMoneySubWalletEntity,
    summary: PocketMoneySubWalletSpendingSummary?,
    currency: CurrencyOption,
    labels: PocketMoneyLocalizedLabels,
    onQuickSpendClick: () -> Unit,
    onEditClick: () -> Unit,
    onToggleActive: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = subWallet.color.toAccentColor()
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    val lang = labels.language
    val displayName = labels.subWalletDisplayName(subWallet.name, subWallet.defaultKey)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pocket_money_sub_wallet_card_${subWallet.id}"),
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            1.dp,
            if (subWallet.isActive) accent.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outlineVariant
        )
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
                        shape = RoundedCornerShape(14.dp),
                        color = accent.copy(alpha = 0.14f)
                    ) {
                        Box(
                            modifier = Modifier.padding(10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = subWallet.icon.toImageVector(),
                                contentDescription = displayName,
                                tint = accent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            SmallBadgePill(
                                text = if (subWallet.isDefault) labels.defaultBadge else labels.customBadge,
                                color = accent
                            )
                            SmallBadgePill(
                                text = if (subWallet.isActive) labels.activeLabel else labels.inactiveLabel,
                                color = if (subWallet.isActive) themeColors.income else themeColors.warning
                            )
                        }
                    }
                }
                Text(
                    text = PocketMoneyStrings.formatRupees(subWallet.balanceRupees, currency, lang),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }

            if (summary != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${labels.monthlyAllocated}: ${PocketMoneyStrings.formatRupees(summary.allocatedRupees, currency, lang)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${labels.totalSpent}: ${PocketMoneyStrings.formatRupees(summary.spentRupees, currency, lang)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = themeColors.expense
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onQuickSpendClick,
                    enabled = subWallet.isActive && subWallet.balanceRupees > 0L,
                    modifier = Modifier.testTag("sub_wallet_spend_${subWallet.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ShoppingCart,
                        contentDescription = labels.spendAction,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(labels.spendAction)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = subWallet.isActive,
                        onCheckedChange = { onToggleActive() },
                        modifier = Modifier.testTag("sub_wallet_active_switch_${subWallet.id}")
                    )
                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier.testTag("sub_wallet_edit_${subWallet.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = labels.editSubWalletLabel
                        )
                    }
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.testTag("sub_wallet_delete_${subWallet.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = labels.deleteSubWalletLabel,
                            tint = themeColors.expense
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallBadgePill(
    text: String,
    color: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.12f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun PocketMoneyActivityCard(
    activity: PocketMoneyActivityEntity,
    currency: CurrencyOption,
    labels: PocketMoneyLocalizedLabels,
    onEditClick: (() -> Unit)? = null,
    onDeleteClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val lang = labels.language
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    val (icon, accent, signedPrefix) = when (activity.activityType) {
        PocketMoneyActivityType.ALLOCATION,
        PocketMoneyActivityType.INCOME_ALLOCATION ->
            Triple(Icons.Rounded.Payments, themeColors.income, "+")
        PocketMoneyActivityType.SPENDING ->
            Triple(Icons.Rounded.ShoppingCart, themeColors.expense, "-")
        PocketMoneyActivityType.TRANSFER_MAIN_TO_SUB,
        PocketMoneyActivityType.TRANSFER_SUB_TO_SUB,
        PocketMoneyActivityType.TRANSFER_SUB_TO_MAIN ->
            Triple(Icons.Rounded.SwapHoriz, MaterialTheme.colorScheme.tertiary, "")
        PocketMoneyActivityType.RETURN_MAIN_TO_AVAILABLE,
        PocketMoneyActivityType.RETURN_SUB_TO_MAIN,
        PocketMoneyActivityType.RETURN_SUB_TO_AVAILABLE ->
            Triple(Icons.AutoMirrored.Rounded.CallMade, MaterialTheme.colorScheme.secondary, "")
        PocketMoneyActivityType.ALLOCATION_REVERSAL ->
            Triple(Icons.Rounded.Replay, themeColors.warning, "-")
    }

    val routeSummary = buildString {
        val from = activity.sourceWalletName ?: activity.subWalletName
        val to = activity.targetSubWalletName
        when (activity.activityType) {
            PocketMoneyActivityType.SPENDING -> {
                append(activity.subWalletName ?: labels.mainPocketMoney)
                activity.categoryName?.let { append(" • $it") }
            }
            PocketMoneyActivityType.ALLOCATION,
            PocketMoneyActivityType.INCOME_ALLOCATION -> {
                append("${activity.sourceWalletName ?: "-"} → ${to ?: labels.mainPocketMoney}")
            }
            else -> {
                if (!from.isNullOrBlank() && !to.isNullOrBlank()) {
                    append("$from → $to")
                } else if (!from.isNullOrBlank()) {
                    append(from)
                }
            }
        }
    }

    val canEdit = activity.activityType != PocketMoneyActivityType.ALLOCATION_REVERSAL &&
        activity.activityType != PocketMoneyActivityType.INCOME_ALLOCATION
    val canDelete = activity.activityType != PocketMoneyActivityType.ALLOCATION_REVERSAL

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pocket_money_activity_card_${activity.id}"),
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(appearance.cardPadding),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.14f)
            ) {
                Box(modifier = Modifier.padding(10.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = labels.activityTypeLabel(activity.activityType),
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = labels.activityTypeLabel(activity.activityType),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (routeSummary.isNotBlank()) {
                    Text(
                        text = routeSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                activity.description?.takeIf { it.isNotBlank() }?.let { desc ->
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = DateTimeFormatter.formatDate(activity.activityDateMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "$signedPrefix${PocketMoneyStrings.formatRupees(activity.amountRupees, currency, lang)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
                if (onEditClick != null || onDeleteClick != null) {
                    Row {
                        if (onEditClick != null && canEdit) {
                            IconButton(
                                onClick = onEditClick,
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("pm_activity_edit_${activity.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = labels.editButtonLabel,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        if (onDeleteClick != null && canDelete) {
                            IconButton(
                                onClick = onDeleteClick,
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("pm_activity_delete_${activity.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = labels.deleteButtonLabel,
                                    tint = themeColors.expense,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
