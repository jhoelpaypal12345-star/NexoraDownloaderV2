package com.nexora.downloader.data.preferences

enum class StorageLocationMode(val label: String, val description: String) {
    APP_EXTERNAL(
        label = "Carpeta privada de Nexora (Recomendada)",
        description = "Almacenamiento externo de la app. Compatible con Android 7 a 15 sin permisos extra."
    ),
    PUBLIC_DOWNLOADS(
        label = "Carpeta pública Downloads/NexoraDownloader",
        description = "Accesible desde otros exploradores cuando Android permite acceso al almacenamiento público."
    ),
    CUSTOM_PATH(
        label = "Ruta personalizada",
        description = "Directorio personalizado elegido por el usuario (si Android otorga permiso de escritura)."
    )
}

data class UserPreferences(
    val isDarkTheme: Boolean = false, // Light theme by default as requested
    val maxConcurrentDownloads: Int = 3, // Configurable 1..10
    val maxRetries: Int = 3, // Configurable 0..5
    val storageMode: StorageLocationMode = StorageLocationMode.APP_EXTERNAL,
    val customDownloadPath: String = "",
    val browserHomeUrl: String = "https://www.google.com",
    val autoOpenDownloadsOnStart: Boolean = true
)
