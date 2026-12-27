package com.strukku.app.template

import com.strukku.app.receipt.ReceiptFormatter

/** Menyusun baris template menjadi baris cetak selebar 32 karakter. */
object TemplateReceiptBuilder {

    const val WIDTH = 32

    fun build(lines: List<TemplateLine>, width: Int = WIDTH): List<TemplatePrintLine> {
        val out = mutableListOf<TemplatePrintLine>()
        for (line in lines.sortedBy { it.urutan }) {
            if (line.jenis == JENIS_GARIS) {
                out += TemplatePrintLine(
                    teks = "-".repeat(width),
                    rata = RATA_KIRI,
                    pemisah = true
                )
                continue
            }
            val rata = line.rata.coerceIn(RATA_KIRI, RATA_KANAN)
            val parts = line.teks
                .replace("\r\n", "\n")
                .replace('\r', '\n')
                .split('\n')
            for (part in parts) {
                val pieces = if (part.isBlank()) listOf("") else ReceiptFormatter.wrap(part, width)
                for (piece in pieces) {
                    out += TemplatePrintLine(
                        teks = align(piece, rata, width),
                        rata = rata,
                        tebal = line.tebal,
                        garisBawah = line.garisBawah
                    )
                }
            }
        }
        return out
    }

    /** Geser teks ke kiri, tengah, atau kanan selebar [width]. */
    fun align(text: String, rata: Int, width: Int = WIDTH): String {
        val clean = text.take(width)
        val pad = (width - clean.length).coerceAtLeast(0)
        return when (rata) {
            RATA_TENGAH -> " ".repeat(pad / 2) + clean
            RATA_KANAN -> " ".repeat(pad) + clean
            else -> clean
        }
    }
}
