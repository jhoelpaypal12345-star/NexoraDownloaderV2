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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nexora.downloader.ui.theme.LocalNexoraColors

enum class NexoraButtonStyle {
    PRIMARY,
    SECONDARY,
    GHOST,
    DANGER
}

@Composable
fun NexoraButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    style: NexoraButtonStyle = NexoraButtonStyle.PRIMARY,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
) {
    val colors = LocalNexoraColors.current
    var isFocused by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isFocused && enabled) 1.04f else 1.0f,
        animationSpec = tween(130),
        label = "nexoraBtnScale"
    )

    val baseBg = when (style) {
        NexoraButtonStyle.PRIMARY -> colors.primary
        NexoraButtonStyle.SECONDARY -> colors.primaryContainer
        NexoraButtonStyle.GHOST -> colors.glassSurface
        NexoraButtonStyle.DANGER -> colors.danger.copy(alpha = 0.14f)
    }

    val focusedBg = when (style) {
        NexoraButtonStyle.PRIMARY -> colors.primary
        NexoraButtonStyle.SECONDARY -> colors.primary
        NexoraButtonStyle.GHOST -> colors.primaryContainer
        NexoraButtonStyle.DANGER -> colors.danger
    }

    val bgColor by animateColorAsState(
        targetValue = if (!enabled) colors.trackBackground else if (isFocused) focusedBg else baseBg,
        animationSpec = tween(130),
        label = "nexoraBtnBg"
    )

    val contentColor = when {
        !enabled -> colors.textMuted
        isFocused && style != NexoraButtonStyle.GHOST -> Color.White
        style == NexoraButtonStyle.PRIMARY -> colors.onPrimary
        style == NexoraButtonStyle.SECONDARY -> colors.primary
        style == NexoraButtonStyle.DANGER -> colors.danger
        else -> colors.textPrimary
    }

    val borderColor = when {
        isFocused && enabled -> if (style == NexoraButtonStyle.DANGER) colors.danger else colors.focusRing
        style == NexoraButtonStyle.GHOST -> colors.glassBorder
        style == NexoraButtonStyle.DANGER -> colors.danger.copy(alpha = 0.4f)
        else -> Color.Transparent
    }

    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(bgColor)
            .border(BorderStroke(if (isFocused) 2.5.dp else 1.dp, borderColor), shape)
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .focusable(enabled = enabled)
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            if (text.isNotEmpty()) {
                Spacer(modifier = Modifier.width(8.dp))
            }
        }
        if (text.isNotEmpty()) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = contentColor,
                maxLines = 1
            )
        }
    }
}
