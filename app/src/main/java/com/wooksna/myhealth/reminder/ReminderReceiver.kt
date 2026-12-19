package com.wooksna.myhealth.reminder

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.wooksna.myhealth.MainActivity
import com.wooksna.myhealth.MyHealthApp
import com.wooksna.myhealth.R
import com.wooksna.myhealth.coach.ActivityKind
import com.wooksna.myhealth.coach.fromName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** 운동 시각이 되면 알림을 띄운다 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val scheduleId = intent.getLongExtra(ReminderScheduler.EXTRA_SCHEDULE_ID, -1)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = (context.applicationContext as MyHealthApp).database.coachDao()
                val schedule = dao.schedule(scheduleId)
                val activity = schedule?.let { dao.activity(it.activityId) }
                if (activity != null && !activity.archived) notify(context, scheduleId, activity.name, ActivityKind.fromName(activity.kind), activity.minutes)
                ReminderScheduler.rescheduleAll(context)
            } finally {
                pending.finish()
            }
        }
    }

    private fun notify(context: Context, id: Long, name: String, kind: ActivityKind, minutes: Int) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        ReminderScheduler.ensureChannel(context)
        val open = PendingIntent.getActivity(
            context, id.toInt(),
            Intent(context, MainActivity::class.java)
                .putExtra(MainActivity.EXTRA_OPEN_TODAY, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val body = when (kind) {
            ActivityKind.HOME_WORKOUT -> "지금 ${minutes}분 운동할 시간이에요. 눌러서 따라 하기를 시작하세요."
            ActivityKind.WALK -> "${minutes}분 걸으러 나갈 시간이에요."
            else -> "${name} 갈 시간이에요. 가기 전 5분 몸풀기를 해 보세요."
        }
        val n = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_workout)
            .setContentTitle("${kind.emoji} $name 할 시간")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id.toInt(), n)
    }
}

/** 재부팅·시간 변경 후 알람 다시 걸기 */
class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { ReminderScheduler.rescheduleAll(context) } finally { pending.finish() }
        }
    }
}
