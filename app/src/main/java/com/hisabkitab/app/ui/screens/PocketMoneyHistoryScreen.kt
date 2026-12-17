package com.hisabkitab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.components.PocketMoneyActivityCard
import com.hisabkitab.app.models.PocketMoneyActivityType
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.PocketMoneyStrings
import com.hisabkitab.app.viewmodels.PocketMoneyHistoryUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PocketMoneyHistoryScreen(
    uiState: PocketMoneyHistoryUiState,
    onBackClick: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onActivityTypeChanged: (PocketMoneyActivityType?) -> Unit,
    onWalletFilterChanged: (Long?, Boolean) -> Unit,
    onDateRangeChanged: (Long?, Long?) -> Unit,
    onClearAllFilters: () -> Unit,
    onRequestEditActivity: (com.hisabkitab.app.models.PocketMoneyActivityEntity) -> Unit,
    onEditAmountChanged: (String) -> Unit,
    onEditCategoryChanged: (Long) -> Unit,
    onEditDateChanged: (Long) -> Unit,
    onEditDescriptionChanged: (String) -> Unit,
    onSaveEditActivity: () -> Unit,
    onDismissEditActivity: () -> Unit,
    onRequestDeleteActivity: (com.hisabkitab.app.models.PocketMoneyActivityEntity) -> Unit,
    onConfirmDeleteActivity: () -> Unit,
    onDismissDeleteActivity: () -> Unit,
    onClearFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val labels = PocketMoneyStrings.forLanguage(uiState.language)
    val layoutDirection = if (uiState.language == ReportLanguage.URDU) LayoutDirection.Rtl else LayoutDirection.Ltr
    val snackbarHostState = remember { SnackbarHostState() }
    var showFilterSheet by remember { mutableStateOf(false) }

    val activeMessage = uiState.errorMessage ?: uiState.feedbackMessage
    LaunchedEffect(activeMessage) {
        if (activeMessage != null) {
            snackbarHostState.showSnackbar(activeMessage)
            onClearFeedback()
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = { Text(labels.historyAction, style = MaterialTheme.typography.titleLarge) },
                    navigationIcon = {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("pm_history_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = labels.backContentDescription
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showFilterSheet = true },
                            modifier = Modifier.testTag("pm_history_filter_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (uiState.criteria.activeFilterCount > 0) {
                                        Badge { Text(uiState.criteria.activeFilterCount.toString()) }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FilterList,
                                    contentDescription = labels.filterTitle
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter
            ) {
                val themeColors = LocalHisabKitabColors.current
                val appearance = LocalHisabKitabAppearance.current
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 700.dp),
                    contentPadding = PaddingValues(horizontal = appearance.screenPadding, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(appearance.listSpacing)
                ) {
                    item {
                        OutlinedTextField(
                            value = uiState.criteria.searchQuery,
                            onValueChange = onSearchQueryChanged,
                            placeholder = { Text(labels.searchPlaceholder) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (uiState.criteria.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchQueryChanged("") }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = labels.resetFiltersLabel)
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pm_history_search_input")
                        )
                    }

                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = appearance.cardShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(appearance.cardPadding),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                HistorySummaryColumn(
                                    label = labels.monthlyAllocated,
                                    value = PocketMoneyStrings.formatRupees(
                                        uiState.totalAllocatedRupees,
                                        uiState.currency,
                                        labels.language
                                    ),
                                    color = themeColors.income,
                                    modifier = Modifier.weight(1f)
                                )
                                HistorySummaryColumn(
                                    label = labels.monthlySpent,
                                    value = PocketMoneyStrings.formatRupees(
                                        uiState.totalSpentRupees,
                                        uiState.currency,
                                        labels.language
                                    ),
                                    color = themeColors.expense,
                                    modifier = Modifier.weight(1f)
                                )
                                HistorySummaryColumn(
                                    label = labels.monthlyReturned,
                                    value = PocketMoneyStrings.formatRupees(
                                        uiState.totalReturnedRupees,
                                        uiState.currency,
                                        labels.language
                                    ),
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    if (uiState.criteria.hasActiveFilters) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = onClearAllFilters,
                                    modifier = Modifier.testTag("pm_history_clear_filters")
                                ) {
                                    Text(labels.resetFiltersLabel)
                                }
                            }
                        }
                    }

                    if (uiState.activities.isEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = labels.noActivitiesTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = labels.noActivitiesBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(uiState.activities, key = { it.id }) { activity ->
                            PocketMoneyActivityCard(
                                activity = activity,
                                currency = uiState.currency,
                                labels = labels,
                                onEditClick = { onRequestEditActivity(activity) },
                                onDeleteClick = { onRequestDeleteActivity(activity) }
                            )
                        }
                    }
                }
            }
        }

        if (showFilterSheet) {
            PocketMoneyHistoryFilterSheet(
                uiState = uiState,
                labels = labels,
                onDismiss = { showFilterSheet = false },
                onActivityTypeChanged = onActivityTypeChanged,
                onWalletFilterChanged = onWalletFilterChanged,
                onDateRangeChanged = onDateRangeChanged,
                onResetFilters = {
                    onClearAllFilters()
                    showFilterSheet = false
                }
            )
        }

        uiState.editDialog?.let { editState ->
            EditPocketMoneyActivityDialog(
                state = editState,
                uiState = uiState,
                labels = labels,
                onAmountChanged = onEditAmountChanged,
                onCategoryChanged = onEditCategoryChanged,
                onDateChanged = onEditDateChanged,
                onDescriptionChanged = onEditDescriptionChanged,
                onSave = onSaveEditActivity,
                onDismiss = onDismissEditActivity
            )
        }

        uiState.pendingDeleteActivity?.let { target ->
            AlertDialog(
                onDismissRequest = onDismissDeleteActivity,
                title = { Text(labels.deleteButtonLabel) },
                text = {
                    Text(
                        "Delete ${labels.activityTypeLabel(target.activityType)} (${
                            PocketMoneyStrings.formatRupees(target.amountRupees, uiState.currency, labels.language)
                        }) and safely restore affected balances?"
                    )
                },
                confirmButton = {
                    Button(
                        onClick = onConfirmDeleteActivity,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        modifier = Modifier.testTag("pm_confirm_delete_activity")
                    ) {
                        Text(labels.deleteButtonLabel)
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissDeleteActivity) {
                        Text(labels.cancelButtonLabel)
                    }
                }
            )
        }
    }
}

@Composable
private fun HistorySummaryColumn(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
