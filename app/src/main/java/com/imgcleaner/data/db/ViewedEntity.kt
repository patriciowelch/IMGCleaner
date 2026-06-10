package com.imgcleaner.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "viewed_items")
data class ViewedEntity(
    @PrimaryKey val mediaId: Long,
    val viewedAt: Long = System.currentTimeMillis()
)
