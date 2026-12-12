package com.example.marscolonymanager.data.remote

import com.google.gson.annotations.SerializedName
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST

internal interface AccountApi {
    @POST("v1/register")
    suspend fun register(@Body credentials: RegistrationRequest): AccountSessionDto

    @POST("v1/session")
    suspend fun signIn(@Body credentials: SignInRequest): AccountSessionDto

    @GET("v1/profile")
    suspend fun profile(@Header("Authorization") authorization: String): AccountProfileDto

    @DELETE("v1/session")
    suspend fun signOut(@Header("Authorization") authorization: String)

    companion object {
        fun create(baseUrl: String): AccountApi = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(OkHttpClient.Builder()
                .callTimeout(10, TimeUnit.SECONDS)
                .followRedirects(false)
                .build())
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AccountApi::class.java)
    }
}

internal data class RegistrationRequest(
    @SerializedName("display_name") val displayName: String,
    val email: String,
    val password: String
)

internal data class SignInRequest(val email: String, val password: String)

internal data class AccountSessionDto(
    @SerializedName("user_id") val userId: String?,
    val token: String?,
    @SerializedName("expires_at") val expiresAt: Long?
)

internal data class AccountProfileDto(
    val id: String?,
    @SerializedName("display_name") val displayName: String?,
    val email: String?,
    @SerializedName("joined_at") val joinedAt: Long?
)
