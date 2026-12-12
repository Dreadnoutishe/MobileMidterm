package com.example.marscolonymanager.data.remote

import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

internal interface NasaImageApi {
    @GET("search")
    suspend fun searchImages(
        @Query("q") query: String,
        @Query("media_type") mediaType: String,
        @Query("page_size") pageSize: Int
    ): NasaImageSearchResponse

    companion object {
        fun create(): NasaImageApi = Retrofit.Builder()
            .baseUrl("https://images-api.nasa.gov/")
            .client(OkHttpClient.Builder().callTimeout(20, TimeUnit.SECONDS).build())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(NasaImageApi::class.java)
    }
}
