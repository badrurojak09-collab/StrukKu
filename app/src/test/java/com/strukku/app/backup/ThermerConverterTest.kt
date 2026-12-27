package com.strukku.app.backup

import com.strukku.app.template.JENIS_GARIS
import com.strukku.app.template.JENIS_TEKS
import com.strukku.app.template.RATA_KANAN
import com.strukku.app.template.RATA_KIRI
import com.strukku.app.template.RATA_TENGAH
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThermerConverterTest {

    private fun entry(
        id: Long,
        listId: Long,
        type: Int,
        content: String,
        sort: Int,
        align: Int = 0,
        bold: Boolean = false,
        underline: Boolean = false
    ) = ThermerEntryRow(id, listId, type, content, align, bold, underline, sort)

    @Test
    fun convertsSampleSpbuTemplateWith17Rows() {
        val lines = listOf(
            entry(1, 10, 0, "SPBU 34.431.21", 0, RATA_TENGAH, bold = true),
            entry(2, 10, 0, "Jl. Lkr. Sel", 1, RATA_TENGAH),
            entry(3, 10, 0, "---", 2, 0),
            entry(4, 10, 0, "No. Trans : 0001", 3, RATA_KIRI),
            entry(5, 10, 0, "Waktu     : 10/12/2026", 4),
            entry(6, 10, 15, "---", 5),
            entry(7, 10, 0, "Produk         Qty   Harga", 6),
            entry(8, 10, 3, "{\"width\":200,\"height\":80}", 7),
            entry(9, 10, 0, "Pertalite        10   10.000", 8),
            entry(10, 10, 0, "Subtotal              100.000", 9),
            entry(11, 10, 15, "---", 10),
            entry(12, 10, 0, "Total                 100.000", 11, RATA_KANAN, bold = true),
            entry(13, 10, 0, "Tunai                 100.000", 12),
            entry(14, 10, 0, "Kembali                     0", 13, underline = true),
            entry(15, 10, 0, "Operator: Siti", 14),
            entry(16, 10, 0, "Terima kasih", 15, RATA_TENGAH),
            entry(17, 10, 0, "Sampai jumpa", 16, RATA_TENGAH)
        )
        val result = ThermerConverter.convert(listOf(ThermerListRow(10, "Struk SPBU 2024")), lines.shuffled())

        assertEquals(1, result.size)
        val template = result.first()
        assertEquals("Struk SPBU 2024", template.name)
        // 17 baris asal: 1 gambar dilewati, sisa 16 baris.
        assertEquals(16, template.lines.size)
        assertEquals(1, template.skippedCount)
        // 3 garis pemisah: type 15 dan teks "---" tetap baris teks biasa.
        assertEquals(2, template.lines.count { it.jenis == JENIS_GARIS })
        assertEquals(14, template.lines.count { it.jenis == JENIS_TEKS })

        assertTrue(template.lines.first().tebal)
        assertEquals(RATA_TENGAH, template.lines.first().rata)
        assertEquals((0..15).toList(), template.lines.map { it.urutan })

        val kanan = template.lines.first { it.teks.startsWith("Total") }
        assertEquals(RATA_KANAN, kanan.rata)
        assertTrue(kanan.tebal)
        val bawah = template.lines.first { it.teks.startsWith("Kembali") }
        assertTrue(bawah.garisBawah)
    }

    @Test
    fun skipsImagesAndUnknownTypesAndCountsThem() {
        val entries = listOf(
            entry(1, 1, 0, "Teks A", 0),
            entry(2, 1, 3, "{}", 1),
            entry(3, 1, 4, "barcode", 2),
            entry(4, 1, 0, "Teks B", 3)
        )
        val result = ThermerConverter.convert(listOf(ThermerListRow(1, "Campur")), entries).first()
        assertEquals(listOf("Teks A", "Teks B"), result.lines.map { it.teks })
        assertEquals(2, result.skippedCount)
    }

    @Test
    fun multiLineTextIsKeptAsOneLineWithNewlines() {
        val entries = listOf(entry(1, 1, 0, "Baris 1\nBaris 2", 0))
        val result = ThermerConverter.convert(listOf(ThermerListRow(1, "Multi")), entries).first()
        assertEquals(1, result.lines.size)
        assertEquals("Baris 1\nBaris 2", result.lines.first().teks)
    }

    @Test
    fun alignIsLimitedToValidValues() {
        val entries = listOf(
            entry(1, 1, 0, "A", 0, align = 9),
            entry(2, 1, 0, "B", 1, align = -3)
        )
        val result = ThermerConverter.convert(listOf(ThermerListRow(1, "Rata")), entries).first()
        assertEquals(RATA_KANAN, result.lines[0].rata)
        assertEquals(RATA_KIRI, result.lines[1].rata)
    }

    @Test
    fun templateWithoutEntriesBecomesEmptyTemplate() {
        val result = ThermerConverter.convert(listOf(ThermerListRow(5, "Kosong")), emptyList()).first()
        assertEquals("Kosong", result.name)
        assertTrue(result.lines.isEmpty())
        assertEquals(0, result.skippedCount)
    }

    @Test
    fun emptyNameGetsFallbackName() {
        val result = ThermerConverter.convert(listOf(ThermerListRow(7, "  ")), emptyList()).first()
        assertEquals("Template Thermer 7", result.name)
    }

    private fun validThermerTables(): Map<String, Set<String>> = mapOf(
        "savedlist" to setOf("_id", "name", "icontype", "entriescount", "sort", "type"),
        "savedentries" to setOf("_id", "savedlistid", "boldstatus", "underlinestatus", "type", "content", "align", "sort")
    )

    @Test
    fun validThermerSchemaPasses() {
        assertNull(ThermerRules.validateSchema(validThermerTables()))
    }

    @Test
    fun missingThermerTableIsRejected() {
        val tables = validThermerTables().toMutableMap()
        tables.remove("savedentries")
        val msg = ThermerRules.validateSchema(tables)
        assertNotNull(msg)
        assertTrue(msg!!.contains("savedentries"))
    }

    @Test
    fun missingThermerColumnIsRejected() {
        val tables = validThermerTables().toMutableMap()
        tables["savedentries"] = tables.getValue("savedentries") - "content"
        val msg = ThermerRules.validateSchema(tables)
        assertNotNull(msg)
        assertTrue(msg!!.contains("content"))
    }
}
