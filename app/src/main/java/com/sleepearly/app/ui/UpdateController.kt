package com.sleepearly.app.ui

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.sleepearly.app.data.update.AppUpdateRepository
import com.sleepearly.app.data.update.RemoteAppVersion
import com.sleepearly.app.data.update.UpdateCheckResult
import com.sleepearly.app.ui.components.AppAlertDialog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.io.File

class UpdateController(
    private val context: Context,
    private val repo: AppUpdateRepository,
    private val scope: CoroutineScope,
    private val snackbar: SnackbarHostState
) {
    var checking by mutableStateOf(false)
    var downloading by mutableStateOf(false)
    var progress by mutableFloatStateOf(0f)
    var available by mutableStateOf<RemoteAppVersion?>(null)
    var pendingApk by mutableStateOf<File?>(null)
    var showInstallPermission by mutableStateOf(false)
    var showPendingInstall by mutableStateOf(false)

    val busy: Boolean get() = checking || downloading

    fun checkForUpdate() {
        if (checking || downloading) return
        scope.launch {
            checking = true
            available = null
            try {
                when (val result = repo.checkForUpdate()) {
                    is UpdateCheckResult.UpToDate ->
                        snackbar.showSnackbar("已是最新 · ${result.localName}")
                    is UpdateCheckResult.Available -> available = result.remote
                    is UpdateCheckResult.Failed ->
                        snackbar.showSnackbar(result.message)
                }
            } finally {
                checking = false
            }
        }
    }

    fun downloadAndInstall(remote: RemoteAppVersion) {
        scope.launch {
            downloading = true
            progress = 0f
            try {
                repo.downloadApk(remote) { progress = it }
                    .onSuccess { file ->
                        pendingApk = file
                        available = null
                        if (!repo.canInstallPackages()) {
                            showInstallPermission = true
                        } else {
                            repo.installApk(file)
                                .onSuccess { snackbar.showSnackbar("请按系统提示安装") }
                                .onFailure { e ->
                                    if (e.message == "NEED_INSTALL_PERMISSION") {
                                        showInstallPermission = true
                                    } else {
                                        snackbar.showSnackbar(e.message ?: "无法安装")
                                    }
                                }
                        }
                    }
                    .onFailure { snackbar.showSnackbar(it.message ?: "下载失败") }
            } finally {
                downloading = false
            }
        }
    }

    fun installPendingApk() {
        val file = pendingApk ?: return
        if (!repo.canInstallPackages()) {
            showInstallPermission = true
            return
        }
        repo.installApk(file)
            .onSuccess {
                scope.launch { snackbar.showSnackbar("请按系统提示安装") }
            }
            .onFailure { e ->
                scope.launch {
                    if (e.message == "NEED_INSTALL_PERMISSION") showInstallPermission = true
                    else snackbar.showSnackbar(e.message ?: "无法安装")
                }
            }
    }
}

@Composable
fun rememberUpdateController(snackbar: SnackbarHostState): UpdateController {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { AppUpdateRepository(context) }
    return remember { UpdateController(context, repo, scope, snackbar) }
}

@Composable
fun UpdateDialogs(controller: UpdateController, repo: AppUpdateRepository, context: Context) {
    controller.available?.let { remote ->
        val notes = remote.notes.ifBlank { "无更新说明" }
        AppAlertDialog(
            onDismissRequest = { if (!controller.downloading) controller.available = null },
            title = "发现新版本 ${remote.versionName}",
            text = "当前：${repo.localVersionName()} (${repo.localVersionCode()})\n" +
                "最新：${remote.versionName} (${remote.versionCode})\n\n$notes" +
                if (controller.downloading) "\n\n下载中 ${(controller.progress * 100).toInt()}%" else "",
            confirmText = if (controller.downloading) "下载中…" else "下载并安装",
            onConfirm = {
                if (!controller.downloading) controller.downloadAndInstall(remote)
            },
            dismissText = "稍后"
        )
    }

    if (controller.showInstallPermission) {
        AppAlertDialog(
            onDismissRequest = {
                controller.showInstallPermission = false
                if (controller.pendingApk != null) controller.showPendingInstall = true
            },
            title = "需要安装权限",
            text = "请允许本应用安装未知来源应用，返回后点「安装」。",
            confirmText = "去设置",
            onConfirm = {
                controller.showInstallPermission = false
                context.startActivity(repo.intentOpenUnknownAppSettings())
                if (controller.pendingApk != null) controller.showPendingInstall = true
            },
            dismissText = "取消"
        )
    }

    if (controller.showPendingInstall && controller.pendingApk != null) {
        AppAlertDialog(
            onDismissRequest = { controller.showPendingInstall = false },
            title = "安装更新",
            text = "安装包已下载，是否现在安装？",
            confirmText = "安装",
            onConfirm = {
                controller.showPendingInstall = false
                controller.installPendingApk()
            },
            dismissText = "取消"
        )
    }
}
