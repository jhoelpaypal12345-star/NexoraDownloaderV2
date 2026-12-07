package com.nexora.downloader.domain.model

enum class DownloadStatus {
    QUEUED,
    RESOLVING,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED;

    val isActive: Boolean
        get() = this == QUEUED || this == RESOLVING || this == DOWNLOADING || this == PAUSED

    val isTerminal: Boolean
        get() = this == COMPLETED || this == FAILED || this == CANCELLED
}
