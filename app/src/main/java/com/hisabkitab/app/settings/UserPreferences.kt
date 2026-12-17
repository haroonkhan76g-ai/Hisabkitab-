package com.hisabkitab.app.settings

import com.hisabkitab.app.models.CurrencyOption

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK,
    EMERALD_FINANCE,
    ROYAL_BANKING,
    BLACK_LUXE,
    MODERN_MINIMAL,
    DIGITAL_WEALTH
}

enum class AppearanceMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromName(raw: String?): AppearanceMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

enum class TextSizePreference(
    val scaleFactor: Float,
    val label: String
) {
    SMALL(0.90f, "Small"),
    DEFAULT(1.00f, "Default"),
    LARGE(1.12f, "Large"),
    EXTRA_LARGE(1.24f, "Extra Large");

    companion object {
        fun fromName(raw: String?): TextSizePreference =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DEFAULT
    }
}

enum class InterfaceDensityPreference(
    val spacingScale: Float,
    val cardPaddingDp: Int,
    val sectionSpacingDp: Int,
    val screenPaddingDp: Int,
    val cornerRadiusDp: Int,
    val label: String
) {
    COMPACT(0.82f, 12, 12, 16, 14, "Compact"),
    COMFORTABLE(1.00f, 16, 16, 20, 20, "Comfortable"),
    SPACIOUS(1.18f, 20, 22, 24, 24, "Spacious");

    companion object {
        fun fromName(raw: String?): InterfaceDensityPreference =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: COMFORTABLE
    }
}

enum class DateFormatPreference(
    val pattern: String,
    val label: String,
    val samplePreview: String
) {
    DD_MM_YYYY("dd/MM/yyyy", "DD/MM/YYYY", "15/12/2026"),
    DD_MMM_YYYY("dd MMM yyyy", "DD MMM YYYY", "15 Dec 2026");

    companion object {
        fun fromName(raw: String?): DateFormatPreference =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DD_MMM_YYYY
    }
}

data class UserPreferences(
    val hasCompletedOnboarding: Boolean = false,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val currencyCode: String = CurrencyOption.PKR.code,
    val biometricLockEnabled: Boolean = false,
    val financialYearStartMonth: Int = 1,
    val dateFormatPreference: DateFormatPreference = DateFormatPreference.DD_MMM_YYYY,
    val appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
    val textSizePreference: TextSizePreference = TextSizePreference.DEFAULT,
    val interfaceDensity: InterfaceDensityPreference = InterfaceDensityPreference.COMFORTABLE,
    val reducedAnimations: Boolean = false
)
