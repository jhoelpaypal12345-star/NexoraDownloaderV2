package com.nexora.downloader

import android.app.Application
import com.nexora.downloader.di.AppContainer

class NexoraApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
