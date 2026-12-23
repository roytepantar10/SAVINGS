package com.savings.app

import com.savings.app.notifications.Reminders
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import android.app.Application
import androidx.room.Room
import com.savings.app.data.*
import com.savings.app.database.*

class SavingsApp : Application() {
    private val db by lazy { Room.databaseBuilder(this, SavingsDatabase::class.java, "savings.db").addMigrations(MIGRATION_1_2).build() }
    val preferences by lazy { PreferencesRepository(this) }
    val savings by lazy { RoomSavingsRepository(db) }

    /** True while an interrupted restore couldn't be rolled back. */
    val restoreBlocked = MutableStateFlow(false)

    suspend fun recoverRestore() { restoreBlocked.value = !BackupManager(this).recover() }

    /** Any settings, plan or saving change re-syncs the reminder. */
    override fun onCreate() {
        super.onCreate()
        // Blocks on purpose: nothing may read or write data before an interrupted restore is undone.
        runBlocking { recoverRestore() }
        Reminders.startRecovery(this)
        combine(preferences.preferences, savings.plans(), savings.savedTotals()) { a, b, c -> Triple(a, b, c) }
            .onEach { Reminders.sync(this) }
            .launchIn(CoroutineScope(SupervisorJob() + Dispatchers.Default))
    }
}
