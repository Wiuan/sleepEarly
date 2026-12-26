package com.sleepearly.app.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sleepearly.app.data.AppStore
import com.sleepearly.app.data.DayStatus
import com.sleepearly.app.ui.SleepColors
import com.sleepearly.app.ui.shortLabel
import java.time.LocalDate
import java.time.YearMonth

@Composable
fun CalendarScreen(store: AppStore, refresh: Int) {
    val settings = remember(refresh) { store.loadSettings() }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var selected by remember { mutableStateOf(LocalDate.now()) }
    val status = remember(refresh, selected, settings) { store.dayStatus(selected, settings) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SleepColors.PageBg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("日历", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = SleepColors.TextPrimary)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = { month = month.minusMonths(1) }) { Text("上月", color = SleepColors.Accent) }
            Text(
                "${month.year}年${month.monthValue}月",
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Medium
            )
            TextButton(onClick = { month = month.plusMonths(1) }) { Text("下月", color = SleepColors.Accent) }
        }
        Row(Modifier.fillMaxWidth()) {
            listOf("一", "二", "三", "四", "五", "六", "日").forEach {
                Text(it, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 12.sp, color = SleepColors.TextMuted)
            }
        }
        Spacer(Modifier.height(4.dp))
        val first = month.atDay(1)
        val lead = (first.dayOfWeek.value + 6) % 7
        val days = month.lengthOfMonth()
        val cells = lead + days
        val rows = (cells + 6) / 7
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth()) {
                for (c in 0 until 7) {
                    val index = r * 7 + c
                    val dayNum = index - lead + 1
                    if (dayNum in 1..days) {
                        val date = month.atDay(dayNum)
                        val day = store.dayStatus(date, settings)
                        DayCell(
                            date = date,
                            status = day,
                            selected = date == selected,
                            photoPath = if (day.hasPhoto) store.photoFile(date).absolutePath else null,
                            modifier = Modifier.weight(1f),
                            onClick = { selected = date }
                        )
                    } else {
                        Spacer(Modifier.weight(1f).aspectRatio(0.85f))
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Legend(SleepColors.Good, "按时入睡")
            Legend(SleepColors.Late, "晚睡")
            Legend(SleepColors.Accent, "已拍照")
        }
        Spacer(Modifier.height(12.dp))
        DayDetail(status, if (status.hasPhoto) store.photoFile(selected).absolutePath else null)
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    status: DayStatus,
    selected: Boolean,
    photoPath: String?,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .padding(2.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) Color(0xFFE7F2F6) else SleepColors.CardBg)
            .border(1.dp, if (selected) SleepColors.Accent else SleepColors.Divider, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
            .aspectRatio(0.85f),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("${date.dayOfMonth}", fontSize = 12.sp, color = SleepColors.TextPrimary)
        if (photoPath != null) {
            val bmp = remember(photoPath) { BitmapFactory.decodeFile(photoPath) }
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    contentScale = ContentScale.Crop
                )
            }
        } else {
            Spacer(Modifier.height(28.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Dot(
                when (status.sleptOnTime) {
                    true -> SleepColors.Good
                    false -> SleepColors.Late
                    null -> Color.Transparent
                }
            )
            Dot(if (status.hasPhoto) SleepColors.Accent else Color.Transparent)
        }
    }
}

@Composable
private fun Dot(color: Color) {
    Box(
        Modifier
            .size(6.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Dot(color)
        Text(label, fontSize = 11.sp, color = SleepColors.TextSecondary)
    }
}

@Composable
private fun DayDetail(status: DayStatus, photoPath: String?) {
    CardBlock {
        Text(
            "${status.date.monthValue}月${status.date.dayOfMonth}日",
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "入睡：" + (status.sleepAt?.shortLabel() ?: "无记录") +
                when (status.sleptOnTime) {
                    true -> " · 按时"
                    false -> " · 晚了"
                    null -> ""
                },
            fontSize = 13.sp,
            color = SleepColors.TextSecondary
        )
        Text(
            "起床：" + (status.wakeAt?.shortLabel() ?: "无记录"),
            fontSize = 13.sp,
            color = SleepColors.TextSecondary
        )
        Text(
            "拍照：" + (status.photoTakenAt?.shortLabel() ?: if (status.hasPhoto) "已拍" else "未拍"),
            fontSize = 13.sp,
            color = SleepColors.TextSecondary
        )
        if (photoPath != null) {
            Spacer(Modifier.height(8.dp))
            val bmp = remember(photoPath) { BitmapFactory.decodeFile(photoPath) }
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "当天自拍",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
            }
        }
    }
}
