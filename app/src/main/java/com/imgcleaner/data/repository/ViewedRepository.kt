package com.imgcleaner.data.repository

import com.imgcleaner.data.db.ViewedDao
import com.imgcleaner.data.db.ViewedEntity
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ViewedRepository @Inject constructor(
    private val viewedDao: ViewedDao
) {
    suspend fun getViewedIds(): Set<Long> = viewedDao.getAllIds().toSet()
    suspend fun markViewed(mediaId: Long) = viewedDao.insert(ViewedEntity(mediaId))
    suspend fun removeViewed(mediaId: Long) = viewedDao.deleteById(mediaId)
    suspend fun clearAll() = viewedDao.deleteAll()
}
