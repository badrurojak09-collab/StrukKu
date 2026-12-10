package com.strukku.app.receipt

data class ReceiptItem(
    val name: String,
    val qty: Int,
    val unitPrice: Long
) {
    val total: Long get() = qty.toLong() * unitPrice
}

data class Receipt(
    val shopName: String,
    val address: String,
    val phone: String,
    val note: String,
    val transNo: String,
    val timeText: String,
    val cashier: String,
    val items: List<ReceiptItem>,
    val paid: Long
) {
    val total: Long get() = items.sumOf { it.total }

    val change: Long get() = paid - total

    val shortfall: Long get() = if (paid < total) total - paid else 0L
}
