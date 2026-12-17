package com.hisabkitab.app.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.settings.AppearanceMode
import com.hisabkitab.app.settings.InterfaceDensityPreference
import com.hisabkitab.app.settings.TextSizePreference
import com.hisabkitab.app.settings.ThemePreference

private val EmeraldLightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = IvoryBackground,
    primaryContainer = EmeraldMintContainer,
    onPrimaryContainer = EmeraldDarkContainer,
    secondary = ChampagneGold,
    onSecondary = IvoryPure,
    secondaryContainer = ChampagneContainer,
    onSecondaryContainer = ChampagneDarkContainer,
    tertiary = TealSlate,
    onTertiary = IvoryPure,
    tertiaryContainer = TealContainer,
    onTertiaryContainer = EmeraldDarkContainer,
    background = IvoryBackground,
    onBackground = InkDark,
    surface = IvoryBackground,
    onSurface = InkDark,
    surfaceVariant = IvorySurfaceHigh,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = IvoryPure,
    surfaceContainerLow = IvorySurfaceLow,
    surfaceContainer = IvorySurface,
    surfaceContainerHigh = IvorySurfaceHigh,
    surfaceContainerHighest = IvorySurfaceHighest,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = ErrorLight,
    onError = IvoryPure,
    errorContainer = ExpenseContainerLight,
    onErrorContainer = ExpenseCrimson
)

private val EmeraldDarkColorScheme = darkColorScheme(
    primary = EmeraldBright,
    onPrimary = EmeraldDarkContainer,
    primaryContainer = EmeraldDeep,
    onPrimaryContainer = EmeraldMintContainer,
    secondary = ChampagneGoldBright,
    onSecondary = ChampagneDarkContainer,
    secondaryContainer = ChampagneDarkContainer,
    onSecondaryContainer = ChampagneContainer,
    tertiary = TealMintBright,
    onTertiary = EmeraldDarkContainer,
    tertiaryContainer = TealDarkContainer,
    onTertiaryContainer = TealContainer,
    background = ObsidianEmeraldBg,
    onBackground = IvoryOnDark,
    surface = ObsidianEmeraldBg,
    onSurface = IvoryOnDark,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = IvoryMutedOnDark,
    surfaceContainerLowest = ObsidianSurfaceLowest,
    surfaceContainerLow = ObsidianSurfaceLow,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = ErrorDark,
    onError = InkDark,
    errorContainer = ExpenseContainerDark,
    onErrorContainer = ErrorDark
)

private val RoyalBankingLightColorScheme = lightColorScheme(
    primary = RoyalNavyPrimary,
    onPrimary = IvoryPure,
    primaryContainer = RoyalNavyContainer,
    onPrimaryContainer = RoyalNavyDeep,
    secondary = RoyalSilverSecondary,
    onSecondary = IvoryPure,
    secondaryContainer = RoyalSilverContainer,
    onSecondaryContainer = RoyalInk,
    tertiary = RoyalSteelTertiary,
    onTertiary = IvoryPure,
    tertiaryContainer = RoyalSteelContainer,
    onTertiaryContainer = RoyalNavyDeep,
    background = RoyalBg,
    onBackground = RoyalInk,
    surface = RoyalBg,
    onSurface = RoyalInk,
    surfaceVariant = RoyalSurfaceHigh,
    onSurfaceVariant = RoyalInkMuted,
    surfaceContainerLowest = IvoryPure,
    surfaceContainerLow = RoyalSurfaceLow,
    surfaceContainer = RoyalSurface,
    surfaceContainerHigh = RoyalSurfaceHigh,
    surfaceContainerHighest = RoyalSurfaceHighest,
    outline = RoyalOutline,
    outlineVariant = RoyalOutlineVariant,
    error = ErrorLight,
    onError = IvoryPure,
    errorContainer = ExpenseContainerLight,
    onErrorContainer = ExpenseCrimson
)

private val RoyalBankingDarkColorScheme = darkColorScheme(
    primary = RoyalNavyBright,
    onPrimary = RoyalNavyDeep,
    primaryContainer = RoyalNavyDarkContainer,
    onPrimaryContainer = RoyalNavyContainer,
    secondary = RoyalSilverBright,
    onSecondary = RoyalDarkBg,
    secondaryContainer = RoyalSilverDarkContainer,
    onSecondaryContainer = RoyalOnDark,
    tertiary = RoyalSteelBright,
    onTertiary = RoyalDarkBg,
    tertiaryContainer = RoyalSteelDarkContainer,
    onTertiaryContainer = RoyalSteelContainer,
    background = RoyalDarkBg,
    onBackground = RoyalOnDark,
    surface = RoyalDarkBg,
    onSurface = RoyalOnDark,
    surfaceVariant = RoyalDarkSurfaceHigh,
    onSurfaceVariant = RoyalMutedOnDark,
    surfaceContainerLowest = RoyalDarkSurfaceLowest,
    surfaceContainerLow = RoyalDarkSurfaceLow,
    surfaceContainer = RoyalDarkSurface,
    surfaceContainerHigh = RoyalDarkSurfaceHigh,
    surfaceContainerHighest = RoyalDarkSurfaceHighest,
    outline = RoyalDarkOutline,
    outlineVariant = RoyalDarkOutlineVariant,
    error = ErrorDark,
    onError = RoyalDarkBg,
    errorContainer = ExpenseContainerDark,
    onErrorContainer = ErrorDark
)

private val BlackLuxeColorScheme = darkColorScheme(
    primary = LuxeGoldPrimary,
    onPrimary = LuxeBg,
    primaryContainer = LuxeGoldContainer,
    onPrimaryContainer = LuxeGoldText,
    secondary = LuxePlatinumSecondary,
    onSecondary = LuxeBg,
    secondaryContainer = LuxePlatinumContainer,
    onSecondaryContainer = LuxeOnDark,
    tertiary = LuxeBronzeTertiary,
    onTertiary = LuxeBg,
    tertiaryContainer = LuxeBronzeContainer,
    onTertiaryContainer = LuxeGoldText,
    background = LuxeBg,
    onBackground = LuxeOnDark,
    surface = LuxeBg,
    onSurface = LuxeOnDark,
    surfaceVariant = LuxeSurfaceHigh,
    onSurfaceVariant = LuxeMutedOnDark,
    surfaceContainerLowest = LuxeSurfaceLowest,
    surfaceContainerLow = LuxeSurfaceLow,
    surfaceContainer = LuxeSurface,
    surfaceContainerHigh = LuxeSurfaceHigh,
    surfaceContainerHighest = LuxeSurfaceHighest,
    outline = LuxeOutline,
    outlineVariant = LuxeOutlineVariant,
    error = ErrorDark,
    onError = LuxeBg,
    errorContainer = ExpenseContainerDark,
    onErrorContainer = ErrorDark
)

private val ModernMinimalLightColorScheme = lightColorScheme(
    primary = MinimalPrimary,
    onPrimary = MinimalPure,
    primaryContainer = MinimalPrimaryContainer,
    onPrimaryContainer = MinimalInk,
    secondary = MinimalSecondary,
    onSecondary = MinimalPure,
    secondaryContainer = MinimalSecondaryContainer,
    onSecondaryContainer = MinimalInk,
    tertiary = MinimalTertiary,
    onTertiary = MinimalPure,
    tertiaryContainer = MinimalTertiaryContainer,
    onTertiaryContainer = MinimalInk,
    background = MinimalBg,
    onBackground = MinimalInk,
    surface = MinimalBg,
    onSurface = MinimalInk,
    surfaceVariant = MinimalSurfaceHigh,
    onSurfaceVariant = MinimalInkMuted,
    surfaceContainerLowest = MinimalPure,
    surfaceContainerLow = MinimalSurfaceLow,
    surfaceContainer = MinimalSurface,
    surfaceContainerHigh = MinimalSurfaceHigh,
    surfaceContainerHighest = MinimalSurfaceHighest,
    outline = MinimalOutline,
    outlineVariant = MinimalOutlineVariant,
    error = ErrorLight,
    onError = MinimalPure,
    errorContainer = ExpenseContainerLight,
    onErrorContainer = ExpenseCrimson
)

private val ModernMinimalDarkColorScheme = darkColorScheme(
    primary = MinimalPrimaryBright,
    onPrimary = MinimalDarkSurfaceLowest,
    primaryContainer = MinimalDarkPrimaryContainer,
    onPrimaryContainer = MinimalPrimaryContainer,
    secondary = MinimalSecondaryBright,
    onSecondary = MinimalDarkSurfaceLowest,
    secondaryContainer = MinimalDarkSecondaryContainer,
    onSecondaryContainer = MinimalOnDark,
    tertiary = MinimalTertiaryBright,
    onTertiary = MinimalDarkSurfaceLowest,
    tertiaryContainer = MinimalDarkTertiaryContainer,
    onTertiaryContainer = MinimalTertiaryContainer,
    background = MinimalDarkBg,
    onBackground = MinimalOnDark,
    surface = MinimalDarkBg,
    onSurface = MinimalOnDark,
    surfaceVariant = MinimalDarkSurfaceHigh,
    onSurfaceVariant = MinimalMutedOnDark,
    surfaceContainerLowest = MinimalDarkSurfaceLowest,
    surfaceContainerLow = MinimalDarkSurfaceLow,
    surfaceContainer = MinimalDarkSurface,
    surfaceContainerHigh = MinimalDarkSurfaceHigh,
    surfaceContainerHighest = MinimalDarkSurfaceHighest,
    outline = MinimalDarkOutline,
    outlineVariant = MinimalDarkOutlineVariant,
    error = ErrorDark,
    onError = MinimalDarkBg,
    errorContainer = ExpenseContainerDark,
    onErrorContainer = ErrorDark
)

private val DigitalWealthLightColorScheme = lightColorScheme(
    primary = DigitalIndigoPrimary,
    onPrimary = DigitalLightPure,
    primaryContainer = DigitalIndigoLightContainer,
    onPrimaryContainer = DigitalInk,
    secondary = DigitalVioletSecondary,
    onSecondary = DigitalLightPure,
    secondaryContainer = DigitalVioletLightContainer,
    onSecondaryContainer = DigitalInk,
    tertiary = DigitalLightTertiary,
    onTertiary = DigitalLightPure,
    tertiaryContainer = DigitalLightTertiaryContainer,
    onTertiaryContainer = DigitalInk,
    background = DigitalLightBg,
    onBackground = DigitalInk,
    surface = DigitalLightBg,
    onSurface = DigitalInk,
    surfaceVariant = DigitalLightSurfaceHigh,
    onSurfaceVariant = DigitalInkMuted,
    surfaceContainerLowest = DigitalLightPure,
    surfaceContainerLow = DigitalLightSurfaceLow,
    surfaceContainer = DigitalLightSurface,
    surfaceContainerHigh = DigitalLightSurfaceHigh,
    surfaceContainerHighest = DigitalLightSurfaceHighest,
    outline = DigitalLightOutline,
    outlineVariant = DigitalLightOutlineVariant,
    error = ErrorLight,
    onError = DigitalLightPure,
    errorContainer = ExpenseContainerLight,
    onErrorContainer = ExpenseCrimson
)

private val DigitalWealthDarkColorScheme = darkColorScheme(
    primary = DigitalIndigoBright,
    onPrimary = DigitalIndigoDark,
    primaryContainer = DigitalIndigoContainer,
    onPrimaryContainer = DigitalIndigoLightContainer,
    secondary = DigitalVioletBright,
    onSecondary = DigitalCyanDark,
    secondaryContainer = DigitalVioletContainer,
    onSecondaryContainer = DigitalVioletLightContainer,
    tertiary = DigitalEmeraldTertiary,
    onTertiary = DigitalBg,
    tertiaryContainer = DigitalEmeraldContainer,
    onTertiaryContainer = EmeraldMintContainer,
    background = DigitalBg,
    onBackground = DigitalOnDark,
    surface = DigitalBg,
    onSurface = DigitalOnDark,
    surfaceVariant = DigitalSurfaceHigh,
    onSurfaceVariant = DigitalMutedOnDark,
    surfaceContainerLowest = DigitalSurfaceLowest,
    surfaceContainerLow = DigitalSurfaceLow,
    surfaceContainer = DigitalSurface,
    surfaceContainerHigh = DigitalSurfaceHigh,
    surfaceContainerHighest = DigitalSurfaceHighest,
    outline = DigitalOutline,
    outlineVariant = DigitalOutlineVariant,
    error = ErrorDark,
    onError = DigitalBg,
    errorContainer = ExpenseContainerDark,
    onErrorContainer = ErrorDark
)

@Immutable
data class HisabKitabExtendedColors(
    val income: Color,
    val incomeContainer: Color,
    val expense: Color,
    val expenseContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val chartPalette: List<Color>,
    val isDark: Boolean
)

@Immutable
data class HisabKitabAppearanceTokens(
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
    val isDarkTheme: Boolean = false,
    val textSize: TextSizePreference = TextSizePreference.DEFAULT,
    val density: InterfaceDensityPreference = InterfaceDensityPreference.COMFORTABLE,
    val reducedAnimations: Boolean = false,
    val screenPadding: Dp = 20.dp,
    val cardPadding: Dp = 16.dp,
    val listSpacing: Dp = 16.dp,
    val elementSpacing: Dp = 12.dp,
    val cardShape: RoundedCornerShape = RoundedCornerShape(20.dp),
    val innerShape: RoundedCornerShape = RoundedCornerShape(14.dp),
    val buttonShape: RoundedCornerShape = RoundedCornerShape(14.dp)
) {
    fun animationDurationMillis(defaultMillis: Int = 260): Int =
        if (reducedAnimations) 0 else defaultMillis

    fun <T> motionSpec(defaultMillis: Int = 260): FiniteAnimationSpec<T> =
        if (reducedAnimations) snap() else tween(durationMillis = defaultMillis)
}

object ThemeCapabilities {
    fun supportsLightMode(themePreference: ThemePreference): Boolean =
        themePreference != ThemePreference.BLACK_LUXE && themePreference != ThemePreference.DARK

    fun supportsDarkMode(themePreference: ThemePreference): Boolean =
        themePreference != ThemePreference.LIGHT

    fun resolveEffectiveDarkTheme(
        themePreference: ThemePreference,
        appearanceMode: AppearanceMode,
        systemDark: Boolean
    ): Boolean = when (themePreference) {
        ThemePreference.BLACK_LUXE -> true
        ThemePreference.DARK -> appearanceMode != AppearanceMode.LIGHT
        ThemePreference.LIGHT -> appearanceMode == AppearanceMode.DARK
        ThemePreference.SYSTEM,
        ThemePreference.EMERALD_FINANCE,
        ThemePreference.ROYAL_BANKING,
        ThemePreference.MODERN_MINIMAL,
        ThemePreference.DIGITAL_WEALTH -> when (appearanceMode) {
            AppearanceMode.SYSTEM -> systemDark
            AppearanceMode.LIGHT -> false
            AppearanceMode.DARK -> true
        }
    }

    fun resolveColorScheme(
        themePreference: ThemePreference,
        isDark: Boolean
    ): ColorScheme = when (themePreference) {
        ThemePreference.SYSTEM,
        ThemePreference.LIGHT,
        ThemePreference.DARK,
        ThemePreference.EMERALD_FINANCE -> if (isDark) EmeraldDarkColorScheme else EmeraldLightColorScheme
        ThemePreference.ROYAL_BANKING -> if (isDark) RoyalBankingDarkColorScheme else RoyalBankingLightColorScheme
        ThemePreference.BLACK_LUXE -> BlackLuxeColorScheme
        ThemePreference.MODERN_MINIMAL -> if (isDark) ModernMinimalDarkColorScheme else ModernMinimalLightColorScheme
        ThemePreference.DIGITAL_WEALTH -> if (isDark) DigitalWealthDarkColorScheme else DigitalWealthLightColorScheme
    }
}

private fun extendedColorsFor(colorScheme: ColorScheme, isDark: Boolean): HisabKitabExtendedColors {
    val income = if (isDark) IncomeGreenDark else IncomeGreen
    val expense = if (isDark) ExpenseCrimsonDark else ExpenseCrimson
    val warning = if (isDark) WarningAmberDark else WarningAmber
    return HisabKitabExtendedColors(
        income = income,
        incomeContainer = if (isDark) IncomeContainerDark else IncomeContainerLight,
        expense = expense,
        expenseContainer = if (isDark) ExpenseContainerDark else ExpenseContainerLight,
        warning = warning,
        warningContainer = if (isDark) WarningContainerDark else WarningContainerLight,
        chartPalette = listOf(
            colorScheme.primary,
            colorScheme.tertiary,
            colorScheme.secondary,
            expense,
            income,
            warning,
            colorScheme.onSurfaceVariant,
            colorScheme.primary.copy(alpha = 0.72f)
        ),
        isDark = isDark
    )
}

val LocalHisabKitabColors = staticCompositionLocalOf {
    extendedColorsFor(EmeraldLightColorScheme, isDark = false)
}

val LocalHisabKitabAppearance = staticCompositionLocalOf {
    HisabKitabAppearanceTokens()
}

object HisabKitabThemeTokens {
    val colors: HisabKitabExtendedColors
        @Composable get() = LocalHisabKitabColors.current

    val appearance: HisabKitabAppearanceTokens
        @Composable get() = LocalHisabKitabAppearance.current
}

@Composable
fun HisabKitabTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
    textSizePreference: TextSizePreference = TextSizePreference.DEFAULT,
    interfaceDensity: InterfaceDensityPreference = InterfaceDensityPreference.COMFORTABLE,
    reducedAnimations: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val effectiveDark = ThemeCapabilities.resolveEffectiveDarkTheme(
        themePreference = themePreference,
        appearanceMode = appearanceMode,
        systemDark = systemDark
    )
    val colorScheme = remember(themePreference, effectiveDark) {
        ThemeCapabilities.resolveColorScheme(themePreference, effectiveDark)
    }
    val extendedColors = remember(colorScheme, effectiveDark) {
        extendedColorsFor(colorScheme, effectiveDark)
    }
    val typography = remember(textSizePreference) {
        scaledTypography(textSizePreference)
    }
    val shapes = remember(interfaceDensity) {
        shapesForDensity(interfaceDensity)
    }
    val appearanceTokens = remember(
        themePreference,
        appearanceMode,
        effectiveDark,
        textSizePreference,
        interfaceDensity,
        reducedAnimations
    ) {
        HisabKitabAppearanceTokens(
            themePreference = themePreference,
            appearanceMode = appearanceMode,
            isDarkTheme = effectiveDark,
            textSize = textSizePreference,
            density = interfaceDensity,
            reducedAnimations = reducedAnimations,
            screenPadding = interfaceDensity.screenPaddingDp.dp,
            cardPadding = interfaceDensity.cardPaddingDp.dp,
            listSpacing = interfaceDensity.sectionSpacingDp.dp,
            elementSpacing = (interfaceDensity.cardPaddingDp - 4).coerceAtLeast(8).dp,
            cardShape = RoundedCornerShape(interfaceDensity.cornerRadiusDp.dp),
            innerShape = RoundedCornerShape((interfaceDensity.cornerRadiusDp - 6).coerceAtLeast(8).dp),
            buttonShape = RoundedCornerShape((interfaceDensity.cornerRadiusDp - 6).coerceAtLeast(10).dp)
        )
    }

    CompositionLocalProvider(
        LocalHisabKitabColors provides extendedColors,
        LocalHisabKitabAppearance provides appearanceTokens
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
