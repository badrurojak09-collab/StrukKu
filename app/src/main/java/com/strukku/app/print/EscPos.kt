package com.strukku.app.print

import com.strukku.app.template.TemplatePrintLine
import java.io.ByteArrayOutputStream

/** Perintah ESC/POS untuk printer thermal 58 mm. */
object EscPos {

    private const val FEED_BEFORE_CUT = 5

    private fun writeLine(out: ByteArrayOutputStream, line: String) {
        out.write(line.toByteArray(charset("ISO-8859-1")))
        out.write(0x0A)
    }

    fun bytes(lines: List<String>): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(0x1B); out.write(0x40) // ESC @: init printer
        if (lines.isNotEmpty()) {
            out.write(0x1B); out.write(0x61); out.write(0x01) // center
            out.write(0x1B); out.write(0x45); out.write(0x01) // bold on
            writeLine(out, lines.first())
            out.write(0x1B); out.write(0x45); out.write(0x00) // bold off
            out.write(0x1B); out.write(0x61); out.write(0x00) // left

            for (line in lines.drop(1)) writeLine(out, line)
        }

        repeat(FEED_BEFORE_CUT) { out.write(0x0A) } // feed kertas
        out.write(0x1D); out.write(0x56); out.write(0x42); out.write(0x00) // GS V B 0: feed lalu potong
        return out.toByteArray()
    }

    /** Byte template: tiap baris memakai align, tebal, dan garis bawah sendiri. */
    fun templateBytes(lines: List<TemplatePrintLine>): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(0x1B); out.write(0x40) // ESC @: init printer
        for (line in lines) {
            out.write(0x1B); out.write(0x61); out.write(line.rata.coerceIn(0, 2)) // ESC a n: rata
            out.write(0x1B); out.write(0x45); out.write(if (line.tebal) 0x01 else 0x00) // ESC E n: tebal
            out.write(0x1B); out.write(0x2D); out.write(if (line.garisBawah) 0x01 else 0x00) // ESC - n: garis bawah
            out.write(line.teks.toByteArray(charset("ISO-8859-1")))
            out.write(0x0A)
        }
        out.write(0x1B); out.write(0x61); out.write(0x00) // rata kiri lagi
        out.write(0x1B); out.write(0x45); out.write(0x00) // tebal mati
        out.write(0x1B); out.write(0x2D); out.write(0x00) // garis bawah mati
        repeat(FEED_BEFORE_CUT) { out.write(0x0A) } // feed kertas
        out.write(0x1D); out.write(0x56); out.write(0x42); out.write(0x00) // GS V B 0: feed lalu potong
        return out.toByteArray()
    }
}
