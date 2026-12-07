package com.nexora.downloader.system

import android.content.Context
import android.os.Build
import android.os.Environment
import android.webkit.MimeTypeMap
import com.nexora.downloader.data.preferences.StorageLocationMode
import com.nexora.downloader.data.preferences.UserPreferences
import com.nexora.downloader.domain.model.DownloadedFileItem
import com.nexora.downloader.domain.util.FileNameSanitizer
import java.io.File
import java.util.Locale

class StorageManager(private val context: Context) {

    fun getAppExternalDownloadsDir(): File {
        val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(context.filesDir, "downloads")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    @Suppress("DEPRECATION")
    fun getPublicDownloadsDir(): File {
        val base = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        return File(base, "NexoraDownloader")
    }

    fun resolveActiveDownloadDir(prefs: UserPreferences): File {
        val candidate: File? = when (prefs.storageMode) {
            StorageLocationMode.APP_EXTERNAL -> getAppExternalDownloadsDir()
            StorageLocationMode.PUBLIC_DOWNLOADS -> {
                if (canWritePublicDownloads()) getPublicDownloadsDir() else null
            }
            StorageLocationMode.CUSTOM_PATH -> {
                if (prefs.customDownloadPath.isNotBlank()) File(prefs.customDownloadPath) else null
            }
        }

        if (candidate != null && ensureWritable(candidate)) {
            return candidate
        }
        return getAppExternalDownloadsDir()
    }

    fun canWritePublicDownloads(): Boolean {
        return if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            PermissionHelper.hasLegacyStoragePermission(context)
        } else {
            // On Android 10+, direct File I/O to public Downloads is restricted by Scoped Storage
            // unless the directory is already writable on the device firmware (some Android TV ROMs allow it).
            ensureWritable(getPublicDownloadsDir())
        }
    }

    fun ensureWritable(dir: File): Boolean {
        return try {
            if (!dir.exists()) {
                dir.mkdirs()
            }
            if (!dir.isDirectory || !dir.canWrite()) return false
            val probe = File(dir, ".nexora_write_test")
            if (probe.createNewFile()) {
                probe.delete()
                true
            } else {
                probe.exists().also { if (it) probe.delete() }
            }
        } catch (_: Exception) {
            false
        }
    }

    fun createUniqueTargetFile(directory: File, rawFileName: String): File {
        val cleanName = FileNameSanitizer.sanitize(rawFileName)
        var target = File(directory, cleanName)
        if (!target.exists() && !File(directory, "$cleanName.part").exists()) {
            return target
        }

        val dotIndex = cleanName.lastIndexOf('.')
        val baseName = if (dotIndex > 0) cleanName.substring(0, dotIndex) else cleanName
        val ext = if (dotIndex > 0) cleanName.substring(dotIndex) else ""

        var counter = 1
        while (counter < 1000) {
            val candidateName = "$baseName ($counter)$ext"
            target = File(directory, candidateName)
            if (!target.exists() && !File(directory, "$candidateName.part").exists()) {
                return target
            }
            counter++
        }
        return File(directory, "${baseName}_${System.currentTimeMillis()}$ext")
    }

    fun listDownloadedFiles(prefs: UserPreferences): List<DownloadedFileItem> {
        val dirs = linkedSetOf(
            resolveActiveDownloadDir(prefs),
            getAppExternalDownloadsDir()
        )
        if (prefs.storageMode == StorageLocationMode.PUBLIC_DOWNLOADS) {
            dirs.add(getPublicDownloadsDir())
        }

        val result = mutableListOf<DownloadedFileItem>()
        val seenPaths = mutableSetOf<String>()

        for (dir in dirs) {
            if (!dir.exists() || !dir.isDirectory) continue
            val files = dir.listFiles() ?: continue
            for (file in files) {
                if (!file.isFile) continue
                if (file.name.startsWith(".") || file.name.endsWith(".part", ignoreCase = true)) continue
                val path = file.absolutePath
                if (!seenPaths.add(path)) continue

                val ext = file.extension.lowercase(Locale.ROOT)
                val mime = if (ext == "apk") {
                    "application/vnd.android.package-archive"
                } else {
                    MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
                }

                result.add(
                    DownloadedFileItem(
                        name = file.name,
                        absolutePath = path,
                        sizeBytes = file.length(),
                        lastModifiedMillis = file.lastModified(),
                        extension = ext,
                        mimeType = mime
                    )
                )
            }
        }
        return result.sortedByDescending { it.lastModifiedMillis }
    }

    fun deleteFile(absolutePath: String): Boolean {
        return try {
            val file = File(absolutePath)
            if (file.exists() && file.isFile) {
                file.delete()
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    fun clearAppCache(): Long {
        var freed = 0L
        context.cacheDir?.listFiles()?.forEach { child ->
            freed += deleteRecursivelySize(child)
        }
        return freed
    }

    private fun deleteRecursivelySize(file: File): Long {
        var bytes = 0L
        if (file.isDirectory) {
            file.listFiles()?.forEach { bytes += deleteRecursivelySize(it) }
        } else {
            bytes += file.length()
        }
        file.delete()
        return bytes
    }
}
