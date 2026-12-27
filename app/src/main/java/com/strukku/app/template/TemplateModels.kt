package com.strukku.app.template

const val JENIS_TEKS = 0
const val JENIS_GARIS = 1

const val RATA_KIRI = 0
const val RATA_TENGAH = 1
const val RATA_KANAN = 2

data class Template(
    val id: Long,
    val nama: String,
    val aktif: Boolean,
    val sumber: String,
    val lines: List<TemplateLine>
)

data class TemplateLine(
    val id: Long = 0,
    val templateId: Long = 0,
    val urutan: Int = 0,
    val jenis: Int = JENIS_TEKS,
    val teks: String = "",
    val rata: Int = RATA_KIRI,
    val tebal: Boolean = false,
    val garisBawah: Boolean = false
)

/** Satu baris siap cetak setelah diatur rata dan lebarnya. */
data class TemplatePrintLine(
    val teks: String,
    val rata: Int = RATA_KIRI,
    val tebal: Boolean = false,
    val garisBawah: Boolean = false,
    val pemisah: Boolean = false
)
