package com.hisabkitab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.components.SavingsActivityCard
import com.hisabkitab.app.models.SavingsActivityType
import com.hisabkitab.app.models.SavingsGoalEntity
import com.hisabkitab.app.repositories.SavingsHistoryFilterCriteria
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.viewmodels.SavingsHistoryUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsHistoryScreen(
    uiState: SavingsHistoryUiState,
    onBackClick: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onActivityTypeChanged: (SavingsActivityType?) -> Unit,
    onGoalFilterChanged: (Long?) -> Unit,
    onDateRangeChanged: (Long?, Long?) -> Unit,
    onClearAllFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showFilterSheet by remember { mutableStateOf(false) }
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "Savings History",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("savings_history_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showFilterSheet = true },
                        modifier = Modifier.testTag("savings_history_filter_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (uiState.criteria.activeFilterCount > 0) {
                                    Badge {
                                        Text(uiState.criteria.activeFilterCount.toString())
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FilterList,
                                contentDescription = "Filter savings history"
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
            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp),
                    contentPadding = PaddingValues(
                        horizontal = appearance.screenPadding,
                        vertical = appearance.elementSpacing
                    ),
                    verticalArrangement = Arrangement.spacedBy(appearance.elementSpacing)
                ) {
                    item {
                        OutlinedTextField(
                            value = uiState.criteria.searchQuery,
                            onValueChange = onSearchQueryChanged,
                            placeholder = { Text("Search description, goal, or wallet...") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = "Search")
                            },
                            trailingIcon = {
                                if (uiState.criteria.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchQueryChanged("") }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = appearance.innerShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("savings_history_search_input")
                        )
                    }

                    item {
                        Surface(
                            shape = appearance.cardShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(appearance.cardPadding),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "Total Added",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "+${
                                            CurrencyFormatter.formatRupees(uiState.totalAddedRupees, uiState.currency)
                                        }",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = themeColors.income
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "Withdrawn / Reversed",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "-${
                                            CurrencyFormatter.formatRupees(
                                                uiState.totalWithdrawnOrReversedRupees,
                                                uiState.currency
                                            )
                                        }",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = themeColors.expense
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.criteria.hasActiveFilters) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${uiState.activities.size} matching entries",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(onClick = onClearAllFilters) {
                                    Text("Reset Filters")
                                }
                            }
                        }
                    }

                    if (uiState.activities.isEmpty()) {
                        item {
                            Surface(
                                shape = appearance.cardShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = if (uiState.criteria.hasActiveFilters) {
                                            "No Matching Savings Records"
                                        } else {
                                            "No Savings History Yet"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (uiState.criteria.hasActiveFilters) {
                                            "Try clearing your search or filter selections."
                                        } else {
                                            "Deposits, automatic allocations, goal transfers, and withdrawals will appear here."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (uiState.criteria.hasActiveFilters) {
                                        OutlinedButton(onClick = onClearAllFilters) {
                                            Text("Clear Filters")
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(
                            items = uiState.activities,
                            key = { "history_act_${it.id}" }
                        ) { activity ->
                            SavingsActivityCard(
                                activity = activity,
                                currency = uiState.currency
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        SavingsHistoryFilterSheet(
            criteria = uiState.criteria,
            goals = uiState.goals,
            onTypeSelected = onActivityTypeChanged,
            onGoalSelected = onGoalFilterChanged,
            onDateRangeSelected = onDateRangeChanged,
            onClearAll = onClearAllFilters,
            onDismiss = { showFilterSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SavingsHistoryFilterSheet(
    criteria: SavingsHistoryFilterCriteria,
    goals: List<SavingsGoalEntity>,
    onTypeSelected: (SavingsActivityType?) -> Unit,
    onGoalSelected: (Long?) -> Unit,
    onDateRangeSelected: (Long?, Long?) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDateRangeDialog by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Filter Savings Activity",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onClearAll) {
                    Text("Clear All")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Activity Type", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = criteria.activityType == null,
                        onClick = { onTypeSelected(null) },
                        label = { Text("All Types") }
                    )
                    SavingsActivityType.entries.forEach { type ->
                        FilterChip(
                            selected = criteria.activityType == type,
                            onClick = { onTypeSelected(type) },
                            label = { Text(type.label) }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Date Range", style = MaterialTheme.typography.titleSmall)
                val todayStart = remember { DateTimeFormatter.startOfDayLocal(System.currentTimeMillis()) }
                val todayEnd = remember { DateTimeFormatter.endOfDayLocal(System.currentTimeMillis()) }
                val weekStart = remember { DateTimeFormatter.startOfThisWeekLocal() }
                val monthStart = remember { DateTimeFormatter.startOfThisMonthLocal() }

                val isAll = criteria.startDateMillis == null && criteria.endDateMillis == null
                val isToday = criteria.startDateMillis == todayStart && criteria.endDateMillis == todayEnd
                val isWeek = criteria.startDateMillis == weekStart && criteria.endDateMillis == todayEnd
                val isMonth = criteria.startDateMillis == monthStart && criteria.endDateMillis == todayEnd

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = isAll,
                        onClick = { onDateRangeSelected(null, null) },
                        label = { Text("All Dates") }
                    )
                    FilterChip(
                        selected = isToday,
                        onClick = { onDateRangeSelected(todayStart, todayEnd) },
                        label = { Text("Today") }
                    )
                    FilterChip(
                        selected = isWeek,
                        onClick = { onDateRangeSelected(weekStart, todayEnd) },
                        label = { Text("This Week") }
                    )
                    FilterChip(
                        selected = isMonth,
                        onClick = { onDateRangeSelected(monthStart, todayEnd) },
                        label = { Text("This Month") }
                    )
                    FilterChip(
                        selected = !isAll && !isToday && !isWeek && !isMonth,
                        onClick = { showDateRangeDialog = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Custom Range") }
                    )
                }
            }

            if (goals.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Savings Goal", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = criteria.goalId == null,
                            onClick = { onGoalSelected(null) },
                            label = { Text("All Goals") }
                        )
                        goals.forEach { goal ->
                            FilterChip(
                                selected = criteria.goalId == goal.id,
                                onClick = { onGoalSelected(goal.id) },
                                label = { Text(goal.name) }
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = LocalHisabKitabAppearance.current.buttonShape
            ) {
                Text("Apply Filters")
            }
        }
    }

    if (showDateRangeDialog) {
        val pickerState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = criteria.startDateMillis?.let {
                DateTimeFormatter.localStartOfDayToUtcPickerMillis(it)
            },
            initialSelectedEndDateMillis = criteria.endDateMillis?.let {
                DateTimeFormatter.localStartOfDayToUtcPickerMillis(it)
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDateRangeDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val startUtc = pickerState.selectedStartDateMillis
                        val endUtc = pickerState.selectedEndDateMillis ?: startUtc
                        if (startUtc != null && endUtc != null) {
                            onDateRangeSelected(
                                DateTimeFormatter.utcPickerMillisToLocalStartOfDay(startUtc),
                                DateTimeFormatter.endOfDayLocal(
                                    DateTimeFormatter.utcPickerMillisToLocalStartOfDay(endUtc)
                                )
                            )
                        }
                        showDateRangeDialog = false
                    }
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangeDialog = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DateRangePicker(state = pickerState, modifier = Modifier.height(440.dp))
        }
    }
}
