package com.imgcleaner.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trash_items")
data class TrashEntity(
    @PrimaryKey val mediaId: Long,
    val uri: String,
    val name: String,
    val mimeType: String,
    val size: Long,
    val dateAdded: Long,
    val durationMs: Long = 0L,
    val isVideo: Boolean,
    val trashedAt: Long = System.currentTimeMillis()
)
