package com.nexora.downloader.system

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File

sealed class InstallLaunchResult {
    data object Launched : InstallLaunchResult()
    data object NeedsUnknownSourcesPermission : InstallLaunchResult()
    data class Error(val message: String) : InstallLaunchResult()
}

class ApkInstaller(private val context: Context) {

    fun launchOfficialInstaller(apkFilePath: String): InstallLaunchResult {
        val file = File(apkFilePath)
        if (!file.exists() || !file.isFile) {
            return InstallLaunchResult.Error("El archivo APK ya no existe en el almacenamiento.")
        }

        if (!PermissionHelper.canInstallUnknownApps(context)) {
            return InstallLaunchResult.NeedsUnknownSourcesPermission
        }

        return try {
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(contentUri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(intent)
            InstallLaunchResult.Launched
        } catch (e: Exception) {
            InstallLaunchResult.Error("No se pudo abrir el instalador de Android: ${e.localizedMessage ?: "error desconocido"}")
        }
    }

    fun openUnknownSourcesSettings(): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val intent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            } else {
                val intent = Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    fun openFileWithSystem(filePath: String, mimeType: String): Result<Unit> {
        return runCatching {
            val file = File(filePath)
            require(file.exists() && file.isFile) { "El archivo no existe." }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Abrir con").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }
    }
}
