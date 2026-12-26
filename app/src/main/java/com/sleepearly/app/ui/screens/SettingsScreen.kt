package com.sleepearly.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sleepearly.app.data.AppSettings
import com.sleepearly.app.data.AppStore
import com.sleepearly.app.remind.ReminderScheduler
import com.sleepearly.app.ui.SleepColors
import com.sleepearly.app.ui.hhmm
import java.time.LocalTime

@Composable
fun SettingsScreen(
    store: AppStore,
    refresh: Int,
    onSaved: () -> Unit,
    onCheckUpdate: () -> Unit,
    updateBusy: Boolean,
    versionLabel: String
) {
    val context = LocalContext.current
    var settings by remember(refresh) { mutableStateOf(store.loadSettings()) }
    var picking by remember { mutableStateOf<String?>(null) }
    var early by remember(refresh) { mutableIntStateOf(settings.bedtimeEarlyMinutes) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SleepColors.PageBg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("设置", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = SleepColors.TextPrimary)
        Spacer(Modifier.height(12.dp))
        CardBlock {
            Text("目标作息", fontWeight = FontWeight.SemiBold)
            TimeRow("目标就寝", settings.bedtime.hhmm()) { picking = "bed" }
            TimeRow("目标起床", settings.wakeTime.hhmm()) { picking = "wake" }
        }
        Spacer(Modifier.height(12.dp))
        CardBlock {
            Text("就寝提醒", fontWeight = FontWeight.SemiBold)
            SwitchRow("开启就寝提醒", settings.bedtimeReminderEnabled) {
                settings = settings.copy(bedtimeReminderEnabled = it)
            }
            SwitchRow("铃声", settings.bedtimeRing) { settings = settings.copy(bedtimeRing = it) }
            SwitchRow("振动", settings.bedtimeVibrate) { settings = settings.copy(bedtimeVibrate = it) }
            Text("提前 ${early} 分钟", color = SleepColors.TextSecondary, fontSize = 13.sp)
            Slider(
                value = early.toFloat(),
                onValueChange = { early = it.toInt() },
                valueRange = 0f..120f,
                steps = 23
            )
        }
        Spacer(Modifier.height(12.dp))
        CardBlock {
            Text("拍照提醒", fontWeight = FontWeight.SemiBold)
            Text("起床后单独提醒拍今日自拍", color = SleepColors.TextMuted, fontSize = 12.sp)
            SwitchRow("开启拍照提醒", settings.photoReminderEnabled) {
                settings = settings.copy(photoReminderEnabled = it)
            }
            TimeRow("拍照提醒时间", settings.photoReminderTime.hhmm()) { picking = "photo" }
            SwitchRow("铃声", settings.photoRing) { settings = settings.copy(photoRing = it) }
            SwitchRow("振动", settings.photoVibrate) { settings = settings.copy(photoVibrate = it) }
        }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                val saved = settings.copy(bedtimeEarlyMinutes = early)
                store.saveSettings(saved)
                ReminderScheduler.rescheduleAll(context)
                settings = saved
                onSaved()
            },
            colors = ButtonDefaults.buttonColors(containerColor = SleepColors.Accent),
            modifier = Modifier.fillMaxWidth()
        ) { Text("保存设置") }
        Spacer(Modifier.height(16.dp))
        CardBlock {
            Text("应用", fontWeight = FontWeight.SemiBold)
            Text(versionLabel, color = SleepColors.TextSecondary, fontSize = 13.sp)
            TextButton(onClick = onCheckUpdate, enabled = !updateBusy) {
                Text(if (updateBusy) "更新中" else "更新", color = SleepColors.Accent)
            }
            Text("照片保存在应用内部，不会进入系统相册。", color = SleepColors.TextMuted, fontSize = 12.sp)
        }
        Spacer(Modifier.height(24.dp))
    }

    picking?.let { which ->
        val initial = when (which) {
            "bed" -> settings.bedtime
            "wake" -> settings.wakeTime
            else -> settings.photoReminderTime
        }
        TimeEditDialog(
            title = when (which) {
                "bed" -> "目标就寝"
                "wake" -> "目标起床"
                else -> "拍照提醒"
            },
            initial = initial,
            onDismiss = { picking = null },
            onConfirm = { time: LocalTime ->
                settings = when (which) {
                    "bed" -> settings.copy(bedtimeHour = time.hour, bedtimeMinute = time.minute)
                    "wake" -> settings.copy(wakeHour = time.hour, wakeMinute = time.minute)
                    else -> settings.copy(photoReminderHour = time.hour, photoReminderMinute = time.minute)
                }
                picking = null
            }
        )
    }
}

@Composable
private fun TimeRow(label: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f), color = SleepColors.TextSecondary, fontSize = 14.sp)
        TextButton(onClick = onClick) { Text(value, color = SleepColors.Accent) }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f), fontSize = 14.sp, color = SleepColors.TextPrimary)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
