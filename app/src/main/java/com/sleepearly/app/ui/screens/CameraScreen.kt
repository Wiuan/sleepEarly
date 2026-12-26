package com.sleepearly.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.sleepearly.app.camera.PhotoSaver
import com.sleepearly.app.data.AppStore
import com.sleepearly.app.ui.SleepColors
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.Executors

@Composable
fun CameraScreen(
    store: AppStore,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
    }
    LaunchedEffect(Unit) {
        if (!granted) launcher.launch(Manifest.permission.CAMERA)
    }

    val today = LocalDate.now()
    val previous = remember { store.previousPhotoDate(today) }
    val overlayBmp = remember(previous) {
        previous?.let { BitmapFactory.decodeFile(store.photoFile(it).absolutePath) }
    }
    var overlayAlpha by remember { mutableFloatStateOf(if (overlayBmp != null) 0.45f else 0f) }
    var capturing by remember { mutableStateOf(false) }
    val imageCapture = remember { ImageCapture.Builder().build() }
    val executor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) {
        onDispose { executor.shutdown() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (granted) {
                val previewView = remember {
                    PreviewView(context).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    }
                }
                val lifecycle = rememberUpdatedState(lifecycleOwner)
                DisposableEffect(previewView) {
                    val providerFuture = ProcessCameraProvider.getInstance(context)
                    val executorMain = ContextCompat.getMainExecutor(context)
                    val listener = Runnable {
                        val provider = providerFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }
                        runCatching {
                            provider.unbindAll()
                            provider.bindToLifecycle(
                                lifecycle.value,
                                CameraSelector.DEFAULT_FRONT_CAMERA,
                                preview,
                                imageCapture
                            )
                        }.onFailure {
                            Toast.makeText(context, "无法打开前置相机", Toast.LENGTH_SHORT).show()
                        }
                    }
                    providerFuture.addListener(listener, executorMain)
                    onDispose {
                        runCatching { providerFuture.get().unbindAll() }
                    }
                }
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { previewView }
                )
            } else {
                Text(
                    "需要相机权限才能拍今日自拍",
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            if (overlayBmp != null && overlayAlpha > 0.01f) {
                Image(
                    bitmap = overlayBmp.asImageBitmap(),
                    contentDescription = "上一张自拍",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alpha = overlayAlpha
                )
            }
        }
        Column(
            Modifier
                .fillMaxWidth()
                .background(Color(0xFF111111))
                .padding(12.dp)
        ) {
            Text(
                if (previous != null) "上一张（${previous.monthValue}月${previous.dayOfMonth}日）叠影" else "还没有上一张，先拍下今天",
                color = Color.White,
                fontSize = 13.sp
            )
            if (previous != null) {
                Slider(value = overlayAlpha, onValueChange = { overlayAlpha = it }, valueRange = 0f..0.85f)
            }
            Text("照片只保存在应用内", color = Color(0xFFBBBBBB), fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = {
                    if (!granted || capturing) return@Button
                    capturing = true
                    val tmp = File(context.cacheDir, "capture.jpg")
                    val options = ImageCapture.OutputFileOptions.Builder(tmp).build()
                    imageCapture.takePicture(
                        options,
                        executor,
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                runCatching {
                                    val bytes = PhotoSaver.jpegFromCapture(tmp, mirrorFront = true)
                                    store.savePhoto(today, bytes, LocalDateTime.now())
                                }.onSuccess {
                                    ContextCompat.getMainExecutor(context).execute {
                                        capturing = false
                                        onDone()
                                    }
                                }.onFailure {
                                    ContextCompat.getMainExecutor(context).execute {
                                        capturing = false
                                        Toast.makeText(context, "保存失败", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }

                            override fun onError(exception: ImageCaptureException) {
                                ContextCompat.getMainExecutor(context).execute {
                                    capturing = false
                                    Toast.makeText(context, "拍摄失败", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    )
                },
                enabled = granted && !capturing,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = SleepColors.Accent)
            ) { Text(if (capturing) "保存中…" else "拍摄") }
            TextButton(onClick = onDone, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("返回", color = Color.White)
            }
        }
    }
}
