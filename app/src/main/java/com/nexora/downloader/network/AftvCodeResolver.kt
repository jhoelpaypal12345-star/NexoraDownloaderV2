package com.nexora.downloader.network

import com.nexora.downloader.domain.model.ResolvedTarget
import com.nexora.downloader.domain.util.FileNameSanitizer
import com.nexora.downloader.domain.util.InputClassifier
import com.nexora.downloader.domain.util.UrlValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.Locale

class AftvCodeResolver(private val client: OkHttpClient) {

    private val metaRefreshRegex = Regex(
        """<meta[^>]*http-equiv\s*=\s*["']?refresh["']?[^>]*content\s*=\s*["'](\d+)\s*;\s*url=([^"'>]+)["']""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val metaRefreshAltRegex = Regex(
        """<meta[^>]*content\s*=\s*["'](\d+)\s*;\s*url=([^"'>]+)["'][^>]*http-equiv\s*=\s*["']?refresh["']?""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val jsLocationRegex = Regex(
        """(?:window\.)?location(?:\.href)?\s*=\s*["'](https?://[^"']+)["']""",
        RegexOption.IGNORE_CASE
    )
    private val anchorLinkRegex = Regex(
        """<a[^>]*href\s*=\s*["'](https?://(?!go\.aftvnews\.com)[^"']+)["']""",
        RegexOption.IGNORE_CASE
    )

    private val downloadableExtensions = setOf(
        "apk", "apks", "xapk", "zip", "rar", "7z", "tar", "gz", "pdf",
        "mp4", "mkv", "avi", "mp3", "flac", "wav", "jpg", "jpeg", "png",
        "webp", "bin", "iso", "img", "txt", "json", "xml", "csv", "doc", "docx", "m3u", "m3u8"
    )

    suspend fun resolveAftvCode(
        code: String,
        onStatusUpdate: (String) -> Unit = {}
    ): Result<ResolvedTarget> = withContext(Dispatchers.IO) {
        runCatching {
            val shortUrl = InputClassifier.buildAftvUrl(code)
            onStatusUpdate("Conectando con go.aftvnews.com/$code...")

            val request = Request.Builder()
                .url(shortUrl)
                .get()
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IOException("Código $code no encontrado o no disponible (HTTP ${response.code}).")
                }

                val finalUrl = response.request.url.toString()
                val contentType = response.header("Content-Type")?.lowercase(Locale.ROOT) ?: ""
                val contentDisposition = response.header("Content-Disposition")
                val contentLength = response.header("Content-Length")?.toLongOrNull() ?: -1L

                // Case 1: Server redirected directly via HTTP 301/302 away from go.aftvnews.com
                if (!finalUrl.contains("go.aftvnews.com", ignoreCase = true)) {
                    val safeUrl = UrlValidator.normalizeAndValidate(finalUrl)
                        ?: throw IOException("La redirección devolvió una URL no permitida.")
                    return@runCatching buildResolvedTarget(
                        originalInput = code,
                        aftvCode = code,
                        resolvedUrl = safeUrl,
                        contentType = contentType,
                        contentDisposition = contentDisposition,
                        contentLength = contentLength
                    )
                }

                // Case 2: go.aftvnews.com returned an HTML interstitial countdown page
                val html = response.body?.string().orEmpty()
                val extracted = extractRedirectFromHtml(html)
                    ?: throw IOException("El código $code no contiene un enlace de destino válido.")

                val (delaySeconds, targetUrlRaw) = extracted
                val safeTargetUrl = UrlValidator.normalizeAndValidate(targetUrlRaw)
                    ?: throw IOException("El destino del código $code no es una URL segura.")

                // Respect the service's redirect delay (capped at 10s for UX responsiveness)
                val waitSecs = delaySeconds.coerceIn(0, 10)
                if (waitSecs > 0) {
                    for (remaining in waitSecs downTo 1) {
                        onStatusUpdate("Redirigiendo a destino en ${remaining}s...")
                        delay(1000L)
                    }
                }

                // Probe destination metadata so we know if it's a direct file or web page
                probeTarget(
                    originalInput = code,
                    aftvCode = code,
                    url = safeTargetUrl
                )
            }
        }
    }

    suspend fun probeTarget(
        originalInput: String,
        aftvCode: String?,
        url: String
    ): ResolvedTarget = withContext(Dispatchers.IO) {
        val safeUrl = UrlValidator.normalizeAndValidate(url)
            ?: throw IOException("URL no válida: $url")

        // Try lightweight HEAD first; fall back to Range 0-0 GET if HEAD is disallowed (405/403)
        val headRequest = Request.Builder().url(safeUrl).head().build()
        val probed = runCatching {
            client.newCall(headRequest).execute().use { resp ->
                if (resp.isSuccessful) {
                    Triple(
                        resp.request.url.toString(),
                        resp.header("Content-Type"),
                        Pair(resp.header("Content-Disposition"), resp.header("Content-Length")?.toLongOrNull() ?: -1L)
                    )
                } else {
                    null
                }
            }
        }.getOrNull()

        if (probed != null) {
            return@withContext buildResolvedTarget(
                originalInput = originalInput,
                aftvCode = aftvCode,
                resolvedUrl = probed.first,
                contentType = probed.second,
                contentDisposition = probed.third.first,
                contentLength = probed.third.second
            )
        }

        // Fallback: minimal GET with Range: bytes=0-0
        val rangeRequest = Request.Builder()
            .url(safeUrl)
            .header("Range", "bytes=0-0")
            .get()
            .build()

        runCatching {
            client.newCall(rangeRequest).execute().use { resp ->
                val finalUrl = resp.request.url.toString()
                val ct = resp.header("Content-Type")
                val cd = resp.header("Content-Disposition")
                val totalFromRange = resp.header("Content-Range")
                    ?.substringAfter('/', "")
                    ?.toLongOrNull()
                val cl = totalFromRange ?: resp.header("Content-Length")?.toLongOrNull() ?: -1L
                buildResolvedTarget(
                    originalInput = originalInput,
                    aftvCode = aftvCode,
                    resolvedUrl = finalUrl,
                    contentType = ct,
                    contentDisposition = cd,
                    contentLength = cl
                )
            }
        }.getOrElse {
            // If probe fails (e.g., server rejects HEAD/Range), still allow download engine to attempt GET
            buildResolvedTarget(
                originalInput = originalInput,
                aftvCode = aftvCode,
                resolvedUrl = safeUrl,
                contentType = null,
                contentDisposition = null,
                contentLength = -1L
            )
        }
    }

    private fun extractRedirectFromHtml(html: String): Pair<Int, String>? {
        val metaMatch = metaRefreshRegex.find(html) ?: metaRefreshAltRegex.find(html)
        if (metaMatch != null) {
            val seconds = metaMatch.groupValues[1].toIntOrNull() ?: 5
            val url = metaMatch.groupValues[2].trim().replace("&amp;", "&")
            return Pair(seconds, url)
        }

        val jsMatch = jsLocationRegex.find(html)
        if (jsMatch != null) {
            return Pair(3, jsMatch.groupValues[1].trim().replace("&amp;", "&"))
        }

        val anchorMatch = anchorLinkRegex.find(html)
        if (anchorMatch != null) {
            return Pair(3, anchorMatch.groupValues[1].trim().replace("&amp;", "&"))
        }

        return null
    }

    private fun buildResolvedTarget(
        originalInput: String,
        aftvCode: String?,
        resolvedUrl: String,
        contentType: String?,
        contentDisposition: String?,
        contentLength: Long
    ): ResolvedTarget {
        val lowerMime = contentType?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT) ?: ""
        val pathExt = resolvedUrl
            .substringBefore('?')
            .substringBefore('#')
            .substringAfterLast('/', "")
            .substringAfterLast('.', "")
            .lowercase(Locale.ROOT)

        val hasAttachmentHeader = contentDisposition?.contains("attachment", ignoreCase = true) == true
        val isHtml = lowerMime == "text/html" || lowerMime == "application/xhtml+xml"
        val isDownloadableExt = pathExt in downloadableExtensions
        val isWebPage = isHtml && !hasAttachmentHeader && !isDownloadableExt

        val suggestedName = if (!isWebPage) {
            FileNameSanitizer.resolveSafeFileName(
                url = resolvedUrl,
                contentDisposition = contentDisposition,
                mimeType = contentType
            )
        } else {
            null
        }

        return ResolvedTarget(
            originalInput = originalInput,
            resolvedUrl = resolvedUrl,
            aftvCode = aftvCode,
            suggestedFileName = suggestedName,
            contentType = contentType,
            contentLength = contentLength,
            isWebPage = isWebPage
        )
    }
}
