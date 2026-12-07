package com.nexora.downloader.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexora.downloader.data.db.DownloadEntity
import com.nexora.downloader.data.db.FavoriteEntity
import com.nexora.downloader.data.preferences.SettingsRepository
import com.nexora.downloader.data.preferences.StorageLocationMode
import com.nexora.downloader.data.preferences.UserPreferences
import com.nexora.downloader.data.repository.DownloadRepository
import com.nexora.downloader.data.repository.FavoriteRepository
import com.nexora.downloader.domain.model.DownloadedFileItem
import com.nexora.downloader.domain.model.InputType
import com.nexora.downloader.domain.model.NavDestination
import com.nexora.downloader.domain.util.Formatters
import com.nexora.downloader.domain.util.InputClassifier
import com.nexora.downloader.domain.util.UrlValidator
import com.nexora.downloader.engine.DownloadManager
import com.nexora.downloader.engine.LiveDownloadMetrics
import com.nexora.downloader.network.AftvCodeResolver
import com.nexora.downloader.system.ApkInstaller
import com.nexora.downloader.system.InstallLaunchResult
import com.nexora.downloader.system.StorageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MainUiState(
    val currentDestination: NavDestination = NavDestination.HOME,
    val homeInput: String = "",
    val isResolving: Boolean = false,
    val resolvingStatus: String? = null,
    val browserUrl: String = "https://www.google.com",
    val localFiles: List<DownloadedFileItem> = emptyList(),
    val activeDownloadDirPath: String = "",
    val pendingApkInstall: Pair<String, String>? = null, // fileName to absolutePath
    val showUnknownSourcesPrompt: Boolean = false,
    val snackbarMessage: String? = null
)

class MainViewModel(
    private val downloadRepository: DownloadRepository,
    private val favoriteRepository: FavoriteRepository,
    private val settingsRepository: SettingsRepository,
    private val aftvCodeResolver: AftvCodeResolver,
    private val downloadManager: DownloadManager,
    private val storageManager: StorageManager,
    private val apkInstaller: ApkInstaller
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    val preferences: StateFlow<UserPreferences> = settingsRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val activeDownloads: StateFlow<List<DownloadEntity>> = downloadRepository.observeActive()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val historyDownloads: StateFlow<List<DownloadEntity>> = downloadRepository.observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<FavoriteEntity>> = favoriteRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val liveMetrics: StateFlow<Map<Long, LiveDownloadMetrics>> = downloadManager.liveMetrics

    init {
        viewModelScope.launch {
            preferences.collect { prefs ->
                refreshLocalFiles(prefs)
            }
        }
        viewModelScope.launch {
            historyDownloads.collect {
                refreshLocalFiles(preferences.value)
            }
        }
    }

    fun navigateTo(destination: NavDestination) {
        _uiState.update { it.copy(currentDestination = destination) }
        if (destination == NavDestination.FILES) {
            refreshLocalFiles(preferences.value)
        }
    }

    fun updateHomeInput(value: String) {
        _uiState.update { it.copy(homeInput = value) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun postMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun submitInput(rawInput: String = _uiState.value.homeInput, forceBrowser: Boolean = false) {
        val trimmed = rawInput.trim()
        when (val classified = InputClassifier.classify(trimmed)) {
            is InputType.Invalid -> {
                postMessage(classified.reason)
            }
            is InputType.AftvCode -> {
                resolveAndHandleAftvCode(classified.code, forceBrowser)
            }
            is InputType.DirectUrl -> {
                if (forceBrowser) {
                    openInBrowser(classified.normalizedUrl)
                } else {
                    resolveAndHandleDirectUrl(trimmed, classified.normalizedUrl)
                }
            }
        }
    }

    private fun resolveAndHandleAftvCode(code: String, forceBrowser: Boolean) {
        if (_uiState.value.isResolving) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isResolving = true,
                    resolvingStatus = "Resolviendo código AFTVnews $code..."
                )
            }
            val result = aftvCodeResolver.resolveAftvCode(code) { status ->
                _uiState.update { it.copy(resolvingStatus = status) }
            }
            _uiState.update { it.copy(isResolving = false, resolvingStatus = null) }

            result.fold(
                onSuccess = { target ->
                    if (forceBrowser || target.isWebPage) {
                        openInBrowser(target.resolvedUrl)
                        postMessage("Código $code redirigido al navegador.")
                    } else {
                        val enqueueRes = downloadManager.enqueueDownload(
                            originalInput = code,
                            resolvedUrl = target.resolvedUrl,
                            aftvCode = code,
                            suggestedFileName = target.suggestedFileName,
                            mimeType = target.contentType,
                            knownContentLength = target.contentLength
                        )
                        handleEnqueueOutcome(enqueueRes, target.suggestedFileName ?: target.resolvedUrl)
                    }
                },
                onFailure = { error ->
                    postMessage(error.localizedMessage ?: "No se pudo resolver el código $code.")
                }
            )
        }
    }

    private fun resolveAndHandleDirectUrl(original: String, normalizedUrl: String) {
        if (_uiState.value.isResolving) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isResolving = true,
                    resolvingStatus = "Analizando enlace..."
                )
            }
            val targetResult = runCatching {
                aftvCodeResolver.probeTarget(
                    originalInput = original,
                    aftvCode = null,
                    url = normalizedUrl
                )
            }
            _uiState.update { it.copy(isResolving = false, resolvingStatus = null) }

            targetResult.fold(
                onSuccess = { target ->
                    if (target.isWebPage) {
                        openInBrowser(target.resolvedUrl)
                        postMessage("Enlace web abierto en el navegador integrado.")
                    } else {
                        val enqueueRes = downloadManager.enqueueDownload(
                            originalInput = original,
                            resolvedUrl = target.resolvedUrl,
                            aftvCode = null,
                            suggestedFileName = target.suggestedFileName,
                            mimeType = target.contentType,
                            knownContentLength = target.contentLength
                        )
                        handleEnqueueOutcome(enqueueRes, target.suggestedFileName ?: target.resolvedUrl)
                    }
                },
                onFailure = {
                    // Attempt direct download even if HEAD probe failed
                    val enqueueRes = downloadManager.enqueueDownload(
                        originalInput = original,
                        resolvedUrl = normalizedUrl
                    )
                    handleEnqueueOutcome(enqueueRes, normalizedUrl)
                }
            )
        }
    }

    fun startBrowserDownload(url: String, suggestedFileName: String?, mimeType: String?) {
        viewModelScope.launch {
            val enqueueRes = downloadManager.enqueueDownload(
                originalInput = url,
                resolvedUrl = url,
                aftvCode = null,
                suggestedFileName = suggestedFileName,
                mimeType = mimeType
            )
            handleEnqueueOutcome(enqueueRes, suggestedFileName ?: url)
        }
    }

    private fun handleEnqueueOutcome(result: Result<Long>, label: String) {
        result.fold(
            onSuccess = {
                postMessage("Descarga iniciada: $label")
                if (preferences.value.autoOpenDownloadsOnStart) {
                    navigateTo(NavDestination.DOWNLOADS)
                }
            },
            onFailure = { error ->
                postMessage(error.localizedMessage ?: "No se pudo iniciar la descarga.")
            }
        )
    }

    fun openInBrowser(url: String) {
        val safeUrl = UrlValidator.normalizeAndValidate(url) ?: preferences.value.browserHomeUrl
        _uiState.update {
            it.copy(
                browserUrl = safeUrl,
                currentDestination = NavDestination.BROWSER
            )
        }
    }

    fun updateBrowserUrl(url: String) {
        _uiState.update { it.copy(browserUrl = url) }
    }

    // Download controls
    fun pauseDownload(id: Long) = downloadManager.pauseDownload(id)
    fun resumeDownload(id: Long) = downloadManager.resumeDownload(id)
    fun cancelDownload(id: Long) = downloadManager.cancelDownload(id)
    fun retryDownload(id: Long) = downloadManager.retryDownload(id)

    fun redownloadFromHistory(entity: DownloadEntity) {
        viewModelScope.launch {
            val res = downloadManager.enqueueDownload(
                originalInput = entity.originalInput,
                resolvedUrl = entity.resolvedUrl,
                aftvCode = entity.aftvCode,
                suggestedFileName = entity.fileName,
                mimeType = entity.mimeType
            )
            handleEnqueueOutcome(res, entity.fileName)
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            downloadRepository.deleteById(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            downloadRepository.clearHistory()
            postMessage("Historial limpiado.")
        }
    }

    // Favorites
    fun addFavorite(title: String, rawTarget: String) {
        viewModelScope.launch {
            when (val classified = InputClassifier.classify(rawTarget)) {
                is InputType.AftvCode -> {
                    favoriteRepository.addFavorite(
                        title = title.ifBlank { "Código ${classified.code}" },
                        target = classified.code,
                        isCode = true
                    )
                    postMessage("Código ${classified.code} guardado en favoritos.")
                }
                is InputType.DirectUrl -> {
                    favoriteRepository.addFavorite(
                        title = title.ifBlank { classified.normalizedUrl },
                        target = classified.normalizedUrl,
                        isCode = false
                    )
                    postMessage("Enlace guardado en favoritos.")
                }
                is InputType.Invalid -> {
                    postMessage(classified.reason)
                }
            }
        }
    }

    fun deleteFavorite(id: Long) {
        viewModelScope.launch {
            favoriteRepository.deleteById(id)
            postMessage("Eliminado de favoritos.")
        }
    }

    // Files & APK Installation (always user-confirmed)
    fun refreshLocalFiles(prefs: UserPreferences = preferences.value) {
        viewModelScope.launch {
            val (files, activePath) = withContext(Dispatchers.IO) {
                val list = storageManager.listDownloadedFiles(prefs)
                val dir = storageManager.resolveActiveDownloadDir(prefs).absolutePath
                list to dir
            }
            _uiState.update {
                it.copy(
                    localFiles = files,
                    activeDownloadDirPath = activePath
                )
            }
        }
    }

    fun requestApkInstall(fileName: String, filePath: String) {
        _uiState.update { it.copy(pendingApkInstall = fileName to filePath) }
    }

    fun dismissApkInstallDialog() {
        _uiState.update { it.copy(pendingApkInstall = null) }
    }

    fun confirmApkInstall() {
        val pending = _uiState.value.pendingApkInstall ?: return
        _uiState.update { it.copy(pendingApkInstall = null) }
        when (val result = apkInstaller.launchOfficialInstaller(pending.second)) {
            InstallLaunchResult.Launched -> {
                postMessage("Abriendo el instalador oficial de Android...")
            }
            InstallLaunchResult.NeedsUnknownSourcesPermission -> {
                _uiState.update { it.copy(showUnknownSourcesPrompt = true) }
            }
            is InstallLaunchResult.Error -> {
                postMessage(result.message)
            }
        }
    }

    fun openUnknownSourcesSettings() {
        _uiState.update { it.copy(showUnknownSourcesPrompt = false) }
        if (!apkInstaller.openUnknownSourcesSettings()) {
            postMessage("Abre Ajustes > Aplicaciones > Instalar aplicaciones desconocidas para habilitar Nexora.")
        }
    }

    fun dismissUnknownSourcesPrompt() {
        _uiState.update { it.copy(showUnknownSourcesPrompt = false) }
    }

    fun openLocalFile(item: DownloadedFileItem) {
        if (item.isApk) {
            requestApkInstall(item.name, item.absolutePath)
        } else {
            apkInstaller.openFileWithSystem(item.absolutePath, item.mimeType)
                .onFailure {
                    postMessage("No hay una aplicación instalada para abrir archivos .${item.extension}")
                }
        }
    }

    fun deleteLocalFile(item: DownloadedFileItem) {
        viewModelScope.launch {
            val deleted = withContext(Dispatchers.IO) {
                storageManager.deleteFile(item.absolutePath)
            }
            if (deleted) {
                postMessage("Archivo eliminado: ${item.name}")
                refreshLocalFiles(preferences.value)
            } else {
                postMessage("No se pudo eliminar ${item.name}.")
            }
        }
    }

    // Settings
    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDarkTheme(enabled) }
    }

    fun setMaxConcurrentDownloads(count: Int) {
        viewModelScope.launch { settingsRepository.setMaxConcurrentDownloads(count) }
    }

    fun setMaxRetries(retries: Int) {
        viewModelScope.launch { settingsRepository.setMaxRetries(retries) }
    }

    fun setStorageMode(mode: StorageLocationMode) {
        viewModelScope.launch {
            settingsRepository.setStorageMode(mode)
            if (mode == StorageLocationMode.PUBLIC_DOWNLOADS && !storageManager.canWritePublicDownloads()) {
                postMessage("Android restringe escritura directa en Downloads público en esta versión; se usará la carpeta segura de Nexora como respaldo.")
            }
        }
    }

    fun setCustomDownloadPath(path: String) {
        viewModelScope.launch {
            settingsRepository.setCustomDownloadPath(path)
            settingsRepository.setStorageMode(StorageLocationMode.CUSTOM_PATH)
            refreshLocalFiles(preferences.value.copy(storageMode = StorageLocationMode.CUSTOM_PATH, customDownloadPath = path))
        }
    }

    fun setAutoOpenDownloads(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoOpenDownloads(enabled) }
    }

    fun clearCache() {
        viewModelScope.launch {
            val freed = withContext(Dispatchers.IO) { storageManager.clearAppCache() }
            postMessage("Caché liberada (${Formatters.formatBytes(freed)}).")
        }
    }
}
