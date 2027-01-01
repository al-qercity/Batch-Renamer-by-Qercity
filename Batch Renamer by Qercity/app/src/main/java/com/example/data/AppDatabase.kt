package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "rename_batches")
data class RenameBatchEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long,
    val sourceLabel: String,
    val sourceTreeUri: String?,
    val isMultiPick: Boolean,
    val totalCount: Int,
    val successCount: Int,
    val failedCount: Int,
    val skippedCount: Int,
    val status: String
)

@Entity(
    tableName = "rename_entries",
    foreignKeys = [
        ForeignKey(
            entity = RenameBatchEntity::class,
            parentColumns = ["id"],
            childColumns = ["batchId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("batchId")]
)
data class RenameEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val batchId: Long,
    val parentKey: String,
    val originalUri: String,
    val currentUri: String,
    val oldName: String,
    val newName: String,
    val outcome: String,
    val errorMessage: String? = null
)

data class BatchWithEntries(
    @Embedded val batch: RenameBatchEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "batchId"
    )
    val entries: List<RenameEntryEntity>
)

@Entity(tableName = "rule_presets")
data class RulePresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val rulesJson: String,
    val ruleCount: Int,
    val updatedAt: Long
)

@Dao
interface HistoryDao {
    @Transaction
    @Query("SELECT * FROM rename_batches ORDER BY createdAt DESC")
    fun observeBatchesWithEntries(): Flow<List<BatchWithEntries>>

    @Transaction
    @Query("SELECT * FROM rename_batches WHERE id = :batchId")
    suspend fun getBatchWithEntries(batchId: Long): BatchWithEntries?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBatch(batch: RenameBatchEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(entries: List<RenameEntryEntity>)

    @Update
    suspend fun updateBatch(batch: RenameBatchEntity)

    @Update
    suspend fun updateEntries(entries: List<RenameEntryEntity>)

    @Query("DELETE FROM rename_batches WHERE id = :batchId")
    suspend fun deleteBatchById(batchId: Long)

    @Query("DELETE FROM rename_batches")
    suspend fun clearAllBatches()
}

@Dao
interface PresetDao {
    @Query("SELECT * FROM rule_presets ORDER BY updatedAt DESC")
    fun observePresets(): Flow<List<RulePresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: RulePresetEntity): Long

    @Update
    suspend fun updatePreset(preset: RulePresetEntity)

    @Query("DELETE FROM rule_presets WHERE id = :id")
    suspend fun deletePresetById(id: Long)
}

@Database(
    entities = [
        RenameBatchEntity::class,
        RenameEntryEntity::class,
        RulePresetEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao
    abstract fun presetDao(): PresetDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "batch_renamer_qercity.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
