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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nexora.downloader.data.db.FavoriteEntity
import com.nexora.downloader.ui.components.GlassCard
import com.nexora.downloader.ui.components.NexoraButton
import com.nexora.downloader.ui.components.NexoraButtonStyle
import com.nexora.downloader.ui.theme.LocalNexoraColors

@Composable
fun FavoritesScreen(
    favorites: List<FavoriteEntity>,
    onAddFavorite: (title: String, target: String) -> Unit,
    onDownloadFavorite: (FavoriteEntity) -> Unit,
    onOpenFavoriteInBrowser: (FavoriteEntity) -> Unit,
    onDeleteFavorite: (Long) -> Unit
) {
    val colors = LocalNexoraColors.current
    var showAddDialog by remember { mutableStateOf(false) }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var target by remember { mutableStateOf("") }

        Dialog(onDismissRequest = { showAddDialog = false }) {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Nuevo favorito",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Nombre (opcional)") },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.focusRing,
                            unfocusedBorderColor = colors.glassBorder
                        )
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = target,
                        onValueChange = { target = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Código AFTVnews o URL directa") },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.focusRing,
                            unfocusedBorderColor = colors.glassBorder
                        )
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        NexoraButton(
                            text = "Cancelar",
                            style = NexoraButtonStyle.GHOST,
                            onClick = { showAddDialog = false }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        NexoraButton(
                            text = "Guardar",
                            icon = Icons.Rounded.Add,
                            style = NexoraButtonStyle.PRIMARY,
                            enabled = target.isNotBlank(),
                            onClick = {
                                onAddFavorite(title, target)
                                showAddDialog = false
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
                    text = "Favoritos",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Guarda tus códigos numéricos AFTVnews y enlaces frecuentes",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }

            NexoraButton(
                text = "Añadir favorito",
                icon = Icons.Rounded.Add,
                style = NexoraButtonStyle.PRIMARY,
                onClick = { showAddDialog = true }
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        if (favorites.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(38.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(46.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Sin favoritos guardados",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Pulsa \"Añadir favorito\" o guarda cualquier código/enlace desde Inicio o el Navegador.",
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
                items(favorites, key = { it.id }) { fav ->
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
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        (if (fav.isCode) colors.secondary else colors.primary).copy(alpha = 0.14f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (fav.isCode) Icons.Rounded.Pin else Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = if (fav.isCode) colors.secondary else colors.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = fav.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = if (fav.isCode) "Código AFTVnews: ${fav.target}" else fav.target,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            NexoraButton(
                                text = "Descargar",
                                icon = Icons.Rounded.Download,
                                style = NexoraButtonStyle.PRIMARY,
                                onClick = { onDownloadFavorite(fav) },
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            NexoraButton(
                                text = "Abrir",
                                icon = Icons.Rounded.Language,
                                style = NexoraButtonStyle.SECONDARY,
                                onClick = { onOpenFavoriteInBrowser(fav) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            NexoraButton(
                                text = "",
                                icon = Icons.Rounded.Delete,
                                style = NexoraButtonStyle.DANGER,
                                onClick = { onDeleteFavorite(fav.id) },
                                contentPadding = PaddingValues(10.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
