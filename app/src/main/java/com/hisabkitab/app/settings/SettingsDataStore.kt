package com.hisabkitab.app.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hisabkitab.app.models.CurrencyOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

interface SettingsPreferencesSource {
    val userPreferences: Flow<UserPreferences>
    suspend fun setOnboardingCompleted(completed: Boolean)
    suspend fun setThemePreference(themePreference: ThemePreference)
    suspend fun setCurrencyCode(currencyCode: String)
    suspend fun setBiometricLockEnabled(enabled: Boolean)
    suspend fun setFinancialYearStartMonth(month: Int)
    suspend fun setDateFormatPreference(dateFormat: DateFormatPreference) {}
    suspend fun setAppearanceMode(mode: AppearanceMode) {}
    suspend fun setTextSizePreference(textSize: TextSizePreference) {}
    suspend fun setInterfaceDensity(density: InterfaceDensityPreference) {}
    suspend fun setReducedAnimations(enabled: Boolean) {}
}

private val Context.hisabKitabDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "hisabkitab_preferences"
)

class SettingsDataStore(private val context: Context) : SettingsPreferencesSource {

    private object Keys {
        val HAS_COMPLETED_ONBOARDING = booleanPreferencesKey("has_completed_onboarding")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val BIOMETRIC_LOCK_ENABLED = booleanPreferencesKey("biometric_lock_enabled")
        val FINANCIAL_YEAR_START_MONTH = intPreferencesKey("financial_year_start_month")
        val DATE_FORMAT_PREFERENCE = stringPreferencesKey("date_format_preference")
        val APPEARANCE_MODE = stringPreferencesKey("appearance_mode")
        val TEXT_SIZE_PREFERENCE = stringPreferencesKey("text_size_preference")
        val INTERFACE_DENSITY = stringPreferencesKey("interface_density")
        val REDUCED_ANIMATIONS = booleanPreferencesKey("reduced_animations")
    }

    override val userPreferences: Flow<UserPreferences> = context.hisabKitabDataStore.data.map { prefs ->
        val themeName = prefs[Keys.THEME_PREFERENCE] ?: ThemePreference.SYSTEM.name
        val themePref = runCatching { ThemePreference.valueOf(themeName) }
            .getOrDefault(ThemePreference.SYSTEM)
        val fyMonth = (prefs[Keys.FINANCIAL_YEAR_START_MONTH] ?: 1).coerceIn(1, 12)
        val dateFormat = DateFormatPreference.fromName(prefs[Keys.DATE_FORMAT_PREFERENCE])
        val appearanceMode = AppearanceMode.fromName(prefs[Keys.APPEARANCE_MODE])
        val textSizePreference = TextSizePreference.fromName(prefs[Keys.TEXT_SIZE_PREFERENCE])
        val interfaceDensity = InterfaceDensityPreference.fromName(prefs[Keys.INTERFACE_DENSITY])

        UserPreferences(
            hasCompletedOnboarding = prefs[Keys.HAS_COMPLETED_ONBOARDING] ?: false,
            themePreference = themePref,
            currencyCode = prefs[Keys.CURRENCY_CODE] ?: CurrencyOption.PKR.code,
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK_ENABLED] ?: false,
            financialYearStartMonth = fyMonth,
            dateFormatPreference = dateFormat,
            appearanceMode = appearanceMode,
            textSizePreference = textSizePreference,
            interfaceDensity = interfaceDensity,
            reducedAnimations = prefs[Keys.REDUCED_ANIMATIONS] ?: false
        )
    }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        context.hisabKitabDataStore.edit { prefs ->
            prefs[Keys.HAS_COMPLETED_ONBOARDING] = completed
        }
    }

    override suspend fun setThemePreference(themePreference: ThemePreference) {
        context.hisabKitabDataStore.edit { prefs ->
            prefs[Keys.THEME_PREFERENCE] = themePreference.name
        }
    }

    override suspend fun setCurrencyCode(currencyCode: String) {
        context.hisabKitabDataStore.edit { prefs ->
            prefs[Keys.CURRENCY_CODE] = currencyCode
        }
    }

    override suspend fun setBiometricLockEnabled(enabled: Boolean) {
        context.hisabKitabDataStore.edit { prefs ->
            prefs[Keys.BIOMETRIC_LOCK_ENABLED] = enabled
        }
    }

    override suspend fun setFinancialYearStartMonth(month: Int) {
        context.hisabKitabDataStore.edit { prefs ->
            prefs[Keys.FINANCIAL_YEAR_START_MONTH] = month.coerceIn(1, 12)
        }
    }

    override suspend fun setDateFormatPreference(dateFormat: DateFormatPreference) {
        context.hisabKitabDataStore.edit { prefs ->
            prefs[Keys.DATE_FORMAT_PREFERENCE] = dateFormat.name
        }
    }

    override suspend fun setAppearanceMode(mode: AppearanceMode) {
        context.hisabKitabDataStore.edit { prefs ->
            prefs[Keys.APPEARANCE_MODE] = mode.name
        }
    }

    override suspend fun setTextSizePreference(textSize: TextSizePreference) {
        context.hisabKitabDataStore.edit { prefs ->
            prefs[Keys.TEXT_SIZE_PREFERENCE] = textSize.name
        }
    }

    override suspend fun setInterfaceDensity(density: InterfaceDensityPreference) {
        context.hisabKitabDataStore.edit { prefs ->
            prefs[Keys.INTERFACE_DENSITY] = density.name
        }
    }

    override suspend fun setReducedAnimations(enabled: Boolean) {
        context.hisabKitabDataStore.edit { prefs ->
            prefs[Keys.REDUCED_ANIMATIONS] = enabled
        }
    }
}
