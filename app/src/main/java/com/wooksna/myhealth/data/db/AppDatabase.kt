package com.wooksna.myhealth.data.db

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * 앱의 모든 기록을 담는 로컬 DB. 서버로 보내지 않는다.
 * 다음 단계에서 운동 계획, 약·영양제, 검사 결과 테이블을 추가한다
 * (테이블을 바꿀 때마다 version을 올리고 Migration을 작성할 것).
 */
@Database(
    entities = [
        DailySummaryEntity::class,
        ActivityEntity::class,
        ScheduleEntity::class,
        WorkoutLogEntity::class,
    ],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dailySummaryDao(): DailySummaryDao
    abstract fun coachDao(): CoachDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "my_health.db").build()
    }
}
