package com.finter.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.finter.app.data.local.entity.CategoryEntity
import com.finter.app.data.local.entity.TransactionEntity
import com.finter.app.data.local.entity.TransactionType
import com.finter.app.data.local.entity.TransactionWithCategory
import com.finter.app.domain.CurrencyCatalog
import com.finter.app.ui.CategoryBreakdownItem
import com.finter.app.ui.LedgerUiState
import com.finter.app.ui.theme.ExpressiveCatalog
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private val MONTH_LABEL_FORMATTER = DateTimeFormatter.ofPattern("MMM yyyy")
private val DAY_HEADER_FORMATTER = DateTimeFormatter.ofPattern("EEE, MMM d")
private val ROW_TIME_FORMATTER = DateTimeFormatter.ofPattern("h:mm a")
private val DETAIL_TIME_FORMATTER = DateTimeFormatter.ofPattern("EEE, MMM d • h:mm a")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerScreen(
    uiState: LedgerUiState,
    categories: List<CategoryEntity>,
    currencyCode: String,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onTypeFilterChanged: (TransactionType?) -> Unit,
    onCategoryFilterChanged: (Long?) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    modifier: Modifier = Modifier,
    systemBarsPadding: PaddingValues = PaddingValues(0.dp),
) {
    val zone = remember { ZoneId.systemDefault() }
    val monthLabel = remember(uiState.selectedMonth) {
        uiState.selectedMonth.format(MONTH_LABEL_FORMATTER)
    }
    val groupedByDay = remember(uiState.transactions) {
        uiState.transactions.groupBy { item ->
            Instant.ofEpochMilli(item.transaction.timestampEpochMs)
                .atZone(zone)
                .toLocalDate()
        }
    }
    val activeFilterCategories = remember(categories, uiState.expenseBreakdown, uiState.selectedCategoryFilterId) {
        val activeIds = uiState.expenseBreakdown.map { it.category.id }.toSet()
        categories.filter { it.id in activeIds || it.id == uiState.selectedCategoryFilterId }
    }

    var inspectedItem by remember { mutableStateOf<TransactionWithCategory?>(null) }
    val layoutDirection = LocalLayoutDirection.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .consumeWindowInsets(systemBarsPadding)
            .imePadding(),
        contentPadding = PaddingValues(
            start = systemBarsPadding.calculateStartPadding(layoutDirection) + 16.dp,
            end = systemBarsPadding.calculateEndPadding(layoutDirection) + 16.dp,
            top = systemBarsPadding.calculateTopPadding() + 68.dp,
            bottom = systemBarsPadding.calculateBottomPadding() + 104.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Airy Monthly Summary Card with inline Month Switcher
        item(key = "monthly_summary") {
            MonthlyOverviewCard(
                monthLabel = monthLabel,
                totalExpenseMinorUnits = uiState.totalExpenseMinorUnits,
                totalIncomeMinorUnits = uiState.totalIncomeMinorUnits,
                breakdown = uiState.expenseBreakdown,
                currencyCode = currencyCode,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth,
            )
        }

        // Soft Search & Clean Filter Row
        item(key = "search_and_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChanged,
                    placeholder = { Text("Search ledger...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChanged("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "filter_all") {
                        FilterChip(
                            selected = uiState.selectedTypeFilter == null && uiState.selectedCategoryFilterId == null,
                            onClick = {
                                onTypeFilterChanged(null)
                                onCategoryFilterChanged(null)
                            },
                            label = { Text("All") },
                        )
                    }
                    item(key = "filter_expense") {
                        FilterChip(
                            selected = uiState.selectedTypeFilter == TransactionType.EXPENSE,
                            onClick = {
                                onTypeFilterChanged(
                                    if (uiState.selectedTypeFilter == TransactionType.EXPENSE) {
                                        null
                                    } else {
                                        TransactionType.EXPENSE
                                    },
                                )
                            },
                            label = { Text("Expenses") },
                        )
                    }
                    item(key = "filter_income") {
                        FilterChip(
                            selected = uiState.selectedTypeFilter == TransactionType.INCOME,
                            onClick = {
                                onTypeFilterChanged(
                                    if (uiState.selectedTypeFilter == TransactionType.INCOME) {
                                        null
                                    } else {
                                        TransactionType.INCOME
                                    },
                                )
                            },
                            label = { Text("Income") },
                        )
                    }
                    items(
                        items = activeFilterCategories,
                        key = { "cat_filter_${it.id}" },
                    ) { category ->
                        val color = remember(category.colorHex) { ExpressiveCatalog.colorFromHex(category.colorHex) }
                        FilterChip(
                            selected = uiState.selectedCategoryFilterId == category.id,
                            onClick = { onCategoryFilterChanged(category.id) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(color),
                                )
                            },
                            label = { Text(category.name) },
                        )
                    }
                }
            }
        }

        if (groupedByDay.isEmpty()) {
            item(key = "empty_ledger") {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "No entries this month",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Switch to Log, enter an amount, and press = to save.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            groupedByDay.forEach { (date, entries) ->
                item(key = "day_header_$date", contentType = "day_header") {
                    DayGroupHeader(
                        date = date,
                        entries = entries,
                        currencyCode = currencyCode,
                    )
                }
                item(key = "day_group_$date", contentType = "day_group") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            entries.forEachIndexed { index, item ->
                                TransactionLedgerRow(
                                    item = item,
                                    onClick = { inspectedItem = item },
                                )
                                if (index < entries.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 68.dp, end = 16.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectedItem?.let { item ->
        TransactionDetailSheet(
            item = item,
            onDismiss = { inspectedItem = null },
            onDelete = {
                onDeleteTransaction(item.transaction)
                inspectedItem = null
            },
        )
    }
}

@Composable
private fun MonthlyOverviewCard(
    monthLabel: String,
    totalExpenseMinorUnits: Long,
    totalIncomeMinorUnits: Long,
    breakdown: List<CategoryBreakdownItem>,
    currencyCode: String,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
) {
    val expenseFormatted = CurrencyCatalog.formatMinorUnits(totalExpenseMinorUnits, currencyCode)
    val incomeFormatted = CurrencyCatalog.formatMinorUnits(totalIncomeMinorUnits, currencyCode)
    val netMinor = totalIncomeMinorUnits - totalExpenseMinorUnits
    val netFormatted = CurrencyCatalog.formatMinorUnits(
        amountMinorUnits = kotlin.math.abs(netMinor),
        currencyCode = currencyCode,
        includeSign = netMinor != 0L,
        isExpense = netMinor < 0L,
    )

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Spent",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    ) {
                        IconButton(onClick = onPreviousMonth, modifier = Modifier.size(30.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "Previous month",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Text(
                            text = monthLabel,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                        IconButton(onClick = onNextMonth, modifier = Modifier.size(30.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Next month",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = expenseFormatted,
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "In $incomeFormatted",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Net $netFormatted",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (breakdown.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    breakdown.take(5).forEach { part ->
                        val weight = part.shareFraction.coerceAtLeast(0.03f)
                        Box(
                            modifier = Modifier
                                .weight(weight)
                                .height(10.dp)
                                .clip(CircleShape)
                                .background(ExpressiveCatalog.colorFromHex(part.category.colorHex)),
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    breakdown.take(3).forEach { part ->
                        val color = ExpressiveCatalog.colorFromHex(part.category.colorHex)
                        val pct = (part.shareFraction * 100f).roundToInt()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(color),
                                )
                                Text(
                                    text = part.category.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = "$pct%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Text(
                                text = CurrencyCatalog.formatMinorUnits(part.totalMinorUnits, currencyCode),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayGroupHeader(
    date: LocalDate,
    entries: List<TransactionWithCategory>,
    currencyCode: String,
) {
    val today = remember { LocalDate.now() }
    val label = remember(date) {
        when (date) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            else -> date.format(DAY_HEADER_FORMATTER)
        }
    }
    val dayExpenseTotal = remember(entries) {
        entries.filter { it.transaction.type == TransactionType.EXPENSE }
            .sumOf { it.transaction.amountMinorUnits }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, start = 6.dp, end = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (dayExpenseTotal > 0L) {
            Text(
                text = CurrencyCatalog.formatMinorUnits(
                    amountMinorUnits = dayExpenseTotal,
                    currencyCode = currencyCode,
                    includeSign = true,
                    isExpense = true,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TransactionLedgerRow(
    item: TransactionWithCategory,
    onClick: () -> Unit,
) {
    val tx = item.transaction
    val category = item.category
    val accent = remember(category.colorHex) { ExpressiveCatalog.colorFromHex(category.colorHex) }
    val badgeShape = ExpressiveCatalog.rememberShape(category.shapeKey)
    val formattedAmount = CurrencyCatalog.formatMinorUnits(
        amountMinorUnits = tx.amountMinorUnits,
        currencyCode = tx.currencyCode,
        includeSign = true,
        isExpense = tx.type == TransactionType.EXPENSE,
    )
    val timeText = remember(tx.timestampEpochMs) {
        Instant.ofEpochMilli(tx.timestampEpochMs)
            .atZone(ZoneId.systemDefault())
            .format(ROW_TIME_FORMATTER)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(badgeShape)
                .background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = ExpressiveCatalog.iconFor(category.iconKey),
                contentDescription = category.name,
                tint = accent,
                modifier = Modifier.size(20.dp),
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = category.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            val subtitle = when {
                tx.note.isNotBlank() -> tx.note
                !tx.expression.isNullOrBlank() -> "${tx.expression} • $timeText"
                else -> timeText
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Text(
            text = formattedAmount,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (tx.type == TransactionType.EXPENSE) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.primary
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionDetailSheet(
    item: TransactionWithCategory,
    onDismiss: () -> Unit,
    onDelete: () -> Unit,
) {
    val tx = item.transaction
    val category = item.category
    val accent = remember(category.colorHex) { ExpressiveCatalog.colorFromHex(category.colorHex) }
    val badgeShape = ExpressiveCatalog.rememberShape(category.shapeKey)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val formattedAmount = CurrencyCatalog.formatMinorUnits(
        amountMinorUnits = tx.amountMinorUnits,
        currencyCode = tx.currencyCode,
        includeSign = true,
        isExpense = tx.type == TransactionType.EXPENSE,
    )
    val timestampText = remember(tx.timestampEpochMs) {
        Instant.ofEpochMilli(tx.timestampEpochMs)
            .atZone(ZoneId.systemDefault())
            .format(DETAIL_TIME_FORMATTER)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(badgeShape)
                        .background(accent.copy(alpha = 0.20f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = ExpressiveCatalog.iconFor(category.iconKey),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = timestampText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Text(
                    text = formattedAmount,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (tx.type == TransactionType.EXPENSE) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
            }

            if (!tx.expression.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Calculated from ${tx.expression}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (tx.note.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = tx.note,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onDelete,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Delete Entry")
            }
        }
    }
}
