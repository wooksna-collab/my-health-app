package com.wooksna.myhealth

import android.app.Application
import com.wooksna.myhealth.data.HealthRepository
import com.wooksna.myhealth.data.db.AppDatabase
import com.wooksna.myhealth.data.health.HealthConnectManager

/** 간단한 수동 의존성 보관소. 앱이 커지면 Hilt 등으로 바꿀 수 있다. */
class MyHealthApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.create(this) }
    val healthConnect: HealthConnectManager by lazy { HealthConnectManager(this) }
    val repository: HealthRepository by lazy {
        HealthRepository(healthConnect, database.dailySummaryDao())
    }
}
