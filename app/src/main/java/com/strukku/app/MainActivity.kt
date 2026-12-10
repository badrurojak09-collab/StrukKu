package com.strukku.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.strukku.app.ui.ReceiptScreen
import com.strukku.app.ui.ReceiptViewModel

private val Colors = lightColorScheme(
    primary = Color(0xFF1565C0),
    onPrimary = Color.White,
    secondary = Color(0xFF00695C)
)

class MainActivity : ComponentActivity() {

    private val requestBluetooth =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) {
            requestBluetooth.launch(Manifest.permission.BLUETOOTH_CONNECT)
        }
        setContent {
            MaterialTheme(colorScheme = Colors) {
                Surface {
                    val vm: ReceiptViewModel = viewModel()
                    ReceiptScreen(vm)
                }
            }
        }
    }
}
