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
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexora.downloader.data.db.DownloadEntity
import com.nexora.downloader.domain.model.DownloadStatus
import com.nexora.downloader.domain.util.Formatters
import com.nexora.downloader.engine.LiveDownloadMetrics
import com.nexora.downloader.ui.components.GlassCard
import com.nexora.downloader.ui.components.NexoraButton
import com.nexora.downloader.ui.components.NexoraButtonStyle
import com.nexora.downloader.ui.theme.LocalNexoraColors

@Composable
fun ActiveDownloadsScreen(
    downloads: List<DownloadEntity>,
    liveMetrics: Map<Long, LiveDownloadMetrics>,
    maxConcurrent: Int,
    onPause: (Long) -> Unit,
    onResume: (Long) -> Unit,
    onCancel: (Long) -> Unit
) {
    val colors = LocalNexoraColors.current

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
                    text = "Descargas activas",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Hasta $maxConcurrent descargas simultáneas configuradas • Reanudación HTTP Range",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (downloads.isEmpty()) {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(40.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DownloadDone,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No hay descargas en curso",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Introduce un código numérico de AFTVnews o un enlace en Inicio para comenzar.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(downloads, key = { it.id }) { item ->
                    val metric = liveMetrics[item.id]
                    val downloaded = metric?.downloadedBytes ?: item.downloadedBytes
                    val total = metric?.totalBytes?.takeIf { it > 0L } ?: item.totalBytes
                    val speed = metric?.speedBytesPerSec ?: 0L
                    val eta = metric?.etaSeconds ?: -1L
                    val fraction = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else -1f
                    val percent = if (fraction >= 0f) (fraction * 100f).toInt() else -1

                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp,
                        contentPadding = PaddingValues(20.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.fileName,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = item.aftvCode?.let { "Código $it  •  ${item.resolvedUrl}" } ?: item.resolvedUrl,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                val (statusText, statusColor) = when (item.status) {
                                    DownloadStatus.QUEUED -> "En cola" to colors.textMuted
                                    DownloadStatus.RESOLVING -> "Resolviendo" to colors.secondary
                                    DownloadStatus.DOWNLOADING -> "Descargando" to colors.primary
                                    DownloadStatus.PAUSED -> "Pausada" to colors.warning
                                    else -> item.status.name to colors.textMuted
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(statusColor.copy(alpha = 0.14f))
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = statusText,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = statusColor
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            if (fraction >= 0f) {
                                LinearProgressIndicator(
                                    progress = { fraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = if (item.status == DownloadStatus.PAUSED) colors.warning else colors.primary,
                                    trackColor = colors.trackBackground
                                )
                            } else {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = colors.primary,
                                    trackColor = colors.trackBackground
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val sizeInfo = if (total > 0L) {
                                    "${Formatters.formatBytes(downloaded)} / ${Formatters.formatBytes(total)}"
                                } else {
                                    Formatters.formatBytes(downloaded)
                                }
                                val percentInfo = if (percent >= 0) "$percent%" else "..."
                                val speedInfo = if (item.status == DownloadStatus.DOWNLOADING) {
                                    "  •  ${Formatters.formatSpeed(speed)}  •  Restante: ${Formatters.formatEta(eta)}"
                                } else {
                                    ""
                                }

                                Text(
                                    text = "$percentInfo  •  $sizeInfo$speedInfo",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = colors.textSecondary
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (item.status == DownloadStatus.PAUSED) {
                                        NexoraButton(
                                            text = "Reanudar",
                                            icon = Icons.Rounded.PlayArrow,
                                            style = NexoraButtonStyle.PRIMARY,
                                            onClick = { onResume(item.id) },
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                                        )
                                    } else {
                                        NexoraButton(
                                            text = "Pausar",
                                            icon = Icons.Rounded.Pause,
                                            style = NexoraButtonStyle.SECONDARY,
                                            onClick = { onPause(item.id) },
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                                        )
                                    }

                                    NexoraButton(
                                        text = "Cancelar",
                                        icon = Icons.Rounded.Cancel,
                                        style = NexoraButtonStyle.DANGER,
                                        onClick = { onCancel(item.id) },
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                                    )
                                }
                            }

                            if (!item.errorMessage.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = item.errorMessage,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.warning
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
