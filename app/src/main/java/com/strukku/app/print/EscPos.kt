package com.strukku.app.print

import java.io.ByteArrayOutputStream

/** Perintah ESC/POS untuk printer thermal 58 mm. */
object EscPos {

    private fun writeLine(out: ByteArrayOutputStream, line: String) {
        out.write(line.toByteArray(charset("ISO-8859-1")))
        out.write(0x0A)
    }

    fun bytes(lines: List<String>): ByteArray {
        val out = ByteArrayOutputStream()
        out.write(0x1B); out.write(0x40) // init
        if (lines.isEmpty()) return out.toByteArray()

        out.write(0x1B); out.write(0x61); out.write(0x01) // center
        out.write(0x1B); out.write(0x45); out.write(0x01) // bold
        writeLine(out, lines.first())
        out.write(0x1B); out.write(0x45); out.write(0x00) // bold off
        out.write(0x1B); out.write(0x61); out.write(0x00) // left

        for (line in lines.drop(1)) writeLine(out, line)

        repeat(4) { out.write(0x0A) }
        out.write(0x1D); out.write(0x56); out.write(0x42); out.write(0x00) // cut
        return out.toByteArray()
    }
}
