package com.sleepearly.app.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sleepearly.app.data.AppStore
import com.sleepearly.app.data.SleepRules
import com.sleepearly.app.ui.SleepColors
import com.sleepearly.app.ui.hhmm
import com.sleepearly.app.ui.shortLabel
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@Composable
fun TodayScreen(
    store: AppStore,
    refresh: Int,
    onTakePhoto: () -> Unit,
    onCheckUpdate: () -> Unit,
    updateBusy: Boolean
) {
    var localTick by remember { mutableIntStateOf(0) }
    val tick = refresh + localTick
    val settings = remember(tick) { store.loadSettings() }
    val now = LocalDateTime.now()
    val today = LocalDate.now()
    val nightDate = SleepRules.nightDateFor(now)
    val night = remember(tick) { store.night(nightDate) }
    val lastNight = remember(tick) { store.night(today.minusDays(1)) }
    var editSleep by remember { mutableStateOf(false) }
    var editWake by remember { mutableStateOf(false) }
    val photoFile = store.photoFile(today)
    val hasPhoto = store.hasPhoto(today)
    val wakeShown = lastNight.wakeAt ?: night.wakeAt

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SleepColors.PageBg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("今日", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = SleepColors.TextPrimary)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onCheckUpdate, enabled = !updateBusy) {
                Text(if (updateBusy) "更新中" else "更新", color = SleepColors.Accent)
            }
        }
        Text(
            "${today.monthValue}月${today.dayOfMonth}日",
            color = SleepColors.TextSecondary,
            fontSize = 13.sp
        )
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            StreakCard("按时入睡", store.sleepStreak(now, settings), Modifier.weight(1f))
            StreakCard("按时拍照", store.photoStreak(today), Modifier.weight(1f))
        }

        Spacer(Modifier.height(12.dp))
        CardBlock {
            Text("目标作息", fontWeight = FontWeight.SemiBold, color = SleepColors.TextPrimary)
            Spacer(Modifier.height(6.dp))
            Text(
                "就寝 ${settings.bedtime.hhmm()}    起床 ${settings.wakeTime.hhmm()}",
                color = SleepColors.TextSecondary,
                fontSize = 14.sp
            )
            val remindAt = SleepRules.reminderTime(settings.bedtime, settings.bedtimeEarlyMinutes)
            val remindText = if (settings.bedtimeReminderEnabled) {
                "就寝提醒 ${remindAt.hhmm()}" +
                    if (settings.bedtimeEarlyMinutes > 0) "（提前 ${settings.bedtimeEarlyMinutes} 分钟）" else ""
            } else {
                "就寝提醒已关闭"
            }
            Text(remindText, color = SleepColors.TextMuted, fontSize = 12.sp)
        }

        Spacer(Modifier.height(12.dp))
        CardBlock {
            Text("入睡与起床", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text(
                "这一晚（${nightDate.monthValue}月${nightDate.dayOfMonth}日）入睡：" +
                    (night.sleepAt?.shortLabel() ?: "尚未确认"),
                fontSize = 14.sp,
                color = SleepColors.TextSecondary
            )
            night.sleepAt?.let {
                val onTime = SleepRules.sleptOnTime(it, settings)
                Text(
                    if (onTime) "按时入睡" else "晚于目标就寝",
                    color = if (onTime) SleepColors.Good else SleepColors.Late,
                    fontSize = 13.sp
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "起床：" + (wakeShown?.shortLabel() ?: "尚未确认"),
                fontSize = 14.sp,
                color = SleepColors.TextSecondary
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        store.confirmSleep(LocalDateTime.now())
                        localTick++
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SleepColors.Accent)
                ) { Text("确认已入睡") }
                OutlinedButton(onClick = {
                    store.confirmWake(LocalDateTime.now())
                    localTick++
                }) { Text("确认已起床") }
            }
            Row {
                TextButton(onClick = { editSleep = true }) { Text("改入睡时间", color = SleepColors.Accent) }
                TextButton(onClick = { editWake = true }) { Text("改起床时间", color = SleepColors.Accent) }
            }
        }

        Spacer(Modifier.height(12.dp))
        CardBlock {
            Text("今日自拍", fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            if (hasPhoto) {
                val bmp = remember(tick, photoFile.lastModified()) {
                    BitmapFactory.decodeFile(photoFile.absolutePath)
                }
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "今日自拍",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp)
                            .clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text("照片只留在应用内，不会写入系统相册", color = SleepColors.TextMuted, fontSize = 12.sp)
            } else {
                Text("今天还没有自拍", color = SleepColors.TextSecondary, fontSize = 14.sp)
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = onTakePhoto,
                colors = ButtonDefaults.buttonColors(containerColor = SleepColors.Accent)
            ) { Text(if (hasPhoto) "重拍今日自拍" else "拍今日自拍") }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (editSleep) {
        TimeEditDialog(
            title = "入睡时间",
            initial = night.sleepAt?.toLocalTime() ?: LocalTime.now(),
            onDismiss = { editSleep = false },
            onConfirm = { time ->
                val at = if (time.hour < 12) nightDate.plusDays(1).atTime(time) else nightDate.atTime(time)
                store.confirmSleep(at)
                editSleep = false
                localTick++
            }
        )
    }
    if (editWake) {
        TimeEditDialog(
            title = "起床时间",
            initial = wakeShown?.toLocalTime() ?: settings.wakeTime,
            onDismiss = { editWake = false },
            onConfirm = { time ->
                store.confirmWake(today.atTime(time))
                editWake = false
                localTick++
            }
        )
    }
}

@Composable
private fun StreakCard(label: String, days: Int, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(SleepColors.CardBg)
            .padding(12.dp)
    ) {
        Text(label, color = SleepColors.TextMuted, fontSize = 12.sp)
        Text("$days 天", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = SleepColors.TextPrimary)
    }
}

@Composable
fun CardBlock(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(SleepColors.CardBg)
            .padding(14.dp)
    ) { content() }
}
