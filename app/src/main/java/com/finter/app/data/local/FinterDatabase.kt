package com.finter.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.finter.app.data.local.dao.CategoryDao
import com.finter.app.data.local.dao.TransactionDao
import com.finter.app.data.local.entity.CategoryEntity
import com.finter.app.data.local.entity.TransactionEntity
import com.finter.app.data.local.entity.TransactionType
import com.finter.app.security.KeystoreKeyManager
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

class FinterTypeConverters {
    @TypeConverter
    fun fromTransactionType(type: TransactionType): String = type.name

    @TypeConverter
    fun toTransactionType(raw: String): TransactionType = TransactionType.valueOf(raw)
}

@Database(
    entities = [
        CategoryEntity::class,
        TransactionEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(FinterTypeConverters::class)
abstract class FinterDatabase : RoomDatabase() {

    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao

    companion object {
        const val DATABASE_NAME = "finter_vault.db"

        @Volatile
        private var instance: FinterDatabase? = null

        @Volatile
        private var sqlCipherLoaded = false

        fun getInstance(
            context: Context,
            keyManager: KeystoreKeyManager,
        ): FinterDatabase {
            return instance ?: synchronized(this) {
                instance ?: buildEncryptedDatabase(context.applicationContext, keyManager)
                    .also { instance = it }
            }
        }

        private fun buildEncryptedDatabase(
            context: Context,
            keyManager: KeystoreKeyManager,
        ): FinterDatabase {
            if (!sqlCipherLoaded) {
                System.loadLibrary("sqlcipher")
                sqlCipherLoaded = true
            }

            val rawKeyBytes = keyManager.getOrCreateDatabaseKey()
            val factory = SupportOpenHelperFactory(rawKeyBytes)

            return Room.databaseBuilder(
                context,
                FinterDatabase::class.java,
                DATABASE_NAME,
            )
                .openHelperFactory(factory)
                .build()
        }
    }
}
