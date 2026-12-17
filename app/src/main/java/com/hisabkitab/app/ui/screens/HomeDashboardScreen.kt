package com.hisabkitab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.components.DashboardCardRenderer
import com.hisabkitab.app.components.ModuleHubCard
import com.hisabkitab.app.components.OfflineShieldBadge
import com.hisabkitab.app.components.ReorderableDashboardCardFrame
import com.hisabkitab.app.components.TransferDestinationBottomSheet
import com.hisabkitab.app.components.dashboardDragHandle
import com.hisabkitab.app.components.dashboardDraggableItem
import com.hisabkitab.app.components.rememberDashboardDragState
import com.hisabkitab.app.models.DashboardCardType
import com.hisabkitab.app.models.DashboardQuickActionType
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.navigation.HisabKitabDestination
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.utilities.DashboardStrings
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.viewmodels.HomeDashboardUiState

private data class HubModuleItem(
    val destination: HisabKitabDestination,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val testTag: String,
    val useSecondaryAccent: Boolean = false
)

@Composable
fun HomeDashboardScreen(
    uiState: HomeDashboardUiState,
    onNavigate: (HisabKitabDestination) -> Unit,
    onNavigateRoute: (String) -> Unit = { route ->
        // Fallback if caller doesn't pass custom route helper
        when (route) {
            HisabKitabDestination.SavingsContribution.createRoute() ->
                onNavigate(HisabKitabDestination.Savings)
            else -> onNavigate(HisabKitabDestination.HomeDashboard)
        }
    },
    onAddTransactionClick: (TransactionType) -> Unit = {},
    onEditTransactionClick: (Long) -> Unit = {},
    onWalletClick: (Long) -> Unit = {},
    onAddWalletClick: () -> Unit = {},
    onOpenDrawer: () -> Unit = {},
    onOpenCustomizationClick: () -> Unit = {},
    onSwitchLayout: (String) -> Unit = {},
    onToggleLanguage: () -> Unit = {},
    onToggleReorderMode: () -> Unit = {},
    onCommitCardOrder: (List<DashboardCardType>) -> Unit = {},
    onMoveCardOffset: (DashboardCardType, Int) -> Unit = { _, _ -> },
    onHideCard: (DashboardCardType) -> Unit = {},
    onSelectSpendingCategory: (String?) -> Unit = {},
    onSelectIncomeSource: (String?) -> Unit = {},
    onClearFeedback: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val labels = DashboardStrings.forLanguage(uiState.language)
    val appearance = LocalHisabKitabAppearance.current
    val layoutDirection = if (uiState.language == ReportLanguage.URDU) {
        LayoutDirection.Rtl
    } else {
        LayoutDirection.Ltr
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.feedbackMessage) {
        val msg = uiState.feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            onClearFeedback()
        }
    }

    var showLayoutMenu by remember { mutableStateOf(false) }
    var showTransferSheet by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    var workingVisibleCards by remember(uiState.activeLayout.id, uiState.activeLayout.visibleCardsInOrder) {
        mutableStateOf(uiState.activeLayout.visibleCardsInOrder)
    }

    val dragState = rememberDashboardDragState(
        listState = listState,
        keyPrefix = "dash_card_",
        keyOf = { it.name },
        items = workingVisibleCards,
        onReorderPreview = { updated -> workingVisibleCards = updated },
        onReorderCommit = { committed ->
            workingVisibleCards = committed
            onCommitCardOrder(committed)
        }
    )

    val modules = remember {
        listOf(
            HubModuleItem(
                destination = HisabKitabDestination.Transactions,
                title = "Transactions",
                subtitle = "Unified chronological ledger",
                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                testTag = "hub_transactions"
            ),
            HubModuleItem(
                destination = HisabKitabDestination.RecurringTransactions,
                title = "Recurring",
                subtitle = "Auto schedules & reminders",
                icon = Icons.Rounded.EventRepeat,
                testTag = "hub_recurring",
                useSecondaryAccent = true
            ),
            HubModuleItem(
                destination = HisabKitabDestination.Income,
                title = "Income",
                subtitle = "Salary, freelance & inflows",
                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                testTag = "hub_income"
            ),
            HubModuleItem(
                destination = HisabKitabDestination.Expenses,
                title = "Expenses",
                subtitle = "Daily spending & bills",
                icon = Icons.Rounded.ShoppingBag,
                testTag = "hub_expenses",
                useSecondaryAccent = true
            ),
            HubModuleItem(
                destination = HisabKitabDestination.Savings,
                title = "Savings",
                subtitle = "Goals & emergency reserves",
                icon = Icons.Rounded.Savings,
                testTag = "hub_savings"
            ),
            HubModuleItem(
                destination = HisabKitabDestination.PocketMoney,
                title = "Pocket Money",
                subtitle = "Personal allowances & cash",
                icon = Icons.Rounded.Payments,
                testTag = "hub_pocket_money",
                useSecondaryAccent = true
            ),
            HubModuleItem(
                destination = HisabKitabDestination.Budgets,
                title = "Budgets",
                subtitle = "Monthly category limits",
                icon = Icons.Rounded.PieChart,
                testTag = "hub_budgets"
            ),
            HubModuleItem(
                destination = HisabKitabDestination.Wallets,
                title = "Wallets",
                subtitle = "Cash, bank & card accounts",
                icon = Icons.Rounded.AccountBalanceWallet,
                testTag = "hub_wallets"
            ),
            HubModuleItem(
                destination = HisabKitabDestination.CategoriesAndSources,
                title = "Categories",
                subtitle = "Income & expense catalog",
                icon = Icons.Rounded.Category,
                testTag = "hub_categories",
                useSecondaryAccent = true
            ),
            HubModuleItem(
                destination = HisabKitabDestination.Reports,
                title = "Reports",
                subtitle = "Offline cashflow summaries",
                icon = Icons.Rounded.BarChart,
                testTag = "hub_reports"
            ),
            HubModuleItem(
                destination = HisabKitabDestination.BackupRestore,
                title = "Backup & Restore",
                subtitle = "Manual verified offline archives",
                icon = Icons.Rounded.Backup,
                testTag = "hub_backup_restore",
                useSecondaryAccent = true
            ),
            HubModuleItem(
                destination = HisabKitabDestination.Settings,
                title = "Settings",
                subtitle = "Theme, currency & security",
                icon = Icons.Rounded.Settings,
                testTag = "hub_settings",
                useSecondaryAccent = false
            )
        )
    }

    val handleQuickAction: (DashboardQuickActionType) -> Unit = { action ->
        when (action) {
            DashboardQuickActionType.ADD_INCOME -> onAddTransactionClick(TransactionType.INCOME)
            DashboardQuickActionType.ADD_EXPENSE -> onAddTransactionClick(TransactionType.EXPENSE)
            DashboardQuickActionType.TRANSFER_MONEY -> showTransferSheet = true
            DashboardQuickActionType.ADD_SAVINGS ->
                onNavigateRoute(HisabKitabDestination.SavingsContribution.createRoute())
            DashboardQuickActionType.ADD_POCKET_MONEY ->
                onNavigateRoute(HisabKitabDestination.PocketMoneyAction.createRoute("ALLOCATE"))
            DashboardQuickActionType.VIEW_REPORTS -> onNavigate(HisabKitabDestination.Reports)
            DashboardQuickActionType.ADD_FINANCIAL_REMINDER ->
                onNavigateRoute(HisabKitabDestination.FinancialReminders.createRoute())
            DashboardQuickActionType.VIEW_WALLETS -> onNavigate(HisabKitabDestination.Wallets)
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
        ) { innerPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                val columnCount = if (maxWidth >= 600.dp) 3 else 2
                val chunkedModules = remember(modules, columnCount) { modules.chunked(columnCount) }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                        .testTag("home_dashboard_list"),
                    contentPadding = PaddingValues(
                        horizontal = appearance.screenPadding,
                        vertical = appearance.cardPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(appearance.listSpacing)
                ) {
                    item(key = "home_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    IconButton(
                                        onClick = onOpenDrawer,
                                        modifier = Modifier.testTag("home_drawer_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Menu,
                                            contentDescription = "Open navigation menu"
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = labels.appTitle,
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = DateTimeFormatter.currentMonthYear(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                OfflineShieldBadge(label = labels.localVaultLabel)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        onClick = { showLayoutMenu = true },
                                        shape = appearance.innerShape,
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                        ),
                                        modifier = Modifier.testTag("home_layout_switcher")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = uiState.activeLayout.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Icon(
                                                imageVector = Icons.Rounded.ArrowDropDown,
                                                contentDescription = labels.switchLayoutLabel,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    DropdownMenu(
                                        expanded = showLayoutMenu,
                                        onDismissRequest = { showLayoutMenu = false }
                                    ) {
                                        uiState.customizationSnapshot.layouts.forEach { layout ->
                                            val isSelected = layout.id == uiState.activeLayout.id
                                            DropdownMenuItem(
                                                text = {
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = layout.name,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                        )
                                                        if (layout.isDefault) {
                                                            Text(
                                                                text = "(${labels.defaultBadge})",
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = MaterialTheme.colorScheme.primary
                                                            )
                                                        }
                                                    }
                                                },
                                                trailingIcon = {
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = labels.activeLayoutBadge,
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    showLayoutMenu = false
                                                    onSwitchLayout(layout.id)
                                                },
                                                modifier = Modifier.testTag("home_layout_option_${layout.id}")
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text(labels.customizeAction) },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.DashboardCustomize,
                                                    contentDescription = null
                                                )
                                            },
                                            onClick = {
                                                showLayoutMenu = false
                                                onOpenCustomizationClick()
                                            }
                                        )
                                    }
                                }

                                Surface(
                                    onClick = onToggleReorderMode,
                                    shape = appearance.innerShape,
                                    color = if (uiState.isReorderMode) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (uiState.isReorderMode) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                        }
                                    ),
                                    modifier = Modifier.testTag("home_reorder_toggle")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (uiState.isReorderMode) Icons.Rounded.Check else Icons.Rounded.DragIndicator,
                                            contentDescription = if (uiState.isReorderMode) labels.doneReorderingAction else labels.reorderAction,
                                            tint = if (uiState.isReorderMode) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = if (uiState.isReorderMode) labels.doneReorderingAction else labels.reorderAction,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (uiState.isReorderMode) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    }
                                }

                                Surface(
                                    onClick = onToggleLanguage,
                                    shape = appearance.innerShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                    ),
                                    modifier = Modifier.testTag("home_language_toggle")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Translate,
                                            contentDescription = "${labels.languageLabel}: ${uiState.language.nativeLabel}",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Surface(
                                    onClick = onOpenCustomizationClick,
                                    shape = appearance.innerShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.testTag("home_customize_button")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DashboardCustomize,
                                            contentDescription = labels.customizeAction,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    itemsIndexed(
                        items = workingVisibleCards,
                        key = { _, card -> "dash_card_${card.name}" }
                    ) { index, cardType ->
                        ReorderableDashboardCardFrame(
                            cardType = cardType,
                            isReorderMode = uiState.isReorderMode,
                            isDragging = dragState.isDragging(cardType),
                            canMoveUp = index > 0,
                            canMoveDown = index < workingVisibleCards.lastIndex,
                            canHide = workingVisibleCards.size > 1,
                            labels = labels,
                            dragHandleModifier = Modifier.dashboardDragHandle(
                                dragState = dragState,
                                item = cardType,
                                enabled = uiState.isReorderMode
                            ),
                            onMoveUp = { onMoveCardOffset(cardType, -1) },
                            onMoveDown = { onMoveCardOffset(cardType, +1) },
                            onHide = { onHideCard(cardType) },
                            modifier = Modifier.dashboardDraggableItem(dragState, cardType)
                        ) {
                            DashboardCardRenderer(
                                cardType = cardType,
                                uiState = uiState,
                                labels = labels,
                                onNavigate = onNavigate,
                                onNavigateRoute = onNavigateRoute,
                                onAddTransactionClick = onAddTransactionClick,
                                onEditTransactionClick = onEditTransactionClick,
                                onWalletClick = onWalletClick,
                                onAddWalletClick = onAddWalletClick,
                                onQuickActionClick = handleQuickAction,
                                onSelectSpendingCategory = onSelectSpendingCategory,
                                onSelectIncomeSource = onSelectIncomeSource
                            )
                        }
                    }

                    item(key = "finance_modules_header") {
                        Column(
                            modifier = Modifier.padding(top = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = labels.financeModulesTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = labels.financeModulesSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    itemsIndexed(
                        items = chunkedModules,
                        key = { idx, _ -> "hub_row_$idx" }
                    ) { _, rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { item ->
                                val accent: Color = if (item.useSecondaryAccent) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                                val containerTint: Color = if (item.useSecondaryAccent) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                }
                                ModuleHubCard(
                                    title = item.title,
                                    subtitle = item.subtitle,
                                    icon = item.icon,
                                    testTag = item.testTag,
                                    accentColor = accent,
                                    containerTint = containerTint,
                                    onClick = { onNavigate(item.destination) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columnCount - rowItems.size) {
                                Box(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        if (showTransferSheet) {
            TransferDestinationBottomSheet(
                labels = labels,
                onDismiss = { showTransferSheet = false },
                onTransferToSavings = {
                    onNavigateRoute(HisabKitabDestination.SavingsContribution.createRoute())
                },
                onTransferToPocketMoney = {
                    onNavigateRoute(HisabKitabDestination.PocketMoneyAction.createRoute("ALLOCATE"))
                },
                onTransferBetweenPocketWallets = {
                    onNavigateRoute(HisabKitabDestination.PocketMoneyAction.createRoute("TRANSFER"))
                }
            )
        }
    }
}
