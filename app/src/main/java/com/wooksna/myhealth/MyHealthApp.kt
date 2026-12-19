package com.wooksna.myhealth

import android.app.Application
import com.wooksna.myhealth.coach.CoachRepository
import com.wooksna.myhealth.coach.CoachSettingsStore
import com.wooksna.myhealth.data.HealthRepository
import com.wooksna.myhealth.data.db.AppDatabase
import com.wooksna.myhealth.data.health.HealthConnectManager
import com.wooksna.myhealth.reminder.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** 간단한 수동 의존성 보관소. 앱이 커지면 Hilt 등으로 바꿀 수 있다. */
class MyHealthApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.create(this) }
    val healthConnect: HealthConnectManager by lazy { HealthConnectManager(this) }
    val repository: HealthRepository by lazy {
        HealthRepository(healthConnect, database.dailySummaryDao())
    }
    val coachSettings: CoachSettingsStore by lazy { CoachSettingsStore(this) }
    val coachRepository: CoachRepository by lazy {
        CoachRepository(this, database.coachDao(), healthConnect, coachSettings)
    }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        ReminderScheduler.ensureChannel(this)
        // 앱을 열 때마다 알람을 다시 맞춘다 (업데이트 설치 후에도 알람이 살아 있게)
        appScope.launch {
            coachRepository.seedIfNeeded()
            ReminderScheduler.rescheduleAll(this@MyHealthApp)
        }
    }
}
