package com.hisabkitab.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.hisabkitab.app.components.HisabKitabBottomBar
import com.hisabkitab.app.components.HisabKitabBrandHeader
import com.hisabkitab.app.components.HisabKitabBrandedLaunchScreen
import com.hisabkitab.app.components.HisabKitabNavigationRail
import com.hisabkitab.app.navigation.HisabKitabDestination
import com.hisabkitab.app.navigation.HisabKitabNavHost
import com.hisabkitab.app.navigation.topLevelNavItems
import com.hisabkitab.app.ui.screens.LockScreen
import com.hisabkitab.app.utilities.NotificationDeepLinkTarget
import com.hisabkitab.app.utilities.PendingNotificationNavigation
import com.hisabkitab.app.utilities.SecurityStrings
import com.hisabkitab.app.viewmodels.AppViewModelFactory
import com.hisabkitab.app.viewmodels.MainUiState
import com.hisabkitab.app.viewmodels.SecurityViewModel
import kotlinx.coroutines.launch

@Composable
fun HisabKitabApp(
    mainUiState: MainUiState,
    viewModelFactory: AppViewModelFactory,
    pendingNotificationNav: PendingNotificationNavigation? = null,
    onConsumePendingNotificationNav: (PendingNotificationNavigation) -> Unit = {},
    privacyShieldActive: Boolean = false,
    modifier: Modifier = Modifier
) {
    val securityViewModel: SecurityViewModel = viewModel(factory = viewModelFactory)
    val securityUiState by securityViewModel.uiState.collectAsStateWithLifecycle()
    val sec = securityUiState.securityState

    Box(modifier = modifier.fillMaxSize()) {
        when (mainUiState) {
            MainUiState.Loading -> {
                HisabKitabBrandedLaunchScreen()
            }

            is MainUiState.Ready -> {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route
                val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
                val coroutineScope = rememberCoroutineScope()

                // Strictly defer ALL notification deep-links and pending actions until unlocked
                LaunchedEffect(pendingNotificationNav, sec.isLocked, mainUiState.preferences.hasCompletedOnboarding) {
                    if (
                        pendingNotificationNav != null &&
                        !sec.isLocked &&
                        mainUiState.preferences.hasCompletedOnboarding
                    ) {
                        val route = when (pendingNotificationNav.target) {
                            NotificationDeepLinkTarget.BUDGETS -> HisabKitabDestination.Budgets.route
                            NotificationDeepLinkTarget.BUDGET_DETAILS -> {
                                val id = pendingNotificationNav.targetId
                                if (id != null && id > 0L) {
                                    HisabKitabDestination.BudgetDetails.createRoute(id)
                                } else {
                                    HisabKitabDestination.Budgets.route
                                }
                            }
                            NotificationDeepLinkTarget.RECURRING ->
                                HisabKitabDestination.RecurringTransactions.createRoute(pendingNotificationNav.targetId)
                            NotificationDeepLinkTarget.FINANCIAL_REMINDERS ->
                                HisabKitabDestination.FinancialReminders.createRoute(pendingNotificationNav.targetId)
                            NotificationDeepLinkTarget.SECURITY_SETTINGS ->
                                HisabKitabDestination.SecuritySettings.route
                            NotificationDeepLinkTarget.REPORTS ->
                                HisabKitabDestination.Reports.route
                        }
                        navController.navigate(route) {
                            launchSingleTop = true
                        }
                        onConsumePendingNotificationNav(pendingNotificationNav)
                    }
                }

                val startDestination = if (mainUiState.preferences.hasCompletedOnboarding) {
                    HisabKitabDestination.HomeDashboard.route
                } else {
                    HisabKitabDestination.Welcome.route
                }

                val showTopLevelChrome = topLevelNavItems.any { it.destination.route == currentRoute }

                val onTopLevelNavigate: (HisabKitabDestination) -> Unit = { destination ->
                    navController.navigate(destination.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                val drawerItems = listOf(
                    Triple("Home", Icons.Rounded.Home, HisabKitabDestination.HomeDashboard.route),
                    Triple("Customize Dashboard", Icons.Rounded.DashboardCustomize, HisabKitabDestination.DashboardCustomization.route),
                    Triple("Transactions", Icons.AutoMirrored.Rounded.ReceiptLong, HisabKitabDestination.Transactions.route),
                    Triple("Recurring", Icons.Rounded.EventRepeat, HisabKitabDestination.RecurringTransactions.createRoute()),
                    Triple("Financial Reminders", Icons.Rounded.Alarm, HisabKitabDestination.FinancialReminders.createRoute()),
                    Triple("Wallets", Icons.Rounded.AccountBalanceWallet, HisabKitabDestination.Wallets.route),
                    Triple("Savings", Icons.Rounded.Savings, HisabKitabDestination.Savings.route),
                    Triple("Pocket Money", Icons.Rounded.Payments, HisabKitabDestination.PocketMoney.route),
                    Triple("Budgets", Icons.Rounded.PieChart, HisabKitabDestination.Budgets.route),
                    Triple("Categories & Sources", Icons.Rounded.Category, HisabKitabDestination.CategoriesAndSources.createRoute(0)),
                    Triple("Reports", Icons.Rounded.BarChart, HisabKitabDestination.Reports.route),
                    Triple("Backup & Restore", Icons.Rounded.Backup, HisabKitabDestination.BackupRestore.route),
                    Triple("Notifications", Icons.Rounded.NotificationsActive, HisabKitabDestination.NotificationSettings.route),
                    Triple("Security & App Lock", Icons.Rounded.Security, HisabKitabDestination.SecuritySettings.route),
                    Triple("Settings", Icons.Rounded.Settings, HisabKitabDestination.Settings.route)
                )

                ModalNavigationDrawer(
                    drawerState = drawerState,
                    gesturesEnabled = showTopLevelChrome && !sec.isLocked,
                    drawerContent = {
                        ModalDrawerSheet(
                            drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            drawerContentColor = MaterialTheme.colorScheme.onSurface
                        ) {
                            Spacer(modifier = Modifier.height(16.dp))
                            HisabKitabBrandHeader(
                                badgeSize = 40.dp,
                                titleColor = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                            )
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                drawerItems.forEach { (label, icon, targetRoute) ->
                                    val selected = currentRoute == targetRoute ||
                                        (targetRoute.startsWith("recurring_transactions") &&
                                            currentRoute?.startsWith("recurring_transactions") == true) ||
                                        (targetRoute.startsWith("financial_reminders") &&
                                            currentRoute?.startsWith("financial_reminders") == true) ||
                                        (targetRoute.startsWith("categories_and_sources") &&
                                            currentRoute?.startsWith("categories_and_sources") == true)
                                    NavigationDrawerItem(
                                        label = { Text(label) },
                                        selected = selected,
                                        icon = { Icon(imageVector = icon, contentDescription = label) },
                                        onClick = {
                                            coroutineScope.launch { drawerState.close() }
                                            val topLevelDest = topLevelNavItems.firstOrNull {
                                                it.destination.route == targetRoute
                                            }?.destination
                                            if (topLevelDest != null) {
                                                onTopLevelNavigate(topLevelDest)
                                            } else {
                                                navController.navigate(targetRoute) {
                                                    launchSingleTop = true
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .padding(horizontal = 12.dp)
                                            .testTag("drawer_item_${label.lowercase().replace(' ', '_')}")
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                        }
                    }
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useNavigationRail = maxWidth >= 600.dp

                        Scaffold(
                            modifier = Modifier.fillMaxSize(),
                            containerColor = MaterialTheme.colorScheme.background,
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            bottomBar = {
                                if (showTopLevelChrome && !useNavigationRail) {
                                    HisabKitabBottomBar(
                                        currentRoute = currentRoute,
                                        onNavigate = onTopLevelNavigate
                                    )
                                }
                            }
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                if (showTopLevelChrome && useNavigationRail) {
                                    HisabKitabNavigationRail(
                                        currentRoute = currentRoute,
                                        onNavigate = onTopLevelNavigate
                                    )
                                }

                                HisabKitabNavHost(
                                    navController = navController,
                                    startDestination = startDestination,
                                    viewModelFactory = viewModelFactory,
                                    onOpenDrawer = { coroutineScope.launch { drawerState.open() } },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Security Lock Gate sits above ALL app screens, drawer, and loading states when locked
        if (sec.isLocked) {
            LockScreen(
                uiState = securityUiState,
                onSubmitPin = { pin -> securityViewModel.submitUnlockPin(pin) },
                onBiometricOutcome = { outcome -> securityViewModel.onBiometricPromptOutcome(outcome) },
                onBiometricInvalidated = { securityViewModel.onBiometricEnrollmentInvalidated() },
                onToggleLanguage = securityViewModel::toggleLanguage
            )
        } else if (privacyShieldActive && sec.appLockEnabled) {
            val shieldLabels = SecurityStrings.forLanguage(securityUiState.language)
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("privacy_shield_overlay"),
                color = MaterialTheme.colorScheme.background
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = shieldLabels.privacyShieldTitle,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = shieldLabels.privacyShieldTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = shieldLabels.privacyShieldSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
