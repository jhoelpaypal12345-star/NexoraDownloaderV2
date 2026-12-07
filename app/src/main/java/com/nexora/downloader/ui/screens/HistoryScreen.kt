package com.nexora.downloader.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nexora.downloader.data.db.DownloadEntity
import com.nexora.downloader.domain.model.DownloadStatus
import com.nexora.downloader.domain.util.Formatters
import com.nexora.downloader.ui.components.GlassCard
import com.nexora.downloader.ui.components.NexoraButton
import com.nexora.downloader.ui.components.NexoraButtonStyle
import com.nexora.downloader.ui.theme.LocalNexoraColors
import java.io.File

@Composable
fun HistoryScreen(
    history: List<DownloadEntity>,
    onRedownload: (DownloadEntity) -> Unit,
    onInstallApk: (fileName: String, filePath: String) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onClearHistory: () -> Unit
) {
    val colors = LocalNexoraColors.current
    var confirmClear by remember { mutableStateOf(false) }

    if (confirmClear) {
        Dialog(onDismissRequest = { confirmClear = false }) {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                Column {
                    Text(
                        text = "Limpiar historial",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Se eliminarán todos los registros del historial. Los archivos descargados en tu almacenamiento no se borrarán.",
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
                            onClick = { confirmClear = false }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        NexoraButton(
                            text = "Limpiar",
                            icon = Icons.Rounded.DeleteSweep,
                            style = NexoraButtonStyle.DANGER,
                            onClick = {
                                onClearHistory()
                                confirmClear = false
                            }
                        )
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 26.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Historial de descargas",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${history.size} registros guardados localmente",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }

            if (history.isNotEmpty()) {
                NexoraButton(
                    text = "Limpiar historial",
                    icon = Icons.Rounded.DeleteSweep,
                    style = NexoraButtonStyle.DANGER,
                    onClick = { confirmClear = true }
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (history.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(38.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(46.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Tu historial está vacío",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(history, key = { it.id }) { item ->
                    val (statusLabel, statusColor) = when (item.status) {
                        DownloadStatus.COMPLETED -> "Completada" to colors.success
                        DownloadStatus.FAILED -> "Error" to colors.danger
                        DownloadStatus.CANCELLED -> "Cancelada" to colors.warning
                        else -> item.status.name to colors.textMuted
                    }
                    val canInstallApk = item.status == DownloadStatus.COMPLETED &&
                        item.fileName.endsWith(".apk", ignoreCase = true) &&
                        File(item.filePath).exists()

                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = item.fileName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(statusColor.copy(alpha = 0.14f))
                                            .padding(horizontal = 10.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = statusLabel,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = statusColor
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${Formatters.formatBytes(item.downloadedBytes)}  •  ${Formatters.formatDateTime(item.updatedAt)}" +
                                        (item.aftvCode?.let { "  •  Código $it" } ?: ""),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary
                                )
                                if (!item.errorMessage.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = item.errorMessage,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.danger,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            if (canInstallApk) {
                                NexoraButton(
                                    text = "Instalar",
                                    icon = Icons.Rounded.InstallMobile,
                                    style = NexoraButtonStyle.PRIMARY,
                                    onClick = { onInstallApk(item.fileName, item.filePath) },
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }

                            NexoraButton(
                                text = "Reintentar",
                                icon = Icons.Rounded.Replay,
                                style = NexoraButtonStyle.SECONDARY,
                                onClick = { onRedownload(item) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            NexoraButton(
                                text = "",
                                icon = Icons.Rounded.Delete,
                                style = NexoraButtonStyle.DANGER,
                                onClick = { onDeleteItem(item.id) },
                                contentPadding = PaddingValues(10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
