package com.hisabkitab.app.navigation

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.hisabkitab.app.models.BudgetType
import com.hisabkitab.app.models.OnboardingStep
import com.hisabkitab.app.models.ReportSection
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.ui.screens.AddEditBudgetScreen
import com.hisabkitab.app.ui.screens.AddEditRecurringScreen
import com.hisabkitab.app.ui.screens.AddEditSavingsGoalScreen
import com.hisabkitab.app.ui.screens.AddEditTransactionScreen
import com.hisabkitab.app.ui.screens.AddEditWalletScreen
import com.hisabkitab.app.ui.screens.BackupHistoryScreen
import com.hisabkitab.app.ui.screens.BackupRestoreScreen
import com.hisabkitab.app.ui.screens.BudgetDetailsScreen
import com.hisabkitab.app.ui.screens.BudgetListScreen
import com.hisabkitab.app.ui.screens.BudgetSettingsScreen
import com.hisabkitab.app.ui.screens.BudgetsScreen
import com.hisabkitab.app.ui.screens.CategoriesAndSourcesScreen
import com.hisabkitab.app.ui.screens.CustomReportBuilderScreen
import com.hisabkitab.app.ui.screens.DashboardCustomizationScreen
import com.hisabkitab.app.ui.screens.ExpensesScreen
import com.hisabkitab.app.ui.screens.FinancialRemindersScreen
import com.hisabkitab.app.ui.screens.HomeDashboardScreen
import com.hisabkitab.app.ui.screens.IncomeScreen
import com.hisabkitab.app.ui.screens.NotificationSettingsScreen
import com.hisabkitab.app.ui.screens.OnboardingScreen
import com.hisabkitab.app.ui.screens.PinSetupScreen
import com.hisabkitab.app.ui.screens.PocketMoneyActionScreen
import com.hisabkitab.app.ui.screens.PocketMoneyHistoryScreen
import com.hisabkitab.app.ui.screens.PocketMoneyScreen
import com.hisabkitab.app.ui.screens.RecurringTransactionsScreen
import com.hisabkitab.app.ui.screens.ReportHistoryScreen
import com.hisabkitab.app.ui.screens.ReportSectionDetailScreen
import com.hisabkitab.app.ui.screens.ReportsScreen
import com.hisabkitab.app.ui.screens.SavingsGoalDetailsScreen
import com.hisabkitab.app.ui.screens.SavingsHistoryScreen
import com.hisabkitab.app.ui.screens.SavingsScreen
import com.hisabkitab.app.ui.screens.SavingsTransferScreen
import com.hisabkitab.app.ui.screens.SecuritySettingsScreen
import com.hisabkitab.app.ui.screens.SettingsScreen
import com.hisabkitab.app.ui.screens.TransactionsScreen
import com.hisabkitab.app.ui.screens.WalletDetailsScreen
import com.hisabkitab.app.ui.screens.WalletsScreen
import com.hisabkitab.app.viewmodels.AddEditBudgetViewModel
import com.hisabkitab.app.viewmodels.AddEditRecurringViewModel
import com.hisabkitab.app.viewmodels.AddEditTransactionViewModel
import com.hisabkitab.app.viewmodels.AppViewModelFactory
import com.hisabkitab.app.viewmodels.BackupRestoreViewModel
import com.hisabkitab.app.viewmodels.BudgetDetailsViewModel
import com.hisabkitab.app.viewmodels.BudgetListViewModel
import com.hisabkitab.app.viewmodels.BudgetSettingsViewModel
import com.hisabkitab.app.viewmodels.BudgetsDashboardViewModel
import com.hisabkitab.app.viewmodels.CategoriesViewModel
import com.hisabkitab.app.viewmodels.CustomReportBuilderViewModel
import com.hisabkitab.app.viewmodels.DashboardCustomizationViewModel
import com.hisabkitab.app.viewmodels.FinancialRemindersViewModel
import com.hisabkitab.app.viewmodels.HomeViewModel
import com.hisabkitab.app.viewmodels.NotificationSettingsViewModel
import com.hisabkitab.app.viewmodels.OnboardingViewModel
import com.hisabkitab.app.viewmodels.PinFlowMode
import com.hisabkitab.app.viewmodels.PocketMoneyActionMode
import com.hisabkitab.app.viewmodels.PocketMoneyActionViewModel
import com.hisabkitab.app.viewmodels.PocketMoneyDashboardViewModel
import com.hisabkitab.app.viewmodels.PocketMoneyHistoryViewModel
import com.hisabkitab.app.viewmodels.RecurringTransactionsViewModel
import com.hisabkitab.app.viewmodels.ReportHistoryViewModel
import com.hisabkitab.app.viewmodels.ReportsViewModel
import com.hisabkitab.app.viewmodels.SavingsGoalDetailsViewModel
import com.hisabkitab.app.viewmodels.SavingsGoalEditorViewModel
import com.hisabkitab.app.viewmodels.SavingsHistoryViewModel
import com.hisabkitab.app.viewmodels.SavingsTransferMode
import com.hisabkitab.app.viewmodels.SavingsTransferViewModel
import com.hisabkitab.app.viewmodels.SavingsViewModel
import com.hisabkitab.app.viewmodels.SecurityViewModel
import com.hisabkitab.app.viewmodels.SettingsViewModel
import com.hisabkitab.app.viewmodels.TransactionsViewModel
import com.hisabkitab.app.viewmodels.WalletDetailsViewModel
import com.hisabkitab.app.viewmodels.WalletEditorViewModel
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.viewmodels.WalletsViewModel

@Composable
fun HisabKitabNavHost(
    navController: NavHostController,
    startDestination: String,
    viewModelFactory: AppViewModelFactory,
    onOpenDrawer: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val navigateToDestination: (HisabKitabDestination) -> Unit = { destination ->
        val isTopLevel = topLevelNavItems.any { it.destination == destination }
        if (isTopLevel) {
            navController.navigate(destination.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        } else if (destination == HisabKitabDestination.RecurringTransactions) {
            navController.navigate(HisabKitabDestination.RecurringTransactions.createRoute()) {
                launchSingleTop = true
            }
        } else if (destination == HisabKitabDestination.CategoriesAndSources) {
            navController.navigate(HisabKitabDestination.CategoriesAndSources.createRoute(0)) {
                launchSingleTop = true
            }
        } else {
            navController.navigate(destination.route) {
                launchSingleTop = true
            }
        }
    }

    val appearance = LocalHisabKitabAppearance.current

    NavHost(
        navController = navController,
        startDestination = startDestination,
        modifier = modifier,
        enterTransition = { if (appearance.reducedAnimations) EnterTransition.None else fadeIn() },
        exitTransition = { if (appearance.reducedAnimations) ExitTransition.None else fadeOut() }
    ) {
        composable(HisabKitabDestination.Welcome.route) {
            val onboardingViewModel: OnboardingViewModel = viewModel(factory = viewModelFactory)
            val onboardingState by onboardingViewModel.uiState.collectAsStateWithLifecycle()
            val activity = LocalContext.current as? Activity
            val appLockActive by rememberUpdatedState(onboardingState.securityState.appLockEnabled)

            DisposableEffect(activity, onboardingState.currentStep) {
                if (onboardingState.currentStep == OnboardingStep.SECURITY) {
                    activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else if (!appLockActive) {
                    activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
                onDispose {
                    if (activity != null && !appLockActive) {
                        activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
            }

            OnboardingScreen(
                uiState = onboardingState,
                onExitReplay = { navController.popBackStack() },
                onBackStep = onboardingViewModel::goBack,
                onAdvanceFromWelcome = onboardingViewModel::advanceFromWelcome,
                onLanguageSelected = onboardingViewModel::selectLanguage,
                onAdvanceFromLanguage = onboardingViewModel::advanceFromLanguage,
                onThemeSelected = onboardingViewModel::selectTheme,
                onAdvanceFromTheme = onboardingViewModel::advanceFromTheme,
                onCurrencySelected = onboardingViewModel::selectCurrency,
                onDateFormatSelected = onboardingViewModel::selectDateFormat,
                onAdvanceFromCurrencyDate = onboardingViewModel::advanceFromCurrencyDate,
                onWalletTypeSelected = onboardingViewModel::onWalletTypeSelected,
                onWalletNameChanged = onboardingViewModel::onWalletNameChanged,
                onWalletOpeningBalanceChanged = onboardingViewModel::onWalletOpeningBalanceChanged,
                onSaveWalletAndContinue = onboardingViewModel::saveWalletAndContinue,
                onSkipWallet = onboardingViewModel::skipWalletStep,
                onSavingsGoalNameChanged = onboardingViewModel::onSavingsGoalNameChanged,
                onSavingsGoalTargetChanged = onboardingViewModel::onSavingsGoalTargetChanged,
                onSavingsGoalDeadlineSelected = onboardingViewModel::onSavingsGoalDeadlineSelected,
                onSavingsAutoAllocationEnabledChanged = onboardingViewModel::onSavingsAutoAllocationEnabledChanged,
                onSavingsAllocationModeSelected = onboardingViewModel::onSavingsAllocationModeSelected,
                onSavingsCalculationMethodSelected = onboardingViewModel::onSavingsCalculationMethodSelected,
                onSavingsPercentageChanged = onboardingViewModel::onSavingsPercentageChanged,
                onSavingsFixedRupeesChanged = onboardingViewModel::onSavingsFixedRupeesChanged,
                onSaveSavingsAndContinue = onboardingViewModel::saveSavingsAndContinue,
                onSkipSavings = onboardingViewModel::skipSavingsStep,
                onMonthlyBudgetAmountChanged = onboardingViewModel::onMonthlyBudgetAmountChanged,
                onEnableCategoryBudgetChanged = onboardingViewModel::onEnableCategoryBudgetChanged,
                onCategoryBudgetNameChanged = onboardingViewModel::onCategoryBudgetNameChanged,
                onCategoryBudgetAmountChanged = onboardingViewModel::onCategoryBudgetAmountChanged,
                onToggleBudgetCategory = onboardingViewModel::onToggleBudgetCategory,
                onToggleBudgetAlertThreshold = onboardingViewModel::onToggleBudgetAlertThreshold,
                onBudgetExceededAlertsChanged = onboardingViewModel::onBudgetExceededAlertsChanged,
                onSaveBudgetAndContinue = onboardingViewModel::saveBudgetAndContinue,
                onSkipBudget = onboardingViewModel::skipBudgetStep,
                onPinLengthSelected = onboardingViewModel::onPinLengthSelected,
                onPinDigitsChanged = onboardingViewModel::onPinDigitsChanged,
                onConfirmPinDigitsChanged = onboardingViewModel::onConfirmPinDigitsChanged,
                onToggleShowPin = onboardingViewModel::toggleShowPin,
                onEnableFingerprintToggled = onboardingViewModel::onEnableFingerprintToggled,
                onSaveSecurityAndContinue = onboardingViewModel::saveSecurityAndContinue,
                onSkipSecurity = onboardingViewModel::skipSecurityStep,
                onDashboardLayoutSelected = onboardingViewModel::selectDashboardLayout,
                onSaveDashboardAndContinue = onboardingViewModel::saveDashboardAndContinue,
                onSkipDashboard = onboardingViewModel::skipDashboardStep,
                onFinishSetup = {
                    onboardingViewModel.finishOnboarding {
                        if (onboardingState.isReplayingFromSettings) {
                            navController.popBackStack()
                        } else {
                            navController.navigate(HisabKitabDestination.HomeDashboard.route) {
                                popUpTo(HisabKitabDestination.Welcome.route) {
                                    inclusive = true
                                }
                                launchSingleTop = true
                            }
                        }
                    }
                }
            )
        }

        composable(HisabKitabDestination.HomeDashboard.route) {
            val homeViewModel: HomeViewModel = viewModel(factory = viewModelFactory)
            val uiState by homeViewModel.uiState.collectAsStateWithLifecycle()
            HomeDashboardScreen(
                uiState = uiState,
                onNavigate = navigateToDestination,
                onNavigateRoute = { route ->
                    navController.navigate(route) {
                        launchSingleTop = true
                    }
                },
                onAddTransactionClick = { initialType ->
                    navController.navigate(
                        HisabKitabDestination.TransactionEditor.createAddRoute(initialType)
                    ) {
                        launchSingleTop = true
                    }
                },
                onEditTransactionClick = { txId ->
                    navController.navigate(
                        HisabKitabDestination.TransactionEditor.createEditRoute(txId)
                    ) {
                        launchSingleTop = true
                    }
                },
                onWalletClick = { walletId ->
                    navController.navigate(HisabKitabDestination.WalletDetails.createRoute(walletId)) {
                        launchSingleTop = true
                    }
                },
                onAddWalletClick = {
                    navController.navigate(HisabKitabDestination.WalletEditor.createAddRoute()) {
                        launchSingleTop = true
                    }
                },
                onOpenDrawer = onOpenDrawer,
                onOpenCustomizationClick = {
                    navController.navigate(HisabKitabDestination.DashboardCustomization.route) {
                        launchSingleTop = true
                    }
                },
                onSwitchLayout = homeViewModel::switchActiveLayout,
                onToggleLanguage = homeViewModel::toggleLanguage,
                onToggleReorderMode = homeViewModel::toggleReorderMode,
                onCommitCardOrder = homeViewModel::reorderVisibleCards,
                onMoveCardOffset = homeViewModel::moveVisibleCardByOffset,
                onHideCard = homeViewModel::hideCard,
                onSelectSpendingCategory = homeViewModel::selectSpendingCategory,
                onSelectIncomeSource = homeViewModel::selectIncomeSource,
                onClearFeedback = homeViewModel::clearFeedback
            )
        }

        composable(HisabKitabDestination.Transactions.route) {
            val transactionsViewModel: TransactionsViewModel = viewModel(factory = viewModelFactory)
            val uiState by transactionsViewModel.uiState.collectAsStateWithLifecycle()
            val pendingUndo by transactionsViewModel.pendingUndo.collectAsStateWithLifecycle()

            TransactionsScreen(
                uiState = uiState,
                pendingUndo = pendingUndo,
                onAddTransactionClick = {
                    navController.navigate(
                        HisabKitabDestination.TransactionEditor.createAddRoute()
                    ) {
                        launchSingleTop = true
                    }
                },
                onEditTransactionClick = { txId ->
                    navController.navigate(
                        HisabKitabDestination.TransactionEditor.createEditRoute(txId)
                    ) {
                        launchSingleTop = true
                    }
                },
                onDeleteTransactionClick = transactionsViewModel::deleteTransactionWithUndo,
                onUndoDeleteClick = transactionsViewModel::undoPendingDelete,
                onDismissUndoSnackbar = transactionsViewModel::finalizePendingDeleteNow,
                onViewModeChanged = transactionsViewModel::setViewMode,
                onSearchQueryChanged = transactionsViewModel::onSearchQueryChanged,
                onTypeFilterChanged = transactionsViewModel::onTypeFilterChanged,
                onWalletFilterChanged = transactionsViewModel::onWalletFilterChanged,
                onCategoryFilterChanged = transactionsViewModel::onCategoryFilterChanged,
                onDateRangeChanged = transactionsViewModel::onDateRangeChanged,
                onClearAllFilters = transactionsViewModel::clearAllFilters,
                onCalendarDateSelected = transactionsViewModel::selectCalendarDate,
                onPreviousMonth = transactionsViewModel::previousMonth,
                onNextMonth = transactionsViewModel::nextMonth,
                onOpenRecurringClick = {
                    navController.navigate(HisabKitabDestination.RecurringTransactions.createRoute()) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = HisabKitabDestination.TransactionEditor.route,
            arguments = listOf(
                navArgument(HisabKitabDestination.TransactionEditor.ARG_TRANSACTION_ID) {
                    type = NavType.LongType
                    defaultValue = HisabKitabDestination.TransactionEditor.NO_TRANSACTION_ID
                },
                navArgument(HisabKitabDestination.TransactionEditor.ARG_TYPE) {
                    type = NavType.StringType
                    defaultValue = TransactionType.EXPENSE.name
                }
            )
        ) { backStackEntry ->
            val rawTxId = backStackEntry.arguments
                ?.getLong(HisabKitabDestination.TransactionEditor.ARG_TRANSACTION_ID)
                ?: HisabKitabDestination.TransactionEditor.NO_TRANSACTION_ID
            val editingTransactionId = rawTxId.takeIf { it > 0L }
            val rawType = backStackEntry.arguments
                ?.getString(HisabKitabDestination.TransactionEditor.ARG_TYPE)
            val initialType = TransactionType.entries.firstOrNull { it.name == rawType }
                ?: TransactionType.EXPENSE

            val editorViewModel: AddEditTransactionViewModel = viewModel(
                factory = viewModelFactory.transactionEditorFactory(
                    transactionId = editingTransactionId,
                    initialType = initialType
                )
            )
            val uiState by editorViewModel.uiState.collectAsStateWithLifecycle()

            AddEditTransactionScreen(
                uiState = uiState,
                onBackClick = { navController.popBackStack() },
                onEntryModeChanged = editorViewModel::onEntryModeChanged,
                onTypeSelected = editorViewModel::onTypeSelected,
                onAmountChanged = editorViewModel::onAmountChanged,
                onCategorySelected = editorViewModel::onCategorySelected,
                onIncomeSourceSelected = editorViewModel::onIncomeSourceSelected,
                onManageCatalogClick = { tab ->
                    navController.navigate(HisabKitabDestination.CategoriesAndSources.createRoute(tab)) {
                        launchSingleTop = true
                    }
                },
                onWalletSelected = editorViewModel::onWalletSelected,
                onDateSelected = editorViewModel::onDateSelected,
                onDescriptionChanged = editorViewModel::onDescriptionChanged,
                onCreateWalletClick = {
                    navController.navigate(HisabKitabDestination.WalletEditor.createAddRoute()) {
                        launchSingleTop = true
                    }
                },
                onSaveClick = {
                    editorViewModel.onSaveRequested {
                        navController.popBackStack()
                    }
                },
                onConfirmEditPreview = {
                    editorViewModel.confirmEditPreview {
                        navController.popBackStack()
                    }
                },
                onDismissEditPreview = editorViewModel::dismissEditPreview,
                onConfirmOverdraftProceed = {
                    editorViewModel.confirmOverdraftProceed {
                        navController.popBackStack()
                    }
                },
                onDismissOverdraftWarning = editorViewModel::dismissOverdraftWarning,
                onConfirmPendingAllocation = {
                    editorViewModel.confirmPendingAllocation {
                        navController.popBackStack()
                    }
                },
                onSkipPendingAllocation = {
                    editorViewModel.skipPendingAllocation {
                        navController.popBackStack()
                    }
                },
                onConfirmPendingPocketMoneyAllocation = {
                    editorViewModel.confirmPendingPocketMoneyAllocation {
                        navController.popBackStack()
                    }
                },
                onSkipPendingPocketMoneyAllocation = {
                    editorViewModel.skipPendingPocketMoneyAllocation {
                        navController.popBackStack()
                    }
                },
                onDismissAutoAllocationNotice = {
                    editorViewModel.dismissAutoAllocationNotice {
                        navController.popBackStack()
                    }
                },
                onDismissBudgetAlertNotice = {
                    editorViewModel.dismissBudgetAlertNotice {
                        navController.popBackStack()
                    }
                }
            )
        }

        composable(HisabKitabDestination.Income.route) {
            val homeViewModel: HomeViewModel = viewModel(factory = viewModelFactory)
            val transactionsViewModel: TransactionsViewModel = viewModel(factory = viewModelFactory)
            LaunchedEffect(Unit) {
                transactionsViewModel.onTypeFilterChanged(TransactionType.INCOME)
            }
            val homeUiState by homeViewModel.uiState.collectAsStateWithLifecycle()
            val transactionsUiState by transactionsViewModel.uiState.collectAsStateWithLifecycle()
            val pendingUndo by transactionsViewModel.pendingUndo.collectAsStateWithLifecycle()

            IncomeScreen(
                homeUiState = homeUiState,
                transactionsUiState = transactionsUiState,
                pendingUndo = pendingUndo,
                onAddIncomeClick = {
                    navController.navigate(
                        HisabKitabDestination.TransactionEditor.createAddRoute(TransactionType.INCOME)
                    ) {
                        launchSingleTop = true
                    }
                },
                onEditTransactionClick = { txId ->
                    navController.navigate(
                        HisabKitabDestination.TransactionEditor.createEditRoute(txId)
                    ) {
                        launchSingleTop = true
                    }
                },
                onDeleteTransactionClick = transactionsViewModel::deleteTransactionWithUndo,
                onUndoDeleteClick = transactionsViewModel::undoPendingDelete,
                onDismissUndoSnackbar = transactionsViewModel::finalizePendingDeleteNow,
                onNavigate = navigateToDestination,
                onBackClick = { navController.popBackStack() },
                onOpenCategoriesTab = { tab ->
                    navController.navigate(HisabKitabDestination.CategoriesAndSources.createRoute(tab)) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(HisabKitabDestination.Expenses.route) {
            val homeViewModel: HomeViewModel = viewModel(factory = viewModelFactory)
            val transactionsViewModel: TransactionsViewModel = viewModel(factory = viewModelFactory)
            LaunchedEffect(Unit) {
                transactionsViewModel.onTypeFilterChanged(TransactionType.EXPENSE)
            }
            val homeUiState by homeViewModel.uiState.collectAsStateWithLifecycle()
            val transactionsUiState by transactionsViewModel.uiState.collectAsStateWithLifecycle()
            val pendingUndo by transactionsViewModel.pendingUndo.collectAsStateWithLifecycle()

            ExpensesScreen(
                homeUiState = homeUiState,
                transactionsUiState = transactionsUiState,
                pendingUndo = pendingUndo,
                onAddExpenseClick = {
                    navController.navigate(
                        HisabKitabDestination.TransactionEditor.createAddRoute(TransactionType.EXPENSE)
                    ) {
                        launchSingleTop = true
                    }
                },
                onEditTransactionClick = { txId ->
                    navController.navigate(
                        HisabKitabDestination.TransactionEditor.createEditRoute(txId)
                    ) {
                        launchSingleTop = true
                    }
                },
                onDeleteTransactionClick = transactionsViewModel::deleteTransactionWithUndo,
                onUndoDeleteClick = transactionsViewModel::undoPendingDelete,
                onDismissUndoSnackbar = transactionsViewModel::finalizePendingDeleteNow,
                onNavigate = navigateToDestination,
                onBackClick = { navController.popBackStack() },
                onOpenExpenseCategories = {
                    navController.navigate(HisabKitabDestination.CategoriesAndSources.createRoute(2)) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(HisabKitabDestination.Savings.route) {
            val savingsViewModel: SavingsViewModel = viewModel(factory = viewModelFactory)
            val uiState by savingsViewModel.uiState.collectAsStateWithLifecycle()
            val deleteDialogState by savingsViewModel.deleteDialogState.collectAsStateWithLifecycle()

            SavingsScreen(
                uiState = uiState,
                deleteDialogState = deleteDialogState,
                onBackClick = { navController.popBackStack() },
                onEnsureSavingsWalletClick = savingsViewModel::ensureDefaultSavingsWallet,
                onAddSavingsClick = { goalId ->
                    navController.navigate(HisabKitabDestination.SavingsContribution.createRoute(goalId)) {
                        launchSingleTop = true
                    }
                },
                onWithdrawClick = { goalId ->
                    navController.navigate(HisabKitabDestination.SavingsWithdrawal.createRoute(goalId)) {
                        launchSingleTop = true
                    }
                },
                onCreateGoalClick = {
                    navController.navigate(HisabKitabDestination.SavingsGoalEditor.createAddRoute()) {
                        launchSingleTop = true
                    }
                },
                onGoalClick = { goalId ->
                    navController.navigate(HisabKitabDestination.SavingsGoalDetails.createRoute(goalId)) {
                        launchSingleTop = true
                    }
                },
                onTogglePauseGoal = savingsViewModel::togglePauseResumeGoal,
                onUpdateOverallTarget = savingsViewModel::updateOverallTarget,
                onClearTargetError = savingsViewModel::clearTargetError,
                onClearStatusMessage = savingsViewModel::clearStatusMessage,
                onOpenHistoryClick = {
                    navController.navigate(HisabKitabDestination.SavingsHistory.route) {
                        launchSingleTop = true
                    }
                },
                onOpenAutoSaveSettingsClick = {
                    navigateToDestination(HisabKitabDestination.Settings)
                },
                onConfirmDeleteGoal = savingsViewModel::confirmDeleteGoal,
                onDismissDeleteGoal = savingsViewModel::dismissDeleteGoalDialog
            )
        }

        composable(
            route = HisabKitabDestination.SavingsGoalDetails.route,
            arguments = listOf(
                navArgument(HisabKitabDestination.SavingsGoalDetails.ARG_GOAL_ID) {
                    type = NavType.LongType
                }
            )
        ) { backStackEntry ->
            val goalId = backStackEntry.arguments
                ?.getLong(HisabKitabDestination.SavingsGoalDetails.ARG_GOAL_ID)
                ?: return@composable
            val detailsViewModel: SavingsGoalDetailsViewModel = viewModel(
                factory = viewModelFactory.savingsGoalDetailsFactory(goalId)
            )
            val uiState by detailsViewModel.uiState.collectAsStateWithLifecycle()
            val deleteDialogState by detailsViewModel.deleteDialogState.collectAsStateWithLifecycle()

            SavingsGoalDetailsScreen(
                uiState = uiState,
                deleteDialogState = deleteDialogState,
                onBackClick = { navController.popBackStack() },
                onEditClick = { editGoalId ->
                    navController.navigate(HisabKitabDestination.SavingsGoalEditor.createEditRoute(editGoalId)) {
                        launchSingleTop = true
                    }
                },
                onContributeClick = { targetGoalId ->
                    navController.navigate(HisabKitabDestination.SavingsContribution.createRoute(targetGoalId)) {
                        launchSingleTop = true
                    }
                },
                onWithdrawClick = { sourceGoalId ->
                    navController.navigate(HisabKitabDestination.SavingsWithdrawal.createRoute(sourceGoalId)) {
                        launchSingleTop = true
                    }
                },
                onTogglePauseClick = detailsViewModel::togglePauseResume,
                onMarkCompletedClick = detailsViewModel::markCompleted,
                onDeleteRequest = detailsViewModel::requestDelete,
                onConfirmDelete = {
                    detailsViewModel.confirmDelete {
                        navController.popBackStack()
                    }
                },
                onDismissDelete = detailsViewModel::dismissDeleteDialog
            )
        }

        composable(
            route = HisabKitabDestination.SavingsGoalEditor.route,
            arguments = listOf(
                navArgument(HisabKitabDestination.SavingsGoalEditor.ARG_GOAL_ID) {
                    type = NavType.LongType
                    defaultValue = HisabKitabDestination.SavingsGoalEditor.NO_GOAL_ID
                }
            )
        ) { backStackEntry ->
            val rawGoalId = backStackEntry.arguments
                ?.getLong(HisabKitabDestination.SavingsGoalEditor.ARG_GOAL_ID)
                ?: HisabKitabDestination.SavingsGoalEditor.NO_GOAL_ID
            val editingGoalId = rawGoalId.takeIf { it > 0L }
            val editorViewModel: SavingsGoalEditorViewModel = viewModel(
                factory = viewModelFactory.savingsGoalEditorFactory(editingGoalId)
            )
            val uiState by editorViewModel.uiState.collectAsStateWithLifecycle()

            AddEditSavingsGoalScreen(
                uiState = uiState,
                onBackClick = { navController.popBackStack() },
                onNameChanged = editorViewModel::onNameChanged,
                onTargetAmountChanged = editorViewModel::onTargetAmountChanged,
                onDeadlineChanged = editorViewModel::onDeadlineChanged,
                onIconSelected = editorViewModel::onIconSelected,
                onColorSelected = editorViewModel::onColorSelected,
                onDescriptionChanged = editorViewModel::onDescriptionChanged,
                onSaveClick = {
                    editorViewModel.saveGoal {
                        navController.popBackStack()
                    }
                }
            )
        }

        composable(
            route = HisabKitabDestination.SavingsContribution.route,
            arguments = listOf(
                navArgument(HisabKitabDestination.SavingsContribution.ARG_GOAL_ID) {
                    type = NavType.LongType
                    defaultValue = HisabKitabDestination.SavingsContribution.NO_GOAL_ID
                }
            )
        ) { backStackEntry ->
            val rawGoalId = backStackEntry.arguments
                ?.getLong(HisabKitabDestination.SavingsContribution.ARG_GOAL_ID)
                ?: HisabKitabDestination.SavingsContribution.NO_GOAL_ID
            val initialGoalId = rawGoalId.takeIf { it > 0L }
            val transferViewModel: SavingsTransferViewModel = viewModel(
                factory = viewModelFactory.savingsTransferFactory(
                    mode = SavingsTransferMode.CONTRIBUTION,
                    goalId = initialGoalId
                )
            )
            val uiState by transferViewModel.uiState.collectAsStateWithLifecycle()

            SavingsTransferScreen(
                uiState = uiState,
                onBackClick = { navController.popBackStack() },
                onWithdrawalMethodChanged = transferViewModel::onWithdrawalMethodChanged,
                onUseGeneralSavingsSourceChanged = transferViewModel::onUseGeneralSavingsSourceChanged,
                onWalletSelected = transferViewModel::onWalletSelected,
                onScopeSelected = transferViewModel::onScopeSelected,
                onGoalSelected = transferViewModel::onGoalSelected,
                onAmountChanged = transferViewModel::onAmountChanged,
                onDateSelected = transferViewModel::onDateSelected,
                onDescriptionChanged = transferViewModel::onDescriptionChanged,
                onReviewClick = transferViewModel::requestConfirmation,
                onConfirmTransfer = {
                    transferViewModel.confirmTransfer {
                        navController.popBackStack()
                    }
                },
                onDismissConfirmation = transferViewModel::dismissConfirmation
            )
        }

        composable(
            route = HisabKitabDestination.SavingsWithdrawal.route,
            arguments = listOf(
                navArgument(HisabKitabDestination.SavingsWithdrawal.ARG_GOAL_ID) {
                    type = NavType.LongType
                    defaultValue = HisabKitabDestination.SavingsWithdrawal.NO_GOAL_ID
                }
            )
        ) { backStackEntry ->
            val rawGoalId = backStackEntry.arguments
                ?.getLong(HisabKitabDestination.SavingsWithdrawal.ARG_GOAL_ID)
                ?: HisabKitabDestination.SavingsWithdrawal.NO_GOAL_ID
            val initialGoalId = rawGoalId.takeIf { it > 0L }
            val transferViewModel: SavingsTransferViewModel = viewModel(
                factory = viewModelFactory.savingsTransferFactory(
                    mode = SavingsTransferMode.WITHDRAWAL,
                    goalId = initialGoalId
                )
            )
            val uiState by transferViewModel.uiState.collectAsStateWithLifecycle()

            SavingsTransferScreen(
                uiState = uiState,
                onBackClick = { navController.popBackStack() },
                onWithdrawalMethodChanged = transferViewModel::onWithdrawalMethodChanged,
                onUseGeneralSavingsSourceChanged = transferViewModel::onUseGeneralSavingsSourceChanged,
                onWalletSelected = transferViewModel::onWalletSelected,
                onScopeSelected = transferViewModel::onScopeSelected,
                onGoalSelected = transferViewModel::onGoalSelected,
                onAmountChanged = transferViewModel::onAmountChanged,
                onDateSelected = transferViewModel::onDateSelected,
                onDescriptionChanged = transferViewModel::onDescriptionChanged,
                onReviewClick = transferViewModel::requestConfirmation,
                onConfirmTransfer = {
                    transferViewModel.confirmTransfer {
                        navController.popBackStack()
                    }
                },
                onDismissConfirmation = transferViewModel::dismissConfirmation
            )
        }

        composable(HisabKitabDestination.SavingsHistory.route) {
            val historyViewModel: SavingsHistoryViewModel = viewModel(factory = viewModelFactory)
            val uiState by historyViewModel.uiState.collectAsStateWithLifecycle()

            SavingsHistoryScreen(
                uiState = uiState,
                onBackClick = { navController.popBackStack() },
                onSearchQueryChanged = historyViewModel::onSearchQueryChanged,
                onActivityTypeChanged = historyViewModel::onActivityTypeChanged,
                onGoalFilterChanged = historyViewModel::onGoalFilterChanged,
                onDateRangeChanged = historyViewModel::onDateRangeChanged,
                onClearAllFilters = historyViewModel::clearAllFilters
            )
        }

        composable(HisabKitabDestination.PocketMoney.route) {
            val pmViewModel: PocketMoneyDashboardViewModel = viewModel(factory = viewModelFactory)
            val uiState by pmViewModel.uiState.collectAsStateWithLifecycle()

            PocketMoneyScreen(
                uiState = uiState,
                onBackClick = { navController.popBackStack() },
                onLanguageSelected = pmViewModel::setLanguage,
                onOpenAction = { mode, subWalletId ->
                    navController.navigate(
                        HisabKitabDestination.PocketMoneyAction.createRoute(mode.name, subWalletId)
                    ) {
                        launchSingleTop = true
                    }
                },
                onOpenHistory = {
                    navController.navigate(HisabKitabDestination.PocketMoneyHistory.route) {
                        launchSingleTop = true
                    }
                },
                onOpenAutoRulesSettings = {
                    navigateToDestination(HisabKitabDestination.Settings)
                },
                onCreateSubWallet = pmViewModel::createSubWallet,
                onUpdateSubWallet = pmViewModel::updateSubWallet,
                onToggleSubWalletActive = pmViewModel::toggleSubWalletActive,
                onRequestDeleteSubWallet = pmViewModel::requestDeleteSubWallet,
                onConfirmDeleteSubWallet = pmViewModel::confirmDeleteSubWallet,
                onDismissDeleteSubWallet = pmViewModel::dismissDeleteSubWalletDialog,
                onClearFeedback = pmViewModel::clearFeedback
            )
        }

        composable(
            route = HisabKitabDestination.PocketMoneyAction.route,
            arguments = listOf(
                navArgument(HisabKitabDestination.PocketMoneyAction.ARG_MODE) {
                    type = NavType.StringType
                    defaultValue = PocketMoneyActionMode.ALLOCATE.name
                },
                navArgument(HisabKitabDestination.PocketMoneyAction.ARG_SUB_WALLET_ID) {
                    type = NavType.LongType
                    defaultValue = HisabKitabDestination.PocketMoneyAction.NO_SUB_WALLET_ID
                }
            )
        ) { backStackEntry ->
            val rawMode = backStackEntry.arguments
                ?.getString(HisabKitabDestination.PocketMoneyAction.ARG_MODE)
            val mode = PocketMoneyActionMode.entries.firstOrNull { it.name == rawMode }
                ?: PocketMoneyActionMode.ALLOCATE
            val rawSubId = backStackEntry.arguments
                ?.getLong(HisabKitabDestination.PocketMoneyAction.ARG_SUB_WALLET_ID)
                ?: HisabKitabDestination.PocketMoneyAction.NO_SUB_WALLET_ID
            val subId = rawSubId.takeIf { it > 0L }

            val actionViewModel: PocketMoneyActionViewModel = viewModel(
                factory = viewModelFactory.pocketMoneyActionFactory(mode, subId)
            )
            val uiState by actionViewModel.uiState.collectAsStateWithLifecycle()

            PocketMoneyActionScreen(
                uiState = uiState,
                onBackClick = { navController.popBackStack() },
                onAmountChanged = actionViewModel::onAmountChanged,
                onAvailableWalletSelected = actionViewModel::onAvailableWalletSelected,
                onAllocateTargetScopeSelected = actionViewModel::onAllocateTargetScopeSelected,
                onAllocateTargetSubWalletSelected = actionViewModel::onAllocateTargetSubWalletSelected,
                onFromEndpointSelected = actionViewModel::onFromEndpointSelected,
                onToEndpointSelected = actionViewModel::onToEndpointSelected,
                onReturnTargetSelected = actionViewModel::onReturnTargetSelected,
                onCategorySelected = actionViewModel::onCategorySelected,
                onSpendEntryModeChanged = actionViewModel::onSpendEntryModeChanged,
                onDateSelected = actionViewModel::onDateSelected,
                onDescriptionChanged = actionViewModel::onDescriptionChanged,
                onReviewClick = actionViewModel::requestConfirmationPreview,
                onConfirmPreview = {
                    actionViewModel.confirmPreviewAction {
                        navController.popBackStack()
                    }
                },
                onDismissPreview = actionViewModel::dismissPreview,
                onSubmitSpending = {
                    actionViewModel.submitSpending {
                        navController.popBackStack()
                    }
                }
            )
        }

        composable(HisabKitabDestination.PocketMoneyHistory.route) {
            val historyViewModel: PocketMoneyHistoryViewModel = viewModel(factory = viewModelFactory)
            val uiState by historyViewModel.uiState.collectAsStateWithLifecycle()

            PocketMoneyHistoryScreen(
                uiState = uiState,
                onBackClick = { navController.popBackStack() },
                onSearchQueryChanged = historyViewModel::onSearchQueryChanged,
                onActivityTypeChanged = historyViewModel::onActivityTypeChanged,
                onWalletFilterChanged = historyViewModel::onWalletFilterChanged,
                onDateRangeChanged = historyViewModel::onDateRangeChanged,
                onClearAllFilters = historyViewModel::clearAllFilters,
                onRequestEditActivity = historyViewModel::requestEditActivity,
                onEditAmountChanged = historyViewModel::updateEditAmount,
                onEditCategoryChanged = historyViewModel::updateEditCategory,
                onEditDateChanged = historyViewModel::updateEditDate,
                onEditDescriptionChanged = historyViewModel::updateEditDescription,
                onSaveEditActivity = historyViewModel::saveEditedActivity,
                onDismissEditActivity = historyViewModel::dismissEditDialog,
                onRequestDeleteActivity = historyViewModel::requestDeleteActivity,
                onConfirmDeleteActivity = historyViewModel::confirmDeleteActivity,
                onDismissDeleteActivity = historyViewModel::dismissDeleteDialog,
                onClearFeedback = historyViewModel::clearFeedback
            )
        }

        composable(HisabKitabDestination.Budgets.route) {
            val dashboardViewModel: BudgetsDashboardViewModel = viewModel(factory = viewModelFactory)
            val uiState by dashboardViewModel.uiState.collectAsStateWithLifecycle()

            BudgetsScreen(
                uiState = uiState,
                onBackClick = { navController.popBackStack() },
                onCreateBudgetClick = { type ->
                    navController.navigate(HisabKitabDestination.BudgetEditor.createAddRoute(type)) {
                        launchSingleTop = true
                    }
                },
                onOpenOverallBudgetClick = { existingOverallId ->
                    if (existingOverallId != null) {
                        navController.navigate(HisabKitabDestination.BudgetDetails.createRoute(existingOverallId)) {
                            launchSingleTop = true
                        }
                    } else {
                        navController.navigate(HisabKitabDestination.BudgetEditor.createAddRoute(BudgetType.OVERALL)) {
                            launchSingleTop = true
                        }
                    }
                },
                onViewAllBudgetsClick = {
                    navController.navigate(HisabKitabDestination.BudgetList.route) {
                        launchSingleTop = true
                    }
                },
                onBudgetClick = { budgetId ->
                    navController.navigate(HisabKitabDestination.BudgetDetails.createRoute(budgetId)) {
                        launchSingleTop = true
                    }
                },
                onOpenBudgetSettingsClick = {
                    navController.navigate(HisabKitabDestination.BudgetSettings.route) {
                        launchSingleTop = true
                    }
                },
                onTogglePauseResume = dashboardViewModel::togglePauseResume,
                onMarkAllAlertsRead = dashboardViewModel::markAllAlertsRead,
                onMarkAlertRead = dashboardViewModel::markAlertRead,
                onEditTransactionClick = { txId ->
                    navController.navigate(HisabKitabDestination.TransactionEditor.createEditRoute(txId)) {
                        launchSingleTop = true
                    }
                },
                onClearActionFeedback = dashboardViewModel::clearActionFeedback
            )
        }

        composable(HisabKitabDestination.BudgetList.route) {
            val listViewModel: BudgetListViewModel = viewModel(factory = viewModelFactory)
            val uiState by listViewModel.uiState.collectAsStateWithLifecycle()

            BudgetListScreen(
                uiState = uiState,
                onBackClick = { navController.popBackStack() },
                onCreateBudgetClick = {
                    navController.navigate(HisabKitabDestination.BudgetEditor.createAddRoute(BudgetType.CATEGORY)) {
                        launchSingleTop = true
                    }
                },
                onBudgetClick = { budgetId ->
                    navController.navigate(HisabKitabDestination.BudgetDetails.createRoute(budgetId)) {
                        launchSingleTop = true
                    }
                },
                onOpenSettingsClick = {
                    navController.navigate(HisabKitabDestination.BudgetSettings.route) {
                        launchSingleTop = true
                    }
                },
                onStatusFilterSelected = listViewModel::onStatusFilterSelected,
                onTypeFilterSelected = listViewModel::onTypeFilterSelected,
                onSearchQueryChanged = listViewModel::onSearchQueryChanged,
                onSetBudgetStatus = listViewModel::setBudgetStatus,
                onDeleteBudget = listViewModel::deleteBudget,
                onClearActionFeedback = listViewModel::clearActionFeedback
            )
        }

        composable(
            route = HisabKitabDestination.BudgetDetails.route,
            arguments = listOf(
                navArgument(HisabKitabDestination.BudgetDetails.ARG_BUDGET_ID) {
                    type = NavType.LongType
                }
            )
        ) { backStackEntry ->
            val budgetId = backStackEntry.arguments
                ?.getLong(HisabKitabDestination.BudgetDetails.ARG_BUDGET_ID)
                ?: return@composable
            val detailsViewModel: BudgetDetailsViewModel = viewModel(
                factory = viewModelFactory.budgetDetailsFactory(budgetId)
            )
            val uiState by detailsViewModel.uiState.collectAsStateWithLifecycle()

            BudgetDetailsScreen(
                uiState = uiState,
                onBackClick = { navController.popBackStack() },
                onEditClick = { editBudgetId ->
                    navController.navigate(HisabKitabDestination.BudgetEditor.createEditRoute(editBudgetId)) {
                        launchSingleTop = true
                    }
                },
                onSetStatus = detailsViewModel::setStatus,
                onDeleteBudget = {
                    detailsViewModel.deleteBudget {
                        navController.popBackStack()
                    }
                },
                onReassignExpenseToBudget = detailsViewModel::reassignExpenseToBudget,
                onEditTransactionClick = { txId ->
                    navController.navigate(HisabKitabDestination.TransactionEditor.createEditRoute(txId)) {
                        launchSingleTop = true
                    }
                },
                onClearActionFeedback = detailsViewModel::clearActionFeedback
            )
        }

        composable(
            route = HisabKitabDestination.BudgetEditor.route,
            arguments = listOf(
                navArgument(HisabKitabDestination.BudgetEditor.ARG_BUDGET_ID) {
                    type = NavType.LongType
                    defaultValue = HisabKitabDestination.BudgetEditor.NO_BUDGET_ID
                },
                navArgument(HisabKitabDestination.BudgetEditor.ARG_TYPE) {
                    type = NavType.StringType
                    defaultValue = BudgetType.CATEGORY.name
                }
            )
        ) { backStackEntry ->
            val rawBudgetId = backStackEntry.arguments
                ?.getLong(HisabKitabDestination.BudgetEditor.ARG_BUDGET_ID)
                ?: HisabKitabDestination.BudgetEditor.NO_BUDGET_ID
            val editingBudgetId = rawBudgetId.takeIf { it > 0L }
            val rawType = backStackEntry.arguments
                ?.getString(HisabKitabDestination.BudgetEditor.ARG_TYPE)
            val initialType = BudgetType.entries.firstOrNull { it.name == rawType }
                ?: BudgetType.CATEGORY

            val editorViewModel: AddEditBudgetViewModel = viewModel(
                factory = viewModelFactory.budgetEditorFactory(
                    budgetId = editingBudgetId,
                    initialBudgetType = initialType
                )
            )
            val uiState by editorViewModel.uiState.collectAsStateWithLifecycle()

            AddEditBudgetScreen(
                uiState = uiState,
                onBackClick = { navController.popBackStack() },
                onBudgetTypeSelected = editorViewModel::onBudgetTypeSelected,
                onNameChanged = editorViewModel::onNameChanged,
                onAmountChanged = editorViewModel::onAmountChanged,
                onPeriodTypeSelected = editorViewModel::onPeriodTypeSelected,
                onStartDateSelected = editorViewModel::onStartDateSelected,
                onEndDateSelected = editorViewModel::onEndDateSelected,
                onToggleCategory = editorViewModel::onToggleCategory,
                onToggleExcludedWallet = editorViewModel::onToggleExcludedWallet,
                onRolloverModeSelected = editorViewModel::onRolloverModeSelected,
                onOverlapModeSelected = editorViewModel::onOverlapModeSelected,
                onUseFinancialYearChanged = editorViewModel::onUseFinancialYearChanged,
                onIconSelected = editorViewModel::onIconSelected,
                onColorSelected = editorViewModel::onColorSelected,
                onDescriptionChanged = editorViewModel::onDescriptionChanged,
                onManageCategoriesClick = {
                    navController.navigate(HisabKitabDestination.CategoriesAndSources.createRoute(2)) {
                        launchSingleTop = true
                    }
                },
                onSaveClick = {
                    editorViewModel.saveBudget {
                        navController.popBackStack()
                    }
                }
            )
        }

        composable(HisabKitabDestination.BudgetSettings.route) {
            val settingsViewModel: BudgetSettingsViewModel = viewModel(factory = viewModelFactory)
            val uiState by settingsViewModel.uiState.collectAsStateWithLifecycle()

            BudgetSettingsScreen(
                uiState = uiState,
                onBackClick = { navController.popBackStack() },
                onDefaultRolloverChanged = settingsViewModel::onDefaultRolloverChanged,
                onDefaultOverlapChanged = settingsViewModel::onDefaultOverlapChanged,
                onDefaultPeriodChanged = settingsViewModel::onDefaultPeriodChanged,
                onToggleExcludedWallet = settingsViewModel::onToggleExcludedWallet,
                onToggleAlertLevel = settingsViewModel::onToggleAlertLevel,
                onRemoveAlertLevel = settingsViewModel::onRemoveAlertLevel,
                onNewThresholdInputChanged = settingsViewModel::onNewThresholdInputChanged,
                onAddAlertLevel = settingsViewModel::onAddAlertLevel,
                onExceededAlertsToggled = settingsViewModel::onExceededAlertsToggled,
                onNotificationsToggled = settingsViewModel::onNotificationsToggled,
                onFinancialYearStartMonthChanged = settingsViewModel::onFinancialYearStartMonthChanged,
                onSaveSettings = settingsViewModel::saveSettings,
                onClearFeedback = settingsViewModel::clearFeedback
            )
        }

        composable(HisabKitabDestination.Wallets.route) {
            val walletsViewModel: WalletsViewModel = viewModel(factory = viewModelFactory)
            val uiState by walletsViewModel.uiState.collectAsStateWithLifecycle()
            WalletsScreen(
                uiState = uiState,
                onAddWalletClick = {
                    navController.navigate(HisabKitabDestination.WalletEditor.createAddRoute()) {
                        launchSingleTop = true
                    }
                },
                onWalletClick = { walletId ->
                    navController.navigate(HisabKitabDestination.WalletDetails.createRoute(walletId)) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = HisabKitabDestination.WalletDetails.route,
            arguments = listOf(
                navArgument(HisabKitabDestination.WalletDetails.ARG_WALLET_ID) {
                    type = NavType.LongType
                }
            )
        ) { backStackEntry ->
            val walletId = backStackEntry.arguments
                ?.getLong(HisabKitabDestination.WalletDetails.ARG_WALLET_ID)
                ?: return@composable
            val detailsViewModel: WalletDetailsViewModel = viewModel(
                factory = viewModelFactory.walletDetailsFactory(walletId)
            )
            val uiState by detailsViewModel.uiState.collectAsStateWithLifecycle()
            val deleteDialogState by detailsViewModel.deleteDialogState.collectAsStateWithLifecycle()

            WalletDetailsScreen(
                uiState = uiState,
                deleteDialogState = deleteDialogState,
                onBackClick = { navController.popBackStack() },
                onEditClick = { editId ->
                    navController.navigate(HisabKitabDestination.WalletEditor.createEditRoute(editId)) {
                        launchSingleTop = true
                    }
                },
                onToggleActive = detailsViewModel::toggleActiveStatus,
                onDeleteRequest = detailsViewModel::requestDelete,
                onDeleteConfirm = { walletName ->
                    detailsViewModel.confirmDelete(walletName) {
                        navController.popBackStack()
                    }
                },
                onDeleteDismiss = detailsViewModel::dismissDeleteDialog
            )
        }

        composable(
            route = HisabKitabDestination.WalletEditor.route,
            arguments = listOf(
                navArgument(HisabKitabDestination.WalletEditor.ARG_WALLET_ID) {
                    type = NavType.LongType
                    defaultValue = HisabKitabDestination.WalletEditor.NO_WALLET_ID
                }
            )
        ) { backStackEntry ->
            val rawWalletId = backStackEntry.arguments
                ?.getLong(HisabKitabDestination.WalletEditor.ARG_WALLET_ID)
                ?: HisabKitabDestination.WalletEditor.NO_WALLET_ID
            val editingWalletId = rawWalletId.takeIf { it > 0L }
            val editorViewModel: WalletEditorViewModel = viewModel(
                factory = viewModelFactory.walletEditorFactory(editingWalletId)
            )
            val uiState by editorViewModel.uiState.collectAsStateWithLifecycle()

            AddEditWalletScreen(
                uiState = uiState,
                onBackClick = { navController.popBackStack() },
                onNameChanged = editorViewModel::onNameChanged,
                onWalletTypeSelected = editorViewModel::onWalletTypeSelected,
                onOpeningBalanceChanged = editorViewModel::onOpeningBalanceChanged,
                onIconSelected = editorViewModel::onIconSelected,
                onColorSelected = editorViewModel::onColorSelected,
                onActiveChanged = editorViewModel::onActiveChanged,
                onSaveClick = {
                    editorViewModel.saveWallet {
                        navController.popBackStack()
                    }
                }
            )
        }

        composable(HisabKitabDestination.Reports.route) {
            val reportsViewModel: ReportsViewModel = viewModel(factory = viewModelFactory)
            val uiState by reportsViewModel.uiState.collectAsStateWithLifecycle()

            ReportsScreen(
                uiState = uiState,
                onPeriodTypeSelected = reportsViewModel::setPeriodType,
                onStepPeriod = reportsViewModel::stepPeriod,
                onCustomRangeSelected = reportsViewModel::setCustomDateRange,
                onComparisonModeSelected = reportsViewModel::setComparisonMode,
                onCustomComparisonSelected = reportsViewModel::setCustomComparisonRange,
                onLanguageSelected = reportsViewModel::setReportLanguage,
                onToggleWalletFilter = reportsViewModel::toggleWalletFilter,
                onToggleIncomeSourceFilter = reportsViewModel::toggleIncomeSourceFilter,
                onClearFilters = reportsViewModel::clearWalletAndCategoryFilters,
                onSelectChartBucket = reportsViewModel::selectChartBucket,
                onSelectCategoryDrilldown = reportsViewModel::selectCategoryDrilldown,
                onRefreshClick = reportsViewModel::refreshAnalytics,
                onExportClick = { fmt ->
                    reportsViewModel.exportReport(
                        format = fmt,
                        sections = ReportSection.entries.toSet()
                    )
                },
                onOpenSectionDetail = { section ->
                    navController.navigate(HisabKitabDestination.ReportSectionDetail.createRoute(section)) {
                        launchSingleTop = true
                    }
                },
                onOpenCustomBuilder = {
                    navController.navigate(HisabKitabDestination.CustomReportBuilder.createNewRoute()) {
                        launchSingleTop = true
                    }
                },
                onOpenHistory = {
                    navController.navigate(HisabKitabDestination.ReportHistory.route) {
                        launchSingleTop = true
                    }
                },
                onOpenBudgetDetails = { budgetId ->
                    navController.navigate(HisabKitabDestination.BudgetDetails.createRoute(budgetId)) {
                        launchSingleTop = true
                    }
                },
                onDismissPreview = reportsViewModel::dismissPreview,
                onClearFeedback = reportsViewModel::clearFeedback
            )
        }

        composable(
            route = HisabKitabDestination.ReportSectionDetail.route,
            arguments = listOf(
                navArgument(HisabKitabDestination.ReportSectionDetail.ARG_SECTION) {
                    type = NavType.StringType
                }
            )
        ) { backStackEntry ->
            val rawSection = backStackEntry.arguments?.getString(HisabKitabDestination.ReportSectionDetail.ARG_SECTION)
            val section = ReportSection.entries.firstOrNull { it.name == rawSection } ?: ReportSection.OVERVIEW
            val parentEntry = remember(backStackEntry) {
                runCatching { navController.getBackStackEntry(HisabKitabDestination.Reports.route) }.getOrNull()
            }
            val reportsViewModel: ReportsViewModel = if (parentEntry != null) {
                viewModel(parentEntry, factory = viewModelFactory)
            } else {
                viewModel(factory = viewModelFactory)
            }
            val uiState by reportsViewModel.uiState.collectAsStateWithLifecycle()

            ReportSectionDetailScreen(
                section = section,
                uiState = uiState,
                onBackClick = { navController.popBackStack() },
                onPeriodTypeSelected = reportsViewModel::setPeriodType,
                onStepPeriod = reportsViewModel::stepPeriod,
                onCustomRangeSelected = reportsViewModel::setCustomDateRange,
                onComparisonModeSelected = reportsViewModel::setComparisonMode,
                onCustomComparisonSelected = reportsViewModel::setCustomComparisonRange,
                onLanguageSelected = reportsViewModel::setReportLanguage,
                onSelectChartBucket = reportsViewModel::selectChartBucket,
                onSelectCategoryDrilldown = reportsViewModel::selectCategoryDrilldown,
                onSelectIncomeSourceDrilldown = reportsViewModel::selectIncomeSourceDrilldown,
                onExportSection = { fmt, sec ->
                    reportsViewModel.exportReport(
                        format = fmt,
                        sections = setOf(ReportSection.OVERVIEW, sec),
                        customTitle = "HisabKitab — ${sec.label}"
                    )
                },
                onOpenBudgetDetails = { budgetId ->
                    navController.navigate(HisabKitabDestination.BudgetDetails.createRoute(budgetId)) {
                        launchSingleTop = true
                    }
                },
                onDismissPreview = reportsViewModel::dismissPreview,
                onClearFeedback = reportsViewModel::clearFeedback
            )
        }

        composable(
            route = HisabKitabDestination.CustomReportBuilder.route,
            arguments = listOf(
                navArgument(HisabKitabDestination.CustomReportBuilder.ARG_CONFIG_ID) {
                    type = NavType.LongType
                    defaultValue = HisabKitabDestination.CustomReportBuilder.NO_CONFIG_ID
                }
            )
        ) { backStackEntry ->
            val rawId = backStackEntry.arguments
                ?.getLong(HisabKitabDestination.CustomReportBuilder.ARG_CONFIG_ID)
                ?: HisabKitabDestination.CustomReportBuilder.NO_CONFIG_ID
            val configId = rawId.takeIf { it > 0L }
            val builderViewModel: CustomReportBuilderViewModel = viewModel(
                factory = viewModelFactory.customReportBuilderFactory(configId)
            )
            val uiState by builderViewModel.uiState.collectAsStateWithLifecycle()

            CustomReportBuilderScreen(
                uiState = uiState,
                onBackClick = { navController.popBackStack() },
                onConfigNameChanged = builderViewModel::onConfigNameChanged,
                onStatementTitleChanged = builderViewModel::onStatementTitleChanged,
                onPersonalNameChanged = builderViewModel::onPersonalNameChanged,
                onIncludePersonalDetailsChanged = builderViewModel::onIncludePersonalDetailsChanged,
                onToggleSection = builderViewModel::toggleSection,
                onToggleWallet = builderViewModel::toggleWallet,
                onToggleCategory = builderViewModel::toggleCategory,
                onToggleIncomeSource = builderViewModel::toggleIncomeSource,
                onPeriodTypeSelected = builderViewModel::onPeriodTypeSelected,
                onCustomRangeSelected = builderViewModel::onCustomDateRangeSelected,
                onComparisonModeSelected = builderViewModel::onComparisonModeSelected,
                onExportFormatSelected = builderViewModel::onExportFormatSelected,
                onLanguageSelected = builderViewModel::onLanguageSelected,
                onLoadConfiguration = builderViewModel::loadConfiguration,
                onSaveConfiguration = builderViewModel::saveConfiguration,
                onDeleteConfiguration = builderViewModel::deleteConfiguration,
                onResetDraft = builderViewModel::resetDraft,
                onImportCustomLogo = builderViewModel::importCustomLogo,
                onClearCustomLogo = builderViewModel::clearCustomLogo,
                onGenerateReport = builderViewModel::generateCustomReport,
                onDismissPreview = builderViewModel::dismissPreview,
                onClearFeedback = builderViewModel::clearFeedback
            )
        }

        composable(HisabKitabDestination.ReportHistory.route) {
            val historyViewModel: ReportHistoryViewModel = viewModel(factory = viewModelFactory)
            val uiState by historyViewModel.uiState.collectAsStateWithLifecycle()

            ReportHistoryScreen(
                uiState = uiState,
                onBackClick = { navController.popBackStack() },
                onPreviewEntry = historyViewModel::previewHistoryEntry,
                onReExportEntry = historyViewModel::reExportEntry,
                onDeleteEntry = historyViewModel::deleteHistoryEntry,
                onUpdateRetentionPolicy = historyViewModel::updateRetentionPolicy,
                onUpdateSchedulePreferences = historyViewModel::updateSchedulePreferences,
                onGenerateSummaryNow = historyViewModel::generateSummaryNow,
                onDismissPreview = historyViewModel::dismissPreview,
                onClearFeedback = historyViewModel::clearFeedback
            )
        }

        composable(
            route = HisabKitabDestination.RecurringTransactions.route,
            arguments = listOf(
                navArgument(HisabKitabDestination.RecurringTransactions.ARG_EXECUTION_ID) {
                    type = NavType.LongType
                    defaultValue = HisabKitabDestination.RecurringTransactions.NO_EXECUTION_ID
                }
            )
        ) { backStackEntry ->
            val rawExecId = backStackEntry.arguments
                ?.getLong(HisabKitabDestination.RecurringTransactions.ARG_EXECUTION_ID)
                ?: HisabKitabDestination.RecurringTransactions.NO_EXECUTION_ID
            val initialExecutionId = rawExecId.takeIf { it > 0L }

            val recurringViewModel: RecurringTransactionsViewModel = viewModel(
                factory = viewModelFactory.recurringDashboardFactory(initialExecutionId)
            )
            val uiState by recurringViewModel.uiState.collectAsStateWithLifecycle()

            RecurringTransactionsScreen(
                uiState = uiState,
                onBackClick = { navController.popBackStack() },
                onAddRecurringClick = {
                    navController.navigate(HisabKitabDestination.RecurringEditor.createAddRoute()) {
                        launchSingleTop = true
                    }
                },
                onEditRecurringClick = { recurringId ->
                    navController.navigate(HisabKitabDestination.RecurringEditor.createEditRoute(recurringId)) {
                        launchSingleTop = true
                    }
                },
                onSelectTab = recurringViewModel::selectTab,
                onSelectStatusFilter = recurringViewModel::selectStatusFilter,
                onLanguageSelected = recurringViewModel::setLanguage,
                onCheckDueNowClick = recurringViewModel::reconcileNow,
                onPauseSchedule = recurringViewModel::pauseSchedule,
                onResumeSchedule = recurringViewModel::resumeSchedule,
                onSwitchRecordingMethod = recurringViewModel::switchRecordingMethod,
                onUpdateNextDueDate = recurringViewModel::updateNextDueDate,
                onDeleteSchedule = recurringViewModel::deleteSchedule,
                onConfirmReminder = recurringViewModel::confirmReminder,
                onSkipReminder = recurringViewModel::skipReminder,
                onSnoozeReminder = recurringViewModel::snoozeReminder,
                onRetryFailedExecution = recurringViewModel::retryFailedExecution,
                onClearMessages = recurringViewModel::clearMessages
            )
        }

        composable(
            route = HisabKitabDestination.RecurringEditor.route,
            arguments = listOf(
                navArgument(HisabKitabDestination.RecurringEditor.ARG_RECURRING_ID) {
                    type = NavType.LongType
                    defaultValue = HisabKitabDestination.RecurringEditor.NO_RECURRING_ID
                },
                navArgument(HisabKitabDestination.RecurringEditor.ARG_TYPE) {
                    type = NavType.StringType
                    defaultValue = TransactionType.EXPENSE.name
                }
            )
        ) { backStackEntry ->
            val rawId = backStackEntry.arguments
                ?.getLong(HisabKitabDestination.RecurringEditor.ARG_RECURRING_ID)
                ?: HisabKitabDestination.RecurringEditor.NO_RECURRING_ID
            val editingRecurringId = rawId.takeIf { it > 0L }
            val rawType = backStackEntry.arguments
                ?.getString(HisabKitabDestination.RecurringEditor.ARG_TYPE)
            val initialType = TransactionType.entries.firstOrNull { it.name == rawType }
                ?: TransactionType.EXPENSE

            val editorViewModel: AddEditRecurringViewModel = viewModel(
                factory = viewModelFactory.recurringEditorFactory(
                    recurringId = editingRecurringId,
                    initialType = initialType
                )
            )
            val uiState by editorViewModel.uiState.collectAsStateWithLifecycle()

            AddEditRecurringScreen(
                uiState = uiState,
                onBackClick = { navController.popBackStack() },
                onTitleChanged = editorViewModel::onTitleChanged,
                onTypeSelected = editorViewModel::onTypeSelected,
                onAmountChanged = editorViewModel::onAmountChanged,
                onCategorySelected = editorViewModel::onCategorySelected,
                onIncomeSourceSelected = editorViewModel::onIncomeSourceSelected,
                onManageCatalogClick = { tab ->
                    navController.navigate(HisabKitabDestination.CategoriesAndSources.createRoute(tab)) {
                        launchSingleTop = true
                    }
                },
                onWalletSelected = editorViewModel::onWalletSelected,
                onDescriptionChanged = editorViewModel::onDescriptionChanged,
                onFrequencySelected = editorViewModel::onFrequencySelected,
                onCustomIntervalChanged = editorViewModel::onCustomIntervalChanged,
                onCustomUnitSelected = editorViewModel::onCustomUnitSelected,
                onToggleWeekday = editorViewModel::onToggleWeekday,
                onDayOfMonthSelected = editorViewModel::onDayOfMonthSelected,
                onMonthOfYearSelected = editorViewModel::onMonthOfYearSelected,
                onStartDateSelected = editorViewModel::onStartDateSelected,
                onEndDateSelected = editorViewModel::onEndDateSelected,
                onNextDueDateOverrideSelected = editorViewModel::onNextDueDateOverrideSelected,
                onRecordingMethodSelected = editorViewModel::onRecordingMethodSelected,
                onReminderEnabledChanged = editorViewModel::onReminderEnabledChanged,
                onReminderTimeChanged = editorViewModel::onReminderTimeChanged,
                onSoundEnabledChanged = editorViewModel::onSoundEnabledChanged,
                onPausedChanged = editorViewModel::onPausedChanged,
                onSaveClick = {
                    editorViewModel.saveSchedule {
                        navController.popBackStack()
                    }
                }
            )
        }

        composable(
            route = HisabKitabDestination.CategoriesAndSources.route,
            arguments = listOf(
                navArgument(HisabKitabDestination.CategoriesAndSources.ARG_TAB) {
                    type = NavType.IntType
                    defaultValue = 0
                }
            )
        ) { backStackEntry ->
            val tabIndex = backStackEntry.arguments
                ?.getInt(HisabKitabDestination.CategoriesAndSources.ARG_TAB)
                ?: 0
            val categoriesViewModel: CategoriesViewModel = viewModel(
                factory = viewModelFactory.categoriesFactory(tabIndex)
            )
            val uiState by categoriesViewModel.uiState.collectAsStateWithLifecycle()

            CategoriesAndSourcesScreen(
                uiState = uiState,
                onBackClick = { navController.popBackStack() },
                onSelectTab = categoriesViewModel::selectTab,
                onSearchQueryChanged = categoriesViewModel::onSearchQueryChanged,
                onSelectStatusFilter = categoriesViewModel::selectStatusFilter,
                onLanguageSelected = categoriesViewModel::setLanguage,
                onOpenAddDialog = categoriesViewModel::openAddDialog,
                onOpenEditCategory = categoriesViewModel::openEditCategoryDialog,
                onOpenEditIncomeSource = categoriesViewModel::openEditIncomeSourceDialog,
                onEditorNameChanged = categoriesViewModel::onEditorNameChanged,
                onEditorDescriptionChanged = categoriesViewModel::onEditorDescriptionChanged,
                onEditorIconSelected = categoriesViewModel::onEditorIconSelected,
                onEditorColorSelected = categoriesViewModel::onEditorColorSelected,
                onEditorActiveChanged = categoriesViewModel::onEditorActiveChanged,
                onSaveEditor = categoriesViewModel::saveEditor,
                onDismissEditor = categoriesViewModel::dismissEditorDialog,
                onToggleCategoryActive = categoriesViewModel::toggleCategoryActive,
                onToggleIncomeSourceActive = categoriesViewModel::toggleIncomeSourceActive,
                onRequestDeleteCategory = categoriesViewModel::requestDeleteCategory,
                onRequestDeleteIncomeSource = categoriesViewModel::requestDeleteIncomeSource,
                onSelectReassignmentTarget = categoriesViewModel::onSelectReassignmentTarget,
                onDeactivateInsteadOfDelete = categoriesViewModel::confirmDeactivateInsteadOfDelete,
                onReassignAndDelete = categoriesViewModel::confirmReassignAndDelete,
                onDeleteKeepingSnapshots = categoriesViewModel::confirmDeleteKeepingSnapshots,
                onDismissSafeDelete = categoriesViewModel::dismissSafeDeleteDialog,
                onClearMessages = categoriesViewModel::clearMessages
            )
        }

        composable(HisabKitabDestination.BackupRestore.route) {
            val backupViewModel: BackupRestoreViewModel = viewModel(factory = viewModelFactory)
            val uiState by backupViewModel.uiState.collectAsStateWithLifecycle()

            BackupRestoreScreen(
                uiState = uiState,
                suggestedBackupFileName = backupViewModel::suggestBackupFileName,
                onBackClick = { navController.popBackStack() },
                onToggleLanguage = backupViewModel::toggleLanguage,
                onBackupDestinationPicked = backupViewModel::createBackupToUri,
                onRestoreSourcePicked = { uri -> backupViewModel.inspectBackupForRestore(uri) },
                onConfirmManualBackupBeforeRestore = backupViewModel::dismissRestoreConfirmation,
                onConfirmRestore = backupViewModel::confirmRestore,
                onDismissRestoreDialog = backupViewModel::dismissRestoreConfirmation,
                onOpenHistoryScreen = {
                    navController.navigate(HisabKitabDestination.BackupHistory.route) {
                        launchSingleTop = true
                    }
                },
                onVerifyHistoryEntry = backupViewModel::verifyHistoryEntry,
                onOpenDetails = backupViewModel::openDetails,
                onDismissDetails = backupViewModel::dismissDetails,
                onRequestDeleteHistory = backupViewModel::requestDeleteHistoryEntry,
                onConfirmDeleteHistory = backupViewModel::confirmDeleteHistoryEntry,
                onDismissDeleteHistory = backupViewModel::dismissDeleteHistoryDialog,
                onShareEntry = backupViewModel::prepareShare,
                onShareIntentLaunched = backupViewModel::consumePendingShare,
                onClearFeedback = backupViewModel::clearFeedback
            )
        }

        composable(HisabKitabDestination.BackupHistory.route) { backStackEntry ->
            val parentEntry = remember(backStackEntry) {
                runCatching { navController.getBackStackEntry(HisabKitabDestination.BackupRestore.route) }.getOrNull()
            }
            val backupViewModel: BackupRestoreViewModel = if (parentEntry != null) {
                viewModel(parentEntry, factory = viewModelFactory)
            } else {
                viewModel(factory = viewModelFactory)
            }
            val uiState by backupViewModel.uiState.collectAsStateWithLifecycle()

            BackupHistoryScreen(
                uiState = uiState,
                suggestedBackupFileName = backupViewModel::suggestBackupFileName,
                onBackClick = { navController.popBackStack() },
                onToggleLanguage = backupViewModel::toggleLanguage,
                onBackupDestinationPicked = backupViewModel::createBackupToUri,
                onVerifyHistoryEntry = backupViewModel::verifyHistoryEntry,
                onOpenDetails = backupViewModel::openDetails,
                onDismissDetails = backupViewModel::dismissDetails,
                onRequestDeleteHistory = backupViewModel::requestDeleteHistoryEntry,
                onConfirmDeleteHistory = backupViewModel::confirmDeleteHistoryEntry,
                onDismissDeleteHistory = backupViewModel::dismissDeleteHistoryDialog,
                onShareEntry = backupViewModel::prepareShare,
                onShareIntentLaunched = backupViewModel::consumePendingShare
            )
        }

        composable(HisabKitabDestination.SecuritySettings.route) {
            val securityViewModel: SecurityViewModel = viewModel(factory = viewModelFactory)
            val secUiState by securityViewModel.uiState.collectAsStateWithLifecycle()

            SecuritySettingsScreen(
                uiState = secUiState,
                onBackClick = { navController.popBackStack() },
                onToggleLanguage = securityViewModel::toggleLanguage,
                onSetupPinClick = {
                    navController.navigate(
                        HisabKitabDestination.PinFlow.createRoute(PinFlowMode.SETUP.name)
                    ) { launchSingleTop = true }
                },
                onChangePinClick = {
                    navController.navigate(
                        HisabKitabDestination.PinFlow.createRoute(PinFlowMode.CHANGE.name)
                    ) { launchSingleTop = true }
                },
                onDisableLockClick = {
                    navController.navigate(
                        HisabKitabDestination.PinFlow.createRoute(PinFlowMode.DISABLE.name)
                    ) { launchSingleTop = true }
                },
                onFingerprintToggle = securityViewModel::setFingerprintEnabled,
                onFingerprintVerificationError = securityViewModel::reportFingerprintSetupError,
                onTimeoutSelected = securityViewModel::setAutoLockTimeout,
                onLockNowClick = securityViewModel::lockNow
            )
        }

        composable(
            route = HisabKitabDestination.PinFlow.route,
            arguments = listOf(
                navArgument(HisabKitabDestination.PinFlow.ARG_MODE) {
                    type = NavType.StringType
                    defaultValue = PinFlowMode.SETUP.name
                }
            )
        ) { backStackEntry ->
            val modeArg = backStackEntry.arguments?.getString(HisabKitabDestination.PinFlow.ARG_MODE)
            val mode = runCatching { PinFlowMode.valueOf(modeArg ?: PinFlowMode.SETUP.name) }
                .getOrDefault(PinFlowMode.SETUP)
            val securityViewModel: SecurityViewModel = viewModel(factory = viewModelFactory)
            val secUiState by securityViewModel.uiState.collectAsStateWithLifecycle()
            val latestAppLockEnabled by rememberUpdatedState(secUiState.securityState.appLockEnabled)
            val activity = LocalContext.current as? Activity

            DisposableEffect(activity) {
                activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                onDispose {
                    if (activity != null && !latestAppLockEnabled) {
                        activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
            }

            PinSetupScreen(
                mode = mode,
                uiState = secUiState,
                onVerifyCurrentPin = securityViewModel::verifyCurrentPin,
                onSetupPin = securityViewModel::setupPin,
                onChangePin = securityViewModel::changePin,
                onDisableAppLock = securityViewModel::disableAppLock,
                onCompleted = { navController.popBackStack() },
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(
            route = HisabKitabDestination.FinancialReminders.route,
            arguments = listOf(
                navArgument(HisabKitabDestination.FinancialReminders.ARG_REMINDER_ID) {
                    type = NavType.LongType
                    defaultValue = HisabKitabDestination.FinancialReminders.NO_REMINDER_ID
                }
            )
        ) { backStackEntry ->
            val rawReminderId = backStackEntry.arguments
                ?.getLong(HisabKitabDestination.FinancialReminders.ARG_REMINDER_ID)
                ?: HisabKitabDestination.FinancialReminders.NO_REMINDER_ID
            val initialReminderId = rawReminderId.takeIf { it > 0L }
            val remindersViewModel: FinancialRemindersViewModel = viewModel(
                factory = viewModelFactory.financialRemindersFactory(initialReminderId)
            )
            val remindersUiState by remindersViewModel.uiState.collectAsStateWithLifecycle()

            FinancialRemindersScreen(
                uiState = remindersUiState,
                onBackClick = { navController.popBackStack() },
                onToggleLanguage = remindersViewModel::toggleLanguage,
                onSelectTab = remindersViewModel::selectTab,
                onOpenNewEditor = remindersViewModel::openNewReminderEditor,
                onOpenEditEditor = remindersViewModel::openEditReminderEditor,
                onDismissEditor = remindersViewModel::dismissEditor,
                onDraftTitleChanged = remindersViewModel::onDraftTitleChanged,
                onDraftDescriptionChanged = remindersViewModel::onDraftDescriptionChanged,
                onDraftDateSelected = remindersViewModel::onDraftDateSelected,
                onDraftTimeSelected = remindersViewModel::onDraftTimeSelected,
                onDraftRepeatSelected = remindersViewModel::onDraftRepeatSelected,
                onDraftSoundChanged = remindersViewModel::onDraftSoundChanged,
                onSaveDraft = remindersViewModel::saveDraftReminder,
                onPauseReminder = remindersViewModel::pauseReminder,
                onResumeReminder = remindersViewModel::resumeReminder,
                onCompleteReminder = remindersViewModel::completeReminder,
                onReopenReminder = remindersViewModel::reopenReminder,
                onSnoozeReminder = remindersViewModel::snoozeReminder,
                onRequestDeleteReminder = remindersViewModel::requestDeleteReminder,
                onConfirmDeleteReminder = remindersViewModel::confirmDeleteReminder,
                onDismissDeleteDialog = remindersViewModel::dismissDeleteDialog,
                onCheckDueNow = remindersViewModel::checkDueNow,
                onClearHistory = remindersViewModel::clearHistory,
                onClearFeedback = remindersViewModel::clearFeedback
            )
        }

        composable(HisabKitabDestination.NotificationSettings.route) {
            val notifSettingsViewModel: NotificationSettingsViewModel = viewModel(factory = viewModelFactory)
            val notifUiState by notifSettingsViewModel.uiState.collectAsStateWithLifecycle()

            NotificationSettingsScreen(
                uiState = notifUiState,
                onBackClick = { navController.popBackStack() },
                onRefreshSystemStatus = notifSettingsViewModel::refreshSystemStatus,
                onAllNotificationsToggled = notifSettingsViewModel::setAllNotificationsEnabled,
                onBudgetAlertsToggled = notifSettingsViewModel::setBudgetAlertsEnabled,
                onRecurringRemindersToggled = notifSettingsViewModel::setRecurringRemindersEnabled,
                onFinancialRemindersToggled = notifSettingsViewModel::setFinancialRemindersEnabled,
                onSecurityNotificationsToggled = notifSettingsViewModel::setSecurityNotificationsEnabled,
                onSoundToggled = notifSettingsViewModel::setSoundEnabled,
                onVibrationToggled = notifSettingsViewModel::setVibrationEnabled,
                onHideSensitiveToggled = notifSettingsViewModel::setHideSensitiveContent,
                onCatchUpToggled = notifSettingsViewModel::setCatchUpMissedReminders,
                onDefaultSnoozeSelected = notifSettingsViewModel::setDefaultSnoozeMinutes,
                onDefaultTimeSelected = notifSettingsViewModel::setDefaultReminderTime,
                onLanguageSelected = notifSettingsViewModel::setLanguage,
                onOpenBudgetRulesClick = {
                    navController.navigate(HisabKitabDestination.BudgetSettings.route) {
                        launchSingleTop = true
                    }
                },
                onOpenRecurringClick = {
                    navController.navigate(HisabKitabDestination.RecurringTransactions.createRoute()) {
                        launchSingleTop = true
                    }
                },
                onOpenFinancialRemindersClick = {
                    navController.navigate(HisabKitabDestination.FinancialReminders.createRoute()) {
                        launchSingleTop = true
                    }
                },
                onClearHistory = notifSettingsViewModel::clearHistory,
                onClearFeedback = notifSettingsViewModel::clearFeedback
            )
        }

        composable(HisabKitabDestination.DashboardCustomization.route) {
            val customizationViewModel: DashboardCustomizationViewModel = viewModel(factory = viewModelFactory)
            val custUiState by customizationViewModel.uiState.collectAsStateWithLifecycle()

            DashboardCustomizationScreen(
                uiState = custUiState,
                onBackClick = { navController.popBackStack() },
                onSelectLayout = { layoutId ->
                    customizationViewModel.selectLayoutForEditing(layoutId, alsoActivateOnHome = true)
                },
                onCreateLayout = customizationViewModel::createLayout,
                onRenameLayout = customizationViewModel::renameLayout,
                onDuplicateLayout = customizationViewModel::duplicateLayout,
                onDeleteLayout = customizationViewModel::deleteLayout,
                onSetDefaultLayout = customizationViewModel::setDefaultLayout,
                onResetLayout = customizationViewModel::resetLayout,
                onCardVisibilityChanged = customizationViewModel::setCardVisibility,
                onCommitCardOrder = customizationViewModel::updateCardOrder,
                onMoveCardOffset = customizationViewModel::moveCardByOffset,
                onQuickActionVisibilityChanged = customizationViewModel::setQuickActionVisibility,
                onCommitQuickActionOrder = customizationViewModel::updateQuickActionOrder,
                onMoveQuickActionOffset = customizationViewModel::moveQuickActionByOffset,
                onToggleLanguage = customizationViewModel::toggleLanguage,
                onClearMessages = customizationViewModel::clearMessages
            )
        }

        composable(HisabKitabDestination.Settings.route) {
            val settingsViewModel: SettingsViewModel = viewModel(factory = viewModelFactory)
            val securityViewModel: SecurityViewModel = viewModel(factory = viewModelFactory)
            val uiState by settingsViewModel.uiState.collectAsStateWithLifecycle()
            val secUiState by securityViewModel.uiState.collectAsStateWithLifecycle()

            SettingsScreen(
                uiState = uiState,
                onThemeSelected = settingsViewModel::updateThemePreference,
                onAppearanceModeSelected = settingsViewModel::updateAppearanceMode,
                onTextSizeSelected = settingsViewModel::updateTextSizePreference,
                onInterfaceDensitySelected = settingsViewModel::updateInterfaceDensity,
                onReducedAnimationsToggled = settingsViewModel::updateReducedAnimations,
                onCurrencySelected = settingsViewModel::updateCurrency,
                onDateFormatSelected = settingsViewModel::updateDateFormatPreference,
                onBiometricPreferenceChanged = settingsViewModel::setBiometricPreference,
                onSaveSavingsAllocationSettings = settingsViewModel::updateSavingsAllocationSettings,
                onClearSavingsFeedback = settingsViewModel::clearSavingsFeedback,
                onSavePocketMoneyAllocationSettings = settingsViewModel::updatePocketMoneyAllocationSettings,
                onClearPocketMoneyFeedback = settingsViewModel::clearPocketMoneyFeedback,
                onSaveRecurringSettings = settingsViewModel::updateRecurringSettings,
                onClearRecurringFeedback = settingsViewModel::clearRecurringFeedback,
                onOpenRecurringTransactionsClick = {
                    navController.navigate(HisabKitabDestination.RecurringTransactions.createRoute()) {
                        launchSingleTop = true
                    }
                },
                onFinancialYearStartMonthChanged = settingsViewModel::updateFinancialYearStartMonth,
                onOpenBudgetSettingsClick = {
                    navController.navigate(HisabKitabDestination.BudgetSettings.route) {
                        launchSingleTop = true
                    }
                },
                onOpenCategoriesAndSourcesClick = {
                    navController.navigate(HisabKitabDestination.CategoriesAndSources.createRoute(0)) {
                        launchSingleTop = true
                    }
                },
                onOpenDashboardCustomizationClick = {
                    navController.navigate(HisabKitabDestination.DashboardCustomization.route) {
                        launchSingleTop = true
                    }
                },
                onOpenBackupRestoreClick = {
                    navController.navigate(HisabKitabDestination.BackupRestore.route) {
                        launchSingleTop = true
                    }
                },
                securityState = secUiState.securityState,
                onOpenSecuritySettingsClick = {
                    navController.navigate(HisabKitabDestination.SecuritySettings.route) {
                        launchSingleTop = true
                    }
                },
                onSetupPinClick = {
                    navController.navigate(
                        HisabKitabDestination.PinFlow.createRoute(PinFlowMode.SETUP.name)
                    ) { launchSingleTop = true }
                },
                onChangePinClick = {
                    navController.navigate(
                        HisabKitabDestination.PinFlow.createRoute(PinFlowMode.CHANGE.name)
                    ) { launchSingleTop = true }
                },
                onDisableAppLockClick = {
                    navController.navigate(
                        HisabKitabDestination.PinFlow.createRoute(PinFlowMode.DISABLE.name)
                    ) { launchSingleTop = true }
                },
                onFingerprintToggle = securityViewModel::setFingerprintEnabled,
                onAutoLockTimeoutSelected = securityViewModel::setAutoLockTimeout,
                onLockNowClick = securityViewModel::lockNow,
                onAllNotificationsToggled = settingsViewModel::setAllNotificationsEnabled,
                onNotificationPrivacyToggled = settingsViewModel::setNotificationPrivacyEnabled,
                onOpenNotificationSettingsClick = {
                    navController.navigate(HisabKitabDestination.NotificationSettings.route) {
                        launchSingleTop = true
                    }
                },
                onOpenFinancialRemindersClick = {
                    navController.navigate(HisabKitabDestination.FinancialReminders.createRoute()) {
                        launchSingleTop = true
                    }
                },
                onRefreshNotificationStatus = settingsViewModel::refreshNotificationSystemStatus,
                onOpenWelcome = {
                    navController.navigate(HisabKitabDestination.Welcome.route) {
                        launchSingleTop = true
                    }
                }
            )
        }
    }
}
