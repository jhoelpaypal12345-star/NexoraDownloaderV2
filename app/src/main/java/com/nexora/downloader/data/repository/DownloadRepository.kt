package com.nexora.downloader.data.repository

import com.nexora.downloader.data.db.DownloadDao
import com.nexora.downloader.data.db.DownloadEntity
import com.nexora.downloader.domain.model.DownloadStatus
import kotlinx.coroutines.flow.Flow

class DownloadRepository(private val downloadDao: DownloadDao) {

    fun observeAll(): Flow<List<DownloadEntity>> = downloadDao.observeAll()
    fun observeActive(): Flow<List<DownloadEntity>> = downloadDao.observeActive()
    fun observeHistory(): Flow<List<DownloadEntity>> = downloadDao.observeHistory()

    suspend fun getById(id: Long): DownloadEntity? = downloadDao.getById(id)

    suspend fun insert(entity: DownloadEntity): Long = downloadDao.insert(entity)

    suspend fun update(entity: DownloadEntity) = downloadDao.update(entity)

    suspend fun updateStatus(id: Long, status: DownloadStatus, errorMessage: String? = null) =
        downloadDao.updateStatus(id, status, errorMessage)

    suspend fun updateProgress(
        id: Long,
        downloadedBytes: Long,
        totalBytes: Long,
        supportsRange: Boolean
    ) = downloadDao.updateProgress(id, downloadedBytes, totalBytes, supportsRange)

    suspend fun deleteById(id: Long) = downloadDao.deleteById(id)

    suspend fun clearHistory() = downloadDao.clearHistory()
}
