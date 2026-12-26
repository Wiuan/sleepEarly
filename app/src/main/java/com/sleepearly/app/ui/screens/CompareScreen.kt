package com.sleepearly.app.ui.screens

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sleepearly.app.data.AppStore
import com.sleepearly.app.ui.SleepColors
import java.time.LocalDate
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.Alignment

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompareScreen(store: AppStore, refresh: Int) {
    val dates = remember(refresh) { store.photoDates() }
    var left by remember(dates) { mutableStateOf(dates.getOrNull(dates.size - 2) ?: dates.firstOrNull()) }
    var right by remember(dates) { mutableStateOf(dates.lastOrNull()) }
    var slider by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SleepColors.PageBg)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("对比", fontSize = 22.sp, fontWeight = FontWeight.SemiBold, color = SleepColors.TextPrimary)
        Spacer(Modifier.height(8.dp))
        if (dates.size < 2) {
            Text("至少拍两天自拍后，才能对比。", color = SleepColors.TextSecondary, fontSize = 14.sp)
            return
        }
        DateMenu("左边", dates, left) { left = it }
        Spacer(Modifier.height(8.dp))
        DateMenu("右边", dates, right) { right = it }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = !slider, onClick = { slider = false }, label = { Text("并排") })
            FilterChip(selected = slider, onClick = { slider = true }, label = { Text("滑动") })
        }
        Spacer(Modifier.height(12.dp))
        val leftPath = left?.let { store.photoFile(it).absolutePath }
        val rightPath = right?.let { store.photoFile(it).absolutePath }
        if (leftPath != null && rightPath != null) {
            if (slider) {
                SliderCompare(leftPath, rightPath, left!!, right!!)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    PhotoPane(leftPath, labelOf(left!!), Modifier.weight(1f))
                    PhotoPane(rightPath, labelOf(right!!), Modifier.weight(1f))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateMenu(label: String, dates: List<LocalDate>, selected: LocalDate?, onSelect: (LocalDate) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = open, onExpandedChange = { open = it }) {
        OutlinedTextField(
            value = selected?.let { labelOf(it) } ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(open) },
            modifier = Modifier
                .menuAnchor()
                .fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            dates.asReversed().forEach { date ->
                DropdownMenuItem(
                    text = { Text(labelOf(date)) },
                    onClick = {
                        onSelect(date)
                        open = false
                    }
                )
            }
        }
    }
}

@Composable
private fun PhotoPane(path: String, label: String, modifier: Modifier) {
    Column(modifier) {
        Text(label, fontSize = 12.sp, color = SleepColors.TextSecondary)
        Spacer(Modifier.height(4.dp))
        val bmp = remember(path) { BitmapFactory.decodeFile(path) }
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = label,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .clip(RoundedCornerShape(8.dp)),
                contentScale = ContentScale.Crop
            )
        }
    }
}

@Composable
private fun SliderCompare(leftPath: String, rightPath: String, left: LocalDate, right: LocalDate) {
    val leftBmp = remember(leftPath) { BitmapFactory.decodeFile(leftPath) }
    val rightBmp = remember(rightPath) { BitmapFactory.decodeFile(rightPath) }
    var fraction by remember { mutableFloatStateOf(0.5f) }
    var widthPx by remember { mutableFloatStateOf(1f) }
    Column {
        Text("${labelOf(left)}  ←  拖动分割  →  ${labelOf(right)}", fontSize = 12.sp, color = SleepColors.TextSecondary)
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
                .clip(RoundedCornerShape(8.dp))
                .clipToBounds()
                .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        fraction = (change.position.x / widthPx).coerceIn(0.02f, 0.98f)
                    }
                }
        ) {
            if (rightBmp != null) {
                Image(
                    bitmap = rightBmp.asImageBitmap(),
                    contentDescription = labelOf(right),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            if (leftBmp != null) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fraction)
                        .clipToBounds()
                ) {
                    Image(
                        bitmap = leftBmp.asImageBitmap(),
                        contentDescription = labelOf(left),
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(with(androidx.compose.ui.platform.LocalDensity.current) { widthPx.toDp() }),
                        contentScale = ContentScale.Crop
                    )
                }
            }
            Box(
                Modifier
                    .fillMaxHeight()
                    .width(2.dp)
                    .offset { IntOffset((widthPx * fraction).toInt(), 0) }
                    .background(SleepColors.CardBg)
                    .align(Alignment.CenterStart)
            )
        }
    }
}

private fun labelOf(date: LocalDate): String = "${date.year}-${date.monthValue}-${date.dayOfMonth}"
