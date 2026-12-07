package com.nexora.downloader

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.nexora.downloader.system.PermissionHelper
import com.nexora.downloader.ui.screens.NexoraApp
import com.nexora.downloader.ui.viewmodel.MainViewModel
import com.nexora.downloader.ui.viewmodel.MainViewModelFactory

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModelFactory((application as NexoraApplication).container)
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val denied = results.values.any { !it }
        if (denied) {
            viewModel.postMessage("Algunos permisos fueron omitidos. Nexora usará su carpeta segura interna.")
        } else {
            viewModel.postMessage("Permisos concedidos correctamente.")
            viewModel.refreshLocalFiles()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestMissingPermissionsIfNeeded()

        setContent {
            NexoraApp(
                viewModel = viewModel,
                onRequestRuntimePermissions = { requestMissingPermissionsIfNeeded(forceNotifyIfNone = true) }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshLocalFiles()
    }

    private fun requestMissingPermissionsIfNeeded(forceNotifyIfNone: Boolean = false) {
        val missing = PermissionHelper.requiredRuntimePermissions(this)
        if (missing.isNotEmpty()) {
            permissionLauncher.launch(missing.toTypedArray())
        } else if (forceNotifyIfNone) {
            viewModel.postMessage("Todos los permisos necesarios ya están activos.")
        }
    }
}
