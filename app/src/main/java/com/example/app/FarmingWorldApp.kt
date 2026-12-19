package com.example.app

import android.app.Application
import com.example.data.local.datastore.GameSettingsDataStore
import com.example.data.local.db.FarmDatabase
import com.example.data.repository.FarmRepository

import java.io.File

class FarmingWorldApp : Application() {
    val database: FarmDatabase by lazy { FarmDatabase.getInstance(this) }
    val settingsStore: GameSettingsDataStore by lazy { GameSettingsDataStore(this) }
    val farmRepository: FarmRepository by lazy {
        FarmRepository(
            farmDao = database.farmDao(),
            settingsStore = settingsStore,
            backupDir = File(filesDir, "backups")
        )
    }
}
