package com.strukku.app.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.strukku.app.print.EscPos
import com.strukku.app.print.PrinterDevice
import com.strukku.app.print.PrinterManager
import com.strukku.app.receipt.Money
import com.strukku.app.receipt.Receipt
import com.strukku.app.receipt.ReceiptFormatter
import com.strukku.app.receipt.ReceiptItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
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
        val data = EscPos.bytes(ReceiptFormatter.format(receipt))
        viewModelScope.launch {
            val result = printer.print(mac, data)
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

    private fun currentReceipt(): Receipt {
        val s = _state.value
        val items = s.items.mapNotNull { item ->
            val name = item.name.trim()
            val price = Money.parse(item.priceText)
            val qty = item.qtyText.filter { it.isDigit() }.toIntOrNull() ?: 1
            if (name.isEmpty() && price == 0L) null
            else ReceiptItem(name.ifEmpty { "Barang" }, qty.coerceAtLeast(1), price)
        }
        return Receipt(
            shopName = s.shopName.trim(),
            address = s.address.trim(),
            phone = s.phone.trim(),
            note = s.note.trim(),
            transNo = s.transNo.trim().ifEmpty { "0001" },
            timeText = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.US).format(Date()),
            cashier = s.cashier.trim(),
            items = items,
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
