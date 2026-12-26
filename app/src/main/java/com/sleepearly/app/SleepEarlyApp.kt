package com.sleepearly.app

import android.app.Application
import com.sleepearly.app.data.AppStore
import com.sleepearly.app.remind.ReminderScheduler

class SleepEarlyApp : Application() {
    val store: AppStore by lazy { AppStore(this) }

    override fun onCreate() {
        super.onCreate()
        ReminderScheduler.ensureChannels(this)
        ReminderScheduler.rescheduleAll(this)
    }
}
