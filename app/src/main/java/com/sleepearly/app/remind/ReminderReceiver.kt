package com.sleepearly.app.remind

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.sleepearly.app.MainActivity
import com.sleepearly.app.R
import com.sleepearly.app.SleepEarlyApp
import com.sleepearly.app.data.SleepRules
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val app = context.applicationContext as SleepEarlyApp
        val settings = app.store.loadSettings()
        ReminderScheduler.ensureChannels(context)
        when (intent?.action) {
            ReminderScheduler.ACTION_BEDTIME -> {
                if (settings.bedtimeReminderEnabled) {
                    val night = SleepRules.nightDateFor(LocalDateTime.now())
                    val already = app.store.night(night).sleepAt != null
                    if (!already) {
                        val early = settings.bedtimeEarlyMinutes
                        val bedtime = settings.bedtime.format(DateTimeFormatter.ofPattern("HH:mm"))
                        val text = if (early > 0) {
                            "距离目标就寝 $bedtime 还有 $early 分钟"
                        } else {
                            "到了目标就寝时间 $bedtime"
                        }
                        notify(
                            context,
                            id = 21,
                            channel = ReminderScheduler.bedtimeChannel(settings),
                            title = "该准备睡觉了",
                            text = text,
                            ring = settings.bedtimeRing,
                            vibrate = settings.bedtimeVibrate
                        )
                    }
                }
            }
            ReminderScheduler.ACTION_PHOTO -> {
                if (settings.photoReminderEnabled) {
                    val today = java.time.LocalDate.now()
                    if (!app.store.hasPhoto(today)) {
                        notify(
                            context,
                            id = 22,
                            channel = ReminderScheduler.photoChannel(settings),
                            title = "该拍今日自拍了",
                            text = "起床后拍一张正面照，方便以后对照。",
                            ring = settings.photoRing,
                            vibrate = settings.photoVibrate
                        )
                    }
                }
            }
        }
        ReminderScheduler.rescheduleAll(context)
    }

    private fun notify(
        context: Context,
        id: Int,
        channel: String,
        title: String,
        text: String,
        ring: Boolean,
        vibrate: Boolean
    ) {
        val open = PendingIntent.getActivity(
            context,
            id,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_launcher)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.O) {
            var defaults = 0
            if (ring) defaults = defaults or NotificationCompat.DEFAULT_SOUND
            if (vibrate) defaults = defaults or NotificationCompat.DEFAULT_VIBRATE
            builder.setDefaults(defaults)
        }
        context.getSystemService(NotificationManager::class.java).notify(id, builder.build())
    }
}
