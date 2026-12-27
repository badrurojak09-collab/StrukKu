package com.strukku.app.print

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
}
