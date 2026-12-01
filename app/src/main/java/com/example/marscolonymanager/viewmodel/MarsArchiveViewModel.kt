package com.example.marscolonymanager.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.marscolonymanager.data.MarsArchiveLoadException
import com.example.marscolonymanager.data.MarsArchiveRepository
import com.example.marscolonymanager.model.MarsPhoto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal sealed interface MarsArchiveUiState {
    data object Loading : MarsArchiveUiState
    data class Success(val photos: List<MarsPhoto>) : MarsArchiveUiState
    data class Error(val message: String) : MarsArchiveUiState
}

internal class MarsArchiveViewModel(private val repository: MarsArchiveRepository) : ViewModel() {
    private val _uiState = MutableStateFlow<MarsArchiveUiState>(MarsArchiveUiState.Loading)
    val uiState = _uiState.asStateFlow()
    private var loadJob: Job? = null

    init {
        loadPhotos()
    }

    fun loadPhotos() {
        if (loadJob?.isActive == true) return
        _uiState.value = MarsArchiveUiState.Loading
        loadJob = viewModelScope.launch {
            _uiState.value = try {
                MarsArchiveUiState.Success(repository.fetchPhotos())
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: MarsArchiveLoadException) {
                MarsArchiveUiState.Error(failure.message.orEmpty())
            } catch (failure: Exception) {
                Log.e("MarsArchive", "Unable to load the NASA archive", failure)
                MarsArchiveUiState.Error("The archive could not be read. Try again.")
            }
        }
    }
}
