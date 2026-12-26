package com.sleepearly.app.data

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

object SleepRules {
    /** 中午 12 点前确认的入睡，算作前一晚。 */
    fun nightDateFor(moment: LocalDateTime): LocalDate =
        if (moment.hour < 12) moment.toLocalDate().minusDays(1) else moment.toLocalDate()

    fun bedtimeDeadline(nightDate: LocalDate, bedtime: LocalTime): LocalDateTime {
        return if (bedtime.hour < 12) {
            nightDate.plusDays(1).atTime(bedtime)
        } else {
            nightDate.atTime(bedtime)
        }
    }

    fun sleptOnTime(sleepAt: LocalDateTime, settings: AppSettings): Boolean {
        val night = nightDateFor(sleepAt)
        val deadline = bedtimeDeadline(night, settings.bedtime)
        return !sleepAt.isAfter(deadline)
    }

    fun reminderTime(bedtime: LocalTime, earlyMinutes: Int): LocalTime {
        val early = earlyMinutes.coerceIn(0, 180)
        return bedtime.minusMinutes(early.toLong())
    }
}
