package com.strukku.app.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.strukku.app.backup.DbBackup
import com.strukku.app.data.AppDatabase
import com.strukku.app.data.Produk
import com.strukku.app.data.Riwayat
import com.strukku.app.data.Toko
import com.strukku.app.print.EscPos
import com.strukku.app.print.PrinterDevice
import com.strukku.app.print.PrinterManager
import com.strukku.app.receipt.Money
import com.strukku.app.receipt.Receipt
import com.strukku.app.receipt.ReceiptFormatter
import com.strukku.app.receipt.ReceiptItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ItemState(
    val id: Int,
    val name: String = "",
    val qtyText: String = "1",
    val priceText: String = ""
)

data class ReceiptUiState(
    val shopName: String = "",
    val address: String = "",
    val phone: String = "",
    val note: String = "Terima kasih telah berbelanja",
    val transNo: String = "0001",
    val cashier: String = "",
    val paidText: String = "",
    val items: List<ItemState> = emptyList(),
    val printers: List<PrinterDevice> = emptyList(),
    val selectedMac: String? = null,
    val message: String? = null
)

class ReceiptViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = app.getSharedPreferences("struk_toko", Context.MODE_PRIVATE)
    private val printer = PrinterManager(app)
    private val database = AppDatabase(app)
    private val backup = DbBackup(app, database)
    private var nextItemId = 1

    private val _state = MutableStateFlow(
        ReceiptUiState(
            shopName = prefs.getString(KEY_SHOP, "") ?: "",
            address = prefs.getString(KEY_ADDRESS, "") ?: "",
            phone = prefs.getString(KEY_PHONE, "") ?: "",
            note = prefs.getString(KEY_NOTE, "Terima kasih telah berbelanja") ?: "",
            cashier = prefs.getString(KEY_CASHIER, "") ?: "",
            selectedMac = prefs.getString(KEY_PRINTER, null),
            items = listOf(ItemState(nextItemId++))
        )
    )

    val state: StateFlow<ReceiptUiState> = _state.asStateFlow()

    private fun update(block: (ReceiptUiState) -> ReceiptUiState) {
        _state.value = block(_state.value)
    }

    fun setShopName(value: String) {
        prefs.edit().putString(KEY_SHOP, value).apply()
        update { it.copy(shopName = value) }
    }

    fun setAddress(value: String) {
        prefs.edit().putString(KEY_ADDRESS, value).apply()
        update { it.copy(address = value) }
    }

    fun setPhone(value: String) {
        prefs.edit().putString(KEY_PHONE, value).apply()
        update { it.copy(phone = value) }
    }

    fun setNote(value: String) {
        prefs.edit().putString(KEY_NOTE, value).apply()
        update { it.copy(note = value) }
    }

    fun setCashier(value: String) {
        prefs.edit().putString(KEY_CASHIER, value).apply()
        update { it.copy(cashier = value) }
    }

    fun setTransNo(value: String) = update { it.copy(transNo = value) }

    fun setPaid(value: String) = update { it.copy(paidText = value) }

    fun addItem() = update {
        it.copy(items = it.items + ItemState(nextItemId++))
    }

    fun removeItem(id: Int) = update {
        val left = it.items.filterNot { item -> item.id == id }
        it.copy(items = left.ifEmpty { listOf(ItemState(nextItemId++)) })
    }

    fun updateItem(id: Int, change: (ItemState) -> ItemState) = update {
        it.copy(items = it.items.map { item -> if (item.id == id) change(item) else item })
    }

    fun loadPrinters() {
        update { it.copy(printers = printer.pairedDevices()) }
    }

    fun selectPrinter(device: PrinterDevice) {
        prefs.edit().putString(KEY_PRINTER, device.address).apply()
        update { it.copy(selectedMac = device.address, message = "Printer: ${device.name}") }
    }

    fun consumeMessage() = update { it.copy(message = null) }

    fun showMessage(text: String) = update { it.copy(message = text) }

    fun previewLines(): List<String> = ReceiptFormatter.format(currentReceipt())

    fun printReceipt() {
        val snapshot = _state.value
        val mac = snapshot.selectedMac
        if (mac == null) {
            update { it.copy(message = "Pilih printer dulu.") }
            return
        }
        val receipt = currentReceipt()
        if (receipt.items.isEmpty()) {
            update { it.copy(message = "Isi minimal satu barang.") }
            return
        }
        val lines = ReceiptFormatter.format(receipt)
        val data = EscPos.bytes(lines)
        viewModelScope.launch {
            val result = printer.print(mac, data)
            if (result.isSuccess) {
                // Simpan ke database hanya setelah data terkirim ke printer.
                withContext(Dispatchers.IO) {
                    try {
                        syncToDatabase(snapshot, receipt)
                        database.addRiwayat(
                            Riwayat(
                                waktu = receipt.timeText,
                                noTrans = receipt.transNo,
                                kasir = receipt.cashier,
                                total = receipt.total,
                                bayar = receipt.paid,
                                isi = lines.joinToString("\n")
                            )
                        )
                    } catch (e: Exception) {
                        // Database gagal tidak mengubah hasil cetak.
                    }
                }
            }
            update {
                it.copy(
                    message = result.fold(
                        onSuccess = { "Struk dikirim ke printer." },
                        onFailure = { err -> "Gagal cetak: ${err.message ?: "periksa printer"}" }
                    )
                )
            }
        }
    }

    /** Salin database aplikasi ke file .db di folder cache, siap dibagikan. */
    fun exportDatabase(onResult: (Result<File>) -> Unit) {
        val snapshot = _state.value
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    syncToDatabase(snapshot)
                } catch (e: Exception) {
                    // Tetap coba ekspor file yang ada.
                }
                backup.export()
            }
            onResult(result)
        }
    }

    /** Ganti database aplikasi dengan isi file .db yang dipilih. */
    fun importDatabase(uri: Uri, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = backup.import(uri)
            if (result.isSuccess) reloadFromDatabase()
            onResult(result)
        }
    }

    private fun reloadFromDatabase() {
        val toko = try {
            database.loadToko()
        } catch (e: Exception) {
            null
        } ?: Toko()
        val mac = try {
            database.loadSetting(KEY_PRINTER)
        } catch (e: Exception) {
            null
        }
        val produk = try {
            database.loadProduk()
        } catch (e: Exception) {
            emptyList()
        }

        prefs.edit()
            .putString(KEY_SHOP, toko.nama)
            .putString(KEY_ADDRESS, toko.alamat)
            .putString(KEY_PHONE, toko.telepon)
            .putString(KEY_NOTE, toko.catatan)
            .putString(KEY_CASHIER, toko.kasir)
            .putString(KEY_PRINTER, mac)
            .apply()

        val items = if (produk.isEmpty()) {
            listOf(ItemState(nextItemId++))
        } else {
            produk.map { p ->
                ItemState(
                    id = nextItemId++,
                    name = p.nama,
                    qtyText = p.jumlah.coerceAtLeast(1).toString(),
                    priceText = Money.format(p.harga)
                )
            }
        }
        update {
            it.copy(
                shopName = toko.nama,
                address = toko.alamat,
                phone = toko.telepon,
                note = toko.catatan,
                cashier = toko.kasir,
                selectedMac = mac,
                items = items
            )
        }
    }

    private fun syncToDatabase(snapshot: ReceiptUiState, receipt: Receipt? = null) {
        database.saveToko(
            Toko(
                nama = snapshot.shopName.trim(),
                alamat = snapshot.address.trim(),
                telepon = snapshot.phone.trim(),
                catatan = snapshot.note.trim(),
                kasir = snapshot.cashier.trim(),
                noTrans = snapshot.transNo.trim().ifEmpty { "0001" }
            )
        )
        snapshot.selectedMac?.let { database.saveSetting(KEY_PRINTER, it) }
        val items = receipt?.items ?: itemsOf(snapshot)
        database.replaceProduk(
            items.map { Produk(nama = it.name, jumlah = it.qty, harga = it.unitPrice) }
        )
    }

    private fun itemsOf(s: ReceiptUiState): List<ReceiptItem> = s.items.mapNotNull { item ->
        val name = item.name.trim()
        val price = Money.parse(item.priceText)
        val qty = item.qtyText.filter { it.isDigit() }.toIntOrNull() ?: 1
        if (name.isEmpty() && price == 0L) null
        else ReceiptItem(name.ifEmpty { "Barang" }, qty.coerceAtLeast(1), price)
    }

    private fun currentReceipt(): Receipt {
        val s = _state.value
        return Receipt(
            shopName = s.shopName.trim(),
            address = s.address.trim(),
            phone = s.phone.trim(),
            note = s.note.trim(),
            transNo = s.transNo.trim().ifEmpty { "0001" },
            timeText = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.US).format(Date()),
            cashier = s.cashier.trim(),
            items = itemsOf(s),
            paid = Money.parse(s.paidText)
        )
    }

    private companion object {
        const val KEY_SHOP = "shop"
        const val KEY_ADDRESS = "address"
        const val KEY_PHONE = "phone"
        const val KEY_NOTE = "note"
        const val KEY_CASHIER = "cashier"
        const val KEY_PRINTER = "printer"
    }
}
