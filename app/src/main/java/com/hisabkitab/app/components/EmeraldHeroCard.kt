package com.hisabkitab.app.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.FoundationOverview
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.DashboardStrings

@Composable
fun EmeraldHeroCard(
    currency: CurrencyOption,
    overview: FoundationOverview,
    modifier: Modifier = Modifier,
    language: ReportLanguage = ReportLanguage.ENGLISH
) {
    val scheme = MaterialTheme.colorScheme
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    val labels = DashboardStrings.forLanguage(language)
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
    val heroAccent = if (isDarkSurface) scheme.primary else lerp(scheme.secondaryContainer, Color.White, 0.35f)
    val heroBorder = if (isDarkSurface) scheme.primary.copy(alpha = 0.45f) else scheme.secondary.copy(alpha = 0.40f)
    val chipContainer = if (isDarkSurface) scheme.surface.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.14f)
    val positiveText = if (isDarkSurface) themeColors.income else Color(0xFFA7F3D0)
    val negativeText = if (isDarkSurface) themeColors.expense else Color(0xFFFCA5A5)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = appearance.cardShape,
        border = BorderStroke(1.dp, heroBorder),
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .background(gradientBrush)
                .padding(appearance.cardPadding + 4.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = labels.ledgerFoundationLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = heroForeground.copy(alpha = 0.88f)
                    )

                    Surface(
                        color = chipContainer,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(0.75.dp, heroBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = labels.onDeviceOnlyLabel,
                                tint = heroAccent,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = labels.onDeviceOnlyLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = heroForeground
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = labels.cardTitle(com.hisabkitab.app.models.DashboardCardType.TOTAL_NET_BALANCE),
                        style = MaterialTheme.typography.labelMedium,
                        color = heroForeground.copy(alpha = 0.78f)
                    )
                    Text(
                        text = CurrencyFormatter.formatMinorUnits(
                            overview.totalNetBalanceMinor,
                            currency
                        ),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = heroForeground
                    )
                    val availableFormatted = CurrencyFormatter.formatRupees(
                        overview.availableBalanceRupees,
                        currency
                    )
                    val savingsFormatted = CurrencyFormatter.formatRupees(
                        overview.savingsBalanceRupees,
                        currency
                    )
                    val pocketMoneyFormatted = CurrencyFormatter.formatRupees(
                        overview.pocketMoneyBalanceRupees,
                        currency
                    )
                    Text(
                        text = "${labels.availableShortLabel}: $availableFormatted • ${labels.savingsShortLabel}: $savingsFormatted • ${labels.pocketMoneyShortLabel}: $pocketMoneyFormatted",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = heroAccent
                    )
                    val balanceSubtitle = when (overview.walletCount) {
                        0 -> "${currency.displayName} (${currency.code})"
                        else -> "${currency.displayName} (${currency.code}) • ${overview.walletCount} ${labels.walletsLabel} (${overview.activeWalletCount} ${labels.activeLabel})"
                    }
                    Text(
                        text = balanceSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = heroForeground.copy(alpha = 0.78f)
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroFlowStatCard(
                        label = labels.totalIncomeLabel,
                        value = CurrencyFormatter.formatRupees(
                            overview.totalIncomeRupees,
                            currency
                        ),
                        icon = Icons.AutoMirrored.Rounded.TrendingUp,
                        labelColor = heroForeground.copy(alpha = 0.8f),
                        accentColor = positiveText,
                        containerColor = chipContainer,
                        shape = appearance.innerShape,
                        modifier = Modifier.weight(1f)
                    )
                    HeroFlowStatCard(
                        label = labels.totalExpensesLabel,
                        value = CurrencyFormatter.formatRupees(
                            overview.totalExpenseRupees,
                            currency
                        ),
                        icon = Icons.AutoMirrored.Rounded.TrendingDown,
                        labelColor = heroForeground.copy(alpha = 0.8f),
                        accentColor = negativeText,
                        containerColor = chipContainer,
                        shape = appearance.innerShape,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FoundationStatChip(
                        label = labels.transactionsLabel,
                        count = overview.transactionCount,
                        foregroundColor = heroForeground,
                        containerColor = chipContainer,
                        modifier = Modifier.weight(1f)
                    )
                    FoundationStatChip(
                        label = labels.walletsLabel,
                        count = overview.walletCount,
                        foregroundColor = heroForeground,
                        containerColor = chipContainer,
                        modifier = Modifier.weight(1f)
                    )
                    FoundationStatChip(
                        label = labels.activeLabel,
                        count = overview.activeWalletCount,
                        foregroundColor = heroForeground,
                        containerColor = chipContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroFlowStatCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    labelColor: Color,
    accentColor: Color,
    containerColor: Color,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(shape)
            .background(containerColor)
            .padding(vertical = 10.dp, horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = labelColor
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = accentColor
        )
    }
}

@Composable
private fun FoundationStatChip(
    label: String,
    count: Int,
    foregroundColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .padding(vertical = 8.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = foregroundColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = foregroundColor.copy(alpha = 0.78f)
        )
    }
}

@Composable
fun OfflineShieldBadge(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = CircleShape
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
