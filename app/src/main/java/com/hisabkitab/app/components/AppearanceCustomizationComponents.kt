package com.hisabkitab.app.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.settings.AppearanceMode
import com.hisabkitab.app.settings.InterfaceDensityPreference
import com.hisabkitab.app.settings.TextSizePreference
import com.hisabkitab.app.settings.ThemePreference
import com.hisabkitab.app.settings.UserPreferences
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.theme.ThemeCapabilities
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.SecurityLocalizedLabels

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AppearanceCustomizationPanel(
    preferences: UserPreferences,
    selectedCurrency: CurrencyOption,
    themeOptions: List<ThemePreference>,
    securityLabels: SecurityLocalizedLabels,
    onThemeSelected: (ThemePreference) -> Unit,
    onAppearanceModeSelected: (AppearanceMode) -> Unit,
    onTextSizeSelected: (TextSizePreference) -> Unit,
    onInterfaceDensitySelected: (InterfaceDensityPreference) -> Unit,
    onReducedAnimationsToggled: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val appearance = LocalHisabKitabAppearance.current
    val semanticColors = LocalHisabKitabColors.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(appearance.elementSpacing)
    ) {
        // 1. Live Interactive Preview Card
        Surface(
            shape = appearance.cardShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("appearance_live_preview_card")
        ) {
            Column(
                modifier = Modifier.padding(appearance.cardPadding),
                verticalArrangement = Arrangement.spacedBy(appearance.elementSpacing)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Live Appearance Preview",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${securityLabels.themeNameLabel(preferences.themePreference)} • ${
                                if (appearance.isDarkTheme) "Dark" else "Light"
                            } • ${preferences.interfaceDensity.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        PaletteSwatchDot(color = MaterialTheme.colorScheme.primary)
                        PaletteSwatchDot(color = MaterialTheme.colorScheme.secondary)
                        PaletteSwatchDot(color = MaterialTheme.colorScheme.tertiary)
                    }
                }

                // Sample Balance Card
                Surface(
                    shape = appearance.innerShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(appearance.cardPadding),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Available Ledger Balance",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = CurrencyFormatter.formatRupees(125_000L, selectedCurrency),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Active theme status",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Selected",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }

                        // Non-color-only financial indicators (icon + sign + color)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PreviewSemanticBadge(
                                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                                label = "+${CurrencyFormatter.formatRupees(42_000L, selectedCurrency)}",
                                foreground = semanticColors.income,
                                container = semanticColors.incomeContainer,
                                modifier = Modifier.weight(1f)
                            )
                            PreviewSemanticBadge(
                                icon = Icons.AutoMirrored.Rounded.TrendingDown,
                                label = "-${CurrencyFormatter.formatRupees(14_500L, selectedCurrency)}",
                                foreground = semanticColors.expense,
                                container = semanticColors.expenseContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Visual states preview: Warning & Error & Disabled clarity
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PreviewSemanticBadge(
                                icon = Icons.Rounded.WarningAmber,
                                label = "Alert 80%",
                                foreground = semanticColors.warning,
                                container = semanticColors.warningContainer,
                                modifier = Modifier.weight(1f)
                            )
                            PreviewSemanticBadge(
                                icon = Icons.Rounded.ErrorOutline,
                                label = "Over Limit",
                                foreground = MaterialTheme.colorScheme.onErrorContainer,
                                container = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 2. Theme Selection
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Color Theme",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                themeOptions.forEach { option ->
                    FilterChip(
                        selected = preferences.themePreference == option,
                        onClick = { onThemeSelected(option) },
                        label = { Text(securityLabels.themeNameLabel(option)) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("theme_chip_${option.name.lowercase()}")
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

        // 3. Appearance Mode (System / Light / Dark)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Appearance Mode",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppearanceMode.entries.forEach { mode ->
                    val icon = when (mode) {
                        AppearanceMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                        AppearanceMode.LIGHT -> Icons.Rounded.LightMode
                        AppearanceMode.DARK -> Icons.Rounded.DarkMode
                    }
                    FilterChip(
                        selected = preferences.appearanceMode == mode,
                        onClick = { onAppearanceModeSelected(mode) },
                        leadingIcon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(mode.label) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("appearance_mode_${mode.name.lowercase()}")
                    )
                }
            }

            if (!ThemeCapabilities.supportsLightMode(preferences.themePreference) &&
                preferences.appearanceMode == AppearanceMode.LIGHT
            ) {
                Surface(
                    shape = appearance.innerShape,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("appearance_mode_compatibility_note")
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${securityLabels.themeNameLabel(preferences.themePreference)} keeps its dark signature palette for optimal contrast.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

        // 4. Interface Text Size
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Interface Text Size",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Scales headings, balances, and body labels cleanly alongside device font settings.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TextSizePreference.entries.forEach { sizeOption ->
                    FilterChip(
                        selected = preferences.textSizePreference == sizeOption,
                        onClick = { onTextSizeSelected(sizeOption) },
                        label = { Text(sizeOption.label) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("text_size_chip_${sizeOption.name.lowercase()}")
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

        // 5. Interface Density
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Interface Density",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Adjust card padding, section spacing, and corner roundness across screens.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InterfaceDensityPreference.entries.forEach { densityOption ->
                    FilterChip(
                        selected = preferences.interfaceDensity == densityOption,
                        onClick = { onInterfaceDensitySelected(densityOption) },
                        label = { Text(densityOption.label) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("density_chip_${densityOption.name.lowercase()}")
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

        // 6. Reduced Animations Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Reduced Animations",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Minimize motion transitions during navigation, onboarding steps, and progress updates.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = preferences.reducedAnimations,
                onCheckedChange = onReducedAnimationsToggled,
                modifier = Modifier.testTag("reduced_animations_switch")
            )
        }
    }
}

@Composable
private fun PaletteSwatchDot(color: Color) {
    Box(
        modifier = Modifier
            .size(14.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun PreviewSemanticBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    foreground: Color,
    container: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = container,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = foreground,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = foreground,
                maxLines = 1
            )
        }
    }
}
