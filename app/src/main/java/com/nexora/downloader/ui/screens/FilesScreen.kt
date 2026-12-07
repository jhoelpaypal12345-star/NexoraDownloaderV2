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
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nexora.downloader.domain.model.DownloadedFileItem
import com.nexora.downloader.domain.util.Formatters
import com.nexora.downloader.ui.components.GlassCard
import com.nexora.downloader.ui.components.NexoraButton
import com.nexora.downloader.ui.components.NexoraButtonStyle
import com.nexora.downloader.ui.theme.LocalNexoraColors

private enum class FileFilter(val label: String) {
    ALL("Todos"),
    APK("APK"),
    ZIP("ZIP / RAR"),
    PDF("PDF"),
    OTHER("Otros")
}

@Composable
fun FilesScreen(
    files: List<DownloadedFileItem>,
    activeFolderPath: String,
    onRefresh: () -> Unit,
    onOpenOrInstall: (DownloadedFileItem) -> Unit,
    onDeleteFile: (DownloadedFileItem) -> Unit
) {
    val colors = LocalNexoraColors.current
    var selectedFilter by remember { mutableStateOf(FileFilter.ALL) }
    var filePendingDelete by remember { mutableStateOf<DownloadedFileItem?>(null) }

    val filteredFiles = remember(files, selectedFilter) {
        when (selectedFilter) {
            FileFilter.ALL -> files
            FileFilter.APK -> files.filter { it.isApk }
            FileFilter.ZIP -> files.filter { it.extension in setOf("zip", "rar", "7z", "tar", "gz") }
            FileFilter.PDF -> files.filter { it.extension == "pdf" }
            FileFilter.OTHER -> files.filter {
                !it.isApk && it.extension != "pdf" && it.extension !in setOf("zip", "rar", "7z", "tar", "gz")
            }
        }
    }

    filePendingDelete?.let { item ->
        Dialog(onDismissRequest = { filePendingDelete = null }) {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                Column {
                    Text(
                        text = "Eliminar archivo",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "¿Seguro que deseas eliminar permanentemente \"${item.name}\" (${Formatters.formatBytes(item.sizeBytes)})?",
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
                            onClick = { filePendingDelete = null }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        NexoraButton(
                            text = "Eliminar",
                            icon = Icons.Rounded.Delete,
                            style = NexoraButtonStyle.DANGER,
                            onClick = {
                                onDeleteFile(item)
                                filePendingDelete = null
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Archivos descargados",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Carpeta: $activeFolderPath",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            NexoraButton(
                text = "Actualizar",
                icon = Icons.Rounded.Refresh,
                style = NexoraButtonStyle.SECONDARY,
                onClick = onRefresh
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FileFilter.entries.forEach { filter ->
                NexoraButton(
                    text = filter.label,
                    style = if (selectedFilter == filter) NexoraButtonStyle.PRIMARY else NexoraButtonStyle.GHOST,
                    onClick = { selectedFilter = filter },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        if (filteredFiles.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(38.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(46.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "No se encontraron archivos",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Los archivos completados aparecerán aquí para instalarlos o abrirlos.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredFiles, key = { it.absolutePath }) { item ->
                    val fileIcon = when {
                        item.isApk -> Icons.Rounded.Android
                        item.extension in setOf("zip", "rar", "7z", "tar", "gz") -> Icons.Rounded.FolderZip
                        else -> Icons.Rounded.Description
                    }
                    val iconTint = if (item.isApk) colors.secondary else colors.primary

                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        contentPadding = PaddingValues(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(iconTint.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = fileIcon,
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(26.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "${Formatters.formatBytes(item.sizeBytes)}  •  ${item.extension.uppercase().ifBlank { "ARCHIVO" }}  •  ${Formatters.formatDateTime(item.lastModifiedMillis)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            NexoraButton(
                                text = if (item.isApk) "Instalar" else "Abrir",
                                icon = if (item.isApk) Icons.Rounded.InstallMobile else Icons.Rounded.OpenInNew,
                                style = NexoraButtonStyle.PRIMARY,
                                onClick = { onOpenOrInstall(item) },
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            NexoraButton(
                                text = "Eliminar",
                                icon = Icons.Rounded.Delete,
                                style = NexoraButtonStyle.DANGER,
                                onClick = { filePendingDelete = item },
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
