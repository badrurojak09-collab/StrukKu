package com.strukku.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(viewModel: ReceiptViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var busy by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<Uri?>(null) }

    LaunchedEffect(state.message) {
        val msg = state.message
        if (msg != null) {
            snackbar.showSnackbar(msg)
            viewModel.consumeMessage()
        }
    }

    val pickFile = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingImport = uri
    }

    val pickThermer = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null && !busy) {
            busy = true
            viewModel.importThermer(uri) { result ->
                busy = false
                result.fold(
                    onSuccess = { summary ->
                        val skippedText = if (summary.skippedLines > 0) {
                            " ${summary.skippedLines} baris gambar/tidak didukung dilewati."
                        } else {
                            ""
                        }
                        viewModel.showMessage(
                            "${summary.templateCount} template Thermer diimpor.$skippedText"
                        )
                    },
                    onFailure = { err ->
                        viewModel.showMessage(
                            "Gagal impor template: ${err.message ?: "file tidak cocok"}"
                        )
                    }
                )
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Pengaturan") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Kembali") }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Database aplikasi", style = MaterialTheme.typography.titleMedium)
            Text(
                "Isi file .db: data toko, barang, pengaturan printer, riwayat cetak, dan template struk. " +
                    "File memakai format database aplikasi Struk Toko sendiri.",
                style = MaterialTheme.typography.bodyMedium
            )
            Button(
                onClick = {
                    if (busy) return@Button
                    busy = true
                    viewModel.exportDatabase { result ->
                        busy = false
                        result.fold(
                            onSuccess = { file ->
                                viewModel.showMessage("Database diekspor: ${file.name}")
                                if (!shareDatabase(context, file)) {
                                    viewModel.showMessage("File tersimpan di ${file.absolutePath}")
                                }
                            },
                            onFailure = { err ->
                                viewModel.showMessage("Gagal ekspor: ${err.message ?: "coba lagi"}")
                            }
                        )
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Ekspor database (.db)") }

            OutlinedButton(
                onClick = { if (!busy) pickFile.launch(arrayOf("*/*")) },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Impor database (.db)") }

            Text(
                "Ekspor membuka dialog share Android untuk membagikan atau menyimpan file. " +
                    "Impor mengganti data aplikasi dengan isi file yang dipilih.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()
            Text("Template Thermer", style = MaterialTheme.typography.titleMedium)
            Text(
                "Impor file .db dari aplikasi Thermer. Tiap template Thermer disalin menjadi " +
                    "template Struk Toko. Baris gambar dilewati. Template dan data lama tetap aman.",
                style = MaterialTheme.typography.bodyMedium
            )
            OutlinedButton(
                onClick = { if (!busy) pickThermer.launch(arrayOf("*/*")) },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Impor template Thermer (.db)") }

            if (busy) {
                Text("Memproses database...", style = MaterialTheme.typography.bodySmall)
            }
            Text(
                "",
                modifier = Modifier.padding(bottom = 24.dp)
            )
        }
    }

    val uri = pendingImport
    if (uri != null) {
        AlertDialog(
            onDismissRequest = { if (!busy) pendingImport = null },
            title = { Text("Impor database?") },
            text = {
                Text(
                    "Data toko, barang, pengaturan printer, riwayat cetak, dan template sekarang akan diganti " +
                        "dengan isi file. File yang tidak cocok akan ditolak dan data lama tetap aman."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingImport = null
                        busy = true
                        viewModel.importDatabase(uri) { result ->
                            busy = false
                            viewModel.showMessage(
                                result.fold(
                                    onSuccess = { "Database berhasil diimpor." },
                                    onFailure = { err ->
                                        "Gagal impor: ${err.message ?: "file tidak cocok"}"
                                    }
                                )
                            )
                        }
                    }
                ) { Text("Impor") }
            },
            dismissButton = {
                TextButton(onClick = { pendingImport = null }) { Text("Batal") }
            }
        )
    }
}

private fun shareDatabase(context: Context, file: java.io.File): Boolean = try {
    val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/octet-stream"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Database Struk Toko")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Bagikan atau simpan database"))
    true
} catch (e: Exception) {
    false
}
