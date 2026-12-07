package com.nexora.downloader.domain.util

import com.nexora.downloader.domain.model.InputType

object InputClassifier {

    private val NUMERIC_CODE_REGEX = Regex("^\\d{4,9}$")

    fun classify(rawInput: String): InputType {
        val cleaned = rawInput.trim()
        if (cleaned.isEmpty()) {
            return InputType.Invalid("Introduce un código numérico de AFTVnews o una URL directa.")
        }

        // Remove spaces or hyphens users might enter in numeric codes (e.g. "123 456")
        val compactCode = cleaned.replace(" ", "").replace("-", "")
        if (NUMERIC_CODE_REGEX.matches(compactCode)) {
            return InputType.AftvCode(compactCode)
        }

        val normalized = UrlValidator.normalizeAndValidate(cleaned)
        if (normalized != null) {
            return InputType.DirectUrl(normalized)
        }

        return InputType.Invalid("Entrada no válida. Usa un código numérico (4-9 dígitos) o una URL http/https.")
    }

    fun buildAftvUrl(code: String): String = "https://go.aftvnews.com/$code"
}
