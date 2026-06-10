package com.imgcleaner.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.imgcleaner.data.model.MediaAlbum
import com.imgcleaner.data.repository.MediaRepository
import com.imgcleaner.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AlbumUiState(
    val albums: List<MediaAlbum> = emptyList(),
    val excludedIds: Set<Long> = emptySet(),
    val isLoading: Boolean = true
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val mediaRepository: MediaRepository
) : ViewModel() {

    val swipeThreshold: StateFlow<Float> = settingsRepository.swipeThreshold

    private val _albumState = MutableStateFlow(AlbumUiState())
    val albumState: StateFlow<AlbumUiState> = _albumState.asStateFlow()

    init {
        settingsRepository.excludedAlbumIds
            .onEach { excluded -> _albumState.update { it.copy(excludedIds = excluded) } }
            .launchIn(viewModelScope)

        loadAlbums()
    }

    fun setSwipeThreshold(value: Float) = settingsRepository.setSwipeThreshold(value)

    fun toggleAlbum(id: Long) = settingsRepository.toggleAlbum(id)

    private fun loadAlbums() {
        viewModelScope.launch {
            _albumState.update { it.copy(isLoading = true) }
            val albums = mediaRepository.getAlbums()
            _albumState.update { it.copy(albums = albums, isLoading = false) }
        }
    }
}
