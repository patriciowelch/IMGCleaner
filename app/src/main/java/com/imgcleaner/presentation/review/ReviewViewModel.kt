package com.imgcleaner.presentation.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.imgcleaner.data.db.TrashEntity
import com.imgcleaner.data.model.MediaItem
import com.imgcleaner.data.model.MediaType
import com.imgcleaner.data.repository.TrashRepository
import com.imgcleaner.data.repository.ViewedRepository
import com.imgcleaner.domain.usecase.GetMediaItemsUseCase
import com.imgcleaner.domain.usecase.RestoreItemUseCase
import com.imgcleaner.domain.usecase.TrashItemUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReviewUiState(
    val stack: List<MediaItem> = emptyList(),
    val reviewed: Int = 0,
    val trashed: Int = 0,
    val total: Int = 0,
    val isLoading: Boolean = true,
    val isDone: Boolean = false,
    val lastTrashedEntity: TrashEntity? = null,
    val snackbarMessage: String? = null
)

@HiltViewModel
class ReviewViewModel @Inject constructor(
    private val getMediaItems: GetMediaItemsUseCase,
    private val trashItem: TrashItemUseCase,
    private val restoreItem: RestoreItemUseCase,
    private val trashRepository: TrashRepository,
    private val viewedRepository: ViewedRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReviewUiState())
    val uiState: StateFlow<ReviewUiState> = _uiState.asStateFlow()

    private val trashedIds = mutableSetOf<Long>()
    private val reviewedIds = mutableSetOf<Long>()
    private var currentOffset = 0
    private var isLoadingMore = false

    init {
        trashRepository.getTrashCount()
            .onEach { count -> _uiState.update { it.copy(trashed = count) } }
            .launchIn(viewModelScope)

        loadInitial()
    }

    private fun loadInitial() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            // Restore persisted IDs so already-reviewed items are skipped
            trashedIds.addAll(trashRepository.getTrashIds())
            reviewedIds.addAll(viewedRepository.getViewedIds())
            val excludedIds = trashedIds + reviewedIds
            val total = getMediaItems.getTotalCount(excludedIds)
            val items = getMediaItems(0, excludedIds)
            currentOffset = items.size
            _uiState.update {
                it.copy(
                    stack = items,
                    total = total,
                    isLoading = false,
                    isDone = items.isEmpty()
                )
            }
        }
    }

    fun onSwipeRight(item: MediaItem) {
        reviewedIds.add(item.id)
        viewModelScope.launch { viewedRepository.markViewed(item.id) }
        _uiState.update { state ->
            state.copy(
                stack = state.stack.drop(1),
                reviewed = state.reviewed + 1
            )
        }
        maybeLoadMore()
        checkDone()
    }

    fun onSwipeLeft(item: MediaItem) {
        viewModelScope.launch {
            trashItem(item)
            trashedIds.add(item.id)
            reviewedIds.add(item.id)
            viewedRepository.markViewed(item.id)

            val entity = TrashEntity(
                mediaId = item.id,
                uri = item.uri.toString(),
                name = item.name,
                mimeType = item.mimeType,
                size = item.size,
                dateAdded = item.dateAdded,
                durationMs = item.durationMs,
                isVideo = item.type == MediaType.VIDEO
            )

            _uiState.update { state ->
                state.copy(
                    stack = state.stack.drop(1),
                    reviewed = state.reviewed + 1,
                    lastTrashedEntity = entity,
                    snackbarMessage = "Enviado a papelera"
                )
            }
            maybeLoadMore()
            checkDone()
        }
    }

    fun onUndo() {
        val last = _uiState.value.lastTrashedEntity ?: return
        viewModelScope.launch {
            restoreItem(last)
            trashedIds.remove(last.mediaId)
            reviewedIds.remove(last.mediaId)
            viewedRepository.removeViewed(last.mediaId)

            val restored = MediaItem(
                id = last.mediaId,
                uri = android.net.Uri.parse(last.uri),
                name = last.name,
                mimeType = last.mimeType,
                size = last.size,
                dateAdded = last.dateAdded,
                durationMs = last.durationMs,
                type = if (last.isVideo) MediaType.VIDEO else MediaType.IMAGE
            )

            _uiState.update { state ->
                state.copy(
                    stack = listOf(restored) + state.stack,
                    reviewed = (state.reviewed - 1).coerceAtLeast(0),
                    lastTrashedEntity = null,
                    snackbarMessage = "Restaurado",
                    isDone = false
                )
            }
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun maybeLoadMore() {
        if (isLoadingMore) return
        if (_uiState.value.stack.size > 3) return

        isLoadingMore = true
        viewModelScope.launch {
            val more = getMediaItems(currentOffset, trashedIds + reviewedIds)
            currentOffset += more.size
            _uiState.update { state -> state.copy(stack = state.stack + more) }
            isLoadingMore = false
        }
    }

    private fun checkDone() {
        if (_uiState.value.stack.isEmpty() && !isLoadingMore) {
            _uiState.update { it.copy(isDone = true) }
        }
    }
}
