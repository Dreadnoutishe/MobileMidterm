package com.example.marscolonymanager.data

import com.example.marscolonymanager.data.remote.NasaImageApi
import com.example.marscolonymanager.data.remote.NasaImageItem
import com.example.marscolonymanager.model.MarsPhoto
import java.io.IOException
import java.net.SocketTimeoutException
import java.time.LocalDate
import java.time.format.DateTimeParseException
import retrofit2.HttpException

internal class MarsArchiveLoadException(message: String, cause: Throwable? = null) :
    Exception(message, cause)

internal class MarsArchiveRepository(private val api: NasaImageApi) {
    suspend fun fetchPhotos(): List<MarsPhoto> {
        val response = try {
            api.searchImages(query = "Mars rover panorama", mediaType = "image", pageSize = 20)
        } catch (failure: HttpException) {
            val message = if (failure.code() == 429) {
                "NASA is receiving too many requests. Wait a moment and try again."
            } else {
                "The NASA archive returned an error. Try again in a moment."
            }
            throw MarsArchiveLoadException(message, failure)
        } catch (failure: SocketTimeoutException) {
            throw MarsArchiveLoadException("The NASA archive took too long to respond. Try again.", failure)
        } catch (failure: IOException) {
            throw MarsArchiveLoadException("Check your internet connection and try again.", failure)
        }

        val records = response.collection?.items
            ?: throw MarsArchiveLoadException("The NASA archive sent an incomplete response. Try again.")

        return records.filterNotNull().mapNotNull { it.toPhoto() }.distinctBy { it.id }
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
