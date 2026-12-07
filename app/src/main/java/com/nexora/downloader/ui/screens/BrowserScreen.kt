package com.nexora.downloader.ui.screens

import android.annotation.SuppressLint
import android.net.http.SslError
import android.webkit.SslErrorHandler
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.nexora.downloader.domain.util.FileNameSanitizer
import com.nexora.downloader.domain.util.UrlValidator
import com.nexora.downloader.network.HttpClientFactory
import com.nexora.downloader.ui.components.GlassCard
import com.nexora.downloader.ui.components.NexoraButton
import com.nexora.downloader.ui.components.NexoraButtonStyle
import com.nexora.downloader.ui.theme.LocalNexoraColors
import java.util.Locale

private val BROWSER_DOWNLOAD_EXTENSIONS = setOf(
    "apk", "apks", "xapk", "zip", "rar", "7z", "pdf", "mp4", "mkv", "mp3", "iso", "bin", "tar", "gz"
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(
    currentUrl: String,
    homeUrl: String,
    onUrlUpdated: (String) -> Unit,
    onDownloadDetected: (url: String, suggestedName: String?, mimeType: String?) -> Unit,
    onBookmarkUrl: (String) -> Unit,
    onSslError: (String) -> Unit
) {
    val colors = LocalNexoraColors.current
    var addressInput by remember(currentUrl) { mutableStateOf(currentUrl) }
    var loadProgress by remember { mutableIntStateOf(100) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    LaunchedEffect(currentUrl) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (wv.url != currentUrl && UrlValidator.isSafeUrl(currentUrl)) {
            wv.loadUrl(currentUrl)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.stopLoading()
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    fun navigateAddressBar() {
        val normalized = UrlValidator.normalizeAndValidate(addressInput)
        if (normalized != null) {
            onUrlUpdated(normalized)
            webViewRef?.loadUrl(normalized)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // D-Pad Friendly Browser Toolbar
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 18.dp,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NexoraButton(
                    text = "",
                    icon = Icons.Rounded.ArrowBack,
                    style = NexoraButtonStyle.GHOST,
                    onClick = { webViewRef?.let { if (it.canGoBack()) it.goBack() } },
                    contentPadding = PaddingValues(12.dp)
                )
                NexoraButton(
                    text = "",
                    icon = Icons.Rounded.ArrowForward,
                    style = NexoraButtonStyle.GHOST,
                    onClick = { webViewRef?.let { if (it.canGoForward()) it.goForward() } },
                    contentPadding = PaddingValues(12.dp)
                )
                NexoraButton(
                    text = "",
                    icon = Icons.Rounded.Refresh,
                    style = NexoraButtonStyle.GHOST,
                    onClick = { webViewRef?.reload() },
                    contentPadding = PaddingValues(12.dp)
                )
                NexoraButton(
                    text = "",
                    icon = Icons.Rounded.Home,
                    style = NexoraButtonStyle.GHOST,
                    onClick = {
                        addressInput = homeUrl
                        onUrlUpdated(homeUrl)
                        webViewRef?.loadUrl(homeUrl)
                    },
                    contentPadding = PaddingValues(12.dp)
                )

                OutlinedTextField(
                    value = addressInput,
                    onValueChange = { addressInput = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                    placeholder = { Text("https://...", color = colors.textMuted) },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.focusRing,
                        unfocusedBorderColor = colors.glassBorder,
                        focusedContainerColor = colors.glassSurfaceElevated,
                        unfocusedContainerColor = colors.glassSurfaceElevated
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { navigateAddressBar() })
                )

                NexoraButton(
                    text = "Ir",
                    style = NexoraButtonStyle.PRIMARY,
                    onClick = { navigateAddressBar() },
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
                )

                // Remote scroll helpers for TV D-Pad
                NexoraButton(
                    text = "",
                    icon = Icons.Rounded.ArrowUpward,
                    style = NexoraButtonStyle.SECONDARY,
                    onClick = { webViewRef?.scrollBy(0, -320) },
                    contentPadding = PaddingValues(12.dp)
                )
                NexoraButton(
                    text = "",
                    icon = Icons.Rounded.ArrowDownward,
                    style = NexoraButtonStyle.SECONDARY,
                    onClick = { webViewRef?.scrollBy(0, 320) },
                    contentPadding = PaddingValues(12.dp)
                )
                NexoraButton(
                    text = "",
                    icon = Icons.Rounded.BookmarkAdd,
                    style = NexoraButtonStyle.GHOST,
                    onClick = { onBookmarkUrl(addressInput) },
                    contentPadding = PaddingValues(12.dp)
                )
            }
        }

        if (loadProgress in 1..99) {
            LinearProgressIndicator(
                progress = { loadProgress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(50)),
                color = colors.primary,
                trackColor = colors.trackBackground
            )
        }

        // Embedded WebView Surface
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            cornerRadius = 18.dp,
            contentPadding = PaddingValues(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
            ) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            isFocusable = true
                            isFocusableInTouchMode = true
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                useWideViewPort = true
                                loadWithOverviewMode = true
                                builtInZoomControls = false
                                displayZoomControls = false
                                allowFileAccess = false
                                allowContentAccess = false
                                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                userAgentString = HttpClientFactory.USER_AGENT
                            }

                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    loadProgress = newProgress
                                }
                            }

                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val targetUrl = request?.url?.toString() ?: return false
                                    if (!UrlValidator.isSafeUrl(targetUrl)) {
                                        return true
                                    }
                                    val ext = targetUrl
                                        .substringBefore('?')
                                        .substringBefore('#')
                                        .substringAfterLast('/', "")
                                        .substringAfterLast('.', "")
                                        .lowercase(Locale.ROOT)
                                    if (ext in BROWSER_DOWNLOAD_EXTENSIONS) {
                                        val name = FileNameSanitizer.resolveSafeFileName(url = targetUrl)
                                        onDownloadDetected(targetUrl, name, null)
                                        return true
                                    }
                                    addressInput = targetUrl
                                    onUrlUpdated(targetUrl)
                                    return false
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    if (!url.isNullOrBlank()) {
                                        addressInput = url
                                        onUrlUpdated(url)
                                    }
                                }

                                override fun onReceivedSslError(
                                    view: WebView?,
                                    handler: SslErrorHandler?,
                                    error: SslError?
                                ) {
                                    // Strict HTTPS certificate validation: never bypass invalid SSL certs
                                    handler?.cancel()
                                    onSslError("Certificado HTTPS no válido bloqueado por seguridad.")
                                }
                            }

                            setDownloadListener { url, _, contentDisposition, mimetype, _ ->
                                if (UrlValidator.isSafeUrl(url)) {
                                    val guessed = FileNameSanitizer.resolveSafeFileName(
                                        url = url,
                                        contentDisposition = contentDisposition,
                                        mimeType = mimetype
                                    ).ifBlank {
                                        URLUtil.guessFileName(url, contentDisposition, mimetype)
                                    }
                                    onDownloadDetected(url, guessed, mimetype)
                                }
                            }

                            webViewRef = this
                            val initial = UrlValidator.normalizeAndValidate(currentUrl) ?: homeUrl
                            loadUrl(initial)
                        }
                    }
                )
            }
        }
    }
}
