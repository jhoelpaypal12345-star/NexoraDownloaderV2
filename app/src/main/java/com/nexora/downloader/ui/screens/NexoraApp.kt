package com.nexora.downloader.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexora.downloader.domain.model.NavDestination
import com.nexora.downloader.ui.components.ApkSecurityDialog
import com.nexora.downloader.ui.components.GlassCard
import com.nexora.downloader.ui.components.NavigationSidebar
import com.nexora.downloader.ui.components.NexoraButton
import com.nexora.downloader.ui.components.NexoraButtonStyle
import com.nexora.downloader.ui.theme.LocalNexoraColors
import com.nexora.downloader.ui.theme.NexoraTheme
import com.nexora.downloader.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay

@Composable
fun NexoraApp(
    viewModel: MainViewModel,
    onRequestRuntimePermissions: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val activeDownloads by viewModel.activeDownloads.collectAsStateWithLifecycle()
    val historyDownloads by viewModel.historyDownloads.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val liveMetrics by viewModel.liveMetrics.collectAsStateWithLifecycle()

    // Pressing Back on any secondary section returns cleanly to Home
    BackHandler(enabled = uiState.currentDestination != NavDestination.HOME) {
        viewModel.navigateTo(NavDestination.HOME)
    }

    // Auto-dismiss status banner after 4 seconds
    LaunchedEffect(uiState.snackbarMessage) {
        if (uiState.snackbarMessage != null) {
            delay(4000L)
            viewModel.clearSnackbar()
        }
    }

    NexoraTheme(darkTheme = preferences.isDarkTheme) {
        val colors = LocalNexoraColors.current

        // Security warning dialog before opening official APK installer
        uiState.pendingApkInstall?.let { (fileName, _) ->
            ApkSecurityDialog(
                fileName = fileName,
                onConfirmInstall = { viewModel.confirmApkInstall() },
                onDismiss = { viewModel.dismissApkInstallDialog() }
            )
        }

        // Unknown sources permission dialog (Android 8+)
        if (uiState.showUnknownSourcesPrompt) {
            Dialog(onDismissRequest = { viewModel.dismissUnknownSourcesPrompt() }) {
                GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                    Column {
                        Text(
                            text = "Permiso requerido para instalar APK",
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Android requiere que habilites \"Instalar aplicaciones desconocidas\" para Nexora Downloader antes de abrir el instalador del sistema.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            NexoraButton(
                                text = "Cancelar",
                                style = NexoraButtonStyle.GHOST,
                                onClick = { viewModel.dismissUnknownSourcesPrompt() }
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            NexoraButton(
                                text = "Abrir Ajustes",
                                icon = Icons.Rounded.Security,
                                style = NexoraButtonStyle.PRIMARY,
                                onClick = { viewModel.openUnknownSourcesSettings() }
                            )
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(colors.bgStart, colors.bgCenter, colors.bgEnd)
                    )
                )
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationSidebar(
                    currentDestination = uiState.currentDestination,
                    activeDownloadCount = activeDownloads.size,
                    onSelect = { viewModel.navigateTo(it) }
                )

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    Crossfade(
                        targetState = uiState.currentDestination,
                        animationSpec = tween(durationMillis = 180),
                        label = "screenTransition"
                    ) { destination ->
                        when (destination) {
                            NavDestination.HOME -> HomeScreen(
                                input = uiState.homeInput,
                                isResolving = uiState.isResolving,
                                resolvingStatus = uiState.resolvingStatus,
                                activeDownloadsCount = activeDownloads.size,
                                favorites = favorites,
                                recentDownloads = historyDownloads,
                                onInputChange = viewModel::updateHomeInput,
                                onSubmitDownload = { viewModel.submitInput(it, forceBrowser = false) },
                                onOpenInBrowser = { viewModel.submitInput(it, forceBrowser = true) },
                                onSaveFavorite = { viewModel.addFavorite("", it) },
                                onNavigate = viewModel::navigateTo
                            )

                            NavDestination.BROWSER -> BrowserScreen(
                                currentUrl = uiState.browserUrl,
                                homeUrl = preferences.browserHomeUrl,
                                onUrlUpdated = viewModel::updateBrowserUrl,
                                onDownloadDetected = { url, name, mime ->
                                    viewModel.startBrowserDownload(url, name, mime)
                                },
                                onBookmarkUrl = { url -> viewModel.addFavorite("", url) },
                                onSslError = { msg -> viewModel.postMessage(msg) }
                            )

                            NavDestination.DOWNLOADS -> ActiveDownloadsScreen(
                                downloads = activeDownloads,
                                liveMetrics = liveMetrics,
                                maxConcurrent = preferences.maxConcurrentDownloads,
                                onPause = viewModel::pauseDownload,
                                onResume = viewModel::resumeDownload,
                                onCancel = viewModel::cancelDownload
                            )

                            NavDestination.FILES -> FilesScreen(
                                files = uiState.localFiles,
                                activeFolderPath = uiState.activeDownloadDirPath,
                                onRefresh = { viewModel.refreshLocalFiles() },
                                onOpenOrInstall = viewModel::openLocalFile,
                                onDeleteFile = viewModel::deleteLocalFile
                            )

                            NavDestination.HISTORY -> HistoryScreen(
                                history = historyDownloads,
                                onRedownload = viewModel::redownloadFromHistory,
                                onInstallApk = viewModel::requestApkInstall,
                                onDeleteItem = viewModel::deleteHistoryItem,
                                onClearHistory = viewModel::clearHistory
                            )

                            NavDestination.FAVORITES -> FavoritesScreen(
                                favorites = favorites,
                                onAddFavorite = viewModel::addFavorite,
                                onDownloadFavorite = { fav ->
                                    viewModel.submitInput(fav.target, forceBrowser = false)
                                },
                                onOpenFavoriteInBrowser = { fav ->
                                    viewModel.submitInput(fav.target, forceBrowser = true)
                                },
                                onDeleteFavorite = viewModel::deleteFavorite
                            )

                            NavDestination.SETTINGS -> SettingsScreen(
                                preferences = preferences,
                                activeDownloadDirPath = uiState.activeDownloadDirPath,
                                onSetDarkTheme = viewModel::setDarkTheme,
                                onSetMaxConcurrent = viewModel::setMaxConcurrentDownloads,
                                onSetMaxRetries = viewModel::setMaxRetries,
                                onSetStorageMode = viewModel::setStorageMode,
                                onSetCustomPath = viewModel::setCustomDownloadPath,
                                onSetAutoOpenDownloads = viewModel::setAutoOpenDownloads,
                                onOpenUnknownSources = viewModel::openUnknownSourcesSettings,
                                onRequestPermissions = onRequestRuntimePermissions,
                                onClearCache = viewModel::clearCache
                            )
                        }
                    }

                    // Floating toast/snackbar feedback pill
                    uiState.snackbarMessage?.let { message ->
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 24.dp, start = 24.dp, end = 24.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.textPrimary.copy(alpha = 0.92f))
                                .padding(horizontal = 22.dp, vertical = 14.dp)
                        ) {
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.bgStart
                            )
                        }
                    }
                }
            }
        }
    }
}
