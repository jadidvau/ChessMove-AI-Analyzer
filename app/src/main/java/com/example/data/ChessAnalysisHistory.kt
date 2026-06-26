package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "chess_history")
data class ChessAnalysisHistory(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val fen: String,
    val imageUri: String? = null,
    val bestMove: String,
    val moveType: String,
    val evaluation: String,
    val confidence: String,
    val reason: String,
    val top3MovesJson: String, // JSON serialized representation of Top 3 Moves
    val notes: String = "",
    val side: String = "White",
    val explanationMode: String = "Simple"
)

@Dao
interface ChessAnalysisDao {
    @Query("SELECT * FROM chess_history ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<ChessAnalysisHistory>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: ChessAnalysisHistory): Long

    @Query("DELETE FROM chess_history WHERE id = :id")
    suspend fun deleteHistoryById(id: Int)

    @Query("DELETE FROM chess_history")
    suspend fun clearAllHistory()
    
    @Query("UPDATE chess_history SET notes = :notes WHERE id = :id")
    suspend fun updateNotes(id: Int, notes: String)
}

@Database(entities = [ChessAnalysisHistory::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun chessAnalysisDao(): ChessAnalysisDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "chess_analysis_database"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
