package com.example.marscolonymanager.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.marscolonymanager.data.AccountException
import com.example.marscolonymanager.data.NotebookRepository
import com.example.marscolonymanager.model.AccountAccess
import com.example.marscolonymanager.model.MarsPhoto
import com.example.marscolonymanager.model.Notebook
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal data class NotebookUiState(
    val notebook: Notebook = Notebook(),
    val error: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
internal class NotebookViewModel(private val repository: NotebookRepository) : ViewModel() {
    private val reload = MutableStateFlow(0)
    val uiState = reload.flatMapLatest {
        repository.observe()
            .map { NotebookUiState(it) }
            .catch {
                val owner = (repository.access.value as? AccountAccess.SignedIn)?.userId
                emit(NotebookUiState(Notebook(owner), "Couldn’t open your notebook. Try again."))
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NotebookUiState())

    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()
    private val _feedback = MutableStateFlow<String?>(null)
    val feedback = _feedback.asStateFlow()

    fun retry() { reload.value += 1 }
    fun dismissFeedback() { _feedback.value = null }

    fun save(photo: MarsPhoto) = mutate("Couldn’t save the panorama.") {
        if (repository.save(photo)) "Saved to Field Notebook." else "This panorama is already saved."
    }

    fun update(photoId: String, note: String) = mutate("Couldn’t save the note.") {
        if (repository.update(photoId, note)) "Note saved." else "This panorama is no longer saved."
    }

    fun remove(photoId: String) = mutate("Couldn’t remove the panorama.") {
        if (repository.remove(photoId)) "Removed from Field Notebook." else "This panorama is no longer saved."
    }

    private fun mutate(error: String, action: suspend () -> String) {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            try {
                _feedback.value = action()
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: AccountException) {
                _feedback.value = failure.message
            } catch (_: Exception) {
                _feedback.value = error
            } finally {
                _busy.value = false
            }
        }
    }
}
