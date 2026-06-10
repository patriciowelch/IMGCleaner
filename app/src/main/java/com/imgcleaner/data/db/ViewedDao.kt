package com.imgcleaner.data.db

import androidx.room.*

@Dao
interface ViewedDao {
    @Query("SELECT mediaId FROM viewed_items")
    suspend fun getAllIds(): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: ViewedEntity)

    @Query("DELETE FROM viewed_items WHERE mediaId = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM viewed_items")
    suspend fun deleteAll()
}
