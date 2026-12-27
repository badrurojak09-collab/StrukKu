package com.strukku.app.backup

/** Aturan validasi file database Thermer. Tidak butuh Android, bisa dites. */
object ThermerRules {

    val REQUIRED_COLUMNS: Map<String, Set<String>> = mapOf(
        "savedlist" to setOf("_id", "name"),
        "savedentries" to setOf("_id", "savedlistid", "type", "content", "align", "sort")
    )

    /** Kembalikan pesan kesalahan, atau null kalau file cocok. */
    fun validateSchema(tables: Map<String, Set<String>>): String? {
        for ((table, columns) in REQUIRED_COLUMNS) {
            val found = tables[table]
                ?: return "File bukan database Thermer: tabel '$table' tidak ditemukan."
            val missing = columns - found
            if (missing.isNotEmpty()) {
                return "File bukan database Thermer: kolom '${missing.first()}' di tabel '$table' tidak ada."
            }
        }
        return null
    }
}
