package com.example.nfcreader.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "tags")
data class TagRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uid: String,
    val techList: String,
    val type: String,
    val content: String,
    val rawHex: String,
    val timestamp: Long
)

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<TagRecord>>

    @Insert
    suspend fun insert(record: TagRecord): Long

    @Delete
    suspend fun delete(record: TagRecord)

    @Query("DELETE FROM tags")
    suspend fun clear()
}

@Database(entities = [TagRecord::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun tagDao(): TagDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "nfc-reader.db"
                ).build().also { INSTANCE = it }
            }
    }
}
