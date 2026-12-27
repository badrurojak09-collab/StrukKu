package com.strukku.app.backup

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Aturan validasi file database. Tidak butuh Android, jadi bisa dites dengan unit test. */
object DbBackupRules {

    const val EXTENSION = ".db"
    const val MAGIC = "SQLite format 3"

    val REQUIRED_COLUMNS: Map<String, Set<String>> = mapOf(
        "toko" to setOf("nama", "alamat", "telepon", "catatan", "kasir", "no_trans"),
        "pengaturan" to setOf("kunci", "nilai"),
        "produk" to setOf("nama", "jumlah", "harga"),
        "riwayat" to setOf("waktu", "no_trans", "kasir", "total", "bayar", "isi")
    )

    fun isSqliteHeader(header: ByteArray): Boolean {
        if (header.size < MAGIC.length) return false
        return String(header, 0, MAGIC.length, Charsets.US_ASCII) == MAGIC
    }

    /** Kembalikan pesan kesalahan, atau null kalau tabel dan kolom lengkap. */
    fun validateSchema(tables: Map<String, Set<String>>): String? {
        for ((table, columns) in REQUIRED_COLUMNS) {
            val found = tables[table]
                ?: return "File bukan database Struk Toko: tabel '$table' tidak ditemukan."
            val missing = columns - found
            if (missing.isNotEmpty()) {
                return "File bukan database Struk Toko: kolom '${missing.first()}' di tabel '$table' tidak ada."
            }
        }
        return null
    }

    fun exportFileName(millis: Long): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date(millis))
        return "StrukKu-$stamp$EXTENSION"
    }
}
