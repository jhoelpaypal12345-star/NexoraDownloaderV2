package com.nexora.downloader.di

import android.content.Context
import com.nexora.downloader.data.db.NexoraDatabase
import com.nexora.downloader.data.preferences.SettingsRepository
import com.nexora.downloader.data.repository.DownloadRepository
import com.nexora.downloader.data.repository.FavoriteRepository
import com.nexora.downloader.engine.DownloadManager
import com.nexora.downloader.network.AftvCodeResolver
import com.nexora.downloader.network.HttpClientFactory
import com.nexora.downloader.system.ApkInstaller
import com.nexora.downloader.system.StorageManager
import okhttp3.OkHttpClient

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val okHttpClient: OkHttpClient by lazy { HttpClientFactory.createClient() }
    val database: NexoraDatabase by lazy { NexoraDatabase.getInstance(appContext) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(appContext) }
    val downloadRepository: DownloadRepository by lazy { DownloadRepository(database.downloadDao()) }
    val favoriteRepository: FavoriteRepository by lazy { FavoriteRepository(database.favoriteDao()) }
    val storageManager: StorageManager by lazy { StorageManager(appContext) }
    val apkInstaller: ApkInstaller by lazy { ApkInstaller(appContext) }
    val aftvCodeResolver: AftvCodeResolver by lazy { AftvCodeResolver(okHttpClient) }
    val downloadManager: DownloadManager by lazy {
        DownloadManager(
            context = appContext,
            okHttpClient = okHttpClient,
            repository = downloadRepository,
            settingsRepository = settingsRepository,
            storageManager = storageManager
        )
    }
}
