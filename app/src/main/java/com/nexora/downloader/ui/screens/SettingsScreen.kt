package com.nexora.downloader.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nexora.downloader.data.preferences.StorageLocationMode
import com.nexora.downloader.data.preferences.UserPreferences
import com.nexora.downloader.system.PermissionHelper
import com.nexora.downloader.ui.components.GlassCard
import com.nexora.downloader.ui.components.NexoraButton
import com.nexora.downloader.ui.components.NexoraButtonStyle
import com.nexora.downloader.ui.theme.LocalNexoraColors

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    activeDownloadDirPath: String,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetMaxConcurrent: (Int) -> Unit,
    onSetMaxRetries: (Int) -> Unit,
    onSetStorageMode: (StorageLocationMode) -> Unit,
    onSetCustomPath: (String) -> Unit,
    onSetAutoOpenDownloads: (Boolean) -> Unit,
    onOpenUnknownSources: () -> Unit,
    onRequestPermissions: () -> Unit,
    onClearCache: () -> Unit
) {
    val colors = LocalNexoraColors.current
    val context = LocalContext.current
    var customPathInput by remember(preferences.customDownloadPath) {
        mutableStateOf(preferences.customDownloadPath)
    }

    val canInstallUnknown = remember(context) { PermissionHelper.canInstallUnknownApps(context) }
    val hasStoragePerm = remember(context) { PermissionHelper.hasLegacyStoragePermission(context) }
    val hasNotifPerm = remember(context) { PermissionHelper.hasNotificationPermission(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 26.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text(
            text = "Configuración",
            style = MaterialTheme.typography.headlineMedium,
            color = colors.textPrimary
        )

        // Appearance
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tema visual",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Fondo claro elegante por defecto o tema oscuro de alto contraste.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
                Spacer(modifier = Modifier.width(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NexoraButton(
                        text = "Claro",
                        icon = Icons.Rounded.LightMode,
                        style = if (!preferences.isDarkTheme) NexoraButtonStyle.PRIMARY else NexoraButtonStyle.GHOST,
                        onClick = { onSetDarkTheme(false) }
                    )
                    NexoraButton(
                        text = "Oscuro",
                        icon = Icons.Rounded.DarkMode,
                        style = if (preferences.isDarkTheme) NexoraButtonStyle.PRIMARY else NexoraButtonStyle.GHOST,
                        onClick = { onSetDarkTheme(true) }
                    )
                }
            }
        }

        // Download Engine Settings
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = "Motor de descargas",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )

                // Max concurrent downloads (1..10)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Descargas simultáneas máximas",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Configurable entre 1 y 10 descargas paralelas sin bloquear la interfaz.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NexoraButton(
                            text = "",
                            icon = Icons.Rounded.Remove,
                            style = NexoraButtonStyle.SECONDARY,
                            enabled = preferences.maxConcurrentDownloads > 1,
                            onClick = { onSetMaxConcurrent(preferences.maxConcurrentDownloads - 1) },
                            contentPadding = PaddingValues(12.dp)
                        )
                        Text(
                            text = "${preferences.maxConcurrentDownloads}",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.primary
                        )
                        NexoraButton(
                            text = "",
                            icon = Icons.Rounded.Add,
                            style = NexoraButtonStyle.SECONDARY,
                            enabled = preferences.maxConcurrentDownloads < 10,
                            onClick = { onSetMaxConcurrent(preferences.maxConcurrentDownloads + 1) },
                            contentPadding = PaddingValues(12.dp)
                        )
                    }
                }

                // Auto retries (0..5)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Reintentos automáticos ante errores de red",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Reintenta con espera progresiva antes de marcar error.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        NexoraButton(
                            text = "",
                            icon = Icons.Rounded.Remove,
                            style = NexoraButtonStyle.SECONDARY,
                            enabled = preferences.maxRetries > 0,
                            onClick = { onSetMaxRetries(preferences.maxRetries - 1) },
                            contentPadding = PaddingValues(12.dp)
                        )
                        Text(
                            text = "${preferences.maxRetries}",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.primary
                        )
                        NexoraButton(
                            text = "",
                            icon = Icons.Rounded.Add,
                            style = NexoraButtonStyle.SECONDARY,
                            enabled = preferences.maxRetries < 5,
                            onClick = { onSetMaxRetries(preferences.maxRetries + 1) },
                            contentPadding = PaddingValues(12.dp)
                        )
                    }
                }

                // Auto open downloads tab
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ir a Descargas activas al iniciar",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Muestra inmediatamente el progreso y velocidad al comenzar una descarga.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                    NexoraButton(
                        text = if (preferences.autoOpenDownloadsOnStart) "Activado" else "Desactivado",
                        style = if (preferences.autoOpenDownloadsOnStart) NexoraButtonStyle.PRIMARY else NexoraButtonStyle.GHOST,
                        onClick = { onSetAutoOpenDownloads(!preferences.autoOpenDownloadsOnStart) }
                    )
                }
            }
        }

        // Storage Folder Settings
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Carpeta de descarga",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                Text(
                    text = "Ruta activa actual: $activeDownloadDirPath",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.primary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StorageLocationMode.entries.forEach { mode ->
                        NexoraButton(
                            text = when (mode) {
                                StorageLocationMode.APP_EXTERNAL -> "Carpeta Nexora"
                                StorageLocationMode.PUBLIC_DOWNLOADS -> "Downloads público"
                                StorageLocationMode.CUSTOM_PATH -> "Ruta personalizada"
                            },
                            icon = Icons.Rounded.Folder,
                            style = if (preferences.storageMode == mode) NexoraButtonStyle.PRIMARY else NexoraButtonStyle.GHOST,
                            onClick = { onSetStorageMode(mode) }
                        )
                    }
                }

                Text(
                    text = preferences.storageMode.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )

                if (preferences.storageMode == StorageLocationMode.CUSTOM_PATH) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = customPathInput,
                            onValueChange = { customPathInput = it },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            placeholder = { Text("/storage/emulated/0/Download/Nexora") },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.focusRing,
                                unfocusedBorderColor = colors.glassBorder
                            )
                        )
                        NexoraButton(
                            text = "Aplicar",
                            style = NexoraButtonStyle.PRIMARY,
                            enabled = customPathInput.isNotBlank(),
                            onClick = { onSetCustomPath(customPathInput) }
                        )
                    }
                }
            }
        }

        // Permissions & Maintenance
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = "Permisos, seguridad y mantenimiento",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                Text(
                    text = "Instalación de APK desconocidas: ${if (canInstallUnknown) "Permitido" else "Pendiente"}  •  " +
                        "Almacenamiento: ${if (hasStoragePerm) "OK" else "Pendiente"}  •  " +
                        "Notificaciones: ${if (hasNotifPerm) "OK" else "Pendiente"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    NexoraButton(
                        text = "Permiso instalar APK",
                        icon = Icons.Rounded.Security,
                        style = NexoraButtonStyle.SECONDARY,
                        onClick = onOpenUnknownSources
                    )
                    NexoraButton(
                        text = "Solicitar permisos",
                        icon = Icons.Rounded.VerifiedUser,
                        style = NexoraButtonStyle.GHOST,
                        onClick = onRequestPermissions
                    )
                    NexoraButton(
                        text = "Limpiar caché",
                        icon = Icons.Rounded.CleaningServices,
                        style = NexoraButtonStyle.GHOST,
                        onClick = onClearCache
                    )
                }

                Text(
                    text = "Privacidad verificada: Nexora Downloader no incluye anuncios, analíticas, Firebase ni rastreadores. Todas las conexiones HTTPS validan certificados del sistema.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted
                )
            }
        }
    }
}
