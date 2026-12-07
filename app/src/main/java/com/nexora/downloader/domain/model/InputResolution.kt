package com.nexora.downloader.domain.model

sealed class InputType {
    data class AftvCode(val code: String) : InputType()
    data class DirectUrl(val normalizedUrl: String) : InputType()
    data class Invalid(val reason: String) : InputType()
}

data class ResolvedTarget(
    val originalInput: String,
    val resolvedUrl: String,
    val aftvCode: String?,
    val suggestedFileName: String?,
    val contentType: String?,
    val contentLength: Long,
    val isWebPage: Boolean
)
