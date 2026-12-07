package com.mornie.alarm

import android.app.Application
import com.mornie.alarm.core.AppContainer
import com.mornie.alarm.core.Notifications

class MornieApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        Notifications.createChannels(this)
        container = AppContainer(this)
        container.startBootstrap()
    }

    companion object {
        lateinit var instance: MornieApp
            private set
    }

    init {
        instance = this
    }
}
