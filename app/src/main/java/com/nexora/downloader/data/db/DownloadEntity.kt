package com.nexora.downloader.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.nexora.downloader.domain.model.DownloadStatus

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val originalInput: String,
    val resolvedUrl: String,
    val aftvCode: String?,
    val fileName: String,
    val filePath: String,
    val mimeType: String?,
    val totalBytes: Long = -1L,
    val downloadedBytes: Long = 0L,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val supportsRange: Boolean = false,
    val retryCount: Int = 0,
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
