package com.example.di

import android.content.Context
import com.example.data.local.MadrasatiDatabase
import com.example.data.local.SecurePreferences
import com.example.data.repository.MadrasatiRepository
import com.example.data.sync.NetworkMonitor
import com.example.data.sync.SyncManager

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: MadrasatiDatabase = MadrasatiDatabase.getInstance(appContext)
    val securePreferences: SecurePreferences = SecurePreferences(appContext)
    val networkMonitor: NetworkMonitor = NetworkMonitor(appContext)
    val syncManager: SyncManager = SyncManager(
        curriculumDao = database.curriculumDao(),
        examDao = database.examAndProgressDao(),
        syncQueueDao = database.syncQueueDao(),
        securePreferences = securePreferences,
        networkMonitor = networkMonitor
    )
    val repository: MadrasatiRepository = MadrasatiRepository(
        accountDao = database.accountDao(),
        curriculumDao = database.curriculumDao(),
        examDao = database.examAndProgressDao(),
        syncQueueDao = database.syncQueueDao(),
        securePreferences = securePreferences,
        syncManager = syncManager
    )
}
