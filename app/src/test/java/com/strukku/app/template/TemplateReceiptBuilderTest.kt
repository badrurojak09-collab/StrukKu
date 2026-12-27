package com.strukku.app.template

import com.strukku.app.print.EscPos
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TemplateReceiptBuilderTest {

    @Test
    fun separatorIs32Dashes() {
        val result = TemplateReceiptBuilder.build(
            listOf(TemplateLine(urutan = 0, jenis = JENIS_GARIS))
        )
        assertEquals(1, result.size)
        assertEquals("-".repeat(32), result.first().teks)
        assertTrue(result.first().pemisah)
    }

    @Test
    fun alignLeftCenterRightFitsWidth() {
        assertEquals("Toko", TemplateReceiptBuilder.align("Toko", RATA_KIRI))
        val tengah = TemplateReceiptBuilder.align("Toko", RATA_TENGAH)
        assertTrue(tengah.length <= 32)
        assertTrue(tengah.startsWith(" "))
        assertEquals("Toko", tengah.trim())
        assertEquals(14, tengah.length - tengah.trimStart().length)

        val kanan = TemplateReceiptBuilder.align("Toko", RATA_KANAN)
        assertEquals(32, kanan.length)
        assertTrue(kanan.endsWith("Toko"))
        assertTrue(kanan.startsWith(" "))
    }

    @Test
    fun multiLineTextSplitsIntoRows() {
        val result = TemplateReceiptBuilder.build(
            listOf(TemplateLine(urutan = 0, jenis = JENIS_TEKS, teks = "Baris satu\nBaris dua", rata = RATA_TENGAH))
        )
        assertEquals(2, result.size)
        assertEquals("Baris satu", result[0].teks.trim())
        assertEquals("Baris dua", result[1].teks.trim())
        assertTrue(result.all { it.teks.length <= 32 })
    }

    @Test
    fun boldAndUnderlineFollowEachLine() {
        val result = TemplateReceiptBuilder.build(
            listOf(
                TemplateLine(urutan = 0, jenis = JENIS_TEKS, teks = "Tebal", tebal = true),
                TemplateLine(urutan = 1, jenis = JENIS_TEKS, teks = "Garis", garisBawah = true),
                TemplateLine(urutan = 2, jenis = JENIS_TEKS, teks = "Biasa")
            )
        )
        assertTrue(result[0].tebal)
        assertTrue(!result[0].garisBawah)
        assertTrue(!result[1].tebal)
        assertTrue(result[1].garisBawah)
        assertTrue(!result[2].tebal && !result[2].garisBawah)
    }

    @Test
    fun longTextWrapsWithinWidth() {
        val result = TemplateReceiptBuilder.build(
            listOf(
                TemplateLine(
                    urutan = 0,
                    jenis = JENIS_TEKS,
                    teks = "Nama barang yang sangat panjang sekali sampai melebihi lebar kertas struk",
                    rata = RATA_KIRI
                )
            )
        )
        assertTrue(result.size > 1)
        result.forEach { line ->
            assertTrue("Terlalu panjang: '${line.teks}'", line.teks.length <= 32)
        }
    }

    @Test
    fun templateBytesHasAlignBoldUnderlineAndCut() {
        val printLines = TemplateReceiptBuilder.build(
            listOf(
                TemplateLine(urutan = 0, jenis = JENIS_TEKS, teks = "JUDUL", rata = RATA_TENGAH, tebal = true),
                TemplateLine(urutan = 1, jenis = JENIS_GARIS),
                TemplateLine(urutan = 2, jenis = JENIS_TEKS, teks = "Kanan", rata = RATA_KANAN, garisBawah = true)
            )
        )
        val data = EscPos.templateBytes(printLines)
        val text = String(data, Charsets.ISO_8859_1)

        // Init ESC @ di awal.
        assertEquals(0x1B, data[0].toInt() and 0xFF)
        assertEquals(0x40, data[1].toInt() and 0xFF)
        // Perintah rata tengah, tebal, garis bawah ada di byte.
        assertTrue(text.contains("\u001B\u0061\u0001"))
        assertTrue(text.contains("\u001B\u0045\u0001"))
        assertTrue(text.contains("\u001B\u002D\u0001"))
        // Garis pemisah 32 karakter.
        assertTrue(text.contains("-".repeat(32)))
        // Akhir: 5 feed lalu GS V B 0.
        val tail = data.copyOfRange(data.size - 9, data.size)
        val expectedTail = byteArrayOf(
            0x0A, 0x0A, 0x0A, 0x0A, 0x0A,
            0x1D, 0x56, 0x42, 0x00
        )
        assertTrue(tail.contentEquals(expectedTail))
        // Semua baris teks tidak lebih dari 32 karakter dan ikut terkirim.
        printLines.forEach { line ->
            assertTrue("Baris terlalu panjang: '${line.teks}'", line.teks.length <= 32)
            assertTrue(text.contains(line.teks))
        }
    }
}
