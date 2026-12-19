package com.aistudio.mazcoloringworld.kxmpzq.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedDrawingDao {
    @Query("SELECT * FROM saved_drawings ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<SavedDrawingEntity>>

    @Query("SELECT * FROM saved_drawings WHERE status != 'NOT_STARTED' ORDER BY updatedAtMillis DESC")
    fun observeActiveDrawings(): Flow<List<SavedDrawingEntity>>

    @Query("SELECT * FROM saved_drawings WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): SavedDrawingEntity?

    @Query("SELECT * FROM saved_drawings WHERE pageId = :pageId ORDER BY updatedAtMillis DESC LIMIT 1")
    suspend fun getLatestByPageId(pageId: String): SavedDrawingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SavedDrawingEntity)

    @Query("DELETE FROM saved_drawings WHERE id = :id")
    suspend fun deleteById(id: String)
}
