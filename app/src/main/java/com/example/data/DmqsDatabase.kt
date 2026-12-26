package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray

class DmqsTypeConverters {
    @TypeConverter
    fun fromStringList(value: List<String>?): String {
        val arr = JSONArray()
        value?.forEach { arr.put(it) }
        return arr.toString()
    }

    @TypeConverter
    fun toStringList(value: String?): List<String> {
        if (value.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(value)
            List(arr.length()) { idx -> arr.optString(idx) }
        }.getOrDefault(emptyList())
    }

    @TypeConverter
    fun fromDoubleList(value: List<Double>?): String {
        val arr = JSONArray()
        value?.forEach { if (it.isFinite()) arr.put(it) }
        return arr.toString()
    }

    @TypeConverter
    fun toDoubleList(value: String?): List<Double> {
        if (value.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(value)
            List(arr.length()) { idx -> arr.optDouble(idx, 0.0) }
        }.getOrDefault(emptyList())
    }
}

@Dao
interface DmqsDao {
    // Profile
    @Query("SELECT * FROM user_profile WHERE id = 'default' LIMIT 1")
    fun observeProfile(): Flow<UserProfile?>

    @Query("SELECT * FROM user_profile WHERE id = 'default' LIMIT 1")
    suspend fun getProfile(): UserProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfile)

    // Strategies
    @Query("SELECT * FROM strategies ORDER BY updatedAt DESC")
    fun observeStrategies(): Flow<List<Strategy>>

    @Query("SELECT COUNT(*) FROM strategies")
    suspend fun countStrategies(): Int

    @Query("SELECT * FROM strategies WHERE id = :id LIMIT 1")
    suspend fun getStrategyById(id: String): Strategy?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStrategy(strategy: Strategy)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStrategies(strategies: List<Strategy>)

    @Query("UPDATE strategies SET tested = 1, lastReturnPct = :returnPct, lastWinRatePct = :winRatePct, updatedAt = :updatedAt WHERE id = :id")
    suspend fun markStrategyTested(id: String, returnPct: Double, winRatePct: Double, updatedAt: Long)

    @Query("DELETE FROM strategies WHERE id = :id")
    suspend fun deleteStrategyById(id: String)

    // Signals
    @Query("SELECT * FROM signals ORDER BY createdAt DESC")
    fun observeSignals(): Flow<List<TradingSignal>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSignal(signal: TradingSignal)

    @Query("UPDATE signals SET archived = :archived WHERE id = :id")
    suspend fun setSignalArchived(id: String, archived: Boolean)

    @Query("DELETE FROM signals WHERE id = :id")
    suspend fun deleteSignalById(id: String)

    // Backtests
    @Query("SELECT * FROM backtests ORDER BY createdAt DESC")
    fun observeBacktests(): Flow<List<BacktestRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBacktest(record: BacktestRecord)

    @Query("DELETE FROM backtests")
    suspend fun deleteAllBacktests()

    // Notes
    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    fun observeNotes(): Flow<List<ResearchNote>>

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    suspend fun getNoteById(id: String): ResearchNote?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(note: ResearchNote)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNoteById(id: String)

    // Risk Config
    @Query("SELECT * FROM risk_config WHERE id = 'current' LIMIT 1")
    fun observeRiskConfig(): Flow<RiskConfig?>

    @Query("SELECT * FROM risk_config WHERE id = 'current' LIMIT 1")
    suspend fun getRiskConfig(): RiskConfig?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRiskConfig(config: RiskConfig)

    // Sketches
    @Query("SELECT * FROM sketches ORDER BY createdAt DESC")
    fun observeSketches(): Flow<List<ChartSketch>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSketch(sketch: ChartSketch)

    // Code Files
    @Query("SELECT * FROM code_files ORDER BY folder ASC, name ASC")
    fun observeCodeFiles(): Flow<List<CodeFile>>

    @Query("SELECT COUNT(*) FROM code_files")
    suspend fun countCodeFiles(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCodeFile(file: CodeFile)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCodeFiles(files: List<CodeFile>)

    @Query("DELETE FROM code_files WHERE id = :id")
    suspend fun deleteCodeFileById(id: String)
}

@Database(
    entities = [
        UserProfile::class,
        Strategy::class,
        TradingSignal::class,
        BacktestRecord::class,
        ResearchNote::class,
        RiskConfig::class,
        ChartSketch::class,
        CodeFile::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(DmqsTypeConverters::class)
abstract class DmqsDatabase : RoomDatabase() {
    abstract fun dao(): DmqsDao

    companion object {
        @Volatile
        private var INSTANCE: DmqsDatabase? = null

        fun getInstance(context: Context): DmqsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DmqsDatabase::class.java,
                    "dmqs_research_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
