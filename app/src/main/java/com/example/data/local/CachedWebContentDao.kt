package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CachedWebContentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContent(item: CachedWebContentEntity)

    @Query("SELECT * FROM cached_web_content WHERE url = :url LIMIT 1")
    suspend fun getContentByUrl(url: String): CachedWebContentEntity?

    @Query("SELECT * FROM cached_web_content ORDER BY timestamp DESC")
    fun getAllCachedContent(): Flow<List<CachedWebContentEntity>>

    @Query("DELETE FROM cached_web_content WHERE url = :url")
    suspend fun deleteByUrl(url: String)

    @Query("DELETE FROM cached_web_content")
    suspend fun clearAll()
}
