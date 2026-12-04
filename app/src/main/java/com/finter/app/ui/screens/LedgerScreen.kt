package com.finter.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
        uiState.selectedMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
    }
    val groupedByDay = remember(uiState.transactions) {
        uiState.transactions.groupBy { item ->
            Instant.ofEpochMilli(item.transaction.timestampEpochMs)
                .atZone(zone)
                .toLocalDate()
        }
    }

    val layoutDirection = LocalLayoutDirection.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .consumeWindowInsets(systemBarsPadding)
            .imePadding(),
        contentPadding = PaddingValues(
            start = systemBarsPadding.calculateStartPadding(layoutDirection) + 16.dp,
            end = systemBarsPadding.calculateEndPadding(layoutDirection) + 16.dp,
            top = systemBarsPadding.calculateTopPadding() + 12.dp,
            bottom = systemBarsPadding.calculateBottomPadding() + 108.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Month Switcher Header
        item(key = "month_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Encrypted Ledger",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    ) {
                        IconButton(onClick = onPreviousMonth, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "Previous month",
                            )
                        }
                        Text(
                            text = monthLabel,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )
                        IconButton(onClick = onNextMonth, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "Next month",
                            )
                        }
                    }
                }
            }
        }

        // Expressive Monthly Summary + Breakdown Card
        item(key = "monthly_summary") {
            MonthlyOverviewCard(
                totalExpenseMinorUnits = uiState.totalExpenseMinorUnits,
                totalIncomeMinorUnits = uiState.totalIncomeMinorUnits,
                breakdown = uiState.expenseBreakdown,
                currencyCode = currencyCode,
            )
        }

        // Search & Filter Controls
        item(key = "search_and_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChanged,
                    placeholder = { Text("Search notes, categories, expressions...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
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
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = uiState.selectedTypeFilter == null && uiState.selectedCategoryFilterId == null,
                        onClick = {
                            onTypeFilterChanged(null)
                            onCategoryFilterChanged(null)
                        },
                        label = { Text("All") },
                    )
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
                    categories.forEach { category ->
                        val shape = ExpressiveCatalog.rememberShape(category.shapeKey)
                        val color = ExpressiveCatalog.colorFromHex(category.colorHex)
                        FilterChip(
                            selected = uiState.selectedCategoryFilterId == category.id,
                            onClick = { onCategoryFilterChanged(category.id) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(shape)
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
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "No encrypted entries yet",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Switch to the calculator, type an amount, and press = to log your first expense.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            groupedByDay.forEach { (date, entries) ->
                item(key = "day_header_$date") {
                    DayGroupHeader(
                        date = date,
                        entries = entries,
                        currencyCode = currencyCode,
                    )
                }
                items(entries, key = { it.transaction.id }) { item ->
                    TransactionLedgerRow(
                        item = item,
                        onDelete = { onDeleteTransaction(item.transaction) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MonthlyOverviewCard(
    totalExpenseMinorUnits: Long,
    totalIncomeMinorUnits: Long,
    breakdown: List<CategoryBreakdownItem>,
    currencyCode: String,
) {
    val motion = MaterialTheme.motionScheme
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
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(motion.defaultSpatialSpec()),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column {
                    Text(
                        text = "Spent this month",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = expenseFormatted,
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Income $incomeFormatted",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = CircleShape,
                        color = if (netMinor >= 0L) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.tertiaryContainer
                        },
                    ) {
                        Text(
                            text = "Net $netFormatted",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (breakdown.isNotEmpty()) {
                // Multi-segment expressive capsule breakdown bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    breakdown.take(6).forEach { part ->
                        val weight = part.shareFraction.coerceAtLeast(0.03f)
                        Box(
                            modifier = Modifier
                                .weight(weight)
                                .height(14.dp)
                                .clip(CircleShape)
                                .background(ExpressiveCatalog.colorFromHex(part.category.colorHex)),
                        )
                    }
                }

                // Top category breakdown rows
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    breakdown.take(4).forEach { part ->
                        val badgeShape = ExpressiveCatalog.rememberShape(part.category.shapeKey)
                        val color = ExpressiveCatalog.colorFromHex(part.category.colorHex)
                        val pct = (part.shareFraction * 100f).roundToInt()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(badgeShape)
                                        .background(color.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = ExpressiveCatalog.iconFor(part.category.iconKey),
                                        contentDescription = null,
                                        tint = color,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                                Text(
                                    text = part.category.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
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
            else -> date.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
        }
    }
    val dayExpenseTotal = remember(entries) {
        entries.filter { it.transaction.type == TransactionType.EXPENSE }
            .sumOf { it.transaction.amountMinorUnits }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, start = 4.dp, end = 4.dp),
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
    onDelete: () -> Unit,
) {
    val tx = item.transaction
    val category = item.category
    val accent = ExpressiveCatalog.colorFromHex(category.colorHex)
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
            .format(DateTimeFormatter.ofPattern("h:mm a"))
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(badgeShape)
                    .background(accent.copy(alpha = 0.20f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = ExpressiveCatalog.iconFor(category.iconKey),
                    contentDescription = category.name,
                    tint = accent,
                    modifier = Modifier.size(22.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                val subtitle = tx.note.ifBlank { timeText }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (!tx.expression.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = tx.expression,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = formattedAmount,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (tx.type == TransactionType.EXPENSE) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete entry",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
