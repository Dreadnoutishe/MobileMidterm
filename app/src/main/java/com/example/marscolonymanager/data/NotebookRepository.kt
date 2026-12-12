package com.example.marscolonymanager.data

import androidx.room.withTransaction
import com.example.marscolonymanager.model.AccountAccess
import com.example.marscolonymanager.model.FieldNote
import com.example.marscolonymanager.model.MAX_FIELD_NOTE_LENGTH
import com.example.marscolonymanager.model.MarsPhoto
import com.example.marscolonymanager.model.Notebook
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

internal class NotebookRepository(
    private val database: ColonyDatabase,
    private val account: AccountRepository
) {
    private val dao = database.marsArchive()
    val access = account.access

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe() = access.flatMapLatest { role ->
        if (role is AccountAccess.SignedIn) {
            dao.observeNotebook(role.userId).map { rows ->
                Notebook(role.userId, rows.map { FieldNote(it.photo.toPhoto(), it.note) })
            }
        } else {
            flowOf(Notebook())
        }
    }

    suspend fun save(photo: MarsPhoto): Boolean = account.forSignedInUser { userId ->
        database.withTransaction {
            dao.insertPhotoIfMissing(photo.toEntity())
            dao.insertNote(FieldNoteEntity(userId, photo.id, "", System.currentTimeMillis())) != -1L
        }
    }

    suspend fun update(photoId: String, note: String): Boolean = account.forSignedInUser { userId ->
        val content = note.trim()
        require(content.length <= MAX_FIELD_NOTE_LENGTH)
        dao.updateNote(userId, photoId, content) > 0
    }

    suspend fun remove(photoId: String): Boolean = account.forSignedInUser { userId ->
        database.withTransaction {
            val removed = dao.deleteNote(userId, photoId) > 0
            dao.removeUnusedPhotos()
            removed
        }
    }
}
