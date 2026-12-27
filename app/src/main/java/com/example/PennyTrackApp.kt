package com.example

import android.app.Application
import com.example.core.util.NotificationHelper
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class PennyTrackApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannels(this)
    }
}
