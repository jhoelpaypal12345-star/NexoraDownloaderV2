package com.nexora.downloader.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexora.downloader.domain.model.NavDestination
import com.nexora.downloader.ui.theme.LocalNexoraColors

@Composable
fun NavigationSidebar(
    currentDestination: NavDestination,
    activeDownloadCount: Int,
    onSelect: (NavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalNexoraColors.current

    Column(
        modifier = modifier
            .width(236.dp)
            .fillMaxHeight()
            .background(colors.sidebarBackground)
            .border(
                width = 1.dp,
                color = colors.glassBorder
            )
            .padding(horizontal = 16.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            // Brand header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(colors.primary, colors.secondary)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "NEXORA",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.2.sp
                        ),
                        color = colors.textPrimary
                    )
                    Text(
                        text = "TV Downloader",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            NavDestination.entries.forEach { destination ->
                val badge = if (destination == NavDestination.DOWNLOADS && activeDownloadCount > 0) {
                    activeDownloadCount
                } else {
                    0
                }
                SidebarNavItem(
                    destination = destination,
                    selected = destination == currentDestination,
                    badgeCount = badge,
                    onClick = { onSelect(destination) }
                )
                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        // Minimal version footer
        Text(
            text = "v1.0.0  •  Privado y sin anuncios",
            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
            color = colors.textMuted,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
    }
}

@Composable
private fun SidebarNavItem(
    destination: NavDestination,
    selected: Boolean,
    badgeCount: Int,
    onClick: () -> Unit
) {
    val colors = LocalNexoraColors.current
    var isFocused by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.03f else 1.0f,
        animationSpec = tween(120),
        label = "navItemScale"
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            isFocused -> colors.primary
            selected -> colors.primaryContainer
            else -> Color.Transparent
        },
        animationSpec = tween(120),
        label = "navItemBg"
    )
    val contentColor = when {
        isFocused -> colors.onPrimary
        selected -> colors.primary
        else -> colors.textSecondary
    }
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(shape)
            .background(bgColor)
            .border(
                BorderStroke(
                    width = if (isFocused) 2.dp else 0.dp,
                    color = if (isFocused) colors.focusRing else Color.Transparent
                ),
                shape
            )
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .focusable()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = iconFor(destination),
            contentDescription = destination.label,
            tint = contentColor,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = destination.label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected || isFocused) FontWeight.Bold else FontWeight.Medium
            ),
            color = contentColor,
            modifier = Modifier.weight(1f),
            maxLines = 1
        )
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isFocused) Color.White else colors.primary)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeCount.toString(),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isFocused) colors.primary else colors.onPrimary
                )
            }
        }
    }
}

private fun iconFor(destination: NavDestination): ImageVector = when (destination) {
    NavDestination.HOME -> Icons.Rounded.Home
    NavDestination.BROWSER -> Icons.Rounded.Language
    NavDestination.DOWNLOADS -> Icons.Rounded.Download
    NavDestination.FILES -> Icons.Rounded.Folder
    NavDestination.HISTORY -> Icons.Rounded.History
    NavDestination.FAVORITES -> Icons.Rounded.Star
    NavDestination.SETTINGS -> Icons.Rounded.Settings
}
