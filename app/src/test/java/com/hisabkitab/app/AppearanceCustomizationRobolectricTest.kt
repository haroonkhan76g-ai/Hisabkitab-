package com.hisabkitab.app

import android.content.Context
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.hisabkitab.app.components.PinCodeIndicator
import com.hisabkitab.app.database.HisabKitabDatabase
import com.hisabkitab.app.models.BackupUserSettingsSnapshot
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.DashboardLayoutDefaults
import com.hisabkitab.app.models.FoundationOverview
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.models.WalletIcon
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.repositories.BudgetDashboardData
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.settings.AppearanceMode
import com.hisabkitab.app.settings.DateFormatPreference
import com.hisabkitab.app.settings.InterfaceDensityPreference
import com.hisabkitab.app.settings.SettingsDataStore
import com.hisabkitab.app.settings.SettingsPreferencesSource
import com.hisabkitab.app.settings.TextSizePreference
import com.hisabkitab.app.settings.ThemePreference
import com.hisabkitab.app.settings.UserPreferences
import com.hisabkitab.app.theme.HisabKitabAppearanceTokens
import com.hisabkitab.app.theme.HisabKitabExtendedColors
import com.hisabkitab.app.theme.HisabKitabTheme
import com.hisabkitab.app.theme.HisabKitabTypography
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.theme.ThemeCapabilities
import com.hisabkitab.app.theme.scaledTypography
import com.hisabkitab.app.theme.shapesForDensity
import com.hisabkitab.app.ui.screens.HomeDashboardScreen
import com.hisabkitab.app.ui.screens.SettingsScreen
import com.hisabkitab.app.utilities.BackupSerializer
import com.hisabkitab.app.utilities.BiometricCapabilityChecker
import com.hisabkitab.app.utilities.BiometricCapabilityStatus
import com.hisabkitab.app.utilities.BiometricCryptoPrepResult
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.PocketMoneyDashboardSummary
import com.hisabkitab.app.utilities.SavingsOverviewSummary
import com.hisabkitab.app.utilities.SecurityStrings
import com.hisabkitab.app.viewmodels.HomeDashboardUiState
import com.hisabkitab.app.viewmodels.SettingsViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppearanceCustomizationRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var context: Context

    private class FakeSettingsSource(
        initial: UserPreferences = UserPreferences()
    ) : SettingsPreferencesSource {
        val state = MutableStateFlow(initial)
        override val userPreferences: Flow<UserPreferences> = state

        override suspend fun setOnboardingCompleted(completed: Boolean) {
            state.value = state.value.copy(hasCompletedOnboarding = completed)
        }

        override suspend fun setThemePreference(themePreference: ThemePreference) {
            state.value = state.value.copy(themePreference = themePreference)
        }

        override suspend fun setCurrencyCode(currencyCode: String) {
            state.value = state.value.copy(currencyCode = currencyCode)
        }

        override suspend fun setBiometricLockEnabled(enabled: Boolean) {
            state.value = state.value.copy(biometricLockEnabled = enabled)
        }

        override suspend fun setFinancialYearStartMonth(month: Int) {
            state.value = state.value.copy(financialYearStartMonth = month.coerceIn(1, 12))
        }

        override suspend fun setDateFormatPreference(dateFormat: DateFormatPreference) {
            state.value = state.value.copy(dateFormatPreference = dateFormat)
        }

        override suspend fun setAppearanceMode(mode: AppearanceMode) {
            state.value = state.value.copy(appearanceMode = mode)
        }

        override suspend fun setTextSizePreference(textSize: TextSizePreference) {
            state.value = state.value.copy(textSizePreference = textSize)
        }

        override suspend fun setInterfaceDensity(density: InterfaceDensityPreference) {
            state.value = state.value.copy(interfaceDensity = density)
        }

        override suspend fun setReducedAnimations(enabled: Boolean) {
            state.value = state.value.copy(reducedAnimations = enabled)
        }
    }

    private class StubBiometricChecker : BiometricCapabilityChecker {
        override fun checkCapability(): BiometricCapabilityStatus = BiometricCapabilityStatus.AVAILABLE
        override fun supportsStrongBiometric(): Boolean = true
        override fun prepareBiometricCryptoObject(createIfMissing: Boolean): BiometricCryptoPrepResult =
            BiometricCryptoPrepResult.StrongCryptoNotSupported
        override fun clearBiometricKey() = Unit
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `room database remains on version 9 without schema modifications`() {
        val db = Room.inMemoryDatabaseBuilder(context, HisabKitabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            assertEquals(9, db.openHelper.readableDatabase.version)
        } finally {
            db.close()
        }
    }

    @Test
    fun `all five named themes produce distinct palettes in light and dark modes`() {
        val namedThemes = listOf(
            ThemePreference.EMERALD_FINANCE,
            ThemePreference.ROYAL_BANKING,
            ThemePreference.BLACK_LUXE,
            ThemePreference.MODERN_MINIMAL,
            ThemePreference.DIGITAL_WEALTH
        )

        val lightSchemes = namedThemes.map { theme ->
            theme to ThemeCapabilities.resolveColorScheme(theme, isDark = false)
        }
        val darkSchemes = namedThemes.map { theme ->
            theme to ThemeCapabilities.resolveColorScheme(theme, isDark = true)
        }

        // All 5 themes have distinct primary colors in both light and dark modes
        assertEquals(5, lightSchemes.map { it.second.primary }.toSet().size)
        assertEquals(5, darkSchemes.map { it.second.primary }.toSet().size)

        // All 4 light-capable themes switch cleanly between light background & dark background
        listOf(
            ThemePreference.EMERALD_FINANCE,
            ThemePreference.ROYAL_BANKING,
            ThemePreference.MODERN_MINIMAL,
            ThemePreference.DIGITAL_WEALTH
        ).forEach { theme ->
            val lightBg = ThemeCapabilities.resolveColorScheme(theme, isDark = false).background
            val darkBg = ThemeCapabilities.resolveColorScheme(theme, isDark = true).background
            assertNotEquals("Light and dark background should differ for $theme", lightBg, darkBg)
        }

        // Semantic extended colors adapt between light & dark mode
        var lightSemantic: HisabKitabExtendedColors? = null
        var darkSemantic: HisabKitabExtendedColors? = null
        var modeDark by mutableStateOf(false)

        composeRule.setContent {
            HisabKitabTheme(
                themePreference = ThemePreference.EMERALD_FINANCE,
                appearanceMode = if (modeDark) AppearanceMode.DARK else AppearanceMode.LIGHT
            ) {
                if (modeDark) {
                    darkSemantic = LocalHisabKitabColors.current
                } else {
                    lightSemantic = LocalHisabKitabColors.current
                }
            }
        }
        composeRule.waitForIdle()
        modeDark = true
        composeRule.waitForIdle()

        val lightSem = requireNotNull(lightSemantic)
        val darkSem = requireNotNull(darkSemantic)
        assertFalse(lightSem.isDark)
        assertTrue(darkSem.isDark)
        assertNotEquals(lightSem.income, darkSem.income)
        assertNotEquals(lightSem.expense, darkSem.expense)
        assertNotEquals(lightSem.warning, darkSem.warning)
    }

    @Test
    fun `appearance mode rules handle system light dark and black luxe dark signature guard`() {
        assertFalse(ThemeCapabilities.supportsLightMode(ThemePreference.BLACK_LUXE))
        assertTrue(ThemeCapabilities.supportsDarkMode(ThemePreference.BLACK_LUXE))

        // Black Luxe always resolves to dark even when Light mode is selected
        assertTrue(
            ThemeCapabilities.resolveEffectiveDarkTheme(
                themePreference = ThemePreference.BLACK_LUXE,
                appearanceMode = AppearanceMode.LIGHT,
                systemDark = false
            )
        )
        assertTrue(
            ThemeCapabilities.resolveEffectiveDarkTheme(
                themePreference = ThemePreference.BLACK_LUXE,
                appearanceMode = AppearanceMode.SYSTEM,
                systemDark = false
            )
        )

        // Other 4 named themes respect System, Light, Dark
        listOf(
            ThemePreference.EMERALD_FINANCE,
            ThemePreference.ROYAL_BANKING,
            ThemePreference.MODERN_MINIMAL,
            ThemePreference.DIGITAL_WEALTH
        ).forEach { theme ->
            assertTrue(ThemeCapabilities.supportsLightMode(theme))
            assertFalse(ThemeCapabilities.resolveEffectiveDarkTheme(theme, AppearanceMode.LIGHT, systemDark = true))
            assertTrue(ThemeCapabilities.resolveEffectiveDarkTheme(theme, AppearanceMode.DARK, systemDark = false))
            assertFalse(ThemeCapabilities.resolveEffectiveDarkTheme(theme, AppearanceMode.SYSTEM, systemDark = false))
            assertTrue(ThemeCapabilities.resolveEffectiveDarkTheme(theme, AppearanceMode.SYSTEM, systemDark = true))
        }
    }

    @Test
    fun `settings screen live customization updates theme mode text size density animations and compatibility note`() {
        val fakeSource = FakeSettingsSource(
            UserPreferences(
                hasCompletedOnboarding = true,
                themePreference = ThemePreference.EMERALD_FINANCE,
                appearanceMode = AppearanceMode.LIGHT
            )
        )
        val repo = SettingsRepository(fakeSource)
        val viewModel = SettingsViewModel(
            settingsRepository = repo,
            biometricHelper = StubBiometricChecker()
        )

        var observedColorScheme: ColorScheme? = null
        var observedAppearance: HisabKitabAppearanceTokens? = null

        composeRule.setContent {
            val uiState by viewModel.uiState.collectAsState()
            val prefs = uiState.preferences
            HisabKitabTheme(
                themePreference = prefs.themePreference,
                appearanceMode = prefs.appearanceMode,
                textSizePreference = prefs.textSizePreference,
                interfaceDensity = prefs.interfaceDensity,
                reducedAnimations = prefs.reducedAnimations
            ) {
                observedColorScheme = MaterialTheme.colorScheme
                observedAppearance = LocalHisabKitabAppearance.current
                SettingsScreen(
                    uiState = uiState,
                    onThemeSelected = viewModel::updateThemePreference,
                    onAppearanceModeSelected = viewModel::updateAppearanceMode,
                    onTextSizeSelected = viewModel::updateTextSizePreference,
                    onInterfaceDensitySelected = viewModel::updateInterfaceDensity,
                    onReducedAnimationsToggled = viewModel::updateReducedAnimations,
                    onCurrencySelected = viewModel::updateCurrency,
                    onDateFormatSelected = viewModel::updateDateFormatPreference,
                    onBiometricPreferenceChanged = viewModel::setBiometricPreference,
                    onOpenWelcome = {}
                )
            }
        }
        composeRule.waitForIdle()

        val emeraldPrimary = requireNotNull(observedColorScheme).primary
        composeRule.onNodeWithTag("appearance_live_preview_card").assertIsDisplayed()

        // Switch theme to Royal Banking
        composeRule.onNodeWithTag("theme_chip_royal_banking")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        assertEquals(ThemePreference.ROYAL_BANKING, fakeSource.state.value.themePreference)
        assertNotEquals(emeraldPrimary, requireNotNull(observedColorScheme).primary)

        // Switch theme to Black Luxe with Light appearance mode -> keeps dark palette & displays note
        composeRule.onNodeWithTag("theme_chip_black_luxe")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("appearance_mode_light")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        assertTrue(requireNotNull(observedAppearance).isDarkTheme)
        composeRule.onNodeWithTag("appearance_mode_compatibility_note")
            .performScrollTo()
            .assertIsDisplayed()

        // Switch text size to Large
        composeRule.onNodeWithTag("text_size_chip_large")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        assertEquals(TextSizePreference.LARGE, fakeSource.state.value.textSizePreference)
        assertEquals(TextSizePreference.LARGE, requireNotNull(observedAppearance).textSize)

        // Switch interface density to Spacious
        composeRule.onNodeWithTag("density_chip_spacious")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        assertEquals(InterfaceDensityPreference.SPACIOUS, fakeSource.state.value.interfaceDensity)
        assertEquals(24.dp, requireNotNull(observedAppearance).screenPadding)

        // Toggle reduced animations
        composeRule.onNodeWithTag("reduced_animations_switch")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        assertTrue(fakeSource.state.value.reducedAnimations)
        assertEquals(0, requireNotNull(observedAppearance).animationDurationMillis())
    }

    @Test
    fun `settings datastore persists all module 14 appearance preferences across fresh instances`() = runBlocking {
        val store1 = SettingsDataStore(context)
        val repo1 = SettingsRepository(store1)
        repo1.setThemePreference(ThemePreference.DIGITAL_WEALTH)
        repo1.setAppearanceMode(AppearanceMode.DARK)
        repo1.setTextSizePreference(TextSizePreference.EXTRA_LARGE)
        repo1.setInterfaceDensity(InterfaceDensityPreference.COMPACT)
        repo1.setReducedAnimations(true)

        val store2 = SettingsDataStore(context)
        val restored = store2.userPreferences.first()
        assertEquals(ThemePreference.DIGITAL_WEALTH, restored.themePreference)
        assertEquals(AppearanceMode.DARK, restored.appearanceMode)
        assertEquals(TextSizePreference.EXTRA_LARGE, restored.textSizePreference)
        assertEquals(InterfaceDensityPreference.COMPACT, restored.interfaceDensity)
        assertTrue(restored.reducedAnimations)
    }

    @Test
    fun `backup serializer preserves module 14 preferences and defaults missing legacy fields`() {
        val snapshot = BackupUserSettingsSnapshot(
            hasCompletedOnboarding = true,
            themePreference = ThemePreference.MODERN_MINIMAL,
            currencyCode = CurrencyOption.PKR.code,
            financialYearStartMonth = 7,
            dateFormatPreference = DateFormatPreference.DD_MM_YYYY,
            appearanceMode = AppearanceMode.DARK,
            textSizePreference = TextSizePreference.LARGE,
            interfaceDensity = InterfaceDensityPreference.SPACIOUS,
            reducedAnimations = true
        )

        val encoded = BackupSerializer.encodeUserSettings(snapshot)
        val decoded = BackupSerializer.decodeUserSettings(encoded)
        assertEquals(ThemePreference.MODERN_MINIMAL, decoded.themePreference)
        assertEquals(AppearanceMode.DARK, decoded.appearanceMode)
        assertEquals(TextSizePreference.LARGE, decoded.textSizePreference)
        assertEquals(InterfaceDensityPreference.SPACIOUS, decoded.interfaceDensity)
        assertTrue(decoded.reducedAnimations)

        // Legacy settings.json from before Module 14 (missing appearanceMode/textSize/density/reducedAnimations)
        val legacyJson = """
            {
              "hasCompletedOnboarding": true,
              "themePreference": "ROYAL_BANKING",
              "currencyCode": "PKR",
              "financialYearStartMonth": 1,
              "biometricPreferenceExcluded": true
            }
        """.trimIndent()
        val legacyDecoded = BackupSerializer.decodeUserSettings(legacyJson)
        assertEquals(ThemePreference.ROYAL_BANKING, legacyDecoded.themePreference)
        assertEquals(AppearanceMode.SYSTEM, legacyDecoded.appearanceMode)
        assertEquals(TextSizePreference.DEFAULT, legacyDecoded.textSizePreference)
        assertEquals(InterfaceDensityPreference.COMFORTABLE, legacyDecoded.interfaceDensity)
        assertFalse(legacyDecoded.reducedAnimations)
    }

    @Test
    fun `text size and density scale typography shapes spacing and reduced motion cleanly`() {
        val baseBody = HisabKitabTypography.bodyLarge.fontSize.value
        val baseLine = HisabKitabTypography.bodyLarge.lineHeight.value
        TextSizePreference.entries.forEach { sizePref ->
            val typo = scaledTypography(sizePref)
            assertEquals(baseBody * sizePref.scaleFactor, typo.bodyLarge.fontSize.value, 0.05f)
            assertEquals(baseLine * sizePref.scaleFactor, typo.bodyLarge.lineHeight.value, 0.05f)
        }

        var currentDensity by mutableStateOf(InterfaceDensityPreference.COMPACT)
        var currentReduced by mutableStateOf(false)
        var observedShapes: Shapes? = null
        var observedTokens: HisabKitabAppearanceTokens? = null

        composeRule.setContent {
            HisabKitabTheme(
                themePreference = ThemePreference.MODERN_MINIMAL,
                interfaceDensity = currentDensity,
                reducedAnimations = currentReduced
            ) {
                observedShapes = MaterialTheme.shapes
                observedTokens = LocalHisabKitabAppearance.current
                PinCodeIndicator(
                    pinLength = 4,
                    enteredPin = "12",
                    showPin = false,
                    onToggleShowPin = {},
                    labels = SecurityStrings.forLanguage(ReportLanguage.ENGLISH)
                )
            }
        }
        composeRule.waitForIdle()

        val compactTokens = requireNotNull(observedTokens)
        assertEquals(16.dp, compactTokens.screenPadding)
        assertEquals(12.dp, compactTokens.cardPadding)
        assertEquals(shapesForDensity(InterfaceDensityPreference.COMPACT).medium, requireNotNull(observedShapes).medium)
        assertEquals(260, compactTokens.animationDurationMillis())

        currentDensity = InterfaceDensityPreference.SPACIOUS
        currentReduced = true
        composeRule.waitForIdle()

        val spaciousTokens = requireNotNull(observedTokens)
        assertEquals(24.dp, spaciousTokens.screenPadding)
        assertEquals(20.dp, spaciousTokens.cardPadding)
        assertEquals(shapesForDensity(InterfaceDensityPreference.SPACIOUS).medium, requireNotNull(observedShapes).medium)
        assertEquals(0, spaciousTokens.animationDurationMillis())
    }

    @Test
    fun `financial formatting remains unchanged and urdu rtl renders cleanly across all five themes`() {
        val sampleState = HomeDashboardUiState(
            currency = CurrencyOption.PKR,
            overview = FoundationOverview(
                walletCount = 1,
                activeWalletCount = 1,
                totalWalletBalanceMinor = 5_000_000L, // Rs 50,000
                availableBalanceRupees = 35_000L,
                savingsBalanceRupees = 15_000L,
                pocketMoneyBalanceRupees = 2_000L
            ),
            wallets = listOf(
                WalletEntity(
                    id = 1L,
                    name = "Cash Wallet",
                    walletType = WalletType.BANK_ACCOUNT,
                    openingBalanceMinor = 3_500_000L,
                    balanceMinor = 3_500_000L,
                    icon = WalletIcon.BANK,
                    color = WalletColor.EMERALD
                )
            ),
            savingsOverview = SavingsOverviewSummary(
                totalSavingsRupees = 15_000L,
                overallTargetRupees = 50_000L
            ),
            pocketMoneySummary = PocketMoneyDashboardSummary(
                totalPocketMoneyRupees = 2_000L
            ),
            budgetDashboardData = BudgetDashboardData(),
            activeLayout = DashboardLayoutDefaults.createDefaultLayout()
        )

        val expectedFormattedTotal = CurrencyFormatter.formatMinorUnits(
            sampleState.overview.totalNetBalanceMinor,
            CurrencyOption.PKR
        )
        var currentTheme by mutableStateOf(ThemePreference.EMERALD_FINANCE)
        var currentMode by mutableStateOf(AppearanceMode.LIGHT)
        var useRtlUrdu by mutableStateOf(false)
        var observedBg: Color? = null

        composeRule.setContent {
            val dir = if (useRtlUrdu) LayoutDirection.Rtl else LayoutDirection.Ltr
            CompositionLocalProvider(LocalLayoutDirection provides dir) {
                HisabKitabTheme(
                    themePreference = currentTheme,
                    appearanceMode = currentMode,
                    textSizePreference = TextSizePreference.LARGE,
                    interfaceDensity = InterfaceDensityPreference.COMFORTABLE,
                    reducedAnimations = true
                ) {
                    observedBg = MaterialTheme.colorScheme.background
                    HomeDashboardScreen(
                        uiState = sampleState,
                        onNavigate = {},
                        onAddTransactionClick = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        val backgrounds = mutableSetOf<Color>()
        listOf(
            ThemePreference.EMERALD_FINANCE to AppearanceMode.LIGHT,
            ThemePreference.ROYAL_BANKING to AppearanceMode.DARK,
            ThemePreference.BLACK_LUXE to AppearanceMode.DARK,
            ThemePreference.MODERN_MINIMAL to AppearanceMode.LIGHT,
            ThemePreference.DIGITAL_WEALTH to AppearanceMode.DARK
        ).forEach { (theme, mode) ->
            currentTheme = theme
            currentMode = mode
            composeRule.waitForIdle()
            backgrounds.add(requireNotNull(observedBg))
            assertTrue(
                "Formatted currency $expectedFormattedTotal should remain identical in $theme/$mode",
                composeRule.onAllNodesWithText(expectedFormattedTotal, substring = true)
                    .fetchSemanticsNodes().isNotEmpty()
            )
        }
        assertEquals(5, backgrounds.size)

        // Switch to Urdu RTL layout direction and confirm zero regression
        useRtlUrdu = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard_card_total_net_balance").assertIsDisplayed()
    }
}
