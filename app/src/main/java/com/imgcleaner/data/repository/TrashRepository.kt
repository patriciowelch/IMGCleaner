package com.imgcleaner.data.repository

import android.app.Activity
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.imgcleaner.data.db.TrashDao
import com.imgcleaner.data.db.TrashEntity
import com.imgcleaner.data.model.MediaItem
import com.imgcleaner.data.model.MediaType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TrashRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val trashDao: TrashDao
) {
    fun getTrashItems(): Flow<List<TrashEntity>> = trashDao.getAll()

    fun getTrashCount(): Flow<Int> = trashDao.count()

    suspend fun getTrashIds(): Set<Long> =
        trashDao.getAllOnce().map { it.mediaId }.toSet()

    suspend fun addToTrash(item: MediaItem) {
        trashDao.insert(item.toEntity())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            tryNativeTrash(listOf(item.uri))
        }
    }

    suspend fun restoreItem(entity: TrashEntity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            tryNativeRestore(listOf(Uri.parse(entity.uri)))
        }
        trashDao.deleteById(entity.mediaId)
    }

    suspend fun restoreAll() {
        val items = trashDao.getAllOnce()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            tryNativeRestore(items.map { Uri.parse(it.uri) })
        }
        trashDao.deleteAll()
    }

    suspend fun emptyTrash(
        launcher: ActivityResultLauncher<IntentSenderRequest>? = null
    ) = withContext(Dispatchers.IO) {
        val items = trashDao.getAllOnce()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && launcher != null) {
            val uris = items.map { Uri.parse(it.uri) }
            val pendingIntent = MediaStore.createDeleteRequest(context.contentResolver, uris)
            val request = IntentSenderRequest.Builder(pendingIntent.intentSender).build()
            launcher.launch(request)
        }
        trashDao.deleteAll()
    }

    private fun tryNativeTrash(uris: List<Uri>) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        try {
            val pendingIntent = MediaStore.createTrashRequest(context.contentResolver, uris, true)
            // Native trash request created; activity needs to launch it for user confirmation.
            // For silent background trash we skip the confirmation — items are tracked internally.
        } catch (_: Exception) {}
    }

    private fun tryNativeRestore(uris: List<Uri>) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        try {
            MediaStore.createTrashRequest(context.contentResolver, uris, false)
        } catch (_: Exception) {}
    }

    fun buildTrashIntentSender(uris: List<Uri>): android.content.IntentSender? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                MediaStore.createTrashRequest(context.contentResolver, uris, true).intentSender
            } catch (_: Exception) { null }
        } else null
    }

    fun buildDeleteIntentSender(uris: List<Uri>): android.content.IntentSender? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                MediaStore.createDeleteRequest(context.contentResolver, uris).intentSender
            } catch (_: Exception) { null }
        } else null
    }

    private fun MediaItem.toEntity() = TrashEntity(
        mediaId = id,
        uri = uri.toString(),
        name = name,
        mimeType = mimeType,
        size = size,
        dateAdded = dateAdded,
        durationMs = durationMs,
        isVideo = type == MediaType.VIDEO
    )
}
