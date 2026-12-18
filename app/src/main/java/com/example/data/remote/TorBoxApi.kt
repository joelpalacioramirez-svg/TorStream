package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import okhttp3.MultipartBody
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class TbEnvelope<T>(
    val success: Boolean = false,
    val detail: String? = null,
    val error: String? = null,
    val data: T? = null
)

@JsonClass(generateAdapter = true)
data class TbUserData(
    val email: String? = null,
    val plan: Int? = null,
    @Json(name = "premium_expires_at") val premiumExpiresAt: String? = null
)

@JsonClass(generateAdapter = true)
data class TbCreateTorrentData(
    @Json(name = "torrent_id") val torrentId: Int? = null,
    val name: String? = null,
    val hash: String? = null
)

@JsonClass(generateAdapter = true)
data class TbTorrentFile(
    val id: Int = 0,
    val name: String = "",
    @Json(name = "short_name") val shortName: String = "",
    val size: Long = 0L
)

@JsonClass(generateAdapter = true)
data class TbTorrentItem(
    val id: Int = 0,
    val name: String = "",
    val hash: String = "",
    val size: Long = 0L,
    val progress: Float = 0f,
    @Json(name = "download_state") val downloadState: String = "",
    @Json(name = "download_finished") val downloadFinished: Boolean = false,
    val cached: Boolean = false,
    val files: List<TbTorrentFile> = emptyList()
)

interface TorBoxApi {
    @GET("user/me")
    suspend fun getMe(@Header("Authorization") bearer: String): TbEnvelope<TbUserData>

    @Multipart
    @POST("torrents/createtorrent")
    suspend fun createTorrent(
        @Header("Authorization") bearer: String,
        @Part magnet: MultipartBody.Part
    ): TbEnvelope<TbCreateTorrentData>

    @GET("torrents/mylist")
    suspend fun getMyList(
        @Header("Authorization") bearer: String,
        @Query("bypass_cache") bypassCache: Boolean = true,
        @Query("id") id: Int? = null
    ): TbEnvelope<TbTorrentItem>

    @GET("torrents/requestdl")
    suspend fun requestDownloadLink(
        @Query("token") token: String,
        @Query("torrent_id") torrentId: Int,
        @Query("file_id") fileId: Int
    ): TbEnvelope<String>
}
