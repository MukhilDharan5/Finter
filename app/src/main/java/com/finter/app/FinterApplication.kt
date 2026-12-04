package com.finter.app

import android.app.Application
import com.finter.app.data.local.FinterDatabase
import com.finter.app.data.preferences.VaultPreferences
import com.finter.app.data.repository.FinanceRepository
import com.finter.app.security.KeystoreKeyManager

class FinterApplication : Application() {

    val keyManager: KeystoreKeyManager by lazy {
        KeystoreKeyManager(this)
    }

    val vaultPreferences: VaultPreferences by lazy {
        VaultPreferences(this, keyManager)
    }

    val database: FinterDatabase by lazy {
        FinterDatabase.getInstance(this, keyManager)
    }

    val repository: FinanceRepository by lazy {
        FinanceRepository(
            database = database,
            categoryDao = database.categoryDao(),
            transactionDao = database.transactionDao(),
            preferences = vaultPreferences,
            keyManager = keyManager,
        )
    }
}
