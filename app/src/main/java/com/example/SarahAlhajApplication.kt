package com.example

import android.app.Application
import com.example.data.AppDatabase
import com.example.data.AppRepository
import com.example.data.SettingsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SarahAlhajApplication : Application() {

    lateinit var database: AppDatabase
    lateinit var repository: AppRepository
    lateinit var settingsManager: SettingsManager

    private val applicationScope = CoroutineScope(SupervisorJob())

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getDatabase(this)
        repository = AppRepository(database, this)
        settingsManager = SettingsManager(this)

        // Initialize default passcode if empty
        applicationScope.launch {
            settingsManager.initializeDefaultIfNeeded()
        }
    }
}
