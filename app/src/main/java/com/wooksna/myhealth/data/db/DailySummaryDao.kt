package com.wooksna.myhealth.data.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface DailySummaryDao {
    @Query("SELECT * FROM daily_summary WHERE date = :date")
    fun observe(date: String): Flow<DailySummaryEntity?>

    @Query("SELECT * FROM daily_summary ORDER BY date DESC LIMIT :limit")
    suspend fun recent(limit: Int): List<DailySummaryEntity>

    @Upsert
    suspend fun upsert(summary: DailySummaryEntity)
}
