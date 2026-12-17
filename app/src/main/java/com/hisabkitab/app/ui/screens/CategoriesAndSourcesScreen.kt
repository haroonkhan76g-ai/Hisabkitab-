package com.hisabkitab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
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
import com.hisabkitab.app.components.CatalogEditorDialog
import com.hisabkitab.app.components.CatalogSafeDeleteDialog
import com.hisabkitab.app.components.categoryIconFor
import com.hisabkitab.app.components.incomeSourceIconFor
import com.hisabkitab.app.components.toAccentColor
import com.hisabkitab.app.models.CategoryEntity
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.IncomeSourceEntity
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.repositories.CatalogSectionKind
import com.hisabkitab.app.repositories.CatalogUsageSummary
import com.hisabkitab.app.utilities.CategoriesLocalizedLabels
import com.hisabkitab.app.utilities.CategoriesStrings
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.viewmodels.CatalogOverviewStats
import com.hisabkitab.app.viewmodels.CatalogStatusFilter
import com.hisabkitab.app.viewmodels.CategoriesUiState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CategoriesAndSourcesScreen(
    uiState: CategoriesUiState,
    onBackClick: () -> Unit,
    onSelectTab: (CatalogSectionKind) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onSelectStatusFilter: (CatalogStatusFilter) -> Unit,
    onLanguageSelected: (ReportLanguage) -> Unit,
    onOpenAddDialog: () -> Unit,
    onOpenEditCategory: (CategoryEntity) -> Unit,
    onOpenEditIncomeSource: (IncomeSourceEntity) -> Unit,
    onEditorNameChanged: (String) -> Unit,
    onEditorDescriptionChanged: (String) -> Unit,
    onEditorIconSelected: (String) -> Unit,
    onEditorColorSelected: (com.hisabkitab.app.models.WalletColor) -> Unit,
    onEditorActiveChanged: (Boolean) -> Unit,
    onSaveEditor: () -> Unit,
    onDismissEditor: () -> Unit,
    onToggleCategoryActive: (CategoryEntity) -> Unit,
    onToggleIncomeSourceActive: (IncomeSourceEntity) -> Unit,
    onRequestDeleteCategory: (CategoryEntity) -> Unit,
    onRequestDeleteIncomeSource: (IncomeSourceEntity) -> Unit,
    onSelectReassignmentTarget: (Long) -> Unit,
    onDeactivateInsteadOfDelete: () -> Unit,
    onReassignAndDelete: () -> Unit,
    onDeleteKeepingSnapshots: () -> Unit,
    onDismissSafeDelete: () -> Unit,
    onClearMessages: () -> Unit,
    modifier: Modifier = Modifier
) {
    val labels = remember(uiState.language) { CategoriesStrings.forLanguage(uiState.language) }
    val layoutDirection = if (uiState.language == ReportLanguage.URDU) LayoutDirection.Rtl else LayoutDirection.Ltr
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.feedbackMessage, uiState.errorMessage) {
        val msg = uiState.errorMessage ?: uiState.feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onClearMessages()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    navigationIcon = {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("categories_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = labels.backLabel
                            )
                        }
                    },
                    title = {
                        Text(
                            text = labels.screenTitle,
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                val next = if (uiState.language == ReportLanguage.ENGLISH) {
                                    ReportLanguage.URDU
                                } else {
                                    ReportLanguage.ENGLISH
                                }
                                onLanguageSelected(next)
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("categories_language_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = labels.toggleLanguageLabel
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = onOpenAddDialog,
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("fab_add_catalog_item")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = labels.addItemLabel(uiState.selectedTab)
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                if (uiState.isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            CatalogOverviewCard(
                                stats = uiState.overviewStats,
                                selectedTab = uiState.selectedTab,
                                labels = labels,
                                onSelectTab = onSelectTab
                            )
                        }

                        item {
                            val tabs = listOf(
                                CatalogSectionKind.INCOME_CATEGORY to labels.incomeCategoriesTab,
                                CatalogSectionKind.INCOME_SOURCE to labels.incomeSourcesTab,
                                CatalogSectionKind.EXPENSE_CATEGORY to labels.expenseCategoriesTab
                            )
                            val selectedIndex = tabs.indexOfFirst { it.first == uiState.selectedTab }.coerceAtLeast(0)
                            PrimaryTabRow(
                                selectedTabIndex = selectedIndex,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                tabs.forEach { (kind, title) ->
                                    Tab(
                                        selected = uiState.selectedTab == kind,
                                        onClick = { onSelectTab(kind) },
                                        text = {
                                            Text(
                                                text = title,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        },
                                        modifier = Modifier.testTag("catalog_tab_${kind.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = uiState.searchQuery,
                                    onValueChange = onSearchQueryChanged,
                                    placeholder = { Text(labels.searchPlaceholder) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null
                                        )
                                    },
                                    trailingIcon = {
                                        if (uiState.searchQuery.isNotEmpty()) {
                                            IconButton(
                                                onClick = { onSearchQueryChanged("") },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = labels.clearSearchLabel
                                                )
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("catalog_search_input")
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val filters = listOf(
                                        CatalogStatusFilter.ALL to labels.filterAllLabel,
                                        CatalogStatusFilter.ACTIVE to labels.filterActiveLabel,
                                        CatalogStatusFilter.INACTIVE to labels.filterInactiveLabel
                                    )
                                    filters.forEach { (filter, text) ->
                                        FilterChip(
                                            selected = uiState.statusFilter == filter,
                                            onClick = { onSelectStatusFilter(filter) },
                                            label = { Text(text) },
                                            modifier = Modifier.testTag("catalog_filter_${filter.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }

                        when (uiState.selectedTab) {
                            CatalogSectionKind.INCOME_CATEGORY -> {
                                if (uiState.incomeCategories.isEmpty()) {
                                    item {
                                        EmptyCatalogBanner(
                                            labels = labels,
                                            kind = CatalogSectionKind.INCOME_CATEGORY,
                                            onAddClick = onOpenAddDialog
                                        )
                                    }
                                } else {
                                    items(
                                        items = uiState.incomeCategories,
                                        key = { "inc_cat_${it.id}" }
                                    ) { category ->
                                        CatalogItemCard(
                                            testTagPrefix = "cat_${category.id}",
                                            name = category.name,
                                            description = null,
                                            icon = categoryIconFor(category.iconKey, TransactionType.INCOME),
                                            accentColor = category.color.toAccentColor(),
                                            isPredefined = category.isPredefined,
                                            isActive = category.isActive,
                                            usage = uiState.categoryUsageMap[category.id] ?: CatalogUsageSummary(),
                                            currency = uiState.currency,
                                            labels = labels,
                                            onEditClick = { onOpenEditCategory(category) },
                                            onToggleActive = { onToggleCategoryActive(category) },
                                            onDeleteClick = { onRequestDeleteCategory(category) }
                                        )
                                    }
                                }
                            }

                            CatalogSectionKind.INCOME_SOURCE -> {
                                if (uiState.incomeSources.isEmpty()) {
                                    item {
                                        EmptyCatalogBanner(
                                            labels = labels,
                                            kind = CatalogSectionKind.INCOME_SOURCE,
                                            onAddClick = onOpenAddDialog
                                        )
                                    }
                                } else {
                                    items(
                                        items = uiState.incomeSources,
                                        key = { "inc_src_${it.id}" }
                                    ) { source ->
                                        CatalogItemCard(
                                            testTagPrefix = "src_${source.id}",
                                            name = source.name,
                                            description = source.description,
                                            icon = incomeSourceIconFor(source.iconKey),
                                            accentColor = source.color.toAccentColor(),
                                            isPredefined = source.isPredefined,
                                            isActive = source.isActive,
                                            usage = uiState.incomeSourceUsageMap[source.id] ?: CatalogUsageSummary(),
                                            currency = uiState.currency,
                                            labels = labels,
                                            onEditClick = { onOpenEditIncomeSource(source) },
                                            onToggleActive = { onToggleIncomeSourceActive(source) },
                                            onDeleteClick = { onRequestDeleteIncomeSource(source) }
                                        )
                                    }
                                }
                            }

                            CatalogSectionKind.EXPENSE_CATEGORY -> {
                                if (uiState.expenseCategories.isEmpty()) {
                                    item {
                                        EmptyCatalogBanner(
                                            labels = labels,
                                            kind = CatalogSectionKind.EXPENSE_CATEGORY,
                                            onAddClick = onOpenAddDialog
                                        )
                                    }
                                } else {
                                    items(
                                        items = uiState.expenseCategories,
                                        key = { "exp_cat_${it.id}" }
                                    ) { category ->
                                        CatalogItemCard(
                                            testTagPrefix = "cat_${category.id}",
                                            name = category.name,
                                            description = null,
                                            icon = categoryIconFor(category.iconKey, TransactionType.EXPENSE),
                                            accentColor = category.color.toAccentColor(),
                                            isPredefined = category.isPredefined,
                                            isActive = category.isActive,
                                            usage = uiState.categoryUsageMap[category.id] ?: CatalogUsageSummary(),
                                            currency = uiState.currency,
                                            labels = labels,
                                            onEditClick = { onOpenEditCategory(category) },
                                            onToggleActive = { onToggleCategoryActive(category) },
                                            onDeleteClick = { onRequestDeleteCategory(category) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    uiState.editorState?.let { editor ->
        CatalogEditorDialog(
            editorState = editor,
            labels = labels,
            onNameChanged = onEditorNameChanged,
            onDescriptionChanged = onEditorDescriptionChanged,
            onIconSelected = onEditorIconSelected,
            onColorSelected = onEditorColorSelected,
            onActiveChanged = onEditorActiveChanged,
            onSaveClick = onSaveEditor,
            onDismiss = onDismissEditor
        )
    }

    uiState.safeDeleteDialog?.let { deleteState ->
        CatalogSafeDeleteDialog(
            dialogState = deleteState,
            currency = uiState.currency,
            labels = labels,
            onSelectReplacementTarget = onSelectReassignmentTarget,
            onDeactivateInstead = onDeactivateInsteadOfDelete,
            onReassignAndDelete = onReassignAndDelete,
            onDeleteKeepingSnapshots = onDeleteKeepingSnapshots,
            onDismiss = onDismissSafeDelete
        )
    }
}

@Composable
private fun CatalogOverviewCard(
    stats: CatalogOverviewStats,
    selectedTab: CatalogSectionKind,
    labels: CategoriesLocalizedLabels,
    onSelectTab: (CatalogSectionKind) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = labels.overviewTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = labels.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OverviewSectionStatTile(
                    title = labels.incomeCategoriesTab,
                    summary = labels.activeCountSummary(stats.incomeCategoryActive, stats.incomeCategoryTotal),
                    selected = selectedTab == CatalogSectionKind.INCOME_CATEGORY,
                    onClick = { onSelectTab(CatalogSectionKind.INCOME_CATEGORY) },
                    modifier = Modifier.weight(1f)
                )
                OverviewSectionStatTile(
                    title = labels.incomeSourcesTab,
                    summary = labels.activeCountSummary(stats.incomeSourceActive, stats.incomeSourceTotal),
                    selected = selectedTab == CatalogSectionKind.INCOME_SOURCE,
                    onClick = { onSelectTab(CatalogSectionKind.INCOME_SOURCE) },
                    modifier = Modifier.weight(1f)
                )
                OverviewSectionStatTile(
                    title = labels.expenseCategoriesTab,
                    summary = labels.activeCountSummary(stats.expenseCategoryActive, stats.expenseCategoryTotal),
                    selected = selectedTab == CatalogSectionKind.EXPENSE_CATEGORY,
                    onClick = { onSelectTab(CatalogSectionKind.EXPENSE_CATEGORY) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun OverviewSectionStatTile(
    title: String,
    summary: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)
        },
        border = if (selected) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = summary,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CatalogItemCard(
    testTagPrefix: String,
    name: String,
    description: String?,
    icon: ImageVector,
    accentColor: Color,
    isPredefined: Boolean,
    isActive: Boolean,
    usage: CatalogUsageSummary,
    currency: CurrencyOption,
    labels: CategoriesLocalizedLabels,
    onEditClick: () -> Unit,
    onToggleActive: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Surface(
        onClick = onEditClick,
        shape = RoundedCornerShape(18.dp),
        color = if (isActive) {
            MaterialTheme.colorScheme.surfaceContainerLowest
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.7f)
        },
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isActive) 0.65f else 0.4f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = accentColor.copy(alpha = if (isActive) 0.16f else 0.08f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = name,
                                tint = if (isActive) accentColor else accentColor.copy(alpha = 0.55f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isActive) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!description.isNullOrBlank()) {
                            Text(
                                text = description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Switch(
                    checked = isActive,
                    onCheckedChange = { onToggleActive() },
                    modifier = Modifier.testTag("${testTagPrefix}_active_switch")
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CatalogPill(
                    text = if (isPredefined) labels.predefinedBadge else labels.customBadge,
                    containerColor = if (isPredefined) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    contentColor = if (isPredefined) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                )
                CatalogPill(
                    text = if (isActive) labels.activeBadge else labels.inactiveBadge,
                    containerColor = if (isActive) {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    } else {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
                    },
                    contentColor = if (isActive) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onErrorContainer
                    }
                )
                if (usage.transactionCount > 0 || usage.totalAmountRupees > 0L) {
                    val amountFormatted = CurrencyFormatter.formatRupees(usage.totalAmountRupees, currency)
                    CatalogPill(
                        text = "${labels.transactionsMetric(usage.transactionCount)} • $amountFormatted",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (usage.recurringCount > 0) {
                    CatalogPill(
                        text = labels.recurringMetric(usage.recurringCount),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (usage.budgetCount > 0) {
                    CatalogPill(
                        text = labels.budgetsMetric(usage.budgetCount),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (usage.pocketMoneyCount > 0) {
                    CatalogPill(
                        text = labels.pocketMoneyMetric(usage.pocketMoneyCount),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("${testTagPrefix}_edit_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = labels.editActionDesc,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("${testTagPrefix}_delete_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = labels.deleteActionDesc,
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogPill(
    text: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun EmptyCatalogBanner(
    labels: CategoriesLocalizedLabels,
    kind: CatalogSectionKind,
    onAddClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Category,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = labels.emptyTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = labels.emptyBody,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onAddClick,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_add_catalog_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text(labels.addItemLabel(kind))
            }
        }
    }
}
