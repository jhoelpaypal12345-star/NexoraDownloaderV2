package com.nexora.downloader.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.nexora.downloader.di.AppContainer

class MainViewModelFactory(private val container: AppContainer) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            return MainViewModel(
                downloadRepository = container.downloadRepository,
                favoriteRepository = container.favoriteRepository,
                settingsRepository = container.settingsRepository,
                aftvCodeResolver = container.aftvCodeResolver,
                downloadManager = container.downloadManager,
                storageManager = container.storageManager,
                apkInstaller = container.apkInstaller
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
