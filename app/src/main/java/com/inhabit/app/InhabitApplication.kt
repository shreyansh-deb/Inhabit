package com.inhabit.app

import android.app.Application
import com.inhabit.app.core.alarm.NotificationChannels
import com.inhabit.app.core.crash.InhabitCrashHandler
import com.inhabit.app.di.AppContainer

class InhabitApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        InhabitCrashHandler.install(this)
        NotificationChannels.ensureCreated(this)
        container = AppContainer(this)
    }
}
