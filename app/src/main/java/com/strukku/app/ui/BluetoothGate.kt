package com.strukku.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.strukku.app.print.BluetoothPermissions

/** Minta izin Bluetooth Android 12+ dulu, lalu jalankan aksi. */
@Composable
fun rememberBluetoothGate(viewModel: ReceiptViewModel): (() -> Unit) -> Unit {
    val context = LocalContext.current
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val action = pending
        pending = null
        if (action == null) return@rememberLauncherForActivityResult
        if (BluetoothPermissions.isGranted(context)) {
            action()
        } else {
            viewModel.showMessage(
                "Izin Bluetooth ditolak. Buka Setelan > Aplikasi > Struk Toko > Izin, lalu izinkan Bluetooth."
            )
        }
    }

    return { action ->
        if (BluetoothPermissions.isGranted(context)) {
            action()
        } else {
            pending = action
            launcher.launch(BluetoothPermissions.required())
        }
    }
}
