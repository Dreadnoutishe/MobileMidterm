package com.example.marscolonymanager.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
internal interface MarsArchiveDao {
    @Query("SELECT * FROM mars_photos WHERE archiveRank IS NOT NULL ORDER BY archiveRank")
    fun observeArchive(): Flow<List<MarsPhotoEntity>>

    @Query("SELECT * FROM archive_refresh WHERE id = 1")
    fun observeRefresh(): Flow<ArchiveRefreshEntity?>

    @Query("SELECT * FROM archive_refresh WHERE id = 1")
    suspend fun refreshStatus(): ArchiveRefreshEntity?

    @Query("UPDATE mars_photos SET archiveRank = NULL WHERE archiveRank IS NOT NULL")
    suspend fun clearArchiveRanks()

    @Upsert
    suspend fun upsertPhotos(photos: List<MarsPhotoEntity>)

    @Upsert
    suspend fun setRefreshStatus(refresh: ArchiveRefreshEntity)

    @Query("""
        DELETE FROM mars_photos WHERE archiveRank IS NULL
            AND NOT EXISTS (SELECT 1 FROM field_notes WHERE field_notes.photoId = mars_photos.id)
    """)
    suspend fun removeUnusedPhotos()

    @Query("""
        SELECT mars_photos.*, field_notes.note FROM field_notes
        INNER JOIN mars_photos ON mars_photos.id = field_notes.photoId
        WHERE field_notes.userId = :userId ORDER BY field_notes.savedAt DESC, field_notes.photoId
    """)
    fun observeNotebook(userId: String): Flow<List<FieldNoteRow>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPhotoIfMissing(photo: MarsPhotoEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertNote(note: FieldNoteEntity): Long

    @Query("UPDATE field_notes SET note = :note WHERE userId = :userId AND photoId = :photoId")
    suspend fun updateNote(userId: String, photoId: String, note: String): Int

    @Query("DELETE FROM field_notes WHERE userId = :userId AND photoId = :photoId")
    suspend fun deleteNote(userId: String, photoId: String): Int
}
