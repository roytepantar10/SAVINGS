package com.savings.app.database

import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.savings.app.domain.*
import kotlinx.coroutines.flow.Flow

/** [openSlot] is 1 while active or paused, null once closed. Its unique index allows only one open plan. */
@Entity(tableName = "plans", indices = [Index("openSlot", unique = true)])
data class SavingsPlan(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: PlanType, val startAmount: Long, val dailyIncrease: Long = 0,
    val startEpochDay: Long, val durationDays: Int, val currency: String,
    val totalTarget: Long, val status: PlanStatus, val openSlot: Int?,
    val pausedFromEpochDay: Long? = null, val closedEpochDay: Long? = null,
)

@Entity(
    tableName = "entries",
    primaryKeys = ["planId", "dayNumber"],
    indices = [Index("planId", "epochDay", unique = true)],
    foreignKeys = [ForeignKey(SavingsPlan::class, ["id"], ["planId"], onDelete = ForeignKey.CASCADE)],
)
data class SavingsEntry(
    val planId: Long, val dayNumber: Int, val epochDay: Long,
    val scheduledAmount: Long, val actualAmount: Long = 0,
    val status: DayStatus = DayStatus.UPCOMING, val completedAt: Long? = null,
)

@Entity(tableName = "pauses", indices = [Index("planId")],
    foreignKeys = [ForeignKey(SavingsPlan::class, ["id"], ["planId"], onDelete = ForeignKey.CASCADE)])
data class PlanPause(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val planId: Long, val fromEpochDay: Long, val resumedEpochDay: Long? = null,
)

data class PlanSaved(val planId: Long, val saved: Long)

@Entity(tableName = "reminder")
data class ReminderSettings(@PrimaryKey val id: Int = 1, val enabled: Boolean, val hour: Int, val minute: Int)

@Dao
interface SavingsDao {
    @Query("SELECT * FROM plans ORDER BY id DESC") fun plans(): Flow<List<SavingsPlan>>
    @Query("SELECT * FROM plans WHERE openSlot = 1") fun openPlan(): Flow<SavingsPlan?>
    @Query("SELECT * FROM plans WHERE openSlot = 1") suspend fun findOpenPlan(): SavingsPlan?
    @Query("SELECT * FROM plans WHERE id = :id") suspend fun findPlan(id: Long): SavingsPlan?
    @Query("SELECT * FROM entries WHERE planId = :planId ORDER BY dayNumber") fun entries(planId: Long): Flow<List<SavingsEntry>>
    @Query("SELECT * FROM entries WHERE planId = :planId ORDER BY dayNumber") suspend fun entriesNow(planId: Long): List<SavingsEntry>
    @Query("SELECT planId, SUM(actualAmount) AS saved FROM entries WHERE status = 'SAVED' GROUP BY planId") fun savedTotals(): Flow<List<PlanSaved>>
    @Query("SELECT * FROM reminder WHERE id = 1") fun reminder(): Flow<ReminderSettings?>
    @Query("SELECT * FROM pauses WHERE planId = :planId ORDER BY id") fun pauses(planId: Long): Flow<List<PlanPause>>
    @Insert suspend fun insertPlan(plan: SavingsPlan): Long
    @Update suspend fun updatePlan(plan: SavingsPlan)
    @Insert suspend fun insertEntries(entries: List<SavingsEntry>)
    @Update suspend fun updateEntry(entry: SavingsEntry)
    @Insert suspend fun insertPause(pause: PlanPause)
    @Query("UPDATE pauses SET resumedEpochDay = :day WHERE planId = :planId AND resumedEpochDay IS NULL")
    suspend fun endPause(planId: Long, day: Long)
    @Query("SELECT * FROM plans ORDER BY id") suspend fun allPlans(): List<SavingsPlan>
    @Query("SELECT * FROM entries ORDER BY planId, dayNumber") suspend fun allEntries(): List<SavingsEntry>
    @Query("SELECT * FROM reminder WHERE id = 1") suspend fun reminderNow(): ReminderSettings?
    @Query("SELECT * FROM pauses ORDER BY id") suspend fun allPauses(): List<PlanPause>
    @Query("DELETE FROM plans") suspend fun clearPlans()
    @Query("DELETE FROM reminder") suspend fun clearReminder()
    @Upsert suspend fun saveReminder(reminder: ReminderSettings)
}

@Database(entities = [SavingsPlan::class, SavingsEntry::class, PlanPause::class, ReminderSettings::class], version = 2, exportSchema = false)
abstract class SavingsDatabase : RoomDatabase() { abstract fun dao(): SavingsDao }

/** Copies every v1 row. Old plans become closed history records; nothing is discarded. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE entries RENAME TO entries_v1")
        db.execSQL("ALTER TABLE plans RENAME TO plans_v1")
        db.execSQL("CREATE TABLE plans (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, type TEXT NOT NULL, startAmount INTEGER NOT NULL, dailyIncrease INTEGER NOT NULL, startEpochDay INTEGER NOT NULL, durationDays INTEGER NOT NULL, currency TEXT NOT NULL, totalTarget INTEGER NOT NULL, status TEXT NOT NULL, openSlot INTEGER, pausedFromEpochDay INTEGER, closedEpochDay INTEGER)")
        db.execSQL("CREATE UNIQUE INDEX index_plans_openSlot ON plans (openSlot)")
        db.execSQL("INSERT INTO plans SELECT id, type, startAmount, dailyIncrease, startEpochDay, durationDays, currency, durationDays * startAmount + (CASE WHEN type = 'PROGRESSIVE' THEN dailyIncrease * durationDays * (durationDays - 1) / 2 ELSE 0 END), 'CANCELLED', NULL, NULL, NULL FROM plans_v1")
        db.execSQL("CREATE TABLE entries (planId INTEGER NOT NULL, dayNumber INTEGER NOT NULL, epochDay INTEGER NOT NULL, scheduledAmount INTEGER NOT NULL, actualAmount INTEGER NOT NULL, status TEXT NOT NULL, completedAt INTEGER, PRIMARY KEY(planId, dayNumber), FOREIGN KEY(planId) REFERENCES plans(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
        db.execSQL("CREATE UNIQUE INDEX index_entries_planId_epochDay ON entries (planId, epochDay)")
        db.execSQL("INSERT INTO entries SELECT e.planId, e.epochDay - p.startEpochDay + 1, e.epochDay, e.amount, CASE WHEN e.status = 'SAVED' THEN e.amount ELSE 0 END, e.status, NULL FROM entries_v1 e JOIN plans_v1 p ON p.id = e.planId")
        db.execSQL("CREATE TABLE pauses (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, planId INTEGER NOT NULL, fromEpochDay INTEGER NOT NULL, resumedEpochDay INTEGER, FOREIGN KEY(planId) REFERENCES plans(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
        db.execSQL("CREATE INDEX index_pauses_planId ON pauses (planId)")
        db.execSQL("DROP TABLE entries_v1")
        db.execSQL("DROP TABLE plans_v1")
    }
}
