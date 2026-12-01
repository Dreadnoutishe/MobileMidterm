package com.example.marscolonymanager.data.remote

import com.google.gson.annotations.SerializedName

internal data class NasaImageSearchResponse(
    @SerializedName("collection") val collection: NasaImageCollection?
)

internal data class NasaImageCollection(
    @SerializedName("items") val items: List<NasaImageItem?>?
)

internal data class NasaImageItem(
    @SerializedName("data") val metadata: List<NasaImageMetadata?>?,
    @SerializedName("links") val links: List<NasaImageLink?>?
)

internal data class NasaImageMetadata(
    @SerializedName("nasa_id") val id: String?,
    @SerializedName("title") val title: String?,
    @SerializedName("description") val description: String?,
    @SerializedName("date_created") val dateCreated: String?,
    @SerializedName("center") val center: String?,
    @SerializedName("secondary_creator") val credit: String?
)

internal data class NasaImageLink(
    @SerializedName("rel") val relation: String?,
    @SerializedName("href") val url: String?
)
