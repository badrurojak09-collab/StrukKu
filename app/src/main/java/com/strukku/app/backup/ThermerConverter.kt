package com.strukku.app.backup

import com.strukku.app.template.JENIS_GARIS
import com.strukku.app.template.JENIS_TEKS
import com.strukku.app.template.RATA_KANAN
import com.strukku.app.template.RATA_KIRI
import com.strukku.app.template.TemplateLine

data class ThermerListRow(
    val id: Long,
    val name: String
)

data class ThermerEntryRow(
    val id: Long,
    val savedListId: Long,
    val type: Int,
    val content: String,
    val align: Int,
    val bold: Boolean,
    val underline: Boolean,
    val sort: Int
)

data class ConvertedTemplate(
    val name: String,
    val lines: List<TemplateLine>,
    val skippedCount: Int
)

/** Ubah template Thermer menjadi template Struk Toko. */
object ThermerConverter {

    const val TYPE_TEXT = 0
    const val TYPE_IMAGE = 3
    const val TYPE_SEPARATOR = 15

    fun convert(lists: List<ThermerListRow>, entries: List<ThermerEntryRow>): List<ConvertedTemplate> {
        return lists.map { list ->
            val rows = entries
                .filter { it.savedListId == list.id }
                .sortedWith(compareBy<ThermerEntryRow> { it.sort }.thenBy { it.id })
            val lines = mutableListOf<TemplateLine>()
            var skipped = 0

            for (row in rows) {
                when (row.type) {
                    TYPE_TEXT -> lines += TemplateLine(
                        urutan = lines.size,
                        jenis = JENIS_TEKS,
                        teks = row.content,
                        rata = row.align.coerceIn(RATA_KIRI, RATA_KANAN),
                        tebal = row.bold,
                        garisBawah = row.underline
                    )
                    TYPE_SEPARATOR -> lines += TemplateLine(
                        urutan = lines.size,
                        jenis = JENIS_GARIS
                    )
                    else -> skipped++ // gambar (type 3) dan tipe lain dilewati
                }
            }

            ConvertedTemplate(
                name = list.name.trim().ifEmpty { "Template Thermer ${list.id}" },
                lines = lines,
                skippedCount = skipped
            )
        }
    }
}
