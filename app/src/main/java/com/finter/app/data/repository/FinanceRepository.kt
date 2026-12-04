package com.finter.app.data.repository

import com.finter.app.data.local.FinterDatabase
import com.finter.app.data.local.dao.CategoryDao
import com.finter.app.data.local.dao.TransactionDao
import com.finter.app.data.local.entity.CategoryEntity
import com.finter.app.data.local.entity.TransactionEntity
import com.finter.app.data.local.entity.TransactionType
import com.finter.app.data.local.entity.TransactionWithCategory
import com.finter.app.data.preferences.VaultPreferences
import com.finter.app.data.preferences.VaultSettings
import com.finter.app.domain.CalculatorEngine
import com.finter.app.domain.CurrencyCatalog
import com.finter.app.security.KeystoreKeyManager
import com.finter.app.security.VaultSecurityInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class FinanceRepository(
    private val database: FinterDatabase,
    private val categoryDao: CategoryDao,
    private val transactionDao: TransactionDao,
    private val preferences: VaultPreferences,
    private val keyManager: KeystoreKeyManager,
) {
    private val seedMutex = Mutex()

    val settings: StateFlow<VaultSettings> = preferences.settings

    fun observeCategories(type: TransactionType): Flow<List<CategoryEntity>> =
        categoryDao.observeActiveByType(type)

    fun observeAllCategories(): Flow<List<CategoryEntity>> =
        categoryDao.observeAllActive()

    fun observeAllTransactions(): Flow<List<TransactionWithCategory>> =
        transactionDao.observeAllWithCategory()

    fun observeTransactionsInRange(startEpochMs: Long, endEpochMs: Long): Flow<List<TransactionWithCategory>> =
        transactionDao.observeRangeWithCategory(startEpochMs, endEpochMs)

    fun observeTotalInRange(
        type: TransactionType,
        startEpochMs: Long,
        endEpochMs: Long,
    ): Flow<Long> = transactionDao.observeTotalInRange(type, startEpochMs, endEpochMs)

    suspend fun ensureDefaultCategories() {
        seedMutex.withLock {
            if (categoryDao.countAll() == 0) {
                categoryDao.insertAll(defaultSeedCategories())
            }
        }
    }

    suspend fun createCategory(
        name: String,
        iconKey: String,
        shapeKey: String,
        colorHex: Long,
        type: TransactionType,
    ): CategoryEntity {
        val nextSort = categoryDao.maxSortOrder(type) + 1
        val entity = CategoryEntity(
            name = name.trim(),
            iconKey = iconKey,
            shapeKey = shapeKey,
            colorHex = colorHex,
            type = type,
            isDefault = false,
            sortOrder = nextSort,
        )
        val id = categoryDao.insert(entity)
        return entity.copy(id = id)
    }

    suspend fun archiveCategory(categoryId: Long) {
        categoryDao.archive(categoryId)
    }

    suspend fun logTransaction(
        amountMinorUnits: Long,
        currencyCode: String,
        type: TransactionType,
        categoryId: Long,
        expression: String?,
        note: String,
        timestampEpochMs: Long,
    ): TransactionEntity {
        val entity = TransactionEntity(
            amountMinorUnits = amountMinorUnits,
            currencyCode = currencyCode,
            type = type,
            categoryId = categoryId,
            expression = expression,
            note = note.trim(),
            timestampEpochMs = timestampEpochMs,
        )
        val id = transactionDao.insert(entity)
        return entity.copy(id = id)
    }

    suspend fun restoreTransaction(transaction: TransactionEntity) {
        transactionDao.insert(transaction)
    }

    suspend fun deleteTransaction(transaction: TransactionEntity) {
        transactionDao.delete(transaction)
    }

    suspend fun clearAllTransactions() {
        transactionDao.deleteAll()
    }

    fun updateSettings(transform: (VaultSettings) -> VaultSettings) {
        preferences.update(transform)
    }

    fun getSecurityInfo(): VaultSecurityInfo {
        return keyManager.getSecurityInfo(FinterDatabase.DATABASE_NAME)
    }

    fun buildCsvExport(items: List<TransactionWithCategory>): String {
        val formatter = DateTimeFormatter.ISO_OFFSET_DATE_TIME
        val zone = ZoneId.systemDefault()
        val builder = StringBuilder()
        builder.appendLine("id,timestamp,type,category,amount,currency,expression,note")
        for (item in items) {
            val tx = item.transaction
            val option = CurrencyCatalog.findByCode(tx.currencyCode)
            val decimal = CalculatorEngine.fromMinorUnits(tx.amountMinorUnits, option.fractionDigits)
                .toPlainString()
            val isoTime = formatter.format(Instant.ofEpochMilli(tx.timestampEpochMs).atZone(zone))
            builder.append(tx.id).append(',')
            builder.append(csvEscape(isoTime)).append(',')
            builder.append(tx.type.name).append(',')
            builder.append(csvEscape(item.category.name)).append(',')
            builder.append(decimal).append(',')
            builder.append(csvEscape(tx.currencyCode)).append(',')
            builder.append(csvEscape(tx.expression.orEmpty())).append(',')
            builder.append(csvEscape(tx.note)).appendLine()
        }
        return builder.toString()
    }

    private fun csvEscape(raw: String): String {
        val escaped = raw.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun defaultSeedCategories(): List<CategoryEntity> {
        val expenses = listOf(
            CategoryEntity(
                name = "Food",
                iconKey = "restaurant",
                shapeKey = "cookie9",
                colorHex = 0xFFE06D53,
                type = TransactionType.EXPENSE,
                isDefault = true,
                sortOrder = 1,
            ),
            CategoryEntity(
                name = "Travel",
                iconKey = "flight",
                shapeKey = "soft_burst",
                colorHex = 0xFF3E8EED,
                type = TransactionType.EXPENSE,
                isDefault = true,
                sortOrder = 2,
            ),
            CategoryEntity(
                name = "Mortgage",
                iconKey = "home",
                shapeKey = "arch",
                colorHex = 0xFF7B61FF,
                type = TransactionType.EXPENSE,
                isDefault = true,
                sortOrder = 3,
            ),
            CategoryEntity(
                name = "Hobby",
                iconKey = "palette",
                shapeKey = "sunny",
                colorHex = 0xFFF29D38,
                type = TransactionType.EXPENSE,
                isDefault = true,
                sortOrder = 4,
            ),
            CategoryEntity(
                name = "Groceries",
                iconKey = "shopping_cart",
                shapeKey = "clover4",
                colorHex = 0xFF2EA87E,
                type = TransactionType.EXPENSE,
                isDefault = true,
                sortOrder = 5,
            ),
            CategoryEntity(
                name = "Utilities",
                iconKey = "bolt",
                shapeKey = "diamond",
                colorHex = 0xFF0097A7,
                type = TransactionType.EXPENSE,
                isDefault = true,
                sortOrder = 6,
            ),
            CategoryEntity(
                name = "Health",
                iconKey = "favorite",
                shapeKey = "heart",
                colorHex = 0xFFD94F70,
                type = TransactionType.EXPENSE,
                isDefault = true,
                sortOrder = 7,
            ),
            CategoryEntity(
                name = "Coffee",
                iconKey = "coffee",
                shapeKey = "pill",
                colorHex = 0xFF8D6E63,
                type = TransactionType.EXPENSE,
                isDefault = true,
                sortOrder = 8,
            ),
        )

        val income = listOf(
            CategoryEntity(
                name = "Salary",
                iconKey = "work",
                shapeKey = "clover4",
                colorHex = 0xFF2EA87E,
                type = TransactionType.INCOME,
                isDefault = true,
                sortOrder = 1,
            ),
            CategoryEntity(
                name = "Freelance",
                iconKey = "savings",
                shapeKey = "sunny",
                colorHex = 0xFF3E8EED,
                type = TransactionType.INCOME,
                isDefault = true,
                sortOrder = 2,
            ),
            CategoryEntity(
                name = "Gift",
                iconKey = "card_giftcard",
                shapeKey = "cookie9",
                colorHex = 0xFFB25CE8,
                type = TransactionType.INCOME,
                isDefault = true,
                sortOrder = 3,
            ),
        )

        return expenses + income
    }
}
