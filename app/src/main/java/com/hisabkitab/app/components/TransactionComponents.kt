package com.hisabkitab.app.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hisabkitab.app.models.CategoryEntity
import com.hisabkitab.app.models.CurrencyOption
import com.hisabkitab.app.models.TransactionType
import com.hisabkitab.app.models.TransactionWithWallet
import com.hisabkitab.app.models.WalletEntity
import com.hisabkitab.app.repositories.TransactionFilterCriteria
import com.hisabkitab.app.theme.LocalHisabKitabAppearance
import com.hisabkitab.app.theme.LocalHisabKitabColors
import com.hisabkitab.app.utilities.CurrencyFormatter
import com.hisabkitab.app.utilities.DateTimeFormatter
import com.hisabkitab.app.utilities.EditTransactionPreview
import com.hisabkitab.app.viewmodels.CalendarDaySummary
import com.hisabkitab.app.viewmodels.OverdraftWarningState

data class CatalogIconOption(
    val key: String,
    val label: String
)

val SelectableIncomeCategoryIcons: List<CatalogIconOption> = listOf(
    CatalogIconOption("work", "Work"),
    CatalogIconOption("briefcase", "Business"),
    CatalogIconOption("trending_up", "Growth"),
    CatalogIconOption("savings", "Returns"),
    CatalogIconOption("payments", "Payments"),
    CatalogIconOption("gift", "Gifts"),
    CatalogIconOption("store", "Store"),
    CatalogIconOption("bank", "Bank"),
    CatalogIconOption("star", "Bonus"),
    CatalogIconOption("laptop", "Remote")
)

val SelectableIncomeSourceIcons: List<CatalogIconOption> = listOf(
    CatalogIconOption("work", "Salary"),
    CatalogIconOption("briefcase", "Client"),
    CatalogIconOption("store", "Business"),
    CatalogIconOption("home", "Rental"),
    CatalogIconOption("bank", "Bank"),
    CatalogIconOption("payments", "Income"),
    CatalogIconOption("laptop", "Freelance"),
    CatalogIconOption("trending_up", "Investment"),
    CatalogIconOption("gift", "Gift"),
    CatalogIconOption("star", "Other")
)

val SelectableExpenseCategoryIcons: List<CatalogIconOption> = listOf(
    CatalogIconOption("groceries", "Groceries"),
    CatalogIconOption("bills", "Bills"),
    CatalogIconOption("transport", "Transport"),
    CatalogIconOption("home", "Housing"),
    CatalogIconOption("health", "Health"),
    CatalogIconOption("shopping", "Shopping"),
    CatalogIconOption("education", "Education"),
    CatalogIconOption("dining", "Dining"),
    CatalogIconOption("entertainment", "Leisure"),
    CatalogIconOption("personal_care", "Care"),
    CatalogIconOption("travel", "Travel"),
    CatalogIconOption("fitness", "Fitness"),
    CatalogIconOption("devices", "Tech"),
    CatalogIconOption("charity", "Charity"),
    CatalogIconOption("pets", "Pets"),
    CatalogIconOption("category", "General")
)

fun categoryIconFor(iconKey: String?, type: TransactionType): ImageVector = when (iconKey) {
    "work" -> Icons.Rounded.Work
    "briefcase", "business" -> Icons.Rounded.BusinessCenter
    "trending_up" -> Icons.AutoMirrored.Rounded.TrendingUp
    "savings" -> Icons.Rounded.Savings
    "payments" -> Icons.Rounded.Payments
    "gift" -> Icons.Rounded.CardGiftcard
    "store" -> Icons.Rounded.Storefront
    "bank" -> Icons.Rounded.AccountBalance
    "laptop" -> Icons.Rounded.LaptopMac
    "star" -> Icons.Rounded.Star
    "groceries" -> Icons.Rounded.ShoppingCart
    "bills", "receipt" -> Icons.Rounded.Receipt
    "transport", "directions_car" -> Icons.Rounded.DirectionsCar
    "home" -> Icons.Rounded.Home
    "health", "local_hospital" -> Icons.Rounded.LocalHospital
    "shopping", "shopping_bag" -> Icons.Rounded.ShoppingBag
    "education", "menu_book" -> Icons.AutoMirrored.Rounded.MenuBook
    "dining", "restaurant" -> Icons.Rounded.Restaurant
    "entertainment", "movie" -> Icons.Rounded.Movie
    "personal_care", "spa" -> Icons.Rounded.Spa
    "travel", "flight" -> Icons.Rounded.Flight
    "fitness" -> Icons.Rounded.FitnessCenter
    "devices" -> Icons.Rounded.Devices
    "charity" -> Icons.Rounded.VolunteerActivism
    "pets" -> Icons.Rounded.Pets
    "category" -> Icons.Rounded.Category
    else -> if (type == TransactionType.INCOME) {
        Icons.AutoMirrored.Rounded.TrendingUp
    } else {
        Icons.Rounded.Category
    }
}

fun incomeSourceIconFor(iconKey: String?): ImageVector = when (iconKey) {
    "work" -> Icons.Rounded.Work
    "briefcase", "business" -> Icons.Rounded.BusinessCenter
    "store" -> Icons.Rounded.Storefront
    "home" -> Icons.Rounded.Home
    "bank" -> Icons.Rounded.AccountBalance
    "payments" -> Icons.Rounded.Payments
    "laptop" -> Icons.Rounded.LaptopMac
    "trending_up" -> Icons.AutoMirrored.Rounded.TrendingUp
    "gift" -> Icons.Rounded.CardGiftcard
    "star" -> Icons.Rounded.Star
    else -> Icons.Rounded.Payments
}

@Composable
fun TransactionItemCard(
    item: TransactionWithWallet,
    currency: CurrencyOption,
    onEditClick: () -> Unit,
    onDeleteClick: (() -> Unit)? = null,
    showDate: Boolean = false,
    categoryIconKey: String? = null,
    modifier: Modifier = Modifier
) {
    val tx = item.transaction
    val isIncome = tx.type == TransactionType.INCOME
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    val amountColor = if (isIncome) themeColors.income else themeColors.expense
    val badgeBg = if (isIncome) {
        themeColors.incomeContainer
    } else {
        themeColors.expenseContainer
    }
    val walletAccent = item.walletColor.toAccentColor()

    Surface(
        onClick = onEditClick,
        modifier = modifier
            .fillMaxWidth()
            .testTag("tx_item_${tx.id}"),
        shape = appearance.innerShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = appearance.cardPadding, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = badgeBg,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = categoryIconFor(categoryIconKey, tx.type),
                        contentDescription = tx.categoryName,
                        tint = amountColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = tx.categoryName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(walletAccent)
                    )
                    Text(
                        text = if (showDate) {
                            "${item.walletName} • ${DateTimeFormatter.formatDate(tx.transactionDateMillis)}"
                        } else {
                            item.walletName
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isIncome && !tx.incomeSourceName.isNullOrBlank()) {
                    Text(
                        text = "Source: ${tx.incomeSourceName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = themeColors.income,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!tx.description.isNullOrBlank()) {
                    Text(
                        text = tx.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = CurrencyFormatter.formatSignedRupees(
                        amountRupees = tx.amountRupees,
                        isIncome = isIncome,
                        currencyOption = currency
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = amountColor
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("tx_edit_${tx.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit transaction",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (onDeleteClick != null) {
                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("tx_delete_${tx.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete transaction",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EditTransactionPreviewDialog(
    preview: EditTransactionPreview,
    currency: CurrencyOption,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirm Transaction Update") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Previous Entry",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${preview.originalType.name.lowercase().replaceFirstChar { it.uppercase() }} • ${
                                CurrencyFormatter.formatRupees(preview.originalAmountRupees, currency)
                            } • ${preview.originalWalletName}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        )

                        Text(
                            text = "Updated Entry",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${preview.updatedType.name.lowercase().replaceFirstChar { it.uppercase() }} • ${
                                CurrencyFormatter.formatRupees(preview.updatedAmountRupees, currency)
                            } • ${preview.updatedWalletName}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Text(
                    text = "Expected Wallet Balance Impact",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                preview.impacts.forEach { impact ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (impact.projectedBalanceRupees < 0L) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = impact.walletName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = impact.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${
                                    CurrencyFormatter.formatRupees(impact.currentBalanceRupees, currency)
                                } -> ${
                                    CurrencyFormatter.formatRupees(impact.projectedBalanceRupees, currency)
                                }",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_edit_preview_button")
            ) {
                Text("Confirm Update")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_edit_preview_button")
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun OverdraftWarningDialog(
    warning: OverdraftWarningState,
    currency: CurrencyOption,
    onConfirmProceed: () -> Unit,
    onDismiss: () -> Unit
) {
    val warningColor = LocalHisabKitabColors.current.warning
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = warningColor
            )
        },
        title = { Text("Negative Wallet Balance") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "This transaction will make \"${warning.walletName}\" go below zero.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Current Balance: ${
                                CurrencyFormatter.formatRupees(warning.currentBalanceRupees, currency)
                            }",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "Projected Balance: ${
                                CurrencyFormatter.formatRupees(warning.projectedBalanceRupees, currency)
                            }",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                Text(
                    text = "Do you want to proceed anyway?",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmProceed,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("confirm_overdraft_button")
            ) {
                Text("Proceed Anyway")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_overdraft_button")
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun TransactionCalendarCard(
    year: Int,
    monthZeroBased: Int,
    selectedDateMillis: Long,
    daySummaries: Map<Long, CalendarDaySummary>,
    onSelectDate: (Long) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier
) {
    val themeColors = LocalHisabKitabColors.current
    val appearance = LocalHisabKitabAppearance.current
    val cells = remember(year, monthZeroBased) {
        DateTimeFormatter.buildMonthCalendarCells(year, monthZeroBased)
    }
    val todayStart = remember { DateTimeFormatter.startOfDayLocal(System.currentTimeMillis()) }
    val weekdayLabels = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = appearance.cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(appearance.cardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPreviousMonth,
                    modifier = Modifier.testTag("calendar_prev_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Previous month"
                    )
                }

                Text(
                    text = DateTimeFormatter.formatMonthYear(year, monthZeroBased),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                IconButton(
                    onClick = onNextMonth,
                    modifier = Modifier.testTag("calendar_next_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Next month"
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                weekdayLabels.forEach { dayName ->
                    Text(
                        text = dayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            cells.chunked(7).forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    week.forEach { cell ->
                        if (cell == null) {
                            Spacer(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                            )
                        } else {
                            val isSelected = cell.dayStartMillis == selectedDateMillis
                            val isToday = cell.dayStartMillis == todayStart
                            val summary = daySummaries[cell.dayStartMillis]

                            Surface(
                                onClick = { onSelectDate(cell.dayStartMillis) },
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .testTag("calendar_day_${cell.dayOfMonth}"),
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else if (isToday) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                } else {
                                    Color.Transparent
                                },
                                border = if (isToday && !isSelected) {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                } else {
                                    null
                                }
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = cell.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    if (summary != null) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (summary.incomeRupees > 0L) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isSelected) Color(0xFFA7F3D0) else themeColors.income
                                                        )
                                                )
                                            }
                                            if (summary.expenseRupees > 0L) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isSelected) Color(0xFFFECACA) else themeColors.expense
                                                        )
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
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionFilterSheet(
    criteria: TransactionFilterCriteria,
    wallets: List<WalletEntity>,
    categories: List<CategoryEntity>,
    onTypeSelected: (TransactionType?) -> Unit,
    onWalletSelected: (Long?) -> Unit,
    onCategorySelected: (Long?) -> Unit,
    onDateRangeSelected: (Long?, Long?) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDateRangeDialog by remember { mutableStateOf(false) }

    val displayedCategories = remember(categories, criteria.type) {
        if (criteria.type == null) categories else categories.filter { it.type == criteria.type }
    }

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
                    text = "Filter Transactions",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                TextButton(
                    onClick = onClearAll,
                    modifier = Modifier.testTag("filter_clear_all_button")
                ) {
                    Text("Clear All")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Transaction Type", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = criteria.type == null,
                        onClick = { onTypeSelected(null) },
                        label = { Text("All Types") },
                        modifier = Modifier.testTag("filter_type_all")
                    )
                    FilterChip(
                        selected = criteria.type == TransactionType.INCOME,
                        onClick = { onTypeSelected(TransactionType.INCOME) },
                        label = { Text("Income") },
                        modifier = Modifier.testTag("filter_type_income")
                    )
                    FilterChip(
                        selected = criteria.type == TransactionType.EXPENSE,
                        onClick = { onTypeSelected(TransactionType.EXPENSE) },
                        label = { Text("Expense") },
                        modifier = Modifier.testTag("filter_type_expense")
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Date Range", style = MaterialTheme.typography.titleSmall)
                val todayStart = remember { DateTimeFormatter.startOfDayLocal(System.currentTimeMillis()) }
                val todayEnd = remember { DateTimeFormatter.endOfDayLocal(System.currentTimeMillis()) }
                val weekStart = remember { DateTimeFormatter.startOfThisWeekLocal() }
                val monthStart = remember { DateTimeFormatter.startOfThisMonthLocal() }

                val isAllDates = criteria.startDateMillis == null && criteria.endDateMillis == null
                val isToday = criteria.startDateMillis == todayStart && criteria.endDateMillis == todayEnd
                val isWeek = criteria.startDateMillis == weekStart && criteria.endDateMillis == todayEnd
                val isMonth = criteria.startDateMillis == monthStart && criteria.endDateMillis == todayEnd

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = isAllDates,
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
                        selected = !isAllDates && !isToday && !isWeek && !isMonth,
                        onClick = { showDateRangeDialog = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            if (criteria.startDateMillis != null && criteria.endDateMillis != null && !isToday && !isWeek && !isMonth) {
                                Text(
                                    "${DateTimeFormatter.formatDate(criteria.startDateMillis)} - ${
                                        DateTimeFormatter.formatDate(criteria.endDateMillis)
                                    }"
                                )
                            } else {
                                Text("Custom Range")
                            }
                        }
                    )
                }
            }

            if (wallets.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Wallet", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = criteria.walletId == null,
                            onClick = { onWalletSelected(null) },
                            label = { Text("All Wallets") }
                        )
                        wallets.forEach { wallet ->
                            FilterChip(
                                selected = criteria.walletId == wallet.id,
                                onClick = { onWalletSelected(wallet.id) },
                                label = { Text(wallet.name) }
                            )
                        }
                    }
                }
            }

            if (displayedCategories.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Category", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = criteria.categoryId == null,
                            onClick = { onCategorySelected(null) },
                            label = { Text("All Categories") }
                        )
                        displayedCategories.forEach { category ->
                            FilterChip(
                                selected = criteria.categoryId == category.id,
                                onClick = { onCategorySelected(category.id) },
                                label = { Text(category.name) }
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
                shape = RoundedCornerShape(14.dp)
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
                            val localStart = DateTimeFormatter.utcPickerMillisToLocalStartOfDay(startUtc)
                            val localEnd = DateTimeFormatter.endOfDayLocal(
                                DateTimeFormatter.utcPickerMillisToLocalStartOfDay(endUtc)
                            )
                            onDateRangeSelected(localStart, localEnd)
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
            DateRangePicker(
                state = pickerState,
                modifier = Modifier.height(440.dp)
            )
        }
    }
}
