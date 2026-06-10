package com.imgcleaner.data.db

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TrashDao {
    @Query("SELECT * FROM trash_items ORDER BY trashedAt DESC")
    fun getAll(): Flow<List<TrashEntity>>

    @Query("SELECT * FROM trash_items ORDER BY trashedAt DESC")
    suspend fun getAllOnce(): List<TrashEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: TrashEntity)

    @Delete
    suspend fun delete(item: TrashEntity)

    @Query("DELETE FROM trash_items WHERE mediaId = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM trash_items")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM trash_items")
    fun count(): Flow<Int>
}
