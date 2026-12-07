package com.nexora.downloader.domain.model

data class DownloadedFileItem(
    val name: String,
    val absolutePath: String,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
    val extension: String,
    val mimeType: String
) {
    val isApk: Boolean
        get() = extension.equals("apk", ignoreCase = true)
}
