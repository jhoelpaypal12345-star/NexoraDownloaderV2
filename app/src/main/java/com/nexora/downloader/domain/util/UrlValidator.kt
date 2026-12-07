package com.nexora.downloader.domain.util

import java.net.URI
import java.util.Locale

object UrlValidator {

    private val ALLOWED_SCHEMES = setOf("http", "https")
    private val BLOCKED_PREFIXES = listOf("javascript:", "data:", "file:", "content:", "intent:", "vbscript:")

    fun normalizeAndValidate(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        val lower = trimmed.lowercase(Locale.ROOT)
        if (BLOCKED_PREFIXES.any { lower.startsWith(it) }) {
            return null
        }

        val candidate = if (lower.startsWith("http://") || lower.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }

        return try {
            val uri = URI(candidate)
            val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
            if (scheme !in ALLOWED_SCHEMES) return null

            val host = uri.host ?: return null
            if (host.isBlank() || (!host.contains('.') && !host.equals("localhost", ignoreCase = true))) {
                return null
            }
            if (trimmed.any { it.isWhitespace() }) {
                return null
            }
            uri.toASCIIString()
        } catch (_: Exception) {
            null
        }
    }

    fun isSafeUrl(url: String): Boolean = normalizeAndValidate(url) != null
}
