package com.hisabkitab.app

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hisabkitab.app.data.AppContainer
import com.hisabkitab.app.settings.AppearanceMode
import com.hisabkitab.app.settings.InterfaceDensityPreference
import com.hisabkitab.app.settings.TextSizePreference
import com.hisabkitab.app.settings.ThemePreference
import com.hisabkitab.app.theme.HisabKitabTheme
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.ui.HisabKitabApp
import com.hisabkitab.app.utilities.AndroidRecurringNotificationDispatcher
import com.hisabkitab.app.utilities.HisabKitabNotificationCenter
import com.hisabkitab.app.utilities.NotificationDeepLinkTarget
import com.hisabkitab.app.utilities.PendingNotificationNavigation
import com.hisabkitab.app.viewmodels.AppViewModelFactory
import com.hisabkitab.app.viewmodels.MainUiState
import com.hisabkitab.app.viewmodels.MainViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private var pendingNotificationNav by mutableStateOf<PendingNotificationNavigation?>(null)
    private var hasWindowFocusState by mutableStateOf(true)
    private var keepSplashScreenOn by mutableStateOf(true)

    private lateinit var appContainer: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        splashScreen.setKeepOnScreenCondition { keepSplashScreenOn }
        enableEdgeToEdge()
        consumeNotificationIntent(intent)

        appContainer = AppContainer.getInstance(applicationContext)
        val viewModelFactory = AppViewModelFactory(appContainer)

        applyWindowPrivacyProtection(appContainer.securityRepository.securityState.value.let {
            it.appLockEnabled || it.isLocked
        })

        setContent {
            val mainViewModel: MainViewModel = viewModel(factory = viewModelFactory)
            val mainUiState by mainViewModel.uiState.collectAsStateWithLifecycle()
            val securityState by appContainer.securityRepository.securityState.collectAsStateWithLifecycle()

            LaunchedEffect(securityState.appLockEnabled, securityState.isLocked) {
                applyWindowPrivacyProtection(securityState.appLockEnabled || securityState.isLocked)
            }

            LaunchedEffect(mainUiState) {
                if (mainUiState is MainUiState.Ready) {
                    keepSplashScreenOn = false
                    com.hisabkitab.app.utilities.DateTimeFormatter.setDateFormatPattern(
                        (mainUiState as MainUiState.Ready).preferences.dateFormatPreference.pattern
                    )
                }
            }

            val readyPrefs = (mainUiState as? MainUiState.Ready)?.preferences
            val themePreference = readyPrefs?.themePreference ?: ThemePreference.SYSTEM
            val appearanceMode = readyPrefs?.appearanceMode ?: AppearanceMode.SYSTEM
            val textSizePreference = readyPrefs?.textSizePreference ?: TextSizePreference.DEFAULT
            val interfaceDensity = readyPrefs?.interfaceDensity ?: InterfaceDensityPreference.COMFORTABLE
            val reducedAnimations = readyPrefs?.reducedAnimations ?: false

            HisabKitabTheme(
                themePreference = themePreference,
                appearanceMode = appearanceMode,
                textSizePreference = textSizePreference,
                interfaceDensity = interfaceDensity,
                reducedAnimations = reducedAnimations
            ) {
                val isDark = LocalHisabKitabAppearance.current.isDarkTheme
                LaunchedEffect(isDark) {
                    enableEdgeToEdge(
                        statusBarStyle = if (isDark) {
                            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.TRANSPARENT
                            )
                        },
                        navigationBarStyle = if (isDark) {
                            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.TRANSPARENT
                            )
                        }
                    )
                }

                HisabKitabApp(
                    mainUiState = mainUiState,
                    viewModelFactory = viewModelFactory,
                    pendingNotificationNav = pendingNotificationNav,
                    onConsumePendingNotificationNav = { nav ->
                        executeDeferredNotificationActionIfAny(nav)
                        pendingNotificationNav = null
                    },
                    privacyShieldActive = !hasWindowFocusState && securityState.appLockEnabled
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch {
            appContainer.securityRepository.onAppForegrounded()
        }
    }

    override fun onStop() {
        if (!isChangingConfigurations) {
            lifecycleScope.launch {
                appContainer.securityRepository.onAppBackgrounded()
            }
        }
        super.onStop()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        hasWindowFocusState = hasFocus
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeNotificationIntent(intent)
    }

    private fun applyWindowPrivacyProtection(protect: Boolean) {
        if (protect) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setRecentsScreenshotEnabled(!protect)
        }
    }

    private fun executeDeferredNotificationActionIfAny(nav: PendingNotificationNavigation) {
        val action = nav.pendingAction ?: return
        val targetId = nav.targetId ?: return
        // Only invoked AFTER HisabKitabApp confirms !sec.isLocked
        if (appContainer.securityRepository.securityState.value.isLocked) return

        lifecycleScope.launch {
            val defaultSnooze = appContainer.notificationPreferencesStore.preferences.first().defaultSnoozeMinutes
            val snoozeMins = (nav.snoozeMinutes ?: defaultSnooze).coerceAtLeast(1).toLong()
            when (action) {
                HisabKitabNotificationCenter.ACTION_RECURRING_SNOOZE ->
                    appContainer.recurringRepository.snoozeExecution(targetId, snoozeMins)
                HisabKitabNotificationCenter.ACTION_RECURRING_SKIP ->
                    appContainer.recurringRepository.skipExecution(targetId)
                HisabKitabNotificationCenter.ACTION_REMINDER_SNOOZE ->
                    appContainer.financialReminderRepository.snoozeReminder(targetId, snoozeMins)
                HisabKitabNotificationCenter.ACTION_REMINDER_COMPLETE ->
                    appContainer.financialReminderRepository.markCompleted(targetId)
            }
        }
    }

    private fun consumeNotificationIntent(intent: Intent?) {
        if (intent == null) return

        val rawTarget = intent.getStringExtra(HisabKitabNotificationCenter.EXTRA_DEEP_LINK_TARGET)
        val parsedTarget = NotificationDeepLinkTarget.fromKey(rawTarget)
        if (parsedTarget != null) {
            val targetId = intent.getLongExtra(HisabKitabNotificationCenter.EXTRA_TARGET_ID, -1L)
                .takeIf { it > 0L }
            val pendingAction = intent.getStringExtra(HisabKitabNotificationCenter.EXTRA_PENDING_ACTION)
            val snoozeMinutes = intent.getIntExtra(HisabKitabNotificationCenter.EXTRA_SNOOZE_MINUTES, -1)
                .takeIf { it > 0 }
            pendingNotificationNav = PendingNotificationNavigation(
                target = parsedTarget,
                targetId = targetId,
                pendingAction = pendingAction,
                snoozeMinutes = snoozeMinutes
            )
            intent.removeExtra(HisabKitabNotificationCenter.EXTRA_DEEP_LINK_TARGET)
            intent.removeExtra(HisabKitabNotificationCenter.EXTRA_TARGET_ID)
            intent.removeExtra(HisabKitabNotificationCenter.EXTRA_PENDING_ACTION)
            intent.removeExtra(HisabKitabNotificationCenter.EXTRA_SNOOZE_MINUTES)
            return
        }

        val shouldOpenRecurring = intent.getBooleanExtra(
            AndroidRecurringNotificationDispatcher.EXTRA_OPEN_RECURRING,
            false
        )
        if (shouldOpenRecurring) {
            val execId = intent.getLongExtra(
                AndroidRecurringNotificationDispatcher.EXTRA_EXECUTION_ID,
                -1L
            ).takeIf { it > 0L }
            pendingNotificationNav = PendingNotificationNavigation(
                target = NotificationDeepLinkTarget.RECURRING,
                targetId = execId
            )
            intent.removeExtra(AndroidRecurringNotificationDispatcher.EXTRA_OPEN_RECURRING)
            intent.removeExtra(AndroidRecurringNotificationDispatcher.EXTRA_EXECUTION_ID)
        }
    }
}
