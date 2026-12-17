package com.hisabkitab.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import com.hisabkitab.app.components.CustomizationOrderItemRow
import com.hisabkitab.app.components.LayoutNameInputDialog
import com.hisabkitab.app.components.LiveLayoutPreviewCard
import com.hisabkitab.app.components.SavedLayoutSummaryCard
import com.hisabkitab.app.components.dashboardDragHandle
import com.hisabkitab.app.components.dashboardDraggableItem
import com.hisabkitab.app.components.quickActionIcon
import com.hisabkitab.app.components.rememberDashboardDragState
import com.hisabkitab.app.models.DashboardCardType
import com.hisabkitab.app.models.DashboardLayoutConfig
import com.hisabkitab.app.models.DashboardQuickActionType
import com.hisabkitab.app.models.ReportLanguage
import com.hisabkitab.app.utilities.DashboardStrings
import com.hisabkitab.app.viewmodels.DashboardCustomizationUiState

private sealed interface LayoutDialogMode {
    data object Create : LayoutDialogMode
    data class Rename(val layout: DashboardLayoutConfig) : LayoutDialogMode
    data class Duplicate(val layout: DashboardLayoutConfig) : LayoutDialogMode
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardCustomizationScreen(
    uiState: DashboardCustomizationUiState,
    onBackClick: () -> Unit,
    onSelectLayout: (String) -> Unit,
    onCreateLayout: (name: String, sourceLayoutId: String?) -> Unit,
    onRenameLayout: (layoutId: String, newName: String) -> Unit,
    onDuplicateLayout: (layoutId: String, customName: String?) -> Unit,
    onDeleteLayout: (String) -> Unit,
    onSetDefaultLayout: (String) -> Unit,
    onResetLayout: (String) -> Unit,
    onCardVisibilityChanged: (DashboardCardType, Boolean) -> Unit,
    onCommitCardOrder: (List<DashboardCardType>) -> Unit,
    onMoveCardOffset: (DashboardCardType, Int) -> Unit,
    onQuickActionVisibilityChanged: (DashboardQuickActionType, Boolean) -> Unit,
    onCommitQuickActionOrder: (List<DashboardQuickActionType>) -> Unit,
    onMoveQuickActionOffset: (DashboardQuickActionType, Int) -> Unit,
    onToggleLanguage: () -> Unit,
    onClearMessages: () -> Unit,
    modifier: Modifier = Modifier
) {
    val labels = DashboardStrings.forLanguage(uiState.language)
    val layoutDirection = if (uiState.language == ReportLanguage.URDU) {
        LayoutDirection.Rtl
    } else {
        LayoutDirection.Ltr
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.feedbackMessage, uiState.errorMessage) {
        val msg = uiState.errorMessage ?: uiState.feedbackMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            onClearMessages()
        }
    }

    val selectedLayout = uiState.selectedLayout
    val listState = rememberLazyListState()

    var workingCardOrder by remember(selectedLayout.id, selectedLayout.cardOrder) {
        mutableStateOf(selectedLayout.cardOrder)
    }
    var workingActionOrder by remember(selectedLayout.id, selectedLayout.quickActionOrder) {
        mutableStateOf(selectedLayout.quickActionOrder)
    }

    val cardDragState = rememberDashboardDragState(
        listState = listState,
        keyPrefix = "cust_card_",
        keyOf = { it.name },
        items = workingCardOrder,
        onReorderPreview = { updated -> workingCardOrder = updated },
        onReorderCommit = { committed ->
            workingCardOrder = committed
            onCommitCardOrder(committed)
        }
    )

    val actionDragState = rememberDashboardDragState(
        listState = listState,
        keyPrefix = "cust_action_",
        keyOf = { it.name },
        items = workingActionOrder,
        onReorderPreview = { updated -> workingActionOrder = updated },
        onReorderCommit = { committed ->
            workingActionOrder = committed
            onCommitQuickActionOrder(committed)
        }
    )

    var nameDialogMode by remember { mutableStateOf<LayoutDialogMode?>(null) }
    var pendingDeleteLayout by remember { mutableStateOf<DashboardLayoutConfig?>(null) }
    var pendingResetLayout by remember { mutableStateOf<DashboardLayoutConfig?>(null) }

    val previewVisibleCards = remember(workingCardOrder, selectedLayout.hiddenCards) {
        workingCardOrder.filterNot { it in selectedLayout.hiddenCards }
    }
    val previewVisibleActions = remember(workingActionOrder, selectedLayout.hiddenQuickActions) {
        workingActionOrder.filterNot { it in selectedLayout.hiddenQuickActions }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Scaffold(
            modifier = modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = labels.customizationTitle,
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.testTag("dashboard_custom_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = onToggleLanguage,
                            modifier = Modifier.testTag("dashboard_custom_lang_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Translate,
                                contentDescription = "${labels.languageLabel}: ${uiState.language.nativeLabel}"
                            )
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
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                        .testTag("dashboard_customization_list"),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "section_saved_layouts_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = labels.savedLayoutsSection,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f)
                            )

                            FilledTonalButton(
                                onClick = { nameDialogMode = LayoutDialogMode.Create },
                                enabled = uiState.canCreateMoreLayouts,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("dashboard_custom_create_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null
                                )
                                Text(
                                    text = labels.createLayoutAction,
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }
                        }
                    }

                    itemsIndexed(
                        items = uiState.layouts,
                        key = { _, layout -> "saved_layout_${layout.id}" }
                    ) { _, layout ->
                        SavedLayoutSummaryCard(
                            layout = layout,
                            isSelectedForEditing = layout.id == selectedLayout.id,
                            isActiveOnHome = layout.id == uiState.snapshot.activeLayoutId,
                            canDelete = uiState.canDeleteSelectedLayout,
                            labels = labels,
                            onSelectClick = { onSelectLayout(layout.id) },
                            onRenameClick = { nameDialogMode = LayoutDialogMode.Rename(layout) },
                            onDuplicateClick = { nameDialogMode = LayoutDialogMode.Duplicate(layout) },
                            onSetDefaultClick = { onSetDefaultLayout(layout.id) },
                            onResetClick = { pendingResetLayout = layout },
                            onDeleteClick = { pendingDeleteLayout = layout }
                        )
                    }

                    item(key = "section_live_preview") {
                        Column(
                            modifier = Modifier.padding(top = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = labels.livePreviewSectionTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = labels.livePreviewHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LiveLayoutPreviewCard(
                                layoutName = selectedLayout.name,
                                visibleCards = previewVisibleCards,
                                visibleQuickActions = previewVisibleActions,
                                totalNetBalanceMinor = uiState.totalNetBalanceMinor,
                                currency = uiState.currency,
                                themePreference = uiState.themePreference,
                                language = uiState.language,
                                labels = labels
                            )
                        }
                    }

                    item(key = "section_cards_header") {
                        Column(
                            modifier = Modifier.padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = labels.cardsSectionTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = labels.cardsSectionHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    itemsIndexed(
                        items = workingCardOrder,
                        key = { _, card -> "cust_card_${card.name}" }
                    ) { index, card ->
                        val isVisible = selectedLayout.isCardVisible(card)
                        CustomizationOrderItemRow(
                            title = labels.cardTitle(card),
                            subtitle = labels.cardDescription(card),
                            icon = null,
                            visible = isVisible,
                            isDragging = cardDragState.isDragging(card),
                            canMoveUp = index > 0,
                            canMoveDown = index < workingCardOrder.lastIndex,
                            canToggleOff = selectedLayout.visibleCardsInOrder.size > 1,
                            labels = labels,
                            dragHandleModifier = Modifier.dashboardDragHandle(
                                dragState = cardDragState,
                                item = card,
                                enabled = true
                            ),
                            dragHandleTestTag = "cust_card_drag_${card.storageKey}",
                            moveUpTestTag = "cust_card_up_${card.storageKey}",
                            moveDownTestTag = "cust_card_down_${card.storageKey}",
                            switchTestTag = "cust_card_switch_${card.storageKey}",
                            onMoveUp = { onMoveCardOffset(card, -1) },
                            onMoveDown = { onMoveCardOffset(card, +1) },
                            onVisibilityChanged = { visible -> onCardVisibilityChanged(card, visible) },
                            modifier = Modifier.dashboardDraggableItem(cardDragState, card)
                        )
                    }

                    item(key = "section_quick_actions_header") {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = labels.quickActionsSectionTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = labels.quickActionsSectionHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    itemsIndexed(
                        items = workingActionOrder,
                        key = { _, action -> "cust_action_${action.name}" }
                    ) { index, action ->
                        val isVisible = selectedLayout.isQuickActionVisible(action)
                        CustomizationOrderItemRow(
                            title = labels.quickActionLabel(action),
                            subtitle = null,
                            icon = quickActionIcon(action),
                            visible = isVisible,
                            isDragging = actionDragState.isDragging(action),
                            canMoveUp = index > 0,
                            canMoveDown = index < workingActionOrder.lastIndex,
                            canToggleOff = selectedLayout.visibleQuickActionsInOrder.size > 1,
                            labels = labels,
                            dragHandleModifier = Modifier.dashboardDragHandle(
                                dragState = actionDragState,
                                item = action,
                                enabled = true
                            ),
                            dragHandleTestTag = "cust_action_drag_${action.storageKey}",
                            moveUpTestTag = "cust_action_up_${action.storageKey}",
                            moveDownTestTag = "cust_action_down_${action.storageKey}",
                            switchTestTag = "cust_action_switch_${action.storageKey}",
                            onMoveUp = { onMoveQuickActionOffset(action, -1) },
                            onMoveDown = { onMoveQuickActionOffset(action, +1) },
                            onVisibilityChanged = { visible -> onQuickActionVisibilityChanged(action, visible) },
                            modifier = Modifier.dashboardDraggableItem(actionDragState, action)
                        )
                    }
                }
            }
        }
    }

    when (val mode = nameDialogMode) {
        LayoutDialogMode.Create -> {
            LayoutNameInputDialog(
                title = labels.createLayoutTitle,
                initialName = "",
                labels = labels,
                onDismiss = { nameDialogMode = null },
                onConfirm = { name ->
                    nameDialogMode = null
                    onCreateLayout(name, selectedLayout.id)
                }
            )
        }
        is LayoutDialogMode.Rename -> {
            LayoutNameInputDialog(
                title = labels.renameLayoutTitle,
                initialName = mode.layout.name,
                labels = labels,
                onDismiss = { nameDialogMode = null },
                onConfirm = { name ->
                    nameDialogMode = null
                    onRenameLayout(mode.layout.id, name)
                }
            )
        }
        is LayoutDialogMode.Duplicate -> {
            LayoutNameInputDialog(
                title = labels.duplicateLayoutTitle,
                initialName = "${mode.layout.name} Copy",
                labels = labels,
                onDismiss = { nameDialogMode = null },
                onConfirm = { name ->
                    nameDialogMode = null
                    onDuplicateLayout(mode.layout.id, name)
                }
            )
        }
        null -> Unit
    }

    pendingDeleteLayout?.let { layoutToDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteLayout = null },
            title = { Text(labels.deleteLayoutTitle) },
            text = { Text("${labels.deleteLayoutMessage}\n\n${layoutToDelete.name}") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteLayout = null
                        onDeleteLayout(layoutToDelete.id)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_layout_button")
                ) {
                    Text(labels.confirmDeleteAction)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingDeleteLayout = null },
                    modifier = Modifier.testTag("cancel_delete_layout_button")
                ) {
                    Text(labels.cancelAction)
                }
            }
        )
    }

    pendingResetLayout?.let { layoutToReset ->
        AlertDialog(
            onDismissRequest = { pendingResetLayout = null },
            title = { Text(labels.resetLayoutTitle) },
            text = { Text("${labels.resetLayoutMessage}\n\n${layoutToReset.name}") },
            confirmButton = {
                Button(
                    onClick = {
                        pendingResetLayout = null
                        onResetLayout(layoutToReset.id)
                    },
                    modifier = Modifier.testTag("confirm_reset_layout_button")
                ) {
                    Text(labels.confirmResetAction)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingResetLayout = null },
                    modifier = Modifier.testTag("cancel_reset_layout_button")
                ) {
                    Text(labels.cancelAction)
                }
            }
        )
    }
}
