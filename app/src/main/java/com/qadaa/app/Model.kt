package com.qadaa.app

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.migration.Migration
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

enum class PrayerType(val ar: String, val en: String, val core: Boolean) {
    FAJR("الفجر", "Fajr", true),
    DHUHR("الظهر", "Dhuhr", true),
    ASR("العصر", "Asr", true),
    MAGHRIB("المغرب", "Maghrib", true),
    ISHA("العشاء", "Isha", true),
    WITR("الوتر", "Witr", false),
    FAST("الصيام", "Fasting", false),
    RAWATIB("الرواتب", "Rawatib", false);

    fun label(isAr: Boolean) = if (isAr) ar else en
}

/**
 * One row = one missed prayer on one specific day.
 * No row for a (day, prayer) means nothing is required for it.
 * done=false -> still pending, done=true -> made up on doneDay.
 */
@Entity(tableName = "qada", primaryKeys = ["day", "prayer"])
data class Qada(
    val day: Long,
    val prayer: Int,
    val done: Boolean = false,
    val doneDay: Long? = null,
    val doneAt: Long? = null,
    val note: String? = null
)

/**
 * A prayer status the user can edit and extend (alone, in congregation, in the main mosque, missed, made up...).
 * [kind] is one of [StatusKind] and decides what choosing the status does; the rest is only how it looks.
 */
@Entity(tableName = "status")
data class StatusDef(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nameAr: String,
    val nameEn: String,
    val kind: Int,
    /** ARGB colour as a signed int. */
    val color: Int,
    val sortOrder: Int
) {
    fun label(isAr: Boolean) = if (isAr) nameAr else nameEn
}

/** The status the user chose for one prayer of one day. The ledger ([Qada]) stays the single source of what is owed. */
@Entity(tableName = "day_log", primaryKeys = ["day", "prayer"])
data class DayLog(
    val day: Long,
    val prayer: Int,
    val statusId: Long,
    val at: Long,
    val note: String? = null
)

/** The statuses a new database starts with. */
object Seed {
    private val rows = listOf(
        // nameAr, nameEn, kind, colour, order
        listOf("فردي", "Alone", StatusKind.PERFORMED, -14244198),
        listOf("جماعة", "Congregation", StatusKind.PERFORMED, -13730510),
        listOf("جماعة جامع", "Congregation (main mosque)", StatusKind.PERFORMED, -14983648),
        listOf("فائت", "Missed", StatusKind.MISSED, -3790808),
        listOf("قضاء", "Made up", StatusKind.MADE_UP, -15374912)
    )

    fun statements(): List<String> = rows.mapIndexed { i, r ->
        "INSERT INTO `status` (`nameAr`, `nameEn`, `kind`, `color`, `sortOrder`) VALUES " +
            "('${r[0]}', '${r[1]}', ${r[2]}, ${r[3]}, $i)"
    }
}

@Dao
interface QadaDao {
    @Query("SELECT * FROM qada")
    fun observeAll(): Flow<List<Qada>>

    @Query("SELECT * FROM qada")
    suspend fun getAll(): List<Qada>

    @Query("SELECT * FROM qada WHERE prayer = :p AND done = 0 ORDER BY day ASC LIMIT 1")
    suspend fun firstPending(p: Int): Qada?

    @Query("SELECT * FROM qada WHERE prayer = :p AND done = 0 ORDER BY day DESC LIMIT 1")
    suspend fun lastPending(p: Int): Qada?

    @Query("SELECT * FROM qada WHERE prayer = :p AND done = 1 AND doneDay = :d ORDER BY doneAt DESC LIMIT 1")
    suspend fun lastDone(p: Int, d: Long): Qada?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(list: List<Qada>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(list: List<Qada>)

    @Update
    suspend fun update(q: Qada)

    @Query("DELETE FROM qada WHERE day BETWEEN :from AND :to AND prayer IN (:prayers) AND done = 0")
    suspend fun deletePending(from: Long, to: Long, prayers: List<Int>)

    @Query("DELETE FROM qada WHERE day = :d AND prayer = :p")
    suspend fun delete(d: Long, p: Int)

    @Query("DELETE FROM qada")
    suspend fun clear()

    // ---- undated balance (placeholder days far before any real date, see Undated)
    @Query("SELECT COUNT(*) FROM qada WHERE prayer = :p AND done = 0 AND day < :limit")
    suspend fun undatedPending(p: Int, limit: Long): Int

    @Query("SELECT MAX(day) FROM qada WHERE prayer = :p AND day < :limit")
    suspend fun maxUndatedDay(p: Int, limit: Long): Long?

    @Query(
        "DELETE FROM qada WHERE rowid IN (SELECT rowid FROM qada " +
            "WHERE prayer = :p AND done = 0 AND day < :limit ORDER BY day DESC LIMIT :n)"
    )
    suspend fun deleteUndatedPending(p: Int, limit: Long, n: Int)

    @Query("SELECT * FROM qada WHERE day = :d AND prayer = :p")
    suspend fun qadaAt(d: Long, p: Int): Qada?

    // ---- statuses
    @Query("SELECT * FROM status ORDER BY sortOrder, id")
    fun observeStatuses(): Flow<List<StatusDef>>

    @Query("SELECT * FROM status ORDER BY sortOrder, id")
    suspend fun statuses(): List<StatusDef>

    @Insert
    suspend fun insertStatus(s: StatusDef): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStatuses(list: List<StatusDef>)

    @Update
    suspend fun updateStatus(s: StatusDef)

    @Query("DELETE FROM status WHERE id = :id")
    suspend fun deleteStatus(id: Long)

    @Query("DELETE FROM status")
    suspend fun clearStatuses()

    // ---- the day log
    @Query("SELECT * FROM day_log")
    fun observeLog(): Flow<List<DayLog>>

    @Query("SELECT * FROM day_log")
    suspend fun logAll(): List<DayLog>

    @Query("SELECT * FROM day_log WHERE day = :d AND prayer = :p")
    suspend fun logAt(d: Long, p: Int): DayLog?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(l: DayLog)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLogs(l: List<DayLog>)

    @Query("DELETE FROM day_log WHERE day = :d AND prayer = :p")
    suspend fun deleteLog(d: Long, p: Int)

    @Query("DELETE FROM day_log")
    suspend fun clearLog()

    @Query("SELECT COUNT(*) FROM day_log WHERE statusId = :id")
    suspend fun logCount(id: Long): Int

    @Query("UPDATE day_log SET statusId = :to WHERE statusId = :from")
    suspend fun moveLogs(from: Long, to: Long)
}

@Database(entities = [Qada::class, StatusDef::class, DayLog::class], version = 2, exportSchema = false)
abstract class Db : RoomDatabase() {
    abstract fun dao(): QadaDao

    companion object {
        @Volatile
        private var inst: Db? = null

        /** Version 2 adds the editable statuses and the day log. The qada table is not touched. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `status` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`nameAr` TEXT NOT NULL, `nameEn` TEXT NOT NULL, `kind` INTEGER NOT NULL, " +
                        "`color` INTEGER NOT NULL, `sortOrder` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `day_log` (`day` INTEGER NOT NULL, `prayer` INTEGER NOT NULL, " +
                        "`statusId` INTEGER NOT NULL, `at` INTEGER NOT NULL, `note` TEXT, PRIMARY KEY(`day`, `prayer`))"
                )
                Seed.statements().forEach { db.execSQL(it) }
            }
        }

        fun get(c: Context): Db = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(c.applicationContext, Db::class.java, "qadaa.db")
                .addMigrations(MIGRATION_1_2)
                .addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        Seed.statements().forEach { db.execSQL(it) }
                    }
                })
                .build().also { inst = it }
        }
    }
}
