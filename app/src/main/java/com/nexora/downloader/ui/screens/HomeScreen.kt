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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexora.downloader.data.db.DownloadEntity
import com.nexora.downloader.data.db.FavoriteEntity
import com.nexora.downloader.domain.model.InputType
import com.nexora.downloader.domain.model.NavDestination
import com.nexora.downloader.domain.util.InputClassifier
import com.nexora.downloader.ui.components.GlassCard
import com.nexora.downloader.ui.components.NexoraButton
import com.nexora.downloader.ui.components.NexoraButtonStyle
import com.nexora.downloader.ui.components.RemoteNumpadDialog
import com.nexora.downloader.ui.theme.LocalNexoraColors

@Composable
fun HomeScreen(
    input: String,
    isResolving: Boolean,
    resolvingStatus: String?,
    activeDownloadsCount: Int,
    favorites: List<FavoriteEntity>,
    recentDownloads: List<DownloadEntity>,
    onInputChange: (String) -> Unit,
    onSubmitDownload: (String) -> Unit,
    onOpenInBrowser: (String) -> Unit,
    onSaveFavorite: (String) -> Unit,
    onNavigate: (NavDestination) -> Unit
) {
    val colors = LocalNexoraColors.current
    var showNumpad by remember { mutableStateOf(false) }

    val classified = remember(input) { InputClassifier.classify(input) }

    if (showNumpad) {
        RemoteNumpadDialog(
            initialCode = input,
            onSubmitCode = { code ->
                showNumpad = false
                onInputChange(code)
                onSubmitDownload(code)
            },
            onDismiss = { showNumpad = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 32.dp, vertical = 26.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Nexora Downloader",
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Descarga archivos mediante enlaces directos o códigos numéricos AFTVnews.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textSecondary
                )
            }

            if (activeDownloadsCount > 0) {
                NexoraButton(
                    text = "$activeDownloadsCount activas",
                    icon = Icons.Rounded.Download,
                    style = NexoraButtonStyle.SECONDARY,
                    onClick = { onNavigate(NavDestination.DOWNLOADS) }
                )
            }
        }

        // Main Input Glass Card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            contentPadding = PaddingValues(26.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Código numérico o enlace directo",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )

                    // Live auto-detection pill
                    val (badgeText, badgeColor, badgeIcon) = when {
                        input.isBlank() -> Triple("Detección automática", colors.textMuted, Icons.Rounded.Link)
                        classified is InputType.AftvCode -> Triple(
                            "Código AFTVnews: ${classified.code}",
                            colors.secondary,
                            Icons.Rounded.Pin
                        )
                        classified is InputType.DirectUrl -> Triple(
                            "URL directa detectada",
                            colors.primary,
                            Icons.Rounded.Link
                        )
                        else -> Triple("Formato no reconocido", colors.warning, Icons.Rounded.Link)
                    }

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(badgeColor.copy(alpha = 0.14f))
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = badgeColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = input,
                    onValueChange = onInputChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleLarge.copy(color = colors.textPrimary),
                    placeholder = {
                        Text(
                            text = "Ej: 28907 o https://servidor.com/archivo.apk",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textMuted
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.focusRing,
                        unfocusedBorderColor = colors.glassBorder,
                        focusedContainerColor = colors.glassSurfaceElevated,
                        unfocusedContainerColor = colors.glassSurfaceElevated,
                        cursorColor = colors.primary
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(
                        onGo = { onSubmitDownload(input) },
                        onDone = { onSubmitDownload(input) }
                    )
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NexoraButton(
                        text = if (isResolving) "Resolviendo..." else "Descargar",
                        icon = Icons.Rounded.Download,
                        style = NexoraButtonStyle.PRIMARY,
                        enabled = !isResolving && input.isNotBlank(),
                        onClick = { onSubmitDownload(input) },
                        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 14.dp)
                    )

                    NexoraButton(
                        text = "Teclado numérico",
                        icon = Icons.Rounded.Dialpad,
                        style = NexoraButtonStyle.SECONDARY,
                        enabled = !isResolving,
                        onClick = { showNumpad = true },
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
                    )

                    NexoraButton(
                        text = "Navegador",
                        icon = Icons.Rounded.Language,
                        style = NexoraButtonStyle.GHOST,
                        enabled = !isResolving && input.isNotBlank(),
                        onClick = { onOpenInBrowser(input) },
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
                    )

                    NexoraButton(
                        text = "Favorito",
                        icon = Icons.Rounded.BookmarkAdd,
                        style = NexoraButtonStyle.GHOST,
                        enabled = input.isNotBlank(),
                        onClick = { onSaveFavorite(input) },
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp)
                    )

                    if (input.isNotBlank()) {
                        NexoraButton(
                            text = "",
                            icon = Icons.Rounded.Clear,
                            style = NexoraButtonStyle.GHOST,
                            onClick = { onInputChange("") },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                        )
                    }
                }

                if (isResolving && resolvingStatus != null) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.primaryContainer.copy(alpha = 0.6f))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = colors.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = resolvingStatus,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary
                        )
                    }
                }
            }
        }

        // Quick Favorites Row
        if (favorites.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Acceso rápido a favoritos",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                    NexoraButton(
                        text = "Ver todos",
                        style = NexoraButtonStyle.GHOST,
                        onClick = { onNavigate(NavDestination.FAVORITES) },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    favorites.take(4).forEach { fav ->
                        GlassCard(
                            modifier = Modifier.weight(1f),
                            cornerRadius = 18.dp,
                            contentPadding = PaddingValues(16.dp),
                            onClick = {
                                onInputChange(fav.target)
                                onSubmitDownload(fav.target)
                            }
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (fav.isCode) Icons.Rounded.Pin else Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = fav.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = fav.target,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Downloads Overview
        if (recentDownloads.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Actividad reciente",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                    NexoraButton(
                        text = "Historial",
                        style = NexoraButtonStyle.GHOST,
                        onClick = { onNavigate(NavDestination.HISTORY) },
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    recentDownloads.take(3).forEach { item ->
                        GlassCard(
                            modifier = Modifier.weight(1f),
                            cornerRadius = 18.dp,
                            contentPadding = PaddingValues(16.dp),
                            onClick = { onNavigate(NavDestination.FILES) }
                        ) {
                            Column {
                                Text(
                                    text = item.fileName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.aftvCode?.let { "Código $it" } ?: item.resolvedUrl,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
