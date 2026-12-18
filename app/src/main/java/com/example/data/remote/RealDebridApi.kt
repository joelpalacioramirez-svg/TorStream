package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.DELETE
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path

@JsonClass(generateAdapter = true)
data class RdUserResponse(
    val username: String? = null,
    val email: String? = null,
    val type: String? = null,
    val expiration: String? = null
)

@JsonClass(generateAdapter = true)
data class RdAddMagnetResponse(
    val id: String? = null,
    val uri: String? = null
)

@JsonClass(generateAdapter = true)
data class RdTorrentFile(
    val id: Int = 0,
    val path: String = "",
    val bytes: Long = 0L,
    val selected: Int = 0
)

@JsonClass(generateAdapter = true)
data class RdTorrentInfoResponse(
    val id: String = "",
    val filename: String = "",
    val hash: String = "",
    val bytes: Long = 0L,
    val status: String = "",
    val progress: Float = 0f,
    val files: List<RdTorrentFile> = emptyList(),
    val links: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class RdUnrestrictResponse(
    val id: String = "",
    val filename: String = "",
    @Json(name = "mimeType") val mimeType: String? = null,
    val filesize: Long = 0L,
    val download: String = "",
    val streamable: Int = 0
)

interface RealDebridApi {
    @GET("user")
    suspend fun getUser(@Header("Authorization") bearer: String): RdUserResponse

    @FormUrlEncoded
    @POST("torrents/addMagnet")
    suspend fun addMagnet(
        @Header("Authorization") bearer: String,
        @Field("magnet") magnet: String
    ): RdAddMagnetResponse

    @GET("torrents/info/{id}")
    suspend fun getTorrentInfo(
        @Header("Authorization") bearer: String,
        @Path("id") id: String
    ): RdTorrentInfoResponse

    @FormUrlEncoded
    @POST("torrents/selectFiles/{id}")
    suspend fun selectFiles(
        @Header("Authorization") bearer: String,
        @Path("id") id: String,
        @Field("files") files: String
    )

    @FormUrlEncoded
    @POST("unrestrict/link")
    suspend fun unrestrictLink(
        @Header("Authorization") bearer: String,
        @Field("link") link: String
    ): RdUnrestrictResponse

    @DELETE("torrents/delete/{id}")
    suspend fun deleteTorrent(
        @Header("Authorization") bearer: String,
        @Path("id") id: String
    )
}
