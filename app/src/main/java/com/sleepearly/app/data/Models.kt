package com.sleepearly.app.data

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

data class AppSettings(
    val bedtimeHour: Int = 23,
    val bedtimeMinute: Int = 0,
    val wakeHour: Int = 7,
    val wakeMinute: Int = 0,
    val bedtimeReminderEnabled: Boolean = true,
    val bedtimeRing: Boolean = true,
    val bedtimeVibrate: Boolean = true,
    val bedtimeEarlyMinutes: Int = 15,
    val photoReminderEnabled: Boolean = true,
    val photoReminderHour: Int = 7,
    val photoReminderMinute: Int = 30,
    val photoRing: Boolean = true,
    val photoVibrate: Boolean = true
) {
    val bedtime: LocalTime get() = LocalTime.of(bedtimeHour, bedtimeMinute)
    val wakeTime: LocalTime get() = LocalTime.of(wakeHour, wakeMinute)
    val photoReminderTime: LocalTime get() = LocalTime.of(photoReminderHour, photoReminderMinute)
}

data class NightRecord(
    val nightDate: LocalDate,
    val sleepAt: LocalDateTime? = null,
    val wakeAt: LocalDateTime? = null
)

data class PhotoRecord(
    val date: LocalDate,
    val takenAt: LocalDateTime
)

data class DayStatus(
    val date: LocalDate,
    val sleptOnTime: Boolean?,
    val hasPhoto: Boolean,
    val sleepAt: LocalDateTime?,
    val wakeAt: LocalDateTime?,
    val photoTakenAt: LocalDateTime?
)
