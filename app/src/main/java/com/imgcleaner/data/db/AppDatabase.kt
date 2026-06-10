package com.imgcleaner.data.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [TrashEntity::class, ViewedEntity::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun trashDao(): TrashDao
    abstract fun viewedDao(): ViewedDao
}
