package com.example.data.local

import com.example.data.model.StreamFileItem
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow

class ConvertedLinkRepository(private val dao: ConvertedLinkDao) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val fileListAdapter = moshi.adapter<List<StreamFileItem>>(
        Types.newParameterizedType(List::class.java, StreamFileItem::class.java)
    )

    val allLinks: Flow<List<ConvertedLinkEntity>> = dao.observeAll()

    fun observeById(id: Long): Flow<ConvertedLinkEntity?> = dao.observeById(id)

    suspend fun insert(entity: ConvertedLinkEntity): Long = dao.insert(entity)

    suspend fun toggleFavorite(id: Long, current: Boolean) = dao.setFavorite(id, !current)

    suspend fun deleteById(id: Long) = dao.deleteById(id)

    suspend fun clearAll() = dao.deleteAll()

    fun encodeFiles(files: List<StreamFileItem>): String =
        try {
            fileListAdapter.toJson(files)
        } catch (_: Exception) {
            "[]"
        }

    fun decodeFiles(json: String): List<StreamFileItem> =
        try {
            if (json.isBlank()) emptyList() else fileListAdapter.fromJson(json).orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
}
