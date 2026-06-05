package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "movie_recaps")
data class RecapEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val originalLanguage: String,
    val burmeseScript: String,
    val voiceType: String,
    val toneType: String,
    val originalVideoPath: String,
    val finalMuxedVideoPath: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface RecapDao {
    @Query("SELECT * FROM movie_recaps ORDER BY timestamp DESC")
    fun getAllRecaps(): Flow<List<RecapEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecap(recap: RecapEntity): Long

    @Delete
    suspend fun deleteRecap(recap: RecapEntity)

    @Query("DELETE FROM movie_recaps WHERE id = :id")
    suspend fun deleteRecapById(id: Long)
}

@Database(entities = [RecapEntity::class], version = 1, exportSchema = false)
abstract class RecapDatabase : RoomDatabase() {
    abstract fun recapDao(): RecapDao

    companion object {
        @Volatile
        private var INSTANCE: RecapDatabase? = null

        fun getDatabase(context: Context): RecapDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    RecapDatabase::class.java,
                    "recap_database"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}

class RecapRepository(private val recapDao: RecapDao) {
    val allRecaps: Flow<List<RecapEntity>> = recapDao.getAllRecaps()

    suspend fun insert(recap: RecapEntity): Long {
        return recapDao.insertRecap(recap)
    }

    suspend fun deleteById(id: Long) {
        recapDao.deleteRecapById(id)
    }
}
