package com.sleepearly.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sleepearly.app.data.update.AppUpdateRepository
import com.sleepearly.app.remind.ReminderScheduler
import com.sleepearly.app.ui.SleepColors
import com.sleepearly.app.ui.UpdateDialogs
import com.sleepearly.app.ui.rememberUpdateController
import com.sleepearly.app.ui.screens.CalendarScreen
import com.sleepearly.app.ui.screens.CameraScreen
import com.sleepearly.app.ui.screens.CompareScreen
import com.sleepearly.app.ui.screens.SettingsScreen
import com.sleepearly.app.ui.screens.TodayScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = (application as SleepEarlyApp).store
        ReminderScheduler.rescheduleAll(this)
        setContent {
            val nav = rememberNavController()
            val snackbar = remember { SnackbarHostState() }
            val update = rememberUpdateController(snackbar)
            val updateRepo = remember { AppUpdateRepository(this) }
            var refresh by remember { mutableIntStateOf(0) }
            val notifyLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { }
            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= 33) {
                    notifyLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            val backStack by nav.currentBackStackEntryAsState()
            val route = backStack?.destination?.route ?: "today"
            val showBar = route != "camera"

            MaterialTheme(colorScheme = lightColorScheme(primary = SleepColors.Accent, background = SleepColors.PageBg)) {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbar) },
                    containerColor = SleepColors.PageBg,
                    bottomBar = {
                        if (showBar) {
                            NavigationBar(containerColor = Color.White) {
                                NavigationBarItem(
                                    selected = route == "today",
                                    onClick = { nav.navigate("today") { launchSingleTop = true } },
                                    icon = { Icon(Icons.Outlined.Today, contentDescription = "今日") },
                                    label = { Text("今日") }
                                )
                                NavigationBarItem(
                                    selected = route == "calendar",
                                    onClick = { nav.navigate("calendar") { launchSingleTop = true } },
                                    icon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = "日历") },
                                    label = { Text("日历") }
                                )
                                NavigationBarItem(
                                    selected = route == "compare",
                                    onClick = { nav.navigate("compare") { launchSingleTop = true } },
                                    icon = { Icon(Icons.Outlined.Compare, contentDescription = "对比") },
                                    label = { Text("对比") }
                                )
                                NavigationBarItem(
                                    selected = route == "settings",
                                    onClick = { nav.navigate("settings") { launchSingleTop = true } },
                                    icon = { Icon(Icons.Outlined.Settings, contentDescription = "设置") },
                                    label = { Text("设置") }
                                )
                            }
                        }
                    }
                ) { padding ->
                    NavHost(
                        navController = nav,
                        startDestination = "today",
                        modifier = Modifier.padding(padding)
                    ) {
                        composable("today") {
                            TodayScreen(
                                store = store,
                                refresh = refresh,
                                onTakePhoto = { nav.navigate("camera") },
                                onCheckUpdate = { update.checkForUpdate() },
                                updateBusy = update.busy
                            )
                        }
                        composable("calendar") { CalendarScreen(store, refresh) }
                        composable("compare") { CompareScreen(store, refresh) }
                        composable("settings") {
                            SettingsScreen(
                                store = store,
                                refresh = refresh,
                                onSaved = { refresh++ },
                                onCheckUpdate = { update.checkForUpdate() },
                                updateBusy = update.busy,
                                versionLabel = "版本 ${updateRepo.localVersionName()} (${updateRepo.localVersionCode()})"
                            )
                        }
                        composable("camera") {
                            CameraScreen(store = store, onDone = {
                                refresh++
                                nav.popBackStack()
                            })
                        }
                    }
                }
                UpdateDialogs(update, updateRepo, this@MainActivity)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        ReminderScheduler.rescheduleAll(this)
    }
}
