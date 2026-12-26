package com.sleepearly.app.ui

import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val hm = DateTimeFormatter.ofPattern("HH:mm")
private val mdHm = DateTimeFormatter.ofPattern("M月d日 HH:mm")

fun LocalTime.hhmm(): String = format(hm)

fun LocalDateTime.shortLabel(): String = format(mdHm)
