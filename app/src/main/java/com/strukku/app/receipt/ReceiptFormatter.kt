package com.strukku.app.receipt

/** Menyusun baris struk 58 mm (32 karakter per baris). */
object ReceiptFormatter {

    const val WIDTH = 32

    private const val SEPARATOR = "--------------------------------"

    fun format(receipt: Receipt): List<String> {
        val out = mutableListOf<String>()

        if (receipt.shopName.isNotBlank()) {
            wrap(receipt.shopName.uppercase()).forEach { out += center(it) }
        }
        if (receipt.address.isNotBlank()) {
            wrap(receipt.address).forEach { out += center(it) }
        }
        if (receipt.phone.isNotBlank()) {
            wrap("Telp: ${receipt.phone}").forEach { out += center(it) }
        }
        out += SEPARATOR

        out += field("No. Trans", receipt.transNo)
        out += field("Waktu", receipt.timeText)
        if (receipt.cashier.isNotBlank()) out += field("Kasir", receipt.cashier)
        out += SEPARATOR

        for (item in receipt.items) {
            wrap(item.name).forEach { out += it }
            val left = "  ${item.qty} x ${Money.format(item.unitPrice)}"
            out += pair(left, Money.format(item.total))
        }
        out += SEPARATOR

        out += field("Total", "Rp ${Money.format(receipt.total)}")
        out += field("Bayar", "Rp ${Money.format(receipt.paid)}")
        if (receipt.shortfall > 0) {
            out += field("Kurang", "Rp ${Money.format(receipt.shortfall)}")
        } else {
            out += field("Kembali", "Rp ${Money.format(receipt.change)}")
        }
        out += SEPARATOR

        if (receipt.note.isNotBlank()) {
            wrap(receipt.note).forEach { out += center(it) }
            out += SEPARATOR
        }

        out += ""
        return out
    }

    fun center(text: String): String {
        val clean = text.take(WIDTH)
        val pad = (WIDTH - clean.length) / 2
        return " ".repeat(pad) + clean
    }

    fun field(label: String, value: String): String {
        val head = label.padEnd(9).take(9)
        val line = "$head: $value"
        return if (line.length <= WIDTH) line else line.take(WIDTH)
    }

    fun pair(left: String, right: String): String {
        val safeLeft = left.take(WIDTH)
        val safeRight = right.take(WIDTH)
        val space = WIDTH - safeLeft.length - safeRight.length
        return if (space >= 1) safeLeft + " ".repeat(space) + safeRight
        else safeLeft + "\n" + safeRight.padStart(WIDTH)
    }

    /** Pecah teks panjang menjadi baris selebar [WIDTH]. */
    fun wrap(text: String, width: Int = WIDTH): List<String> {
        val words = text.trim().split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) return emptyList()
        val lines = mutableListOf<String>()
        var current = StringBuilder()
        for (word in words) {
            var rest = word
            if (rest.length > width) {
                if (current.isNotEmpty()) {
                    lines += current.toString()
                    current = StringBuilder()
                }
                while (rest.length > width) {
                    lines += rest.take(width)
                    rest = rest.substring(width)
                }
            }
            when {
                current.isEmpty() -> current.append(rest)
                current.length + 1 + rest.length <= width -> current.append(' ').append(rest)
                else -> {
                    lines += current.toString()
                    current = StringBuilder(rest)
                }
            }
        }
        if (current.isNotEmpty()) lines += current.toString()
        return lines
    }
}
