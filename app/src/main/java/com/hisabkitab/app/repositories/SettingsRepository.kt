package com.hisabkitab.app.repositories

import com.hisabkitab.app.settings.AppearanceMode
import com.hisabkitab.app.settings.DateFormatPreference
import com.hisabkitab.app.settings.InterfaceDensityPreference
import com.hisabkitab.app.settings.SettingsPreferencesSource
import com.hisabkitab.app.settings.TextSizePreference
import com.hisabkitab.app.settings.ThemePreference
import com.hisabkitab.app.settings.UserPreferences
import com.hisabkitab.app.utilities.DateTimeFormatter
import kotlinx.coroutines.flow.Flow

class SettingsRepository(private val preferencesSource: SettingsPreferencesSource) {
    val userPreferences: Flow<UserPreferences> = preferencesSource.userPreferences

    suspend fun setOnboardingCompleted(completed: Boolean) =
        preferencesSource.setOnboardingCompleted(completed)

    suspend fun setThemePreference(themePreference: ThemePreference) =
        preferencesSource.setThemePreference(themePreference)

    suspend fun setCurrencyCode(currencyCode: String) =
        preferencesSource.setCurrencyCode(currencyCode)

    suspend fun setBiometricLockEnabled(enabled: Boolean) =
        preferencesSource.setBiometricLockEnabled(enabled)

    suspend fun setFinancialYearStartMonth(month: Int) =
        preferencesSource.setFinancialYearStartMonth(month.coerceIn(1, 12))

    suspend fun setDateFormatPreference(dateFormat: DateFormatPreference) {
        DateTimeFormatter.setDateFormatPattern(dateFormat.pattern)
        preferencesSource.setDateFormatPreference(dateFormat)
    }

    suspend fun setAppearanceMode(mode: AppearanceMode) =
        preferencesSource.setAppearanceMode(mode)

    suspend fun setTextSizePreference(textSize: TextSizePreference) =
        preferencesSource.setTextSizePreference(textSize)

    suspend fun setInterfaceDensity(density: InterfaceDensityPreference) =
        preferencesSource.setInterfaceDensity(density)

    suspend fun setReducedAnimations(enabled: Boolean) =
        preferencesSource.setReducedAnimations(enabled)
}
