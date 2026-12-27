package com.strukku.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.strukku.app.template.Template

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplateListScreen(
    viewModel: ReceiptViewModel,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit
) {
    val state by viewModel.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val withBluetoothPermission = rememberBluetoothGate(viewModel)
    var showPrinters by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<Template?>(null) }
    var deleteTarget by remember { mutableStateOf<Template?>(null) }

    LaunchedEffect(state.message) {
        val msg = state.message
        if (msg != null) {
            snackbar.showSnackbar(msg)
            viewModel.consumeMessage()
        }
    }

    val active = state.templates.firstOrNull { it.aktif }
    val selectedName = state.printers.firstOrNull { it.address == state.selectedMac }?.name
        ?: state.selectedMac ?: "Belum dipilih"

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Template Struk") },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text("Kembali") }
                },
                actions = {
                    TextButton(onClick = { onEdit(viewModel.addTemplate("Template Baru")) }) {
                        Text("Tambah")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Template aktif: " + (active?.nama ?: "belum ada"),
                style = MaterialTheme.typography.titleMedium
            )
            Button(
                onClick = {
                    withBluetoothPermission { viewModel.printActiveTemplate() }
                },
                enabled = active != null,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Cetak template aktif") }
            Text(
                "Printer: $selectedName",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = {
                    withBluetoothPermission {
                        viewModel.loadPrinters()
                        showPrinters = true
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Pilih printer") }

            if (state.templates.isEmpty()) {
                Text("Belum ada template. Tekan Tambah untuk membuat template baru.")
            }

            state.templates.forEach { template ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (template.aktif) "✓ ${template.nama}" else template.nama,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${template.lines.size} baris" +
                                if (template.sumber == "thermer") " · impor Thermer" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (!template.aktif) {
                                TextButton(onClick = { viewModel.setActiveTemplate(template.id) }) {
                                    Text("Pakai")
                                }
                            }
                            TextButton(onClick = { onEdit(template.id) }) { Text("Edit") }
                            TextButton(onClick = { renameTarget = template }) { Text("Ganti nama") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            TextButton(onClick = { viewModel.duplicateTemplate(template.id) }) {
                                Text("Duplikat")
                            }
                            TextButton(onClick = { deleteTarget = template }) { Text("Hapus") }
                        }
                    }
                }
            }
            Text(
                "Jumlah cetak tidak dibatasi.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 24.dp)
            )
        }
    }

    if (showPrinters) {
        PrinterDialog(
            printers = state.printers,
            selectedMac = state.selectedMac,
            onDismiss = { showPrinters = false },
            onSelect = { device ->
                viewModel.selectPrinter(device)
                showPrinters = false
            }
        )
    }

    val renaming = renameTarget
    if (renaming != null) {
        var name by remember(renaming.id) { mutableStateOf(renaming.nama) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Ganti nama template") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama template") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.renameTemplate(renaming.id, name)
                    renameTarget = null
                }) { Text("Simpan") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Batal") }
            }
        )
    }

    val deleting = deleteTarget
    if (deleting != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Hapus template?") },
            text = { Text("Template \"${deleting.nama}\" dan semua barisnya akan dihapus.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteTemplate(deleting.id)
                    deleteTarget = null
                }) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Batal") }
            }
        )
    }
}
