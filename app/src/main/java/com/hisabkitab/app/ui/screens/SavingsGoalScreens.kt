package com.hisabkitab.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.components.GoalDeleteConfirmationDialog
import com.hisabkitab.app.components.SavingsActivityCard
import com.hisabkitab.app.components.toAccentColor
import com.hisabkitab.app.components.toImageVector
import com.hisabkitab.app.models.SavingsGoalEntity
import com.hisabkitab.app.models.SavingsGoalIcon
import com.hisabkitab.app.models.SavingsGoalStatus
import com.hisabkitab.app.models.WalletColor
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.SavingsCalculator
import com.hisabkitab.app.viewmodels.GoalDeleteDialogState
import com.hisabkitab.app.viewmodels.SavingsGoalDetailsUiState
import com.hisabkitab.app.viewmodels.SavingsGoalEditorUiState
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditSavingsGoalScreen(
    uiState: SavingsGoalEditorUiState,
    onBackClick: () -> Unit,
    onNameChanged: (String) -> Unit,
    onTargetAmountChanged: (String) -> Unit,
    onDeadlineChanged: (Long?) -> Unit,
    onIconSelected: (SavingsGoalIcon) -> Unit,
    onColorSelected: (WalletColor) -> Unit,
    onDescriptionChanged: (String) -> Unit,
    onSaveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isEditing = uiState.editingGoalId != null
    var showDeadlinePicker by remember { mutableStateOf(false) }
    val appearance = LocalHisabKitabAppearance.current

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = if (isEditing) "Edit Savings Goal" else "Create Savings Goal",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("goal_editor_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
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
            if (!uiState.isLoaded) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else if (uiState.notFound) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Savings goal not found", style = MaterialTheme.typography.headlineSmall)
                    Button(onClick = onBackClick) {
                        Text("Back")
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 640.dp),
                    contentPadding = PaddingValues(
                        horizontal = appearance.screenPadding,
                        vertical = appearance.listSpacing
                    ),
                    verticalArrangement = Arrangement.spacedBy(appearance.listSpacing)
                ) {
                    if (uiState.generalError != null) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        text = uiState.generalError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = uiState.name,
                            onValueChange = onNameChanged,
                            label = { Text("Goal Name") },
                            placeholder = { Text("e.g., Emergency Fund, New Laptop") },
                            singleLine = true,
                            isError = uiState.nameError != null,
                            supportingText = {
                                if (uiState.nameError != null) {
                                    Text(uiState.nameError)
                                } else {
                                    Text("Up to 50 characters")
                                }
                            },
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("goal_name_input")
                        )
                    }

                    item {
                        OutlinedTextField(
                            value = uiState.targetAmountText,
                            onValueChange = onTargetAmountChanged,
                            label = { Text("Target Amount (${uiState.currency.code})") },
                            prefix = { Text("${uiState.currency.symbol} ") },
                            placeholder = { Text("50000") },
                            singleLine = true,
                            isError = uiState.targetAmountError != null,
                            supportingText = {
                                if (uiState.targetAmountError != null) {
                                    Text(uiState.targetAmountError)
                                } else {
                                    Text("Whole rupees only")
                                }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("goal_target_input")
                        )
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Target Date (Optional)",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Surface(
                                onClick = { showDeadlinePicker = true },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("goal_deadline_button")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CalendarMonth,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = uiState.deadlineMillis?.let {
                                                DateTimeFormatter.formatDate(it)
                                            } ?: "No target date set",
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                    }
                                    if (uiState.deadlineMillis != null) {
                                        IconButton(onClick = { onDeadlineChanged(null) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Clear,
                                                contentDescription = "Clear target date"
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = "Choose",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Goal Icon", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SavingsGoalIcon.entries.forEach { icon ->
                                    FilterChip(
                                        selected = uiState.icon == icon,
                                        onClick = { onIconSelected(icon) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = icon.toImageVector(),
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        label = { Text(icon.label) },
                                        modifier = Modifier.testTag("goal_icon_${icon.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Accent Color", style = MaterialTheme.typography.titleSmall)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                WalletColor.entries.forEach { color ->
                                    val accent = color.toAccentColor()
                                    val selected = uiState.color == color
                                    Surface(
                                        onClick = { onColorSelected(color) },
                                        shape = CircleShape,
                                        color = accent,
                                        border = if (selected) {
                                            BorderStroke(3.dp, MaterialTheme.colorScheme.onBackground)
                                        } else {
                                            null
                                        },
                                        modifier = Modifier
                                            .size(42.dp)
                                            .testTag("goal_color_${color.name.lowercase()}")
                                    ) {
                                        if (selected) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = color.label,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        OutlinedTextField(
                            value = uiState.description,
                            onValueChange = onDescriptionChanged,
                            label = { Text("Notes / Purpose (Optional)") },
                            placeholder = { Text("Why you are saving for this goal") },
                            maxLines = 3,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("goal_description_input")
                        )
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = onBackClick,
                                enabled = !uiState.isSaving,
                                shape = appearance.buttonShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                            ) {
                                Text("Cancel")
                            }

                            Button(
                                onClick = onSaveClick,
                                enabled = !uiState.isSaving,
                                shape = appearance.buttonShape,
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(52.dp)
                                    .testTag("save_goal_button")
                            ) {
                                if (uiState.isSaving) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Text(
                                        text = if (isEditing) "Save Changes" else "Create Goal",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeadlinePicker) {
        val initialMillis = uiState.deadlineMillis ?: System.currentTimeMillis()
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateTimeFormatter.localStartOfDayToUtcPickerMillis(initialMillis)
        )
        DatePickerDialog(
            onDismissRequest = { showDeadlinePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utcMillis ->
                            onDeadlineChanged(DateTimeFormatter.utcPickerMillisToLocalStartOfDay(utcMillis))
                        }
                        showDeadlinePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeadlinePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavingsGoalDetailsScreen(
    uiState: SavingsGoalDetailsUiState,
    deleteDialogState: GoalDeleteDialogState,
    onBackClick: () -> Unit,
    onEditClick: (Long) -> Unit,
    onContributeClick: (Long) -> Unit,
    onWithdrawClick: (Long) -> Unit,
    onTogglePauseClick: (SavingsGoalEntity) -> Unit,
    onMarkCompletedClick: () -> Unit,
    onDeleteRequest: (SavingsGoalEntity) -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    val title = if (uiState is SavingsGoalDetailsUiState.Ready) {
                        uiState.goal.name
                    } else {
                        "Goal Details"
                    }
                    Text(text = title, style = MaterialTheme.typography.titleLarge)
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("goal_details_back")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (uiState is SavingsGoalDetailsUiState.Ready) {
                        IconButton(
                            onClick = { onEditClick(uiState.goal.id) },
                            modifier = Modifier.testTag("goal_details_edit")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit goal"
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
            when (uiState) {
                SavingsGoalDetailsUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
                SavingsGoalDetailsUiState.NotFound -> {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Savings goal not found", style = MaterialTheme.typography.headlineSmall)
                        Button(onClick = onBackClick) {
                            Text("Back to Savings")
                        }
                    }
                }
                is SavingsGoalDetailsUiState.Ready -> {
                    val goal = uiState.goal
                    val currency = uiState.currency
                    val accent = goal.color.toAccentColor()
                    val fraction = SavingsCalculator.computeGoalProgressFraction(goal)
                    val percent = SavingsCalculator.computeGoalProgressPercent(goal)
                    val remaining = max(0L, goal.targetAmountRupees - goal.savedAmountRupees)
                    val themeColors = LocalHisabKitabColors.current
                    val appearance = LocalHisabKitabAppearance.current

                    val statusColor = when (goal.status) {
                        SavingsGoalStatus.ACTIVE -> themeColors.income
                        SavingsGoalStatus.PAUSED -> themeColors.warning
                        SavingsGoalStatus.COMPLETED -> MaterialTheme.colorScheme.secondary
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp),
                        contentPadding = PaddingValues(
                            horizontal = appearance.screenPadding,
                            vertical = appearance.elementSpacing
                        ),
                        verticalArrangement = Arrangement.spacedBy(appearance.listSpacing)
                    ) {
                        item {
                            Surface(
                                shape = appearance.cardShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(appearance.cardPadding),
                                    verticalArrangement = Arrangement.spacedBy(appearance.elementSpacing)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                color = accent.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = goal.icon.toImageVector(),
                                                        contentDescription = goal.name,
                                                        tint = accent,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                }
                                            }
                                            Column {
                                                Text(
                                                    text = goal.name,
                                                    style = MaterialTheme.typography.titleLarge,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = goal.deadlineMillis?.let {
                                                        "Deadline: ${DateTimeFormatter.formatDate(it)}"
                                                    } ?: "No target deadline",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }

                                        Surface(
                                            color = statusColor.copy(alpha = 0.14f),
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                text = goal.status.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = statusColor,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = CurrencyFormatter.formatRupees(goal.savedAmountRupees, currency),
                                        style = MaterialTheme.typography.displaySmall,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )

                                    LinearProgressIndicator(
                                        progress = { fraction },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(50)),
                                        color = accent,
                                        trackColor = accent.copy(alpha = 0.16f),
                                        strokeCap = StrokeCap.Round
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Target: ${
                                                CurrencyFormatter.formatRupees(goal.targetAmountRupees, currency)
                                            }",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "$percent% • ${
                                                if (remaining == 0L) "Completed"
                                                else "${CurrencyFormatter.formatRupees(remaining, currency)} left"
                                            }",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    if (!goal.description.isNullOrBlank()) {
                                        Text(
                                            text = goal.description,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                                .padding(12.dp)
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (goal.status == SavingsGoalStatus.ACTIVE) {
                                        Button(
                                            onClick = { onContributeClick(goal.id) },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("goal_details_contribute")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text("Contribute")
                                        }
                                    }
                                    if (goal.savedAmountRupees > 0L) {
                                        OutlinedButton(
                                            onClick = { onWithdrawClick(goal.id) },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("goal_details_withdraw")
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.CallMade,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text("Withdraw")
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (goal.status != SavingsGoalStatus.COMPLETED) {
                                        OutlinedButton(
                                            onClick = { onTogglePauseClick(goal) },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(46.dp)
                                                .testTag("goal_details_pause_resume")
                                        ) {
                                            Icon(
                                                imageVector = if (goal.status == SavingsGoalStatus.PAUSED) {
                                                    Icons.Rounded.PlayArrow
                                                } else {
                                                    Icons.Rounded.Pause
                                                },
                                                contentDescription = null,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text(
                                                if (goal.status == SavingsGoalStatus.PAUSED) "Resume" else "Pause"
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = onMarkCompletedClick,
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(46.dp)
                                                .testTag("goal_details_complete")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text("Mark Done")
                                        }
                                    }
                                }

                                OutlinedButton(
                                    onClick = { onDeleteRequest(goal) },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                        .testTag("goal_details_delete")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Delete Savings Goal")
                                }
                            }
                        }

                        item {
                            Text(
                                text = "Goal Savings Activity (${uiState.activities.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (uiState.activities.isEmpty()) {
                            item {
                                Surface(
                                    shape = appearance.innerShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(
                                        1.dp,
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                    )
                                ) {
                                    Text(
                                        text = "No contributions or withdrawals recorded for this goal yet.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp)
                                    )
                                }
                            }
                        } else {
                            items(
                                items = uiState.activities,
                                key = { "goal_act_${it.id}" }
                            ) { activity ->
                                SavingsActivityCard(
                                    activity = activity,
                                    currency = currency
                                )
                            }
                        }
                    }

                    GoalDeleteConfirmationDialog(
                        state = deleteDialogState,
                        currency = currency,
                        onConfirm = onConfirmDelete,
                        onDismiss = onDismissDelete
                    )
                }
            }
        }
    }
}
