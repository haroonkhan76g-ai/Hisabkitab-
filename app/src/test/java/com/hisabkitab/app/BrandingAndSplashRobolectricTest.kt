package com.hisabkitab.app

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.res.XmlResourceParser
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.util.TypedValue
import android.view.ContextThemeWrapper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.hisabkitab.app.data.AppContainer
import com.hisabkitab.app.database.HisabKitabDatabase
import com.hisabkitab.app.security.InMemorySecurityStorageBackend
import com.hisabkitab.app.models.BackupUserSettingsSnapshot
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.ReportPeriodType
import com.hisabkitab.app.models.ReportSection
import com.hisabkitab.app.models.TransactionEntity
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.models.WalletType
import com.hisabkitab.app.repositories.SettingsRepository
import com.hisabkitab.app.settings.AppearanceMode
import com.hisabkitab.app.settings.DateFormatPreference
import com.hisabkitab.app.settings.InterfaceDensityPreference
import com.hisabkitab.app.settings.SettingsPreferencesSource
import com.hisabkitab.app.settings.TextSizePreference
import com.hisabkitab.app.settings.ThemePreference
import com.hisabkitab.app.settings.UserPreferences
import com.hisabkitab.app.theme.HisabKitabTheme
import com.hisabkitab.app.ui.HisabKitabApp
import com.hisabkitab.app.ui.screens.BackupRestoreScreen
import com.hisabkitab.app.ui.screens.OnboardingWelcomeStep
import com.hisabkitab.app.ui.screens.SettingsScreen
import com.hisabkitab.app.utilities.BiometricCapabilityChecker
import com.hisabkitab.app.utilities.BiometricCapabilityStatus
import com.hisabkitab.app.utilities.BiometricCryptoPrepResult
import com.hisabkitab.app.utilities.OnboardingStrings
import com.hisabkitab.app.utilities.PdfDocumentTarget
import com.hisabkitab.app.utilities.PdfPageHandle
import com.hisabkitab.app.utilities.PocketMoneyLedgerSnapshot
import com.hisabkitab.app.utilities.ReportExportOptions
import com.hisabkitab.app.utilities.ReportFilterState
import com.hisabkitab.app.utilities.ReportPdfExporter
import com.hisabkitab.app.utilities.ReportsAnalyticsCalculator
import com.hisabkitab.app.viewmodels.AppViewModelFactory
import com.hisabkitab.app.viewmodels.BackupRestoreUiState
import com.hisabkitab.app.viewmodels.MainUiState
import com.hisabkitab.app.viewmodels.SettingsUiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.OutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BrandingAndSplashRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val tempFolder = TemporaryFolder()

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
            state.value = state.value.copy(financialYearStartMonth = month)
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

    private class RecordingPdfTarget : PdfDocumentTarget {
        val pages = mutableListOf<Bitmap>()
        private var currentPage: PageImpl? = null

        private class PageImpl(val bitmap: Bitmap, override val canvas: Canvas) : PdfPageHandle

        override fun startPage(width: Int, height: Int, pageNumber: Int): PdfPageHandle {
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            return PageImpl(bmp, Canvas(bmp)).also { currentPage = it }
        }

        override fun finishPage(page: PdfPageHandle) {
            pages.add((page as PageImpl).bitmap)
            currentPage = null
        }

        override fun writeTo(outputStream: OutputStream) {
            outputStream.write("%PDF-1.4\n% HisabKitab Branded\n%%EOF\n".toByteArray())
        }

        override fun close() = Unit
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `manifest declares official launcher icons app name and splash starting theme`() {
        val pm = context.packageManager
        val appInfo = pm.getApplicationInfo(context.packageName, 0)
        val activityInfo = pm.getActivityInfo(
            ComponentName(context.packageName, MainActivity::class.java.name),
            PackageManager.GET_META_DATA
        )

        assertEquals("com.hisabkitab.app", context.packageName)
        assertEquals("HisabKitab", context.getString(R.string.app_name))
        assertTrue(context.getString(R.string.app_tagline).isNotBlank())
        assertTrue(context.getString(R.string.brand_icon_content_description).isNotBlank())
        assertEquals(R.mipmap.ic_launcher, appInfo.icon)
        assertEquals(R.style.Theme_HisabKitab_Starting, activityInfo.theme)
    }

    @Test
    fun `adaptive launcher icons monochrome layer and brand drawables resolve cleanly`() {
        val adaptiveSquare = ContextCompat.getDrawable(context, R.mipmap.ic_launcher) as? AdaptiveIconDrawable
        val adaptiveRound = ContextCompat.getDrawable(context, R.mipmap.ic_launcher_round) as? AdaptiveIconDrawable

        assertNotNull("ic_launcher should resolve to AdaptiveIconDrawable", adaptiveSquare)
        assertNotNull("ic_launcher_round should resolve to AdaptiveIconDrawable", adaptiveRound)
        assertNotNull("Adaptive background layer missing", adaptiveSquare!!.background)
        assertNotNull("Adaptive foreground layer missing", adaptiveSquare.foreground)
        assertNotNull("Adaptive monochrome layer missing", adaptiveSquare.monochrome)
        assertNotNull("Round adaptive monochrome layer missing", adaptiveRound!!.monochrome)

        // Verify adaptive icon XML declarations explicitly include monochrome layer
        val xmlTags = mutableListOf<String>()
        context.resources.getXml(R.mipmap.ic_launcher).use { parser ->
            var event = parser.eventType
            while (event != XmlResourceParser.END_DOCUMENT) {
                if (event == XmlResourceParser.START_TAG) {
                    xmlTags.add(parser.name)
                }
                event = parser.next()
            }
        }
        assertTrue(xmlTags.containsAll(listOf("adaptive-icon", "background", "foreground", "monochrome")))

        // Verify all brand drawables resolve with positive dimensions
        val fg = ContextCompat.getDrawable(context, R.drawable.ic_launcher_foreground)
        val bg = ContextCompat.getDrawable(context, R.drawable.ic_launcher_background)
        val mono = ContextCompat.getDrawable(context, R.drawable.ic_launcher_monochrome)
        val symbol = ContextCompat.getDrawable(context, R.drawable.ic_hisabkitab_symbol)
        val splash = ContextCompat.getDrawable(context, R.drawable.ic_hisabkitab_splash_icon)
        assertNotNull(fg)
        assertNotNull(bg)
        assertNotNull(mono)
        assertNotNull(symbol)
        assertNotNull(splash)
        assertTrue(mono!!.intrinsicWidth > 0 && mono.intrinsicHeight > 0)
        assertTrue(symbol!!.intrinsicWidth > 0 && symbol.intrinsicHeight > 0)
        assertTrue(splash!!.intrinsicWidth > 0 && splash.intrinsicHeight > 0)

        // Verify legacy density PNG mipmaps match expected sizes and round PNG has transparent corners
        val expectedSizes = mapOf(
            "mdpi" to 48,
            "hdpi" to 72,
            "xhdpi" to 96,
            "xxhdpi" to 144,
            "xxxhdpi" to 192
        )
        val resRoot = File("src/main/res")
        if (resRoot.exists()) {
            expectedSizes.forEach { (density, px) ->
                val sqFile = File(resRoot, "mipmap-$density/ic_launcher.png")
                val rndFile = File(resRoot, "mipmap-$density/ic_launcher_round.png")
                assertTrue("Missing ${sqFile.path}", sqFile.exists())
                assertTrue("Missing ${rndFile.path}", rndFile.exists())

                val sqBmp = BitmapFactory.decodeFile(sqFile.absolutePath)
                val rndBmp = BitmapFactory.decodeFile(rndFile.absolutePath)
                assertNotNull(sqBmp)
                assertNotNull(rndBmp)
                assertEquals(px, sqBmp.width)
                assertEquals(px, sqBmp.height)
                assertEquals(px, rndBmp.width)
                assertEquals(px, rndBmp.height)
                assertEquals("Round launcher corner should be transparent at $density", 0, Color.alpha(rndBmp.getPixel(0, 0)))
            }
        }
    }

    @Test
    fun `splash screen theme resolves distinct light and dark backgrounds and valid icon`() {
        fun resolveSplashBackground(nightMode: Int): Int {
            val cfg = Configuration(context.resources.configuration).apply {
                uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or nightMode
            }
            val themedCtx = ContextThemeWrapper(context.createConfigurationContext(cfg), R.style.Theme_HisabKitab_Starting)
            val tv = TypedValue()
            assertTrue(
                themedCtx.theme.resolveAttribute(androidx.core.splashscreen.R.attr.windowSplashScreenBackground, tv, true)
            )
            return if (tv.resourceId != 0) ContextCompat.getColor(themedCtx, tv.resourceId) else tv.data
        }

        val lightBg = resolveSplashBackground(Configuration.UI_MODE_NIGHT_NO)
        val darkBg = resolveSplashBackground(Configuration.UI_MODE_NIGHT_YES)
        assertEquals(ContextCompat.getColor(context, R.color.splash_background_light), lightBg)
        assertEquals(ContextCompat.getColor(context, R.color.splash_background_dark), darkBg)
        assertNotEquals(lightBg, darkBg)

        val themedCtx = ContextThemeWrapper(context, R.style.Theme_HisabKitab_Starting)
        val postTv = TypedValue()
        assertTrue(themedCtx.theme.resolveAttribute(androidx.core.splashscreen.R.attr.postSplashScreenTheme, postTv, true))
        assertEquals(R.style.Theme_HisabKitab, postTv.resourceId)
    }

    @Test
    fun `app transitions cleanly from branded launch screen into onboarding dashboard or app lock`() {
        runBlocking {
            val container = AppContainer(
                context = context,
                securityStorageBackendOverride = InMemorySecurityStorageBackend()
            )
            val factory = AppViewModelFactory(container)
            var launchCase by mutableStateOf(0)
            var currentState by mutableStateOf<MainUiState>(MainUiState.Loading)

            composeRule.setContent {
                androidx.compose.runtime.key(launchCase) {
                    HisabKitabTheme(themePreference = ThemePreference.EMERALD_FINANCE) {
                        HisabKitabApp(
                            mainUiState = currentState,
                            viewModelFactory = factory
                        )
                    }
                }
            }
            composeRule.waitForIdle()

            // 1. Loading displays branded launch screen immediately
            composeRule.onNodeWithTag("branded_launch_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("launch_brand_symbol").assertIsDisplayed()
            composeRule.onNodeWithTag("launch_brand_title").assertIsDisplayed()

            // 2. Transitions immediately to Onboarding for first-time users
            currentState = MainUiState.Ready(UserPreferences(hasCompletedOnboarding = false))
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("onboarding_root").assertIsDisplayed()

            // 3. Returning user transitions cleanly from Launch into Dashboard
            currentState = MainUiState.Loading
            launchCase = 1
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("branded_launch_screen").assertIsDisplayed()

            currentState = MainUiState.Ready(UserPreferences(hasCompletedOnboarding = true))
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("dashboard_card_total_net_balance").assertIsDisplayed()

            // 4. App Lock gate takes precedence cleanly when engaged and unlocks back to Dashboard
            container.securityRepository.setupPin("2580".toCharArray(), "2580".toCharArray())
            container.securityRepository.lockNow()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("app_lock_screen").assertIsDisplayed()

            container.securityRepository.verifyPinForUnlock("2580".toCharArray())
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("dashboard_card_total_net_balance").assertIsDisplayed()
        }
    }

    @Test
    fun `settings about dialog onboarding welcome step and backup screen show consistent branding`() {
        val settingsRepo = SettingsRepository(FakeSettingsSource())

        // Verify OnboardingWelcomeStep in English LTR and Urdu RTL
        var useUrdu by mutableStateOf(false)
        composeRule.setContent {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (useUrdu) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                HisabKitabTheme(themePreference = ThemePreference.EMERALD_FINANCE) {
                    OnboardingWelcomeStep(
                        strings = OnboardingStrings.forLanguage(
                            if (useUrdu) ReportLanguage.URDU else ReportLanguage.ENGLISH
                        )
                    )
                }
            }
        }
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("HisabKitab").fetchSemanticsNodes().isNotEmpty())
        useUrdu = true
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("HisabKitab").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun `settings about hisabkitab card opens branded dialog with package storage and version`() {
        composeRule.setContent {
            HisabKitabTheme(themePreference = ThemePreference.EMERALD_FINANCE) {
                SettingsScreen(
                    uiState = SettingsUiState(
                        preferences = UserPreferences(hasCompletedOnboarding = true),
                        selectedCurrency = CurrencyOption.PKR
                    ),
                    onThemeSelected = {},
                    onAppearanceModeSelected = {},
                    onTextSizeSelected = {},
                    onInterfaceDensitySelected = {},
                    onReducedAnimationsToggled = {},
                    onCurrencySelected = {},
                    onDateFormatSelected = {},
                    onBiometricPreferenceChanged = {},
                    onOpenWelcome = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_list")
            .performScrollToNode(hasTestTag("about_hisabkitab_details_button"))
        composeRule.onNodeWithTag("settings_about_hisabkitab_card").assertIsDisplayed()
        composeRule.onNodeWithTag("about_hisabkitab_details_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("about_hisabkitab_dialog").assertIsDisplayed()
        assertTrue(composeRule.onAllNodesWithText("Room SQLite v9 & DataStore").fetchSemanticsNodes().isNotEmpty())
        assertTrue(composeRule.onAllNodesWithText("com.hisabkitab.app").fetchSemanticsNodes().isNotEmpty())

        composeRule.onNodeWithTag("about_hisabkitab_close_button").performClick()
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithText("Room SQLite v9 & DataStore").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun `backup screen displays brand badge and pdf exporter renders default brand mark cleanly`() {
        composeRule.setContent {
            HisabKitabTheme(themePreference = ThemePreference.EMERALD_FINANCE) {
                BackupRestoreScreen(
                    uiState = BackupRestoreUiState(),
                    suggestedBackupFileName = { "hisabkitab_backup.zip" },
                    onBackClick = {},
                    onToggleLanguage = {},
                    onBackupDestinationPicked = {},
                    onRestoreSourcePicked = {},
                    onConfirmManualBackupBeforeRestore = {},
                    onConfirmRestore = {},
                    onDismissRestoreDialog = {},
                    onOpenHistoryScreen = {},
                    onVerifyHistoryEntry = {},
                    onOpenDetails = {},
                    onDismissDetails = {},
                    onRequestDeleteHistory = {},
                    onConfirmDeleteHistory = {},
                    onDismissDeleteHistory = {},
                    onShareEntry = {},
                    onShareIntentLaunched = {},
                    onClearFeedback = {}
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("backup_brand_badge").assertIsDisplayed()

        // Verify PDF cover page draws fallback brand mark pixels without custom logo file
        val now = System.currentTimeMillis()
        val bundle = ReportsAnalyticsCalculator.buildCompleteReportBundle(
            filter = ReportFilterState(periodType = ReportPeriodType.MONTHLY, referenceMillis = now),
            financialYearStartMonth = 7,
            transactions = listOf(
                TransactionEntity(1L, TransactionType.INCOME, 50_000L, 1L, 1L, "Salary", now)
            ),
            wallets = listOf(
                WalletEntity(1L, "Primary", WalletType.BANK_ACCOUNT, balanceMinor = 5_000_000L)
            ),
            savingsGoals = emptyList(),
            savingsSettings = com.hisabkitab.app.models.SavingsSettingsEntity(),
            savingsActivities = emptyList(),
            budgetSnapshots = emptyList(),
            budgetPeriods = emptyList(),
            pocketMoneySnapshot = PocketMoneyLedgerSnapshot()
        )
        val recorder = RecordingPdfTarget()
        val pdfFile = File(tempFolder.root, "branded_statement.pdf")
        ReportPdfExporter.exportToFile(
            outputFile = pdfFile,
            bundle = bundle,
            options = ReportExportOptions(
                title = "Monthly Statement",
                personalName = "",
                showPersonalDetails = false,
                customLogoFilePath = null,
                sections = ReportSection.entries.toSet(),
                language = ReportLanguage.ENGLISH,
                currency = CurrencyOption.PKR
            ),
            targetFactory = { recorder }
        )
        assertTrue(pdfFile.exists() && pdfFile.length() > 0L)
        val coverBmp = recorder.pages.first()
        // Badge center is near (595 - 36 - 28 = 531, 32 + 28 = 60); verify badge pixels differ from flat header fill
        val centerColor = coverBmp.getPixel(531, 60)
        assertNotEquals(Color.rgb(6, 95, 70), centerColor)

        // Confirm Room database version remains untouched at version 9
        val db = Room.inMemoryDatabaseBuilder(context, HisabKitabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            assertEquals(9, db.openHelper.readableDatabase.version)
        } finally {
            db.close()
        }
    }
}
