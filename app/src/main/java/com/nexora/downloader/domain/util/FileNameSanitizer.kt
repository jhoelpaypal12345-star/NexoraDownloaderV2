package com.nexora.downloader.domain.util

import java.net.URI
import java.net.URLDecoder
import java.util.Locale

object FileNameSanitizer {

    private val ILLEGAL_CHARS = Regex("[\\\\/:*?\"<>|\\p{Cntrl}]")
    private val MULTIPLE_DOTS = Regex("\\.{2,}")
    private val CONTENT_DISPOSITION_STAR = Regex("filename\\*\\s*=\\s*(?:UTF-8''|utf-8'')([^;\\r\\n]+)")
    private val CONTENT_DISPOSITION_PLAIN = Regex("filename\\s*=\\s*\"?([^\";\\r\\n]+)\"?")
    private const val MAX_FILENAME_LENGTH = 120

    private val MIME_TO_EXT = mapOf(
        "application/vnd.android.package-archive" to "apk",
        "application/zip" to "zip",
        "application/x-zip-compressed" to "zip",
        "application/pdf" to "pdf",
        "application/x-rar-compressed" to "rar",
        "application/x-7z-compressed" to "7z",
        "application/gzip" to "gz",
        "video/mp4" to "mp4",
        "video/x-matroska" to "mkv",
        "audio/mpeg" to "mp3",
        "image/png" to "png",
        "image/jpeg" to "jpg",
        "text/plain" to "txt",
        "application/json" to "json"
    )

    fun extractFromContentDisposition(header: String?): String? {
        if (header.isNullOrBlank()) return null
        val utf8Match = CONTENT_DISPOSITION_STAR.find(header)?.groupValues?.getOrNull(1)
        if (!utf8Match.isNullOrBlank()) {
            return runCatching { URLDecoder.decode(utf8Match.trim(), "UTF-8") }.getOrNull()
        }
        return CONTENT_DISPOSITION_PLAIN.find(header)?.groupValues?.getOrNull(1)?.trim()
    }

    fun resolveSafeFileName(
        url: String,
        contentDisposition: String? = null,
        mimeType: String? = null
    ): String {
        val fromHeader = extractFromContentDisposition(contentDisposition)
        val fromUrl = runCatching {
            val path = URI(url).path ?: ""
            val segment = path.substringAfterLast('/')
            if (segment.isNotBlank()) URLDecoder.decode(segment, "UTF-8") else null
        }.getOrNull()

        val rawCandidate = when {
            !fromHeader.isNullOrBlank() -> fromHeader
            !fromUrl.isNullOrBlank() -> fromUrl
            else -> "nexora_download_${System.currentTimeMillis()}"
        }

        var sanitized = sanitize(rawCandidate)

        // Append inferred extension if missing
        if (!sanitized.contains('.')) {
            val ext = inferExtensionFromMime(mimeType)
            if (ext != null) {
                sanitized = "$sanitized.$ext"
            }
        }
        return sanitized
    }

    fun sanitize(rawName: String): String {
        // Strip any path segments to prevent directory traversal
        val base = rawName
            .replace('\\', '/')
            .substringAfterLast('/')
            .trim()

        var clean = ILLEGAL_CHARS.replace(base, "_")
            .replace(MULTIPLE_DOTS, ".")
            .trimStart('.')
            .trim()

        if (clean.isBlank() || clean == "." || clean == "..") {
            clean = "download_${System.currentTimeMillis()}.bin"
        }

        if (clean.length > MAX_FILENAME_LENGTH) {
            val dotIndex = clean.lastIndexOf('.')
            clean = if (dotIndex > 0 && clean.length - dotIndex <= 10) {
                val ext = clean.substring(dotIndex)
                clean.substring(0, MAX_FILENAME_LENGTH - ext.length) + ext
            } else {
                clean.substring(0, MAX_FILENAME_LENGTH)
            }
        }
        return clean
    }

    fun inferExtensionFromMime(mimeType: String?): String? {
        if (mimeType.isNullOrBlank()) return null
        val baseMime = mimeType.substringBefore(';').trim().lowercase(Locale.ROOT)
        return MIME_TO_EXT[baseMime]
    }
}
