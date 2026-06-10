package com.imgcleaner.data.repository

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import com.imgcleaner.data.model.MediaAlbum
import com.imgcleaner.data.model.MediaItem
import com.imgcleaner.data.model.MediaType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository
) {
    companion object {
        private const val PAGE_SIZE = 50
    }

    suspend fun getMediaPage(offset: Int, excludeIds: Set<Long> = emptySet()): List<MediaItem> =
        withContext(Dispatchers.IO) {
            val excluded = settingsRepository.excludedAlbumIds.value
            val images = queryMedia(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, MediaType.IMAGE, offset, PAGE_SIZE, excludeIds, excluded)
            val videos = queryMedia(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, MediaType.VIDEO, offset, PAGE_SIZE, excludeIds, excluded)
            (images + videos).sortedByDescending { it.dateAdded }
        }

    suspend fun getTotalCount(excludeIds: Set<Long> = emptySet()): Int =
        withContext(Dispatchers.IO) {
            val excluded = settingsRepository.excludedAlbumIds.value
            countMedia(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, excludeIds, excluded) +
            countMedia(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, excludeIds, excluded)
        }

    suspend fun getAlbums(): List<MediaAlbum> = withContext(Dispatchers.IO) {
        val albums = mutableMapOf<Long, Pair<String, Int>>()
        listOf(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        ).forEach { uri ->
            val proj = arrayOf(
                MediaStore.MediaColumns._ID,
                MediaStore.MediaColumns.BUCKET_ID,
                MediaStore.MediaColumns.BUCKET_DISPLAY_NAME
            )
            context.contentResolver.query(uri, proj, null, null, null)?.use { cursor ->
                val bucketIdCol = cursor.getColumnIndex(MediaStore.MediaColumns.BUCKET_ID)
                val bucketNameCol = cursor.getColumnIndex(MediaStore.MediaColumns.BUCKET_DISPLAY_NAME)
                if (bucketIdCol == -1) return@use
                while (cursor.moveToNext()) {
                    val bid = cursor.getLong(bucketIdCol)
                    val bname = cursor.getString(bucketNameCol) ?: "Sin nombre"
                    val prev = albums[bid]
                    albums[bid] = Pair(bname, (prev?.second ?: 0) + 1)
                }
            }
        }
        albums.map { (id, pair) -> MediaAlbum(id, pair.first, pair.second) }
            .sortedBy { it.name }
    }

    private fun queryMedia(
        uri: Uri,
        type: MediaType,
        offset: Int,
        limit: Int,
        excludeIds: Set<Long>,
        excludedAlbumIds: Set<Long>
    ): List<MediaItem> {
        val projection = if (type == MediaType.IMAGE) imageProjection else videoProjection
        val queryArgs = Bundle().apply {
            putInt(ContentResolver.QUERY_ARG_LIMIT, limit)
            putInt(ContentResolver.QUERY_ARG_OFFSET, offset)
            putStringArray(ContentResolver.QUERY_ARG_SORT_COLUMNS, arrayOf(MediaStore.MediaColumns.DATE_ADDED))
            putInt(ContentResolver.QUERY_ARG_SORT_DIRECTION, ContentResolver.QUERY_SORT_DIRECTION_DESCENDING)
            if (excludedAlbumIds.isNotEmpty()) {
                val placeholders = excludedAlbumIds.joinToString(",") { "?" }
                putString(ContentResolver.QUERY_ARG_SQL_SELECTION, "${MediaStore.MediaColumns.BUCKET_ID} NOT IN ($placeholders)")
                putStringArray(ContentResolver.QUERY_ARG_SQL_SELECTION_ARGS, excludedAlbumIds.map { it.toString() }.toTypedArray())
            }
        }

        val items = mutableListOf<MediaItem>()
        context.contentResolver.query(uri, projection, queryArgs, null)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
            val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.MIME_TYPE)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
            val durationCol = if (type == MediaType.VIDEO) cursor.getColumnIndex(MediaStore.Video.Media.DURATION) else -1

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                if (id in excludeIds) continue
                items.add(
                    MediaItem(
                        id = id,
                        uri = ContentUris.withAppendedId(uri, id),
                        name = cursor.getString(nameCol) ?: "",
                        mimeType = cursor.getString(mimeCol) ?: "",
                        size = cursor.getLong(sizeCol),
                        dateAdded = cursor.getLong(dateCol),
                        durationMs = if (durationCol != -1) cursor.getLong(durationCol) else 0L,
                        type = type
                    )
                )
            }
        }
        return items
    }

    private fun countMedia(uri: Uri, excludeIds: Set<Long>, excludedAlbumIds: Set<Long>): Int {
        var count = 0
        val projection = arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.BUCKET_ID)
        context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val bucketCol = cursor.getColumnIndex(MediaStore.MediaColumns.BUCKET_ID)
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val bucketId = if (bucketCol != -1) cursor.getLong(bucketCol) else -1L
                if (id !in excludeIds && bucketId !in excludedAlbumIds) count++
            }
        }
        return count
    }

    private val imageProjection = arrayOf(
        MediaStore.MediaColumns._ID,
        MediaStore.MediaColumns.DISPLAY_NAME,
        MediaStore.MediaColumns.MIME_TYPE,
        MediaStore.MediaColumns.SIZE,
        MediaStore.MediaColumns.DATE_ADDED,
        MediaStore.MediaColumns.BUCKET_ID
    )

    private val videoProjection = arrayOf(
        MediaStore.MediaColumns._ID,
        MediaStore.MediaColumns.DISPLAY_NAME,
        MediaStore.MediaColumns.MIME_TYPE,
        MediaStore.MediaColumns.SIZE,
        MediaStore.MediaColumns.DATE_ADDED,
        MediaStore.Video.Media.DURATION,
        MediaStore.MediaColumns.BUCKET_ID
    )
}
