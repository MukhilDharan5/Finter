package com.finter.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.finter.app.data.local.entity.CategoryEntity
import com.finter.app.data.local.entity.TransactionEntity
import com.finter.app.data.local.entity.TransactionType
import com.finter.app.data.local.entity.TransactionWithCategory
import com.finter.app.data.preferences.VaultSettings
import com.finter.app.data.repository.FinanceRepository
import com.finter.app.domain.CalcOperator
import com.finter.app.domain.CalculatorEngine
import com.finter.app.domain.CurrencyCatalog
import com.finter.app.domain.EvaluationResult
import com.finter.app.security.VaultSecurityInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

enum class AppMode {
    CALCULATOR,
    TRACKER,
}

enum class AppDestination {
    CALCULATOR,
    LEDGER,
    VAULT,
}

enum class CalculatorStage {
    CALCULATOR,
    CATEGORY_PICKER,
    LOGGED_CELEBRATION,
}

data class CalculatorUiState(
    val stage: CalculatorStage = CalculatorStage.CALCULATOR,
    val expression: String = "0",
    val livePreviewText: String? = null,
    val errorMessage: String? = null,
    val justEvaluated: Boolean = false,
    val evaluatedFormulaText: String? = null,
    val transactionType: TransactionType = TransactionType.EXPENSE,
    val pendingAmountMinorUnits: Long = 0L,
    val pendingFormattedAmount: String = "",
    val pendingExpression: String? = null,
    val selectedCategoryId: Long? = null,
    val noteText: String = "",
    val selectedTimestampMs: Long = System.currentTimeMillis(),
    val lastLoggedSummary: String = "",
    val lastLoggedShapeKey: String = "cookie9",
)

data class CategoryBreakdownItem(
    val category: CategoryEntity,
    val totalMinorUnits: Long,
    val shareFraction: Float,
)

data class LedgerUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val searchQuery: String = "",
    val selectedTypeFilter: TransactionType? = null,
    val selectedCategoryFilterId: Long? = null,
    val transactions: List<TransactionWithCategory> = emptyList(),
    val totalExpenseMinorUnits: Long = 0L,
    val totalIncomeMinorUnits: Long = 0L,
    val expenseBreakdown: List<CategoryBreakdownItem> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: FinanceRepository,
) : ViewModel() {

    val settings: StateFlow<VaultSettings> = repository.settings

    private val _appMode = MutableStateFlow(AppMode.TRACKER)
    val appMode: StateFlow<AppMode> = _appMode.asStateFlow()

    private val _destination = MutableStateFlow(AppDestination.CALCULATOR)
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    private val _isVaultUnlocked = MutableStateFlow(!repository.settings.value.biometricLockEnabled)
    val isVaultUnlocked: StateFlow<Boolean> = _isVaultUnlocked.asStateFlow()

    private val _calculatorState = MutableStateFlow(CalculatorUiState())
    val calculatorState: StateFlow<CalculatorUiState> = _calculatorState.asStateFlow()

    private val _selectedMonth = MutableStateFlow(YearMonth.now())
    private val _searchQuery = MutableStateFlow("")
    private val _selectedTypeFilter = MutableStateFlow<TransactionType?>(null)
    private val _selectedCategoryFilterId = MutableStateFlow<Long?>(null)

    private val _securityInfo = MutableStateFlow(repository.getSecurityInfo())
    val securityInfo: StateFlow<VaultSecurityInfo> = _securityInfo.asStateFlow()

    private val _lastDeletedTransaction = MutableStateFlow<TransactionEntity?>(null)
    val lastDeletedTransaction: StateFlow<TransactionEntity?> = _lastDeletedTransaction.asStateFlow()

    val activeCategories: StateFlow<List<CategoryEntity>> = _calculatorState
        .flatMapLatest { state -> repository.observeCategories(state.transactionType) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allCategories: StateFlow<List<CategoryEntity>> = repository.observeAllCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val todaySpentMinorUnits: StateFlow<Long> = run {
        val zone = ZoneId.systemDefault()
        val startOfDay = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
        val endOfDay = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        repository.observeTotalInRange(TransactionType.EXPENSE, startOfDay, endOfDay)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)
    }

    private val monthTransactionsFlow = _selectedMonth.flatMapLatest { month ->
        val zone = ZoneId.systemDefault()
        val startMs = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val endMs = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        repository.observeTransactionsInRange(startMs, endMs)
    }

    val ledgerState: StateFlow<LedgerUiState> = combine(
        _selectedMonth,
        _searchQuery,
        _selectedTypeFilter,
        _selectedCategoryFilterId,
        monthTransactionsFlow,
    ) { month, query, typeFilter, catFilterId, monthItems ->
        val trimmedQuery = query.trim().lowercase()
        val filtered = monthItems.filter { item ->
            val matchesType = typeFilter == null || item.transaction.type == typeFilter
            val matchesCat = catFilterId == null || item.category.id == catFilterId
            val matchesQuery = trimmedQuery.isEmpty() ||
                item.category.name.lowercase().contains(trimmedQuery) ||
                item.transaction.note.lowercase().contains(trimmedQuery) ||
                item.transaction.expression.orEmpty().lowercase().contains(trimmedQuery)
            matchesType && matchesCat && matchesQuery
        }

        val totalExpense = monthItems
            .filter { it.transaction.type == TransactionType.EXPENSE }
            .sumOf { it.transaction.amountMinorUnits }
        val totalIncome = monthItems
            .filter { it.transaction.type == TransactionType.INCOME }
            .sumOf { it.transaction.amountMinorUnits }

        val breakdown = monthItems
            .filter { it.transaction.type == TransactionType.EXPENSE }
            .groupBy { it.category }
            .map { (cat, entries) ->
                val sum = entries.sumOf { it.transaction.amountMinorUnits }
                val fraction = if (totalExpense > 0L) sum.toFloat() / totalExpense.toFloat() else 0f
                CategoryBreakdownItem(cat, sum, fraction)
            }
            .sortedByDescending { it.totalMinorUnits }

        LedgerUiState(
            selectedMonth = month,
            searchQuery = query,
            selectedTypeFilter = typeFilter,
            selectedCategoryFilterId = catFilterId,
            transactions = filtered,
            totalExpenseMinorUnits = totalExpense,
            totalIncomeMinorUnits = totalIncome,
            expenseBreakdown = breakdown,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LedgerUiState())

    val allTransactions: StateFlow<List<TransactionWithCategory>> = repository.observeAllTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureDefaultCategories()
            _securityInfo.value = repository.getSecurityInfo()
        }
    }

    fun setAppMode(mode: AppMode) {
        if (_appMode.value == mode) return
        _appMode.value = mode

        if (mode == AppMode.CALCULATOR) {
            _calculatorState.update { current ->
                val expr = current.expression
                current.copy(
                    stage = CalculatorStage.CALCULATOR,
                    livePreviewText = computeLivePreview(expr, calculatorOnly = true),
                    errorMessage = null,
                    justEvaluated = false,
                    evaluatedFormulaText = null,
                )
            }
        } else {
            _destination.value = AppDestination.CALCULATOR
            _calculatorState.update { current ->
                val rawExpr = current.expression
                val sanitizedExpr = when (val res = CalculatorEngine.evaluate(rawExpr)) {
                    is EvaluationResult.Success -> if (res.value < BigDecimal.ZERO) "0" else rawExpr
                    is EvaluationResult.Error -> "0"
                }
                current.copy(
                    stage = CalculatorStage.CALCULATOR,
                    expression = sanitizedExpr,
                    livePreviewText = computeLivePreview(sanitizedExpr, calculatorOnly = false),
                    errorMessage = null,
                    justEvaluated = false,
                    evaluatedFormulaText = null,
                )
            }
        }
    }

    fun navigateTo(destination: AppDestination) {
        _destination.value = destination
        if (destination == AppDestination.VAULT) {
            refreshSecurityInfo()
        }
    }

    fun unlockVault() {
        _isVaultUnlocked.value = true
    }

    fun lockVault() {
        if (settings.value.biometricLockEnabled) {
            _isVaultUnlocked.value = false
        }
    }

    fun refreshSecurityInfo() {
        viewModelScope.launch(Dispatchers.IO) {
            _securityInfo.value = repository.getSecurityInfo()
        }
    }

    fun onDigit(digit: Char) {
        updateExpression(resetIfJustEvaluated = true) { CalculatorEngine.appendDigit(it, digit) }
    }

    fun onDoubleZero() {
        updateExpression(resetIfJustEvaluated = true) { CalculatorEngine.appendDoubleZero(it) }
    }

    fun onDecimal() {
        updateExpression(resetIfJustEvaluated = true) { CalculatorEngine.appendDecimal(it) }
    }

    fun onOperator(operator: CalcOperator) {
        updateExpression(resetIfJustEvaluated = false) { CalculatorEngine.appendOperator(it, operator) }
    }

    fun onPercent() {
        updateExpression(resetIfJustEvaluated = false) { CalculatorEngine.appendPercent(it) }
    }

    fun onBackspace() {
        updateExpression(resetIfJustEvaluated = false) { CalculatorEngine.backspace(it) }
    }

    fun onClear() {
        _calculatorState.update {
            it.copy(
                expression = "0",
                livePreviewText = null,
                errorMessage = null,
                justEvaluated = false,
                evaluatedFormulaText = null,
            )
        }
    }

    fun onTransactionTypeChanged(type: TransactionType) {
        _calculatorState.update {
            it.copy(
                transactionType = type,
                selectedCategoryId = null,
                errorMessage = null,
            )
        }
    }

    fun onEqualsPressed() {
        val current = _calculatorState.value
        val isCalculatorOnly = _appMode.value == AppMode.CALCULATOR

        when (val result = CalculatorEngine.evaluate(current.expression)) {
            is EvaluationResult.Error -> {
                _calculatorState.update { it.copy(errorMessage = result.message) }
            }
            is EvaluationResult.Success -> {
                if (isCalculatorOnly) {
                    val formatted = CalculatorEngine.formatForDisplay(
                        value = result.value,
                        maxFractionDigits = CALCULATOR_MAX_FRACTION_DIGITS,
                    )
                    val formula = if (CalculatorEngine.hasOperators(current.expression)) {
                        current.expression
                    } else {
                        null
                    }
                    _calculatorState.update {
                        it.copy(
                            expression = formatted,
                            livePreviewText = null,
                            errorMessage = null,
                            justEvaluated = true,
                            evaluatedFormulaText = formula,
                        )
                    }
                    return
                }

                val currency = CurrencyCatalog.findByCode(settings.value.currencyCode)
                if (result.value <= BigDecimal.ZERO) {
                    val formattedNum = CalculatorEngine.formatForDisplay(result.value, currency.fractionDigits)
                    _calculatorState.update {
                        it.copy(
                            expression = formattedNum,
                            livePreviewText = null,
                            errorMessage = "Enter an amount above 0 to log",
                        )
                    }
                    return
                }

                val minorUnits = runCatching {
                    CalculatorEngine.toMinorUnits(result.value, currency.fractionDigits)
                }.getOrElse {
                    _calculatorState.update { it.copy(errorMessage = "Amount is too large") }
                    return
                }

                if (minorUnits <= 0L) {
                    _calculatorState.update {
                        it.copy(errorMessage = "Enter an amount above 0 to log")
                    }
                    return
                }

                val hadOperators = CalculatorEngine.hasOperators(current.expression)
                val formattedAmount = CurrencyCatalog.formatMinorUnits(minorUnits, currency.code)
                val normalizedNumber = CalculatorEngine.formatForDisplay(result.value, currency.fractionDigits)

                _calculatorState.update {
                    it.copy(
                        stage = CalculatorStage.CATEGORY_PICKER,
                        expression = normalizedNumber,
                        livePreviewText = null,
                        errorMessage = null,
                        justEvaluated = false,
                        evaluatedFormulaText = null,
                        pendingAmountMinorUnits = minorUnits,
                        pendingFormattedAmount = formattedAmount,
                        pendingExpression = if (hadOperators) current.expression else null,
                        selectedCategoryId = null,
                        noteText = "",
                        selectedTimestampMs = System.currentTimeMillis(),
                    )
                }
            }
        }
    }

    fun onBackToCalculator() {
        _calculatorState.update {
            it.copy(
                stage = CalculatorStage.CALCULATOR,
                selectedCategoryId = null,
                errorMessage = null,
            )
        }
    }

    fun onNoteChanged(note: String) {
        _calculatorState.update { it.copy(noteText = note.take(120)) }
    }

    fun onDateSelected(utcDateMillis: Long) {
        val zone = ZoneId.systemDefault()
        val pickedLocalDate = Instant.ofEpochMilli(utcDateMillis).atZone(ZoneId.of("UTC")).toLocalDate()
        val currentLocalTime = Instant.ofEpochMilli(System.currentTimeMillis()).atZone(zone).toLocalTime()
        val combinedEpoch = pickedLocalDate.atTime(currentLocalTime).atZone(zone).toInstant().toEpochMilli()
        _calculatorState.update { it.copy(selectedTimestampMs = combinedEpoch) }
    }

    fun onCategoryTapped(category: CategoryEntity) {
        val state = _calculatorState.value
        val shouldInstantLog = settings.value.instantLogOnCategoryTap ||
            state.selectedCategoryId == category.id

        if (shouldInstantLog) {
            saveTransactionWithCategory(category)
        } else {
            _calculatorState.update { it.copy(selectedCategoryId = category.id) }
        }
    }

    fun onSavePendingTransaction() {
        val state = _calculatorState.value
        val categoryId = state.selectedCategoryId ?: return
        val category = activeCategories.value.firstOrNull { it.id == categoryId } ?: return
        saveTransactionWithCategory(category)
    }

    private fun saveTransactionWithCategory(category: CategoryEntity) {
        val state = _calculatorState.value
        if (state.pendingAmountMinorUnits <= 0L) return

        val currencyCode = settings.value.currencyCode
        val formattedAmount = state.pendingFormattedAmount

        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.logTransaction(
                    amountMinorUnits = state.pendingAmountMinorUnits,
                    currencyCode = currencyCode,
                    type = state.transactionType,
                    categoryId = category.id,
                    expression = state.pendingExpression,
                    note = state.noteText,
                    timestampEpochMs = state.selectedTimestampMs,
                )
                _securityInfo.value = repository.getSecurityInfo()
            }

            _calculatorState.update {
                it.copy(
                    stage = CalculatorStage.LOGGED_CELEBRATION,
                    lastLoggedSummary = "$formattedAmount • ${category.name}",
                    lastLoggedShapeKey = category.shapeKey,
                )
            }

            delay(900L)

            _calculatorState.update { current ->
                if (current.stage == CalculatorStage.LOGGED_CELEBRATION) {
                    CalculatorUiState(transactionType = current.transactionType)
                } else {
                    current
                }
            }
        }
    }

    fun createCategory(
        name: String,
        iconKey: String,
        shapeKey: String,
        colorHex: Long,
        type: TransactionType,
        selectImmediately: Boolean = true,
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return

        viewModelScope.launch {
            val created = withContext(Dispatchers.IO) {
                repository.createCategory(
                    name = cleanName,
                    iconKey = iconKey,
                    shapeKey = shapeKey,
                    colorHex = colorHex,
                    type = type,
                )
            }
            if (selectImmediately && _calculatorState.value.stage == CalculatorStage.CATEGORY_PICKER) {
                _calculatorState.update {
                    it.copy(
                        transactionType = created.type,
                        selectedCategoryId = created.id,
                    )
                }
            }
        }
    }

    fun archiveCategory(categoryId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.archiveCategory(categoryId)
        }
    }

    fun previousMonth() {
        _selectedMonth.update { it.minusMonths(1) }
    }

    fun nextMonth() {
        _selectedMonth.update { it.plusMonths(1) }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onTypeFilterChanged(type: TransactionType?) {
        _selectedTypeFilter.value = type
    }

    fun onCategoryFilterChanged(categoryId: Long?) {
        _selectedCategoryFilterId.value = if (_selectedCategoryFilterId.value == categoryId) null else categoryId
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteTransaction(transaction)
            _lastDeletedTransaction.value = transaction
            _securityInfo.value = repository.getSecurityInfo()
        }
    }

    fun undoDelete() {
        val toRestore = _lastDeletedTransaction.value ?: return
        _lastDeletedTransaction.value = null
        viewModelScope.launch(Dispatchers.IO) {
            repository.restoreTransaction(toRestore)
            _securityInfo.value = repository.getSecurityInfo()
        }
    }

    fun clearAllTransactions() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAllTransactions()
            _lastDeletedTransaction.value = null
            _securityInfo.value = repository.getSecurityInfo()
        }
    }

    fun setCurrency(code: String) {
        repository.updateSettings { it.copy(currencyCode = code) }
        val isCalcOnly = _appMode.value == AppMode.CALCULATOR
        _calculatorState.update { current ->
            current.copy(livePreviewText = computeLivePreview(current.expression, isCalcOnly))
        }
    }

    fun setBiometricLock(enabled: Boolean) {
        repository.updateSettings { it.copy(biometricLockEnabled = enabled) }
        if (!enabled) {
            _isVaultUnlocked.value = true
        }
    }

    fun setScreenPrivacy(enabled: Boolean) {
        repository.updateSettings { it.copy(screenPrivacyEnabled = enabled) }
    }

    fun setInstantLog(enabled: Boolean) {
        repository.updateSettings { it.copy(instantLogOnCategoryTap = enabled) }
    }

    fun buildCsvExportContent(): String {
        return repository.buildCsvExport(allTransactions.value)
    }

    private fun updateExpression(
        resetIfJustEvaluated: Boolean,
        transform: (String) -> String,
    ) {
        val current = _calculatorState.value
        val isCalcOnly = _appMode.value == AppMode.CALCULATOR
        if (!isCalcOnly && current.stage != CalculatorStage.CALCULATOR) return

        val baseExpr = if (isCalcOnly && resetIfJustEvaluated && current.justEvaluated) {
            "0"
        } else {
            current.expression
        }
        val nextExpr = transform(baseExpr)
        val preview = computeLivePreview(nextExpr, calculatorOnly = isCalcOnly)

        _calculatorState.update {
            it.copy(
                expression = nextExpr,
                livePreviewText = preview,
                errorMessage = null,
                justEvaluated = false,
                evaluatedFormulaText = null,
            )
        }
    }

    private fun computeLivePreview(
        expression: String,
        calculatorOnly: Boolean,
    ): String? {
        if (!CalculatorEngine.hasOperators(expression)) return null
        val res = CalculatorEngine.evaluate(expression) as? EvaluationResult.Success ?: return null
        return if (calculatorOnly) {
            val formatted = CalculatorEngine.formatForDisplay(res.value, CALCULATOR_MAX_FRACTION_DIGITS)
            "= $formatted"
        } else {
            val currency = CurrencyCatalog.findByCode(settings.value.currencyCode)
            val formatted = CalculatorEngine.formatForDisplay(res.value, currency.fractionDigits)
            "= ${currency.symbol}$formatted"
        }
    }

    companion object {
        private const val CALCULATOR_MAX_FRACTION_DIGITS = 8
    }

    class Factory(private val repository: FinanceRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}
