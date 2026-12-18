package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ConvertedLinkDao {
    @Query("SELECT * FROM converted_links ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ConvertedLinkEntity>>

    @Query("SELECT * FROM converted_links WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<ConvertedLinkEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ConvertedLinkEntity): Long

    @Query("UPDATE converted_links SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("DELETE FROM converted_links WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM converted_links")
    suspend fun deleteAll()
}
