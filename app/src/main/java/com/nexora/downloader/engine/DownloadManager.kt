package com.nexora.downloader.engine

import android.content.Context
import com.nexora.downloader.data.db.DownloadEntity
import com.nexora.downloader.data.preferences.SettingsRepository
import com.nexora.downloader.data.preferences.UserPreferences
import com.nexora.downloader.data.repository.DownloadRepository
import com.nexora.downloader.domain.model.DownloadStatus
import com.nexora.downloader.domain.util.FileNameSanitizer
import com.nexora.downloader.domain.util.UrlValidator
import com.nexora.downloader.system.StorageManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

data class LiveDownloadMetrics(
    val downloadId: Long,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = -1L,
    val speedBytesPerSec: Long = 0L,
    val etaSeconds: Long = -1L
) {
    val progressFraction: Float
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else -1f

    val progressPercent: Int
        get() = if (progressFraction >= 0f) (progressFraction * 100f).toInt() else -1
}

class DownloadManager(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val repository: DownloadRepository,
    private val settingsRepository: SettingsRepository,
    private val storageManager: StorageManager
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeJobs = ConcurrentHashMap<Long, Job>()
    private val pausedIds = ConcurrentHashMap.newKeySet<Long>()
    private val cancelledIds = ConcurrentHashMap.newKeySet<Long>()
    private val runningWorkers = AtomicInteger(0)
    private val queueLock = Any()
    private val pendingQueue = ArrayDeque<Long>()

    private val _liveMetrics = MutableStateFlow<Map<Long, LiveDownloadMetrics>>(emptyMap())
    val liveMetrics: StateFlow<Map<Long, LiveDownloadMetrics>> = _liveMetrics.asStateFlow()

    @Volatile
    private var currentPrefs: UserPreferences = UserPreferences()

    init {
        scope.launch {
            settingsRepository.preferencesFlow.collect { prefs ->
                currentPrefs = prefs
                dispatchPendingQueue()
            }
        }
    }

    suspend fun enqueueDownload(
        originalInput: String,
        resolvedUrl: String,
        aftvCode: String? = null,
        suggestedFileName: String? = null,
        mimeType: String? = null,
        knownContentLength: Long = -1L
    ): Result<Long> {
        val safeUrl = UrlValidator.normalizeAndValidate(resolvedUrl)
            ?: return Result.failure(IllegalArgumentException("URL no válida o no permitida."))

        val prefs = settingsRepository.preferencesFlow.first()
        currentPrefs = prefs
        val downloadDir = storageManager.resolveActiveDownloadDir(prefs)

        val safeName = suggestedFileName?.takeIf { it.isNotBlank() }
            ?: FileNameSanitizer.resolveSafeFileName(url = safeUrl, mimeType = mimeType)
        val uniqueFile = storageManager.createUniqueTargetFile(downloadDir, safeName)

        val entity = DownloadEntity(
            originalInput = originalInput,
            resolvedUrl = safeUrl,
            aftvCode = aftvCode,
            fileName = uniqueFile.name,
            filePath = uniqueFile.absolutePath,
            mimeType = mimeType,
            totalBytes = knownContentLength,
            downloadedBytes = 0L,
            status = DownloadStatus.QUEUED
        )

        val id = repository.insert(entity)
        pausedIds.remove(id)
        cancelledIds.remove(id)
        enqueueId(id)
        return Result.success(id)
    }

    fun pauseDownload(id: Long) {
        pausedIds.add(id)
        synchronized(queueLock) {
            pendingQueue.remove(id)
        }
        activeJobs.remove(id)?.cancel()
        scope.launch {
            repository.updateStatus(id, DownloadStatus.PAUSED, null)
            clearMetricSpeed(id)
            updateForegroundService()
        }
    }

    fun resumeDownload(id: Long) {
        pausedIds.remove(id)
        cancelledIds.remove(id)
        scope.launch {
            val entity = repository.getById(id) ?: return@launch
            if (entity.status == DownloadStatus.COMPLETED) return@launch
            repository.updateStatus(id, DownloadStatus.QUEUED, null)
            enqueueId(id)
        }
    }

    fun cancelDownload(id: Long) {
        cancelledIds.add(id)
        pausedIds.remove(id)
        synchronized(queueLock) {
            pendingQueue.remove(id)
        }
        activeJobs.remove(id)?.cancel()
        scope.launch {
            val entity = repository.getById(id)
            if (entity != null) {
                File("${entity.filePath}.part").delete()
            }
            repository.updateStatus(id, DownloadStatus.CANCELLED, "Cancelada por el usuario")
            removeMetric(id)
            updateForegroundService()
        }
    }

    fun retryDownload(id: Long) {
        resumeDownload(id)
    }

    private fun enqueueId(id: Long) {
        synchronized(queueLock) {
            if (!pendingQueue.contains(id) && !activeJobs.containsKey(id)) {
                pendingQueue.addLast(id)
            }
        }
        dispatchPendingQueue()
    }

    private fun dispatchPendingQueue() {
        val maxConcurrent = currentPrefs.maxConcurrentDownloads.coerceIn(1, 10)
        while (true) {
            val nextId: Long? = synchronized(queueLock) {
                if (runningWorkers.get() >= maxConcurrent || pendingQueue.isEmpty()) {
                    null
                } else {
                    pendingQueue.removeFirst()
                }
            }
            if (nextId == null) break
            launchWorker(nextId)
        }
        updateForegroundService()
    }

    private fun launchWorker(downloadId: Long) {
        runningWorkers.incrementAndGet()
        val job = scope.launch {
            try {
                executeDownloadWithRetries(downloadId)
            } finally {
                activeJobs.remove(downloadId)
                runningWorkers.decrementAndGet()
                dispatchPendingQueue()
                updateForegroundService()
            }
        }
        activeJobs[downloadId] = job
    }

    private suspend fun executeDownloadWithRetries(downloadId: Long) {
        val maxRetries = currentPrefs.maxRetries.coerceIn(0, 5)
        var attempt = 0

        while (attempt <= maxRetries) {
            if (pausedIds.contains(downloadId) || cancelledIds.contains(downloadId)) return

            try {
                performSingleTransfer(downloadId)
                return
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (pausedIds.contains(downloadId) || cancelledIds.contains(downloadId)) return

                attempt++
                if (attempt > maxRetries) {
                    repository.updateStatus(
                        downloadId,
                        DownloadStatus.FAILED,
                        e.localizedMessage ?: "Error de red durante la descarga"
                    )
                    clearMetricSpeed(downloadId)
                    return
                }

                // Exponential backoff: 2s, 4s, 8s...
                val backoffMs = (1000L shl attempt).coerceAtMost(15_000L)
                repository.updateStatus(
                    downloadId,
                    DownloadStatus.DOWNLOADING,
                    "Reintentando ($attempt/$maxRetries)..."
                )
                delay(backoffMs)
            }
        }
    }

    private suspend fun performSingleTransfer(downloadId: Long) {
        var entity = repository.getById(downloadId) ?: return
        val targetFile = File(entity.filePath)
        targetFile.parentFile?.mkdirs()
        val partFile = File("${entity.filePath}.part")

        var existingBytes = if (partFile.exists()) partFile.length() else 0L

        repository.updateStatus(downloadId, DownloadStatus.DOWNLOADING, null)

        val requestBuilder = Request.Builder().url(entity.resolvedUrl).get()
        if (existingBytes > 0L) {
            requestBuilder.header("Range", "bytes=$existingBytes-")
        }

        okHttpClient.newCall(requestBuilder.build()).execute().use { response ->
            val code = response.code

            // Handle 416 Range Not Satisfiable (file may already be complete or server changed)
            if (code == 416) {
                partFile.delete()
                existingBytes = 0L
                throw IOException("Rango no válido (HTTP 416), reiniciando descarga...")
            }

            if (!response.isSuccessful && code != 206) {
                throw IOException("Error HTTP $code al descargar el archivo.")
            }

            val isPartial = code == 206
            val acceptRanges = response.header("Accept-Ranges")?.equals("bytes", ignoreCase = true) == true
            val supportsRange = isPartial || acceptRanges

            // If server ignored Range and returned 200 OK, start fresh from byte 0
            if (!isPartial && existingBytes > 0L) {
                partFile.delete()
                existingBytes = 0L
            }

            val responseBody = response.body ?: throw IOException("Respuesta vacía del servidor.")
            val contentLengthHeader = responseBody.contentLength()
            val totalBytes = when {
                isPartial -> {
                    val rangeTotal = response.header("Content-Range")
                        ?.substringAfter('/', "")
                        ?.toLongOrNull()
                    rangeTotal ?: if (contentLengthHeader > 0L) existingBytes + contentLengthHeader else entity.totalBytes
                }
                contentLengthHeader > 0L -> contentLengthHeader
                else -> -1L
            }

            // Refine filename from Content-Disposition if this is a fresh download
            if (existingBytes == 0L) {
                val disposition = response.header("Content-Disposition")
                val mime = response.header("Content-Type") ?: entity.mimeType
                if (!disposition.isNullOrBlank()) {
                    val betterName = FileNameSanitizer.resolveSafeFileName(
                        url = response.request.url.toString(),
                        contentDisposition = disposition,
                        mimeType = mime
                    )
                    if (betterName != entity.fileName) {
                        val dir = targetFile.parentFile ?: storageManager.getAppExternalDownloadsDir()
                        val newTarget = storageManager.createUniqueTargetFile(dir, betterName)
                        entity = entity.copy(
                            fileName = newTarget.name,
                            filePath = newTarget.absolutePath,
                            mimeType = mime,
                            totalBytes = totalBytes,
                            supportsRange = supportsRange
                        )
                        repository.update(entity)
                    }
                }
            }

            val activePartFile = File("${entity.filePath}.part")
            val activeTargetFile = File(entity.filePath)

            var downloaded = existingBytes
            var lastDbUpdateMs = System.currentTimeMillis()
            var lastMetricMs = System.currentTimeMillis()
            var bytesSinceLastMetric = 0L
            val buffer = ByteArray(16 * 1024)

            responseBody.byteStream().use { input ->
                FileOutputStream(activePartFile, isPartial && existingBytes > 0L).use { output ->
                    while (true) {
                        if (pausedIds.contains(downloadId) || cancelledIds.contains(downloadId)) {
                            output.flush()
                            repository.updateProgress(downloadId, downloaded, totalBytes, supportsRange)
                            return
                        }

                        val read = input.read(buffer)
                        if (read == -1) break

                        output.write(buffer, 0, read)
                        downloaded += read
                        bytesSinceLastMetric += read

                        val now = System.currentTimeMillis()
                        val elapsedMetricMs = now - lastMetricMs
                        if (elapsedMetricMs >= 400L) {
                            val speed = (bytesSinceLastMetric * 1000L) / elapsedMetricMs.coerceAtLeast(1L)
                            val eta = if (totalBytes > 0L && speed > 0L) {
                                ((totalBytes - downloaded).coerceAtLeast(0L)) / speed
                            } else {
                                -1L
                            }
                            updateMetric(
                                LiveDownloadMetrics(
                                    downloadId = downloadId,
                                    downloadedBytes = downloaded,
                                    totalBytes = totalBytes,
                                    speedBytesPerSec = speed,
                                    etaSeconds = eta
                                )
                            )
                            lastMetricMs = now
                            bytesSinceLastMetric = 0L
                        }

                        if (now - lastDbUpdateMs >= 1000L) {
                            repository.updateProgress(downloadId, downloaded, totalBytes, supportsRange)
                            updateForegroundService()
                            lastDbUpdateMs = now
                        }
                    }
                    output.flush()
                }
            }

            // Finalize: move .part -> final file atomically where possible
            if (activeTargetFile.exists()) activeTargetFile.delete()
            val renamed = activePartFile.renameTo(activeTargetFile)
            if (!renamed) {
                activePartFile.copyTo(activeTargetFile, overwrite = true)
                activePartFile.delete()
            }

            val finalSize = activeTargetFile.length()
            repository.updateProgress(downloadId, finalSize, finalSize, supportsRange)
            repository.updateStatus(downloadId, DownloadStatus.COMPLETED, null)
            removeMetric(downloadId)
        }
    }

    private fun updateMetric(metric: LiveDownloadMetrics) {
        _liveMetrics.update { current ->
            current + (metric.downloadId to metric)
        }
    }

    private fun clearMetricSpeed(downloadId: Long) {
        _liveMetrics.update { current ->
            val existing = current[downloadId] ?: return@update current
            current + (downloadId to existing.copy(speedBytesPerSec = 0L, etaSeconds = -1L))
        }
    }

    private fun removeMetric(downloadId: Long) {
        _liveMetrics.update { current -> current - downloadId }
    }

    private fun updateForegroundService() {
        val activeCount = runningWorkers.get()
        if (activeCount <= 0) {
            DownloadForegroundService.stop(context)
            return
        }
        val metrics = _liveMetrics.value.values
        val knownTotals = metrics.filter { it.totalBytes > 0L }
        val avgProgress = if (knownTotals.isNotEmpty()) {
            val totalDownloaded = knownTotals.sumOf { it.downloadedBytes }
            val totalSize = knownTotals.sumOf { it.totalBytes }.coerceAtLeast(1L)
            ((totalDownloaded * 100L) / totalSize).toInt().coerceIn(0, 100)
        } else {
            -1
        }
        DownloadForegroundService.startOrUpdate(context, activeCount, avgProgress)
    }
}
