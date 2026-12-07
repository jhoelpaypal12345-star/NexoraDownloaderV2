package com.nexora.downloader.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material.icons.rounded.Download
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.nexora.downloader.ui.theme.LocalNexoraColors

@Composable
fun RemoteNumpadDialog(
    initialCode: String,
    onSubmitCode: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalNexoraColors.current
    var code by remember { mutableStateOf(initialCode.filter { it.isDigit() }) }

    Dialog(onDismissRequest = onDismiss) {
        GlassCard(
            modifier = Modifier.width(380.dp),
            cornerRadius = 24.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Teclado numérico AFTVnews",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.primaryContainer.copy(alpha = 0.65f))
                        .padding(vertical = 14.dp, horizontal = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = code.ifEmpty { "Introduce el código" },
                        style = MaterialTheme.typography.headlineMedium.copy(
                            letterSpacing = 4.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (code.isEmpty()) colors.textMuted else colors.primary
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )

                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        row.forEach { digit ->
                            NexoraButton(
                                text = digit,
                                style = NexoraButtonStyle.GHOST,
                                onClick = { if (code.length < 9) code += digit },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 14.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NexoraButton(
                        text = "Limpiar",
                        style = NexoraButtonStyle.DANGER,
                        onClick = { code = "" },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 14.dp)
                    )
                    NexoraButton(
                        text = "0",
                        style = NexoraButtonStyle.GHOST,
                        onClick = { if (code.length < 9) code += "0" },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 14.dp)
                    )
                    NexoraButton(
                        text = "",
                        icon = Icons.Rounded.Backspace,
                        style = NexoraButtonStyle.SECONDARY,
                        onClick = { if (code.isNotEmpty()) code = code.dropLast(1) },
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 14.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NexoraButton(
                        text = "Cerrar",
                        style = NexoraButtonStyle.GHOST,
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    )
                    NexoraButton(
                        text = "Resolver",
                        icon = Icons.Rounded.Download,
                        style = NexoraButtonStyle.PRIMARY,
                        enabled = code.length >= 4,
                        onClick = { onSubmitCode(code) },
                        modifier = Modifier.weight(1.3f)
                    )
                }
            }
        }
    }
}
