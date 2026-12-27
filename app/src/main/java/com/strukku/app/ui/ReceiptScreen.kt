package com.strukku.app.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.strukku.app.print.BluetoothPermissions
import com.strukku.app.print.PrinterDevice
import com.strukku.app.receipt.Money
import com.strukku.app.receipt.ReceiptFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptScreen(viewModel: ReceiptViewModel) {
    val state by viewModel.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var showPrinters by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    if (showSettings) {
        SettingsScreen(viewModel = viewModel, onBack = { showSettings = false })
        return
    }
    val context = LocalContext.current
    var pendingBluetoothAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val bluetoothPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val action = pendingBluetoothAction
        pendingBluetoothAction = null
        if (action == null) return@rememberLauncherForActivityResult
        if (BluetoothPermissions.isGranted(context)) {
            action()
        } else {
            viewModel.showMessage(
                "Izin Bluetooth ditolak. Buka Setelan > Aplikasi > Struk Toko > Izin, lalu izinkan Bluetooth."
            )
        }
    }

    fun withBluetoothPermission(action: () -> Unit) {
        if (BluetoothPermissions.isGranted(context)) {
            action()
        } else {
            pendingBluetoothAction = action
            bluetoothPermissionLauncher.launch(BluetoothPermissions.required())
        }
    }

    LaunchedEffect(state.message) {
        val msg = state.message
        if (msg != null) {
            snackbar.showSnackbar(msg)
            viewModel.consumeMessage()
        }
    }

    val preview = viewModel.previewLines()
    val total = previewTotal(state)
    val paid = Money.parse(state.paidText)
    val selectedName = state.printers.firstOrNull { it.address == state.selectedMac }?.name
        ?: state.selectedMac ?: "Belum dipilih"

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Struk Toko") },
                actions = {
                    TextButton(onClick = { showSettings = true }) { Text("Pengaturan") }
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
            Text("Toko", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = state.shopName,
                onValueChange = viewModel::setShopName,
                label = { Text("Nama toko") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.address,
                onValueChange = viewModel::setAddress,
                label = { Text("Alamat toko") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.phone,
                onValueChange = viewModel::setPhone,
                label = { Text("Telepon (boleh kosong)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.note,
                onValueChange = viewModel::setNote,
                label = { Text("Catatan bawah struk") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            HorizontalDivider()
            Text("Transaksi", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = state.transNo,
                    onValueChange = viewModel::setTransNo,
                    label = { Text("No. trans") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.cashier,
                    onValueChange = viewModel::setCashier,
                    label = { Text("Kasir") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                "Waktu dipakai otomatis saat cetak.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()
            Text("Barang", style = MaterialTheme.typography.titleMedium)
            state.items.forEach { item ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = item.name,
                            onValueChange = { value -> viewModel.updateItem(item.id) { it.copy(name = value) } },
                            label = { Text("Nama barang") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = item.qtyText,
                                onValueChange = { value ->
                                    viewModel.updateItem(item.id) { it.copy(qtyText = value.filter { c -> c.isDigit() }) }
                                },
                                label = { Text("Jumlah") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = item.priceText,
                                onValueChange = { value -> viewModel.updateItem(item.id) { it.copy(priceText = value) } },
                                label = { Text("Harga satuan") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1.4f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val lineTotal = (item.qtyText.toIntOrNull() ?: 1) * Money.parse(item.priceText)
                            Text("Subtotal: Rp " + Money.format(lineTotal))
                            TextButton(onClick = { viewModel.removeItem(item.id) }) { Text("Hapus") }
                        }
                    }
                }
            }
            OutlinedButton(onClick = viewModel::addItem, modifier = Modifier.fillMaxWidth()) {
                Text("Tambah barang")
            }

            OutlinedTextField(
                value = state.paidText,
                onValueChange = viewModel::setPaid,
                label = { Text("Uang dibayar") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Total", fontWeight = FontWeight.Bold)
                Text("Rp " + Money.format(total), fontWeight = FontWeight.Bold)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(if (paid >= total) "Kembalian" else "Kurang")
                Text(
                    "Rp " + Money.format(if (paid >= total) paid - total else total - paid)
                )
            }

            HorizontalDivider()
            Text("Contoh struk", style = MaterialTheme.typography.titleMedium)
            Card(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = preview.joinToString("\n"),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        withBluetoothPermission {
                            viewModel.loadPrinters()
                            showPrinters = true
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Pilih printer") }
                Button(
                    onClick = {
                        withBluetoothPermission { viewModel.printReceipt() }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Cetak") }
            }
            Text(
                "Printer: $selectedName",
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
}

private fun previewTotal(state: ReceiptUiState): Long = state.items.sumOf { item ->
    val qty = (item.qtyText.toIntOrNull() ?: 1).coerceAtLeast(1)
    qty.toLong() * Money.parse(item.priceText)
}

@Composable
private fun PrinterDialog(
    printers: List<PrinterDevice>,
    selectedMac: String?,
    onDismiss: () -> Unit,
    onSelect: (PrinterDevice) -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pilih printer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (printers.isEmpty()) {
                    Text("Belum ada printer yang dipasangkan. Pasangkan printer di setelan Bluetooth, lalu buka dialog ini lagi.")
                } else {
                    printers.forEach { device ->
                        TextButton(
                            onClick = { onSelect(device) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (device.address == selectedMac) "✓ ${device.name}" else device.name,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        val intent = android.content.Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)
                        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Buka setelan Bluetooth") }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tutup") }
        }
    )
}
