package com.hisabkitab.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.components.BudgetSnapshotCard
import com.hisabkitab.app.components.DeleteBudgetConfirmationDialog
import com.hisabkitab.app.models.BudgetEntity
import com.hisabkitab.app.models.BudgetStatus
import com.hisabkitab.app.viewmodels.BudgetListUiState
import com.hisabkitab.app.viewmodels.BudgetStatusFilter
import com.hisabkitab.app.viewmodels.BudgetTypeFilter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BudgetListScreen(
    uiState: BudgetListUiState,
    onBackClick: () -> Unit,
    onCreateBudgetClick: () -> Unit,
    onBudgetClick: (Long) -> Unit,
    onOpenSettingsClick: () -> Unit,
    onStatusFilterSelected: (BudgetStatusFilter) -> Unit,
    onTypeFilterSelected: (BudgetTypeFilter) -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onSetBudgetStatus: (Long, BudgetStatus) -> Unit,
    onDeleteBudget: (Long) -> Unit,
    onClearActionFeedback: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var budgetPendingDelete by remember { mutableStateOf<BudgetEntity?>(null) }

    LaunchedEffect(uiState.actionMessage, uiState.actionError) {
        val msg = uiState.actionError ?: uiState.actionMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onClearActionFeedback()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "All Budgets",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("budget_list_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenSettingsClick,
                        modifier = Modifier.testTag("budget_list_settings")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Budget Settings"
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
                onClick = onCreateBudgetClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("budget_list_fab_create")
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = "Create Budget")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            if (!uiState.isLoaded) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = onSearchQueryChanged,
                            label = { Text("Search budgets") },
                            leadingIcon = {
                                Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("budget_list_search")
                        )
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BudgetStatusFilter.entries.forEach { filter ->
                                    FilterChip(
                                        selected = uiState.statusFilter == filter,
                                        onClick = { onStatusFilterSelected(filter) },
                                        label = { Text(filter.label) },
                                        modifier = Modifier.testTag("budget_status_filter_${filter.name.lowercase()}")
                                    )
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BudgetTypeFilter.entries.forEach { filter ->
                                    FilterChip(
                                        selected = uiState.typeFilter == filter,
                                        onClick = { onTypeFilterSelected(filter) },
                                        label = { Text(filter.label) },
                                        modifier = Modifier.testTag("budget_type_filter_${filter.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.filteredSnapshots.isEmpty()) {
                        item {
                            Text(
                                text = "No budgets match the selected filters.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 24.dp)
                            )
                        }
                    } else {
                        items(uiState.filteredSnapshots, key = { it.budget.id }) { snapshot ->
                            BudgetSnapshotCard(
                                snapshot = snapshot,
                                currency = uiState.currency,
                                onClick = { onBudgetClick(snapshot.budget.id) },
                                trailingAction = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (snapshot.budget.status != BudgetStatus.COMPLETED) {
                                            IconButton(
                                                onClick = {
                                                    val next = if (snapshot.budget.status == BudgetStatus.PAUSED) {
                                                        BudgetStatus.ACTIVE
                                                    } else {
                                                        BudgetStatus.PAUSED
                                                    }
                                                    onSetBudgetStatus(snapshot.budget.id, next)
                                                },
                                                modifier = Modifier.testTag("list_pause_resume_${snapshot.budget.id}")
                                            ) {
                                                Icon(
                                                    imageVector = if (snapshot.budget.status == BudgetStatus.PAUSED) {
                                                        Icons.Rounded.PlayArrow
                                                    } else {
                                                        Icons.Rounded.Pause
                                                    },
                                                    contentDescription = "Pause or Resume"
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    onSetBudgetStatus(snapshot.budget.id, BudgetStatus.COMPLETED)
                                                },
                                                modifier = Modifier.testTag("list_complete_${snapshot.budget.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = "Mark Completed"
                                                )
                                            }
                                        } else {
                                            IconButton(
                                                onClick = {
                                                    onSetBudgetStatus(snapshot.budget.id, BudgetStatus.ACTIVE)
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PlayArrow,
                                                    contentDescription = "Reactivate Budget"
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { budgetPendingDelete = snapshot.budget },
                                            modifier = Modifier.testTag("list_delete_${snapshot.budget.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete Budget"
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    budgetPendingDelete?.let { target ->
        DeleteBudgetConfirmationDialog(
            budgetName = target.name,
            onConfirm = {
                onDeleteBudget(target.id)
                budgetPendingDelete = null
            },
            onDismiss = { budgetPendingDelete = null }
        )
    }
}
