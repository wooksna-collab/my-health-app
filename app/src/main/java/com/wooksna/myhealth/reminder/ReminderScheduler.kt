package com.wooksna.myhealth.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.content.edit
import com.wooksna.myhealth.MyHealthApp
import com.wooksna.myhealth.coach.PlanLogic
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** 운동 일정마다 다음 시각에 알람 하나씩. 알람이 울리면 알림을 띄우고 다음 주로 다시 건다. */
object ReminderScheduler {
    const val CHANNEL_ID = "workout_reminder"
    const val EXTRA_SCHEDULE_ID = "schedule_id"
    private const val PREFS = "reminder_ids"

    fun ensureChannel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "운동 알림", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "정해 둔 시각에 운동하라고 알려 줍니다."
            }
        )
    }

    private fun pending(context: Context, scheduleId: Long): PendingIntent =
        PendingIntent.getBroadcast(
            context, scheduleId.toInt(),
            Intent(context, ReminderReceiver::class.java).putExtra(EXTRA_SCHEDULE_ID, scheduleId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    suspend fun rescheduleAll(context: Context) {
        val app = context.applicationContext as MyHealthApp
        val dao = app.database.coachDao()
        dao.deletePastOneOffs(LocalDate.now().minusDays(1).toString())
        val am = context.getSystemService(AlarmManager::class.java)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        prefs.getStringSet("ids", emptySet()).orEmpty().forEach { id ->
            id.toLongOrNull()?.let { am.cancel(pending(context, it)) }
        }
        val now = LocalDateTime.now()
        val zone = ZoneId.systemDefault()
        val scheduled = mutableSetOf<String>()
        for (s in dao.allSchedules()) {
            if (!s.reminder) continue
            val activity = dao.activity(s.activityId) ?: continue
            if (activity.archived) continue
            val at = PlanLogic.nextOccurrence(s, now) ?: continue
            val millis = at.atZone(zone).toInstant().toEpochMilli()
            val pi = pending(context, s.id)
            val exact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
            if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
            scheduled += s.id.toString()
        }
        prefs.edit { putStringSet("ids", scheduled) }
    }
}
