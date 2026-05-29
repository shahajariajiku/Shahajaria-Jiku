package com.example.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.model.NewsCard
import kotlinx.coroutines.flow.Flow

@Dao
interface CardDao {
    @Query("SELECT * FROM news_card_drafts ORDER BY updatedAt DESC")
    fun getAllDrafts(): Flow<List<NewsCard>>

    @Query("SELECT * FROM news_card_drafts WHERE id = :id LIMIT 1")
    suspend fun getDraftById(id: Long): NewsCard?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDraft(newsCard: NewsCard): Long

    @Query("DELETE FROM news_card_drafts WHERE id = :id")
    suspend fun deleteDraftById(id: Long)

    @Query("DELETE FROM news_card_drafts")
    suspend fun deleteAllDrafts()
}
