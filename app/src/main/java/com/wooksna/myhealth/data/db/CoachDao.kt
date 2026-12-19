package com.wooksna.myhealth.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CoachDao {
    @Query("SELECT * FROM activity WHERE archived = 0 ORDER BY id")
    fun observeActivities(): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activity WHERE id = :id")
    suspend fun activity(id: Long): ActivityEntity?

    @Query("SELECT COUNT(*) FROM activity")
    suspend fun activityCount(): Int

    @Insert
    suspend fun insertActivity(a: ActivityEntity): Long

    @Update
    suspend fun updateActivity(a: ActivityEntity)

    @Query("SELECT * FROM schedule ORDER BY minuteOfDay")
    fun observeSchedules(): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM schedule")
    suspend fun allSchedules(): List<ScheduleEntity>

    @Query("SELECT * FROM schedule WHERE id = :id")
    suspend fun schedule(id: Long): ScheduleEntity?

    @Insert
    suspend fun insertSchedule(s: ScheduleEntity): Long

    @Update
    suspend fun updateSchedule(s: ScheduleEntity)

    @Delete
    suspend fun deleteSchedule(s: ScheduleEntity)

    @Query("DELETE FROM schedule WHERE activityId = :activityId")
    suspend fun deleteSchedulesOf(activityId: Long)

    @Query("DELETE FROM schedule WHERE date IS NOT NULL AND date < :today")
    suspend fun deletePastOneOffs(today: String)

    @Query("SELECT * FROM workout_log WHERE date BETWEEN :from AND :to ORDER BY startedAt DESC")
    fun observeLogs(from: String, to: String): Flow<List<WorkoutLogEntity>>

    @Query("SELECT * FROM workout_log ORDER BY startedAt DESC LIMIT :limit")
    fun observeRecentLogs(limit: Int): Flow<List<WorkoutLogEntity>>

    @Insert
    suspend fun insertLog(l: WorkoutLogEntity): Long

    @Query("UPDATE workout_log SET effort = :effort WHERE id = :id")
    suspend fun setEffort(id: Long, effort: String)

    @Query("DELETE FROM workout_log WHERE id = :id")
    suspend fun deleteLog(id: Long)
}
