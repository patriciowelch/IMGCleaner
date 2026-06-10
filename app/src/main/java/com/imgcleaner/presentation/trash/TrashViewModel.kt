package com.imgcleaner.presentation.trash

import android.content.IntentSender
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.imgcleaner.data.db.TrashEntity
import com.imgcleaner.data.repository.TrashRepository
import com.imgcleaner.domain.usecase.RestoreItemUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TrashUiState(
    val items: List<TrashEntity> = emptyList(),
    val isLoading: Boolean = true,
    val showConfirmEmpty: Boolean = false,
    val pendingDeleteSender: IntentSender? = null,
    val snackbarMessage: String? = null
)

@HiltViewModel
class TrashViewModel @Inject constructor(
    private val trashRepository: TrashRepository,
    private val restoreItem: RestoreItemUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(TrashUiState())
    val uiState: StateFlow<TrashUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            trashRepository.getTrashItems()
                .onEach { items ->
                    _uiState.update { it.copy(items = items, isLoading = false) }
                }
                .launchIn(this)
        }
    }

    fun restoreItem(entity: TrashEntity) {
        viewModelScope.launch {
            restoreItem.invoke(entity)
            _uiState.update { it.copy(snackbarMessage = "Restaurado") }
        }
    }

    fun restoreAll() {
        viewModelScope.launch {
            restoreItem.restoreAll()
            _uiState.update { it.copy(snackbarMessage = "Todo restaurado") }
        }
    }

    fun requestEmptyTrash() {
        _uiState.update { it.copy(showConfirmEmpty = true) }
    }

    fun cancelEmptyTrash() {
        _uiState.update { it.copy(showConfirmEmpty = false) }
    }

    fun confirmEmptyTrash() {
        viewModelScope.launch {
            val items = _uiState.value.items
            val uris = items.map { Uri.parse(it.uri) }
            val sender = trashRepository.buildDeleteIntentSender(uris)

            if (sender != null) {
                _uiState.update { it.copy(
                    showConfirmEmpty = false,
                    pendingDeleteSender = sender
                ) }
            } else {
                trashRepository.emptyTrash()
                _uiState.update { it.copy(
                    showConfirmEmpty = false,
                    snackbarMessage = "Papelera vaciada"
                ) }
            }
        }
    }

    fun onDeleteComplete() {
        viewModelScope.launch {
            trashRepository.emptyTrash()
            _uiState.update { it.copy(
                pendingDeleteSender = null,
                snackbarMessage = "Papelera vaciada"
            ) }
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
