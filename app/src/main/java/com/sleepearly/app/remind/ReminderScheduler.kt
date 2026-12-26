package com.sleepearly.app.remind

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import com.sleepearly.app.SleepEarlyApp
import com.sleepearly.app.data.AppSettings
import com.sleepearly.app.data.SleepRules
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object ReminderScheduler {
    const val ACTION_BEDTIME = "com.sleepearly.app.BEDTIME"
    const val ACTION_PHOTO = "com.sleepearly.app.PHOTO"
    const val CHANNEL_BED_RING_VIB = "bedtime_ring_vib"
    const val CHANNEL_BED_RING = "bedtime_ring"
    const val CHANNEL_BED_VIB = "bedtime_vib"
    const val CHANNEL_BED_SILENT = "bedtime_silent"
    const val CHANNEL_PHOTO_RING_VIB = "photo_ring_vib"
    const val CHANNEL_PHOTO_RING = "photo_ring"
    const val CHANNEL_PHOTO_VIB = "photo_vib"
    const val CHANNEL_PHOTO_SILENT = "photo_silent"

    private const val REQ_BEDTIME = 1001
    private const val REQ_PHOTO = 1002

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java)
        val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        fun channel(id: String, name: String, ring: Boolean, vibrate: Boolean) {
            val ch = NotificationChannel(id, name, NotificationManager.IMPORTANCE_HIGH).apply {
                description = name
                enableVibration(vibrate)
                vibrationPattern = if (vibrate) longArrayOf(0, 400, 200, 400) else longArrayOf(0)
                if (ring) setSound(sound, attrs) else setSound(null, null)
            }
            nm.createNotificationChannel(ch)
        }
        channel(CHANNEL_BED_RING_VIB, "就寝提醒（铃声和振动）", true, true)
        channel(CHANNEL_BED_RING, "就寝提醒（铃声）", true, false)
        channel(CHANNEL_BED_VIB, "就寝提醒（振动）", false, true)
        channel(CHANNEL_BED_SILENT, "就寝提醒（静音）", false, false)
        channel(CHANNEL_PHOTO_RING_VIB, "拍照提醒（铃声和振动）", true, true)
        channel(CHANNEL_PHOTO_RING, "拍照提醒（铃声）", true, false)
        channel(CHANNEL_PHOTO_VIB, "拍照提醒（振动）", false, true)
        channel(CHANNEL_PHOTO_SILENT, "拍照提醒（静音）", false, false)
    }

    fun bedtimeChannel(settings: AppSettings): String = when {
        settings.bedtimeRing && settings.bedtimeVibrate -> CHANNEL_BED_RING_VIB
        settings.bedtimeRing -> CHANNEL_BED_RING
        settings.bedtimeVibrate -> CHANNEL_BED_VIB
        else -> CHANNEL_BED_SILENT
    }

    fun photoChannel(settings: AppSettings): String = when {
        settings.photoRing && settings.photoVibrate -> CHANNEL_PHOTO_RING_VIB
        settings.photoRing -> CHANNEL_PHOTO_RING
        settings.photoVibrate -> CHANNEL_PHOTO_VIB
        else -> CHANNEL_PHOTO_SILENT
    }

    fun rescheduleAll(context: Context) {
        val store = (context.applicationContext as SleepEarlyApp).store
        val settings = store.loadSettings()
        ensureChannels(context)
        if (settings.bedtimeReminderEnabled) {
            scheduleNext(context, ACTION_BEDTIME, REQ_BEDTIME, nextBedtimeTrigger(settings))
        } else {
            cancel(context, ACTION_BEDTIME, REQ_BEDTIME)
        }
        if (settings.photoReminderEnabled) {
            scheduleNext(context, ACTION_PHOTO, REQ_PHOTO, nextOccurrence(settings.photoReminderTime))
        } else {
            cancel(context, ACTION_PHOTO, REQ_PHOTO)
        }
    }

    fun nextBedtimeTrigger(settings: AppSettings, now: LocalDateTime = LocalDateTime.now()): LocalDateTime {
        val remind = SleepRules.reminderTime(settings.bedtime, settings.bedtimeEarlyMinutes)
        return nextOccurrence(remind, now)
    }

    fun nextOccurrence(time: LocalTime, now: LocalDateTime = LocalDateTime.now()): LocalDateTime {
        var candidate = now.toLocalDate().atTime(time)
        if (!candidate.isAfter(now)) candidate = candidate.plusDays(1)
        return candidate
    }

    private fun scheduleNext(context: Context, action: String, requestCode: Int, at: LocalDateTime) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val trigger = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val pi = pending(context, action, requestCode)
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pi)
        }
    }

    private fun cancel(context: Context, action: String, requestCode: Int) {
        context.getSystemService(AlarmManager::class.java).cancel(pending(context, action, requestCode))
    }

    private fun pending(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).setAction(action)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getBroadcast(context, requestCode, intent, flags)
    }
}
