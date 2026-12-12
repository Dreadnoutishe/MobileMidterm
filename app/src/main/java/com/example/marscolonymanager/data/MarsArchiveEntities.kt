package com.example.marscolonymanager.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.marscolonymanager.model.MarsPhoto
import java.time.LocalDate

@Entity(tableName = "mars_photos")
internal data class MarsPhotoEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String?,
    val date: String?,
    val credit: String,
    val thumbnailUrl: String?,
    val archiveRank: Int?
) {
    fun toPhoto() = MarsPhoto(id, title, description, date?.let(LocalDate::parse), credit, thumbnailUrl)
}

internal fun MarsPhoto.toEntity(archiveRank: Int? = null) =
    MarsPhotoEntity(id, title, description, date?.toString(), credit, thumbnailUrl, archiveRank)

@Entity(tableName = "archive_refresh")
internal data class ArchiveRefreshEntity(
    @PrimaryKey val id: Int = 1,
    val lastAttemptAt: Long,
    val lastSuccessAt: Long?,
    val lastError: String?
)

@Entity(
    tableName = "field_notes",
    primaryKeys = ["userId", "photoId"],
    foreignKeys = [ForeignKey(
        entity = MarsPhotoEntity::class,
        parentColumns = ["id"],
        childColumns = ["photoId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("photoId")]
)
internal data class FieldNoteEntity(
    val userId: String,
    val photoId: String,
    val note: String,
    val savedAt: Long
)

internal data class FieldNoteRow(
    @Embedded val photo: MarsPhotoEntity,
    val note: String
)
