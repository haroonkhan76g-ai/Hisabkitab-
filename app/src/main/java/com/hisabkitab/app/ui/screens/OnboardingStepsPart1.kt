package com.hisabkitab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.R
import com.hisabkitab.app.components.HisabKitabBrandHeader
import com.hisabkitab.app.components.OfflineShieldBadge
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.settings.DateFormatPreference
import com.hisabkitab.app.settings.ThemePreference
import com.hisabkitab.app.theme.DigitalBg
import com.hisabkitab.app.theme.DigitalIndigoBright
import com.hisabkitab.app.theme.DigitalOnDark
import com.hisabkitab.app.theme.DigitalSurface
import com.hisabkitab.app.theme.DigitalVioletBright
import com.hisabkitab.app.theme.EmeraldPrimary
import com.hisabkitab.app.theme.InkDark
import com.hisabkitab.app.theme.IvoryBackground
import com.hisabkitab.app.theme.IvoryPure
import com.hisabkitab.app.theme.LuxeBg
import com.hisabkitab.app.theme.LuxeGoldPrimary
import com.hisabkitab.app.theme.LuxeOnDark
import com.hisabkitab.app.theme.LuxePlatinumSecondary
import com.hisabkitab.app.theme.LuxeSurface
import com.hisabkitab.app.theme.MinimalBg
import com.hisabkitab.app.theme.MinimalInk
import com.hisabkitab.app.theme.MinimalPrimary
import com.hisabkitab.app.theme.MinimalSecondary
import com.hisabkitab.app.theme.MinimalSurface
import com.hisabkitab.app.theme.RoyalBg
import com.hisabkitab.app.theme.RoyalInk
import com.hisabkitab.app.theme.RoyalNavyPrimary
import com.hisabkitab.app.theme.RoyalSilverSecondary
import com.hisabkitab.app.theme.RoyalSurface
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.OnboardingLocalizedStrings
import com.hisabkitab.app.viewmodels.OnboardingUiState

@Composable
internal fun OnboardingStepHeader(
    title: String,
    subtitle: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun OnboardingWelcomeStep(
    strings: OnboardingLocalizedStrings
) {
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            HisabKitabBrandHeader(
                badgeSize = 40.dp,
                titleColor = MaterialTheme.colorScheme.primary
            )
            OfflineShieldBadge(label = strings.offlineBadgeLabel)
        }

        Image(
            painter = painterResource(id = R.drawable.img_welcome_hero_1796956699173),
            contentDescription = strings.welcomeHeadline,
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(22.dp)),
            contentScale = ContentScale.Crop
        )

        OnboardingStepHeader(
            title = strings.welcomeHeadline,
            subtitle = strings.welcomeSubtitle
        )

        val pillarIcons = mapOf(
            "income" to Icons.AutoMirrored.Rounded.TrendingUp,
            "expenses" to Icons.AutoMirrored.Rounded.TrendingDown,
            "savings" to Icons.Rounded.Savings,
            "budgets" to Icons.Rounded.PieChart,
            "wallets" to Icons.Rounded.AccountBalanceWallet,
            "pocket_money" to Icons.Rounded.Payments
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            strings.welcomePillars.forEach { pillar ->
                val icon: ImageVector = pillarIcons[pillar.key] ?: Icons.Rounded.AccountBalanceWallet
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = pillar.title,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = pillar.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = pillar.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OnboardingLanguageStep(
    selectedLanguage: ReportLanguage,
    strings: OnboardingLocalizedStrings,
    onLanguageSelected: (ReportLanguage) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        OnboardingStepHeader(
            title = strings.languageTitle,
            subtitle = strings.languageSubtitle
        )

        val options = listOf(
            Triple(ReportLanguage.ENGLISH, strings.englishTitle, strings.englishSubtitle) to "onboarding_lang_english",
            Triple(ReportLanguage.URDU, strings.urduTitle, strings.urduSubtitle) to "onboarding_lang_urdu"
        )

        options.forEach { (triple, tag) ->
            val (lang, title, sub) = triple
            val selected = selectedLanguage == lang
            Surface(
                onClick = { onLanguageSelected(lang) },
                shape = RoundedCornerShape(18.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLowest
                },
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(tag)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = title,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    RadioButton(selected = selected, onClick = null)
                }
            }
        }

        // Live preview card reflecting current RTL/LTR + localized sample copy
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_language_preview")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.languagePreviewHeading,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = strings.languageRtlBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = strings.languagePreviewSampleTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.languagePreviewSampleBody,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private data class ThemePreviewPalette(
    val background: Color,
    val surface: Color,
    val primary: Color,
    val secondary: Color,
    val onSurface: Color
)

private fun previewPaletteFor(theme: ThemePreference): ThemePreviewPalette = when (theme) {
    ThemePreference.EMERALD_FINANCE -> ThemePreviewPalette(
        background = IvoryBackground,
        surface = IvoryPure,
        primary = EmeraldPrimary,
        secondary = Color(0xFF9A7426),
        onSurface = InkDark
    )
    ThemePreference.ROYAL_BANKING -> ThemePreviewPalette(
        background = RoyalBg,
        surface = RoyalSurface,
        primary = RoyalNavyPrimary,
        secondary = RoyalSilverSecondary,
        onSurface = RoyalInk
    )
    ThemePreference.BLACK_LUXE -> ThemePreviewPalette(
        background = LuxeBg,
        surface = LuxeSurface,
        primary = LuxeGoldPrimary,
        secondary = LuxePlatinumSecondary,
        onSurface = LuxeOnDark
    )
    ThemePreference.MODERN_MINIMAL -> ThemePreviewPalette(
        background = MinimalBg,
        surface = MinimalSurface,
        primary = MinimalPrimary,
        secondary = MinimalSecondary,
        onSurface = MinimalInk
    )
    ThemePreference.DIGITAL_WEALTH -> ThemePreviewPalette(
        background = DigitalBg,
        surface = DigitalSurface,
        primary = DigitalIndigoBright,
        secondary = DigitalVioletBright,
        onSurface = DigitalOnDark
    )
    else -> ThemePreviewPalette(
        background = IvoryBackground,
        surface = IvoryPure,
        primary = EmeraldPrimary,
        secondary = Color(0xFF9A7426),
        onSurface = InkDark
    )
}

@Composable
fun OnboardingThemeStep(
    selectedTheme: ThemePreference,
    currency: CurrencyOption,
    strings: OnboardingLocalizedStrings,
    onThemeSelected: (ThemePreference) -> Unit
) {
    val themes = listOf(
        ThemePreference.EMERALD_FINANCE,
        ThemePreference.ROYAL_BANKING,
        ThemePreference.BLACK_LUXE,
        ThemePreference.MODERN_MINIMAL,
        ThemePreference.DIGITAL_WEALTH
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        OnboardingStepHeader(
            title = strings.themeTitle,
            subtitle = strings.themeSubtitle
        )

        themes.forEach { theme ->
            val selected = selectedTheme == theme
            val palette = previewPaletteFor(theme)
            Surface(
                onClick = { onThemeSelected(theme) },
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("onboarding_theme_${theme.name.lowercase()}")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.themeName(theme),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.themeDescription(theme),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = strings.themeName(theme),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Mini visual preview card in the theme's actual palette
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.background,
                        border = BorderStroke(1.dp, palette.primary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = strings.themePreviewBalanceLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.onSurface.copy(alpha = 0.75f)
                                )
                                Text(
                                    text = "${currency.symbol} 125,000",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.primary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(palette.primary)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(palette.secondary)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(palette.surface)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingCurrencyDateStep(
    selectedCurrency: CurrencyOption,
    selectedDateFormat: DateFormatPreference,
    strings: OnboardingLocalizedStrings,
    onCurrencySelected: (CurrencyOption) -> Unit,
    onDateFormatSelected: (DateFormatPreference) -> Unit
) {
    val sampleDateMillis = remember { System.currentTimeMillis() }

    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        OnboardingStepHeader(
            title = strings.currencyDateTitle,
            subtitle = strings.currencyDateSubtitle
        )

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.currencySectionTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = strings.currencyDefaultBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CurrencyOption.entries.forEach { option ->
                        FilterChip(
                            selected = selectedCurrency == option,
                            onClick = { onCurrencySelected(option) },
                            label = { Text("${option.code} (${option.symbol})") },
                            modifier = Modifier.testTag("onboarding_currency_${option.code.lowercase()}")
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = strings.dateFormatSectionTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                DateFormatPreference.entries.forEach { formatOption ->
                    val selected = selectedDateFormat == formatOption
                    Surface(
                        onClick = { onDateFormatSelected(formatOption) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("onboarding_date_format_${formatOption.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = formatOption.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${strings.dateFormatPreviewTitle}: ${
                                        DateTimeFormatter.formatDate(sampleDateMillis, formatOption.pattern)
                                    }",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            RadioButton(selected = selected, onClick = null)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingWalletStep(
    uiState: OnboardingUiState,
    strings: OnboardingLocalizedStrings,
    onWalletTypeSelected: (WalletType) -> Unit,
    onWalletNameChanged: (String) -> Unit,
    onWalletOpeningBalanceChanged: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        OnboardingStepHeader(
            title = strings.walletTitle,
            subtitle = strings.walletSubtitle
        )

        if (uiState.existingWallets.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.walletExistingNotice(uiState.existingWallets.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = strings.walletTypeLabel,
                style = MaterialTheme.typography.labelLarge
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WalletType.entries.forEach { walletType ->
                    FilterChip(
                        selected = uiState.draft.walletType == walletType,
                        onClick = { onWalletTypeSelected(walletType) },
                        label = { Text(strings.walletTypeLabel(walletType)) },
                        modifier = Modifier.testTag("onboarding_wallet_type_${walletType.name.lowercase()}")
                    )
                }
            }
        }

        OutlinedTextField(
            value = uiState.draft.walletName,
            onValueChange = onWalletNameChanged,
            label = { Text(strings.walletNameLabel) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_wallet_name_input")
        )

        OutlinedTextField(
            value = uiState.draft.walletOpeningBalanceRupees,
            onValueChange = onWalletOpeningBalanceChanged,
            label = { Text(strings.walletOpeningBalanceLabel) },
            placeholder = { Text(strings.walletOpeningBalanceHint) },
            prefix = { Text("${uiState.currency.symbol} ") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_wallet_opening_input")
        )

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_wallet_not_income_notice")
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = strings.walletNotIncomeNoticeTitle,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.walletNotIncomeNoticeTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = strings.walletNotIncomeNoticeBody,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
