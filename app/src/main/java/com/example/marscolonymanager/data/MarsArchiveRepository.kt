package com.example.marscolonymanager.data

import androidx.room.withTransaction
import com.example.marscolonymanager.data.remote.NasaImageApi
import com.example.marscolonymanager.data.remote.NasaImageItem
import com.example.marscolonymanager.model.MarsPhoto
import java.io.IOException
import java.net.SocketTimeoutException
import java.time.LocalDate
import java.time.format.DateTimeParseException
import kotlinx.coroutines.flow.map
import retrofit2.HttpException

internal class MarsArchiveLoadException(
    message: String,
    val retryable: Boolean = false,
    cause: Throwable? = null
) : Exception(message, cause)

internal class MarsArchiveRepository(
    private val database: ColonyDatabase,
    private val api: NasaImageApi
) {
    private val dao = database.marsArchive()
    val photos = dao.observeArchive().map { rows -> rows.map(MarsPhotoEntity::toPhoto) }
    val refreshStatus = dao.observeRefresh()

    suspend fun shouldRefresh(): Boolean {
        val status = dao.refreshStatus() ?: return true
        val now = System.currentTimeMillis()
        val recentlyAttempted = now - status.lastAttemptAt in 0L until 10 * 60 * 1000L
        val fresh = status.lastSuccessAt?.let { now - it in 0L until 6 * 60 * 60 * 1000L } == true
        return !recentlyAttempted && !fresh
    }

    suspend fun refresh(): Int {
        val photos = fetchPhotos()
        val now = System.currentTimeMillis()
        database.withTransaction {
            dao.clearArchiveRanks()
            dao.upsertPhotos(photos.mapIndexed { index, photo -> photo.toEntity(index) })
            dao.removeUnusedPhotos()
            dao.setRefreshStatus(ArchiveRefreshEntity(lastAttemptAt = now, lastSuccessAt = now, lastError = null))
        }
        return photos.size
    }

    suspend fun recordFailure(message: String) = database.withTransaction {
        dao.setRefreshStatus(ArchiveRefreshEntity(
            lastAttemptAt = System.currentTimeMillis(),
            lastSuccessAt = dao.refreshStatus()?.lastSuccessAt,
            lastError = message
        ))
    }

    private suspend fun fetchPhotos(): List<MarsPhoto> {
        val response = try {
            api.searchImages(query = "Mars rover panorama", mediaType = "image", pageSize = 20)
        } catch (failure: HttpException) {
            val message = if (failure.code() == 429) {
                "NASA is receiving too many requests. Wait a moment and try again."
            } else {
                "The NASA archive returned an error. Try again in a moment."
            }
            throw MarsArchiveLoadException(message, failure.code() == 429 || failure.code() >= 500, failure)
        } catch (failure: SocketTimeoutException) {
            throw MarsArchiveLoadException("The NASA archive took too long to respond. Try again.", retryable = true, cause = failure)
        } catch (failure: IOException) {
            throw MarsArchiveLoadException("Couldn’t reach NASA. Check your connection and try again.", retryable = true, cause = failure)
        }

        val records = response.collection?.items
            ?: throw MarsArchiveLoadException("The NASA archive sent an incomplete response. Try again.")

        val photos = records.filterNotNull().mapNotNull { it.toPhoto() }.distinctBy { it.id }
        if (records.isNotEmpty() && photos.isEmpty()) {
            throw MarsArchiveLoadException("NASA returned records that could not be read. Try again later.")
        }
        return photos
    }

    private fun NasaImageItem.toPhoto(): MarsPhoto? {
        val data = metadata?.filterNotNull()?.firstOrNull() ?: return null
        val id = data.id?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val title = data.title?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val thumbnailUrl = links?.filterNotNull()
            ?.firstOrNull { it.relation == "preview" && it.url?.startsWith("https://") == true }
            ?.url
        val credit = data.credit?.trim()?.takeIf { it.isNotEmpty() }
            ?: data.center?.trim()?.takeIf { it.isNotEmpty() }?.let { "NASA / $it" }
            ?: "NASA"

        return MarsPhoto(
            id = id,
            title = title,
            description = data.description?.trim()?.takeIf { it.isNotEmpty() },
            date = data.dateCreated?.let { date ->
                try {
                    LocalDate.parse(date.take(10))
                } catch (_: DateTimeParseException) {
                    null
                }
            },
            credit = credit,
            thumbnailUrl = thumbnailUrl
        )
    }
}
