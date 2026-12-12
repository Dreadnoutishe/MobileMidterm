package com.example.marscolonymanager.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.marscolonymanager.background.ArchiveRefreshProgress
import com.example.marscolonymanager.background.ArchiveRefreshScheduler
import com.example.marscolonymanager.data.MarsArchiveRepository
import com.example.marscolonymanager.model.MarsPhoto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal data class MarsArchiveUiState(
    val photos: List<MarsPhoto> = emptyList(),
    val readingCache: Boolean = true,
    val lastRefresh: Long? = null,
    val error: String? = null,
    val progress: ArchiveRefreshProgress = ArchiveRefreshProgress.Idle
)

@OptIn(ExperimentalCoroutinesApi::class)
internal class MarsArchiveViewModel(
    private val repository: MarsArchiveRepository,
    private val scheduler: ArchiveRefreshScheduler
) : ViewModel() {
    private val readAttempts = MutableStateFlow(0)
    private val scheduleError = MutableStateFlow<String?>(null)
    private val cache = readAttempts.flatMapLatest {
        combine(repository.photos, repository.refreshStatus) { photos, status ->
            MarsArchiveUiState(
                photos = photos,
                readingCache = false,
                lastRefresh = status?.lastSuccessAt,
                error = status?.lastError
            )
        }.catch {
            emit(MarsArchiveUiState(readingCache = false, error = "Couldn’t read the saved archive. Try again."))
        }
    }

    val uiState = combine(cache, scheduler.progress, scheduleError) { state, progress, error ->
        state.copy(progress = progress, error = error ?: state.error)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MarsArchiveUiState())

    init {
        enqueue(manual = false)
    }

    fun refresh() {
        readAttempts.value += 1
        enqueue(manual = true)
    }

    private fun enqueue(manual: Boolean) = viewModelScope.launch {
        scheduleError.value = null
        try {
            if (manual || repository.shouldRefresh()) scheduler.enqueue(notifyOnSuccess = manual)
        } catch (failure: CancellationException) {
            throw failure
        } catch (_: Exception) {
            scheduleError.value = "Couldn’t schedule an archive refresh. Try again."
        }
    }
}
