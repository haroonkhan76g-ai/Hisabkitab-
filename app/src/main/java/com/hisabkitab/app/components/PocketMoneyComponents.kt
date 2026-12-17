package com.hisabkitab.app.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.PocketMoneySubWalletIcon
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.PocketMoneyDashboardSummary
import com.hisabkitab.app.utilities.PocketMoneyLocalizedLabels
import com.hisabkitab.app.utilities.PocketMoneyStrings
import com.hisabkitab.app.utilities.PocketMoneySubWalletSpendingSummary

fun PocketMoneySubWalletIcon.toImageVector(): ImageVector = when (this) {
    PocketMoneySubWalletIcon.WALLET -> Icons.Rounded.AccountBalanceWallet
    PocketMoneySubWalletIcon.DAILY -> Icons.Rounded.Today
    PocketMoneySubWalletIcon.FOOD -> Icons.Rounded.Restaurant
    PocketMoneySubWalletIcon.SHOPPING -> Icons.Rounded.ShoppingBag
    PocketMoneySubWalletIcon.TRANSPORT -> Icons.Rounded.DirectionsCar
    PocketMoneySubWalletIcon.PERSONAL -> Icons.Rounded.Person
    PocketMoneySubWalletIcon.COFFEE -> Icons.Rounded.LocalCafe
    PocketMoneySubWalletIcon.BOOK -> Icons.AutoMirrored.Rounded.MenuBook
    PocketMoneySubWalletIcon.STAR -> Icons.Rounded.Star
}

@Composable
fun PocketMoneyHeroCard(
    summary: PocketMoneyDashboardSummary,
    currency: CurrencyOption,
    labels: PocketMoneyLocalizedLabels,
    modifier: Modifier = Modifier
) {
    val lang = labels.language
    val scheme = MaterialTheme.colorScheme
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    val isDarkSurface = themeColors.isDark || scheme.background.luminance() < 0.45f
    val gradientBrush = if (isDarkSurface) {
        Brush.linearGradient(
            colors = listOf(
                scheme.surfaceContainerHighest,
                scheme.primaryContainer,
                scheme.surfaceContainerHigh
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                lerp(scheme.primary, Color.Black, 0.25f),
                scheme.primary,
                lerp(scheme.primary, scheme.tertiary, 0.42f)
            )
        )
    }
    val heroForeground = if (isDarkSurface) scheme.onSurface else scheme.onPrimary
    val heroAccent = if (isDarkSurface) scheme.secondary else lerp(scheme.secondaryContainer, Color.White, 0.35f)
    val heroBorder = if (isDarkSurface) scheme.primary.copy(alpha = 0.45f) else scheme.secondary.copy(alpha = 0.35f)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pocket_money_hero_card"),
        shape = appearance.cardShape,
        border = BorderStroke(1.dp, heroBorder)
    ) {
        Column(
            modifier = Modifier
                .background(gradientBrush)
                .padding(appearance.cardPadding + 4.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = labels.totalPocketMoney,
                        style = MaterialTheme.typography.labelLarge,
                        color = heroForeground.copy(alpha = 0.85f)
                    )
                    Text(
                        text = PocketMoneyStrings.formatRupees(summary.totalPocketMoneyRupees, currency, lang),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = heroForeground
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = heroAccent.copy(alpha = 0.2f)
                ) {
                    Box(
                        modifier = Modifier.padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Payments,
                            contentDescription = labels.title,
                            tint = heroAccent,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = heroForeground.copy(alpha = 0.16f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HeroMetricColumn(
                    label = labels.mainPocketMoney,
                    value = PocketMoneyStrings.formatRupees(summary.mainBalanceRupees, currency, lang),
                    foreground = heroForeground,
                    modifier = Modifier.weight(1f)
                )
                HeroMetricColumn(
                    label = labels.allocatedToSubWallets,
                    value = PocketMoneyStrings.formatRupees(summary.totalAllocatedToSubWalletsRupees, currency, lang),
                    foreground = heroForeground,
                    modifier = Modifier.weight(1f)
                )
                HeroMetricColumn(
                    label = labels.totalSpent,
                    value = PocketMoneyStrings.formatRupees(summary.totalSpentRupees, currency, lang),
                    foreground = heroForeground,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HeroMetricColumn(
    label: String,
    value: String,
    foreground: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = foreground.copy(alpha = 0.78f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PocketMoneyMonthlySummaryCard(
    summary: PocketMoneyDashboardSummary,
    currency: CurrencyOption,
    labels: PocketMoneyLocalizedLabels,
    modifier: Modifier = Modifier
) {
    val lang = labels.language
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(appearance.cardPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = labels.monthlySummaryTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniStatTile(
                    label = labels.monthlyAllocated,
                    value = PocketMoneyStrings.formatRupees(summary.monthlyAllocatedRupees, currency, lang),
                    accent = themeColors.income,
                    modifier = Modifier.weight(1f)
                )
                MiniStatTile(
                    label = labels.monthlySpent,
                    value = PocketMoneyStrings.formatRupees(summary.monthlySpentRupees, currency, lang),
                    accent = themeColors.expense,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniStatTile(
                    label = labels.monthlyTransferred,
                    value = PocketMoneyStrings.formatRupees(summary.monthlyTransferredToSubWalletsRupees, currency, lang),
                    accent = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
                MiniStatTile(
                    label = labels.monthlyReturned,
                    value = PocketMoneyStrings.formatRupees(summary.monthlyReturnedRupees, currency, lang),
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MiniStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = LocalHisabKitabAppearance.current.innerShape,
        color = accent.copy(alpha = 0.08f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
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
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PocketMoneySpendingBreakdownCard(
    summaries: List<PocketMoneySubWalletSpendingSummary>,
    currency: CurrencyOption,
    labels: PocketMoneyLocalizedLabels,
    modifier: Modifier = Modifier
) {
    val lang = labels.language
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    val spendingEntries = summaries.filter { it.spentRupees > 0L }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(appearance.cardPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = labels.spendingBySubWalletTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            if (spendingEntries.isEmpty()) {
                Text(
                    text = labels.noSpendingYetLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                spendingEntries.forEach { entry ->
                    val displayName = labels.subWalletDisplayName(entry.name, entry.defaultKey)
                    val fraction = (entry.spendingSharePercent / 100f).coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${PocketMoneyStrings.formatRupees(entry.spentRupees, currency, lang)} (${entry.spendingSharePercent}%)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = themeColors.expense
                            )
                        }
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (entry.isMain) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
            }
        }
    }
}
