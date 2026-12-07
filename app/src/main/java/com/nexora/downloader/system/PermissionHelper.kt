package com.nexora.downloader.system

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

object PermissionHelper {

    fun needsLegacyStoragePermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.Q

    fun hasLegacyStoragePermission(context: Context): Boolean {
        if (!needsLegacyStoragePermission()) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_EXTERNAL_STORAGE
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun needsNotificationPermission(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun hasNotificationPermission(context: Context): Boolean {
        if (!needsNotificationPermission()) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun canInstallUnknownApps(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun requiredRuntimePermissions(context: Context): List<String> {
        val missing = mutableListOf<String>()
        if (needsLegacyStoragePermission() && !hasLegacyStoragePermission(context)) {
            missing.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            missing.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        if (needsNotificationPermission() && !hasNotificationPermission(context)) {
            missing.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        return missing
    }
}
