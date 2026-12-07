package com.nexora.downloader.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nexora.downloader.ui.theme.LocalNexoraColors

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalNexoraColors.current
    var isFocused by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isFocused && onClick != null) 1.02f else 1.0f,
        animationSpec = tween(durationMillis = 140),
        label = "glassCardScale"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isFocused && onClick != null) colors.focusRing else colors.glassBorder,
        animationSpec = tween(durationMillis = 140),
        label = "glassCardBorder"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val borderWidth = if (isFocused && onClick != null) 2.5.dp else 1.dp

    val interactiveModifier = if (onClick != null) {
        Modifier
            .onFocusChanged { isFocused = it.isFocused }
            .clickable(onClick = onClick)
            .focusable()
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        if (isFocused && onClick != null) colors.glassSurfaceElevated else colors.glassSurface,
                        colors.glassSurface
                    )
                )
            )
            .border(BorderStroke(borderWidth, borderColor), shape)
            .then(interactiveModifier)
            .padding(contentPadding),
        content = content
    )
}
