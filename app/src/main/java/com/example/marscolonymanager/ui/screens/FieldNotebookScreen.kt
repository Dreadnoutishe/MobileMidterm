package com.example.marscolonymanager.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.marscolonymanager.model.MAX_FIELD_NOTE_LENGTH
import com.example.marscolonymanager.ui.components.ColonyPanel
import com.example.marscolonymanager.ui.theme.CriticalColor
import com.example.marscolonymanager.ui.theme.TextSecondary
import com.example.marscolonymanager.viewmodel.NotebookUiState

@Composable
internal fun FieldNotebookScreen(
    userId: String,
    state: NotebookUiState,
    busy: Boolean,
    onArchive: () -> Unit,
    onOpenPhoto: (String) -> Unit,
    onRetry: () -> Unit,
    onUpdate: (String, String) -> Unit,
    onRemove: (String) -> Unit
) {
    if (state.notebook.userId != userId) {
        AccountLoading()
        return
    }
    var editId by rememberSaveable(userId) { mutableStateOf<String?>(null) }
    var removeId by rememberSaveable(userId) { mutableStateOf<String?>(null) }
    var draft by rememberSaveable(userId) { mutableStateOf("") }
    val notes = state.notebook.notes

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "notebook_header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Saved panoramas", style = MaterialTheme.typography.headlineMedium)
                Text("Keep NASA references and notes for your next mission.", color = TextSecondary)
                TextButton(onClick = onArchive) { Text("Browse Mars Archive") }
            }
        }
        when {
            state.error != null -> item(key = "notebook_error") {
                ColonyPanel(Modifier.fillMaxWidth()) {
                    Text(state.error, color = CriticalColor)
                    Button(onClick = onRetry) { Text("Try again") }
                }
            }
            notes.isEmpty() -> item(key = "notebook_empty") {
                ColonyPanel(Modifier.fillMaxWidth()) {
                    Text("Your notebook is empty", style = MaterialTheme.typography.titleMedium)
                    Text("Use Save on a panorama in the Mars Archive to add your first reference.", color = TextSecondary)
                }
            }
            else -> items(notes, key = { "note_${it.photo.id}" }) { entry ->
                MarsPhotoCard(entry.photo, onOpen = { onOpenPhoto(entry.photo.id) }, footer = {
                    Text(entry.note.ifBlank { "No field note yet." },
                        color = if (entry.note.isBlank()) TextSecondary else MaterialTheme.colorScheme.onSurface)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(enabled = !busy, onClick = {
                            draft = entry.note
                            editId = entry.photo.id
                        }) { Text(if (entry.note.isBlank()) "Add note" else "Edit note") }
                        TextButton(enabled = !busy, onClick = { removeId = entry.photo.id }) {
                            Text("Remove", color = CriticalColor)
                        }
                    }
                })
            }
        }
    }
    editId?.let { id ->
        val overLimit = draft.trim().length > MAX_FIELD_NOTE_LENGTH
        AlertDialog(
            onDismissRequest = { editId = null },
            title = { Text("Field note") },
            text = {
                OutlinedTextField(
                    value = draft, onValueChange = { draft = it }, label = { Text("Mission notes") },
                    minLines = 3, maxLines = 5, isError = overLimit, modifier = Modifier.fillMaxWidth(),
                    supportingText = { Text("${draft.trim().length} / $MAX_FIELD_NOTE_LENGTH") }
                )
            },
            confirmButton = {
                TextButton(enabled = !busy && !overLimit, onClick = {
                    onUpdate(id, draft)
                    editId = null
                    draft = ""
                }) { Text("Save note") }
            },
            dismissButton = { TextButton(onClick = { editId = null }) { Text("Cancel") } }
        )
    }
    removeId?.let { id ->
        AlertDialog(
            onDismissRequest = { removeId = null },
            title = { Text("Remove this panorama?") },
            text = { Text("Removing it from your Field Notebook also deletes its note.") },
            confirmButton = {
                TextButton(enabled = !busy, onClick = {
                    onRemove(id)
                    removeId = null
                }) { Text("Remove", color = CriticalColor) }
            },
            dismissButton = { TextButton(onClick = { removeId = null }) { Text("Cancel") } }
        )
    }
}

@Composable
internal fun NotebookSignInRequired(onAccount: () -> Unit) {
    ColonyPanel(Modifier.fillMaxWidth()) {
        Text("Sign in to open your Field Notebook", style = MaterialTheme.typography.titleMedium)
        Text("Your saved panoramas and notes belong to your account.", color = TextSecondary)
        Button(onClick = onAccount) { Text("Open Account") }
    }
}
