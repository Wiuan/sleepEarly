package com.sleepearly.app.data

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class AppStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("sleepearly", Context.MODE_PRIVATE)
    private val dataFile = File(appContext.filesDir, "records.json")
    val photoDir: File = File(appContext.filesDir, "photos").also { it.mkdirs() }

    private val dateFmt = DateTimeFormatter.ISO_LOCAL_DATE
    private val dateTimeFmt = DateTimeFormatter.ISO_LOCAL_DATE_TIME

    @Synchronized
    fun loadSettings(): AppSettings = AppSettings(
        bedtimeHour = prefs.getInt("bedtimeHour", 23),
        bedtimeMinute = prefs.getInt("bedtimeMinute", 0),
        wakeHour = prefs.getInt("wakeHour", 7),
        wakeMinute = prefs.getInt("wakeMinute", 0),
        bedtimeReminderEnabled = prefs.getBoolean("bedtimeReminderEnabled", true),
        bedtimeRing = prefs.getBoolean("bedtimeRing", true),
        bedtimeVibrate = prefs.getBoolean("bedtimeVibrate", true),
        bedtimeEarlyMinutes = prefs.getInt("bedtimeEarlyMinutes", 15),
        photoReminderEnabled = prefs.getBoolean("photoReminderEnabled", true),
        photoReminderHour = prefs.getInt("photoReminderHour", 7),
        photoReminderMinute = prefs.getInt("photoReminderMinute", 30),
        photoRing = prefs.getBoolean("photoRing", true),
        photoVibrate = prefs.getBoolean("photoVibrate", true)
    )

    @Synchronized
    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putInt("bedtimeHour", settings.bedtimeHour)
            .putInt("bedtimeMinute", settings.bedtimeMinute)
            .putInt("wakeHour", settings.wakeHour)
            .putInt("wakeMinute", settings.wakeMinute)
            .putBoolean("bedtimeReminderEnabled", settings.bedtimeReminderEnabled)
            .putBoolean("bedtimeRing", settings.bedtimeRing)
            .putBoolean("bedtimeVibrate", settings.bedtimeVibrate)
            .putInt("bedtimeEarlyMinutes", settings.bedtimeEarlyMinutes)
            .putBoolean("photoReminderEnabled", settings.photoReminderEnabled)
            .putInt("photoReminderHour", settings.photoReminderHour)
            .putInt("photoReminderMinute", settings.photoReminderMinute)
            .putBoolean("photoRing", settings.photoRing)
            .putBoolean("photoVibrate", settings.photoVibrate)
            .apply()
    }

    @Synchronized
    fun night(date: LocalDate): NightRecord {
        val nights = readRoot().optJSONObject("nights") ?: JSONObject()
        val o = nights.optJSONObject(date.format(dateFmt)) ?: return NightRecord(date)
        return NightRecord(
            nightDate = date,
            sleepAt = parseDateTime(o.optString("sleepAt")),
            wakeAt = parseDateTime(o.optString("wakeAt"))
        )
    }

    @Synchronized
    fun confirmSleep(at: LocalDateTime) {
        val date = SleepRules.nightDateFor(at)
        writeNight(night(date).copy(sleepAt = at))
    }

    @Synchronized
    fun confirmWake(at: LocalDateTime) {
        val nightDate = if (at.hour < 15) at.toLocalDate().minusDays(1) else at.toLocalDate()
        writeNight(night(nightDate).copy(wakeAt = at))
    }

    @Synchronized
    fun photoFile(date: LocalDate): File = File(photoDir, "${date.format(dateFmt)}.jpg")

    @Synchronized
    fun hasPhoto(date: LocalDate): Boolean {
        val file = photoFile(date)
        return file.isFile && file.length() > 0
    }

    @Synchronized
    fun photoTakenAt(date: LocalDate): LocalDateTime? {
        val photos = readRoot().optJSONObject("photos") ?: return null
        return parseDateTime(photos.optString(date.format(dateFmt)))
    }

    @Synchronized
    fun photoDates(): List<LocalDate> {
        val photos = readRoot().optJSONObject("photos") ?: return emptyList()
        val out = mutableListOf<LocalDate>()
        val keys = photos.keys()
        while (keys.hasNext()) {
            val date = LocalDate.parse(keys.next(), dateFmt)
            if (hasPhoto(date)) out += date
        }
        return out.sorted()
    }

    @Synchronized
    fun previousPhotoDate(before: LocalDate): LocalDate? =
        photoDates().lastOrNull { it.isBefore(before) }

    @Synchronized
    fun savePhoto(date: LocalDate, bytes: ByteArray, takenAt: LocalDateTime) {
        photoDir.mkdirs()
        photoFile(date).writeBytes(bytes)
        val root = readRoot()
        val photos = root.optJSONObject("photos") ?: JSONObject()
        photos.put(date.format(dateFmt), takenAt.format(dateTimeFmt))
        root.put("photos", photos)
        writeRoot(root)
    }

    fun dayStatus(date: LocalDate, settings: AppSettings): DayStatus {
        val record = night(date)
        return DayStatus(
            date = date,
            sleptOnTime = record.sleepAt?.let { SleepRules.sleptOnTime(it, settings) },
            hasPhoto = hasPhoto(date),
            sleepAt = record.sleepAt,
            wakeAt = record.wakeAt,
            photoTakenAt = photoTakenAt(date)
        )
    }

    /**
     * 按时入睡连续天数。当前这一晚尚未过中午结算、且还没记录时，先不打断，从上一晚往前数。
     */
    fun sleepStreak(now: LocalDateTime, settings: AppSettings): Int {
        var nightDate = SleepRules.nightDateFor(now)
        val current = night(nightDate)
        if (current.sleepAt == null) {
            val close = nightDate.plusDays(1).atTime(12, 0)
            if (now.isBefore(close)) nightDate = nightDate.minusDays(1) else return 0
        }
        var streak = 0
        while (true) {
            val sleepAt = night(nightDate).sleepAt ?: break
            if (!SleepRules.sleptOnTime(sleepAt, settings)) break
            streak++
            nightDate = nightDate.minusDays(1)
        }
        return streak
    }

    /** 当天留下照片即算按时拍照。今天还没拍时，从昨天往前数。 */
    fun photoStreak(today: LocalDate): Int {
        var cursor = if (hasPhoto(today)) today else today.minusDays(1)
        var streak = 0
        while (hasPhoto(cursor)) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    private fun writeNight(record: NightRecord) {
        val root = readRoot()
        val nights = root.optJSONObject("nights") ?: JSONObject()
        val o = JSONObject()
        record.sleepAt?.let { o.put("sleepAt", it.format(dateTimeFmt)) }
        record.wakeAt?.let { o.put("wakeAt", it.format(dateTimeFmt)) }
        nights.put(record.nightDate.format(dateFmt), o)
        root.put("nights", nights)
        writeRoot(root)
    }

    private fun parseDateTime(raw: String?): LocalDateTime? =
        raw?.takeIf { it.isNotBlank() }?.let { LocalDateTime.parse(it, dateTimeFmt) }

    private fun readRoot(): JSONObject {
        if (!dataFile.isFile) return JSONObject()
        return runCatching { JSONObject(dataFile.readText()) }.getOrElse { JSONObject() }
    }

    private fun writeRoot(root: JSONObject) {
        dataFile.writeText(root.toString())
    }
}
