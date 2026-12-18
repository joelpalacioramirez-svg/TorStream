package com.example.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class AdError(
    val code: String? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class AdUserDetails(
    val username: String? = null,
    val email: String? = null,
    val isPremium: Boolean = false,
    val premiumUntil: Long = 0L
)

@JsonClass(generateAdapter = true)
data class AdUserData(
    val user: AdUserDetails? = null
)

@JsonClass(generateAdapter = true)
data class AdUserResponse(
    val status: String = "",
    val data: AdUserData? = null,
    val error: AdError? = null
)

@JsonClass(generateAdapter = true)
data class AdMagnetUploadItem(
    val id: Long = 0L,
    val name: String = "",
    val hash: String = "",
    val ready: Boolean = false,
    val size: Long = 0L
)

@JsonClass(generateAdapter = true)
data class AdMagnetUploadData(
    val magnets: List<AdMagnetUploadItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AdMagnetUploadResponse(
    val status: String = "",
    val data: AdMagnetUploadData? = null,
    val error: AdError? = null
)

@JsonClass(generateAdapter = true)
data class AdLinkItem(
    val link: String = "",
    val filename: String = "",
    val size: Long = 0L
)

@JsonClass(generateAdapter = true)
data class AdMagnetStatusDetails(
    val id: Long = 0L,
    val filename: String = "",
    val size: Long = 0L,
    val status: String = "",
    val statusCode: Int = 0,
    val downloaded: Long = 0L,
    val links: List<AdLinkItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AdMagnetStatusData(
    val magnets: AdMagnetStatusDetails? = null
)

@JsonClass(generateAdapter = true)
data class AdMagnetStatusResponse(
    val status: String = "",
    val data: AdMagnetStatusData? = null,
    val error: AdError? = null
)

@JsonClass(generateAdapter = true)
data class AdUnlockData(
    val link: String = "",
    val filename: String = "",
    val filesize: Long = 0L
)

@JsonClass(generateAdapter = true)
data class AdUnlockResponse(
    val status: String = "",
    val data: AdUnlockData? = null,
    val error: AdError? = null
)

interface AllDebridApi {
    @GET("user")
    suspend fun getUser(
        @Header("Authorization") bearer: String,
        @Query("agent") agent: String = "TorStream"
    ): AdUserResponse

    @GET("magnet/upload")
    suspend fun uploadMagnet(
        @Header("Authorization") bearer: String,
        @Query("magnets[]") magnet: String,
        @Query("agent") agent: String = "TorStream"
    ): AdMagnetUploadResponse

    @GET("magnet/status")
    suspend fun getMagnetStatus(
        @Header("Authorization") bearer: String,
        @Query("id") id: Long,
        @Query("agent") agent: String = "TorStream"
    ): AdMagnetStatusResponse

    @GET("link/unlock")
    suspend fun unlockLink(
        @Header("Authorization") bearer: String,
        @Query("link") link: String,
        @Query("agent") agent: String = "TorStream"
    ): AdUnlockResponse
}
