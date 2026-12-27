package com.strukku.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.strukku.app.template.JENIS_GARIS
import com.strukku.app.template.JENIS_TEKS
import com.strukku.app.template.RATA_KIRI
import com.strukku.app.template.RATA_TENGAH
import com.strukku.app.template.Template
import com.strukku.app.template.TemplateLine

data class Toko(
    val nama: String = "",
    val alamat: String = "",
    val telepon: String = "",
    val catatan: String = "",
    val kasir: String = "",
    val noTrans: String = "0001"
)

data class Produk(val nama: String, val jumlah: Int, val harga: Long)

data class Riwayat(
    val waktu: String,
    val noTrans: String,
    val kasir: String,
    val total: Long,
    val bayar: Long,
    val isi: String
)

/** Database SQLite aplikasi: data toko, pengaturan, produk, riwayat, dan template struk. */
class AppDatabase(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE toko (" +
                "id INTEGER PRIMARY KEY, " +
                "nama TEXT NOT NULL DEFAULT '', " +
                "alamat TEXT NOT NULL DEFAULT '', " +
                "telepon TEXT NOT NULL DEFAULT '', " +
                "catatan TEXT NOT NULL DEFAULT '', " +
                "kasir TEXT NOT NULL DEFAULT '', " +
                "no_trans TEXT NOT NULL DEFAULT '0001')"
        )
        db.execSQL(
            "CREATE TABLE pengaturan (kunci TEXT PRIMARY KEY, nilai TEXT NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE produk (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "nama TEXT NOT NULL, " +
                "jumlah INTEGER NOT NULL, " +
                "harga INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE riwayat (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "waktu TEXT NOT NULL, " +
                "no_trans TEXT NOT NULL, " +
                "kasir TEXT NOT NULL, " +
                "total INTEGER NOT NULL, " +
                "bayar INTEGER NOT NULL, " +
                "isi TEXT NOT NULL)"
        )
        createTemplateTables(db)
        insertStarterTemplate(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            createTemplateTables(db)
        }
    }

    private fun createTemplateTables(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS template (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "nama TEXT NOT NULL, " +
                "aktif INTEGER NOT NULL DEFAULT 0, " +
                "sumber TEXT NOT NULL DEFAULT 'lokal')"
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS template_baris (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "template_id INTEGER NOT NULL, " +
                "urutan INTEGER NOT NULL DEFAULT 0, " +
                "jenis INTEGER NOT NULL DEFAULT 0, " +
                "teks TEXT NOT NULL DEFAULT '', " +
                "rata INTEGER NOT NULL DEFAULT 0, " +
                "tebal INTEGER NOT NULL DEFAULT 0, " +
                "garis_bawah INTEGER NOT NULL DEFAULT 0)"
        )
    }

    private fun insertStarterTemplate(db: SQLiteDatabase) {
        val templateId = db.insert(
            "template",
            null,
            ContentValues().apply {
                put("nama", "Contoh Template")
                put("aktif", 1)
                put("sumber", "lokal")
            }
        )
        val lines = listOf(
            TemplateLine(urutan = 0, jenis = JENIS_TEKS, teks = "NAMA TOKO", rata = RATA_TENGAH, tebal = true),
            TemplateLine(urutan = 1, jenis = JENIS_TEKS, teks = "Alamat toko\nTelp: 0812-0000-0000", rata = RATA_TENGAH),
            TemplateLine(urutan = 2, jenis = JENIS_GARIS),
            TemplateLine(urutan = 3, jenis = JENIS_TEKS, teks = "Terima kasih sudah berbelanja", rata = RATA_TENGAH),
            TemplateLine(urutan = 4, jenis = JENIS_GARIS)
        )
        lines.forEach { line ->
            db.insert("template_baris", null, ContentValues().apply {
                put("template_id", templateId)
                put("urutan", line.urutan)
                put("jenis", line.jenis)
                put("teks", line.teks)
                put("rata", line.rata)
                put("tebal", if (line.tebal) 1 else 0)
                put("garis_bawah", if (line.garisBawah) 1 else 0)
            })
        }
    }

    fun saveToko(toko: Toko) {
        val values = ContentValues().apply {
            put("id", 1)
            put("nama", toko.nama)
            put("alamat", toko.alamat)
            put("telepon", toko.telepon)
            put("catatan", toko.catatan)
            put("kasir", toko.kasir)
            put("no_trans", toko.noTrans)
        }
        writableDatabase.insertWithOnConflict("toko", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun loadToko(): Toko? {
        readableDatabase.rawQuery(
            "SELECT nama, alamat, telepon, catatan, kasir, no_trans FROM toko WHERE id = 1",
            null
        ).use { c ->
            if (!c.moveToFirst()) return null
            return Toko(
                nama = c.getString(0),
                alamat = c.getString(1),
                telepon = c.getString(2),
                catatan = c.getString(3),
                kasir = c.getString(4),
                noTrans = c.getString(5)
            )
        }
    }

    fun saveSetting(kunci: String, nilai: String) {
        val values = ContentValues().apply {
            put("kunci", kunci)
            put("nilai", nilai)
        }
        writableDatabase.insertWithOnConflict("pengaturan", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun loadSetting(kunci: String): String? {
        readableDatabase.rawQuery(
            "SELECT nilai FROM pengaturan WHERE kunci = ?",
            arrayOf(kunci)
        ).use { c ->
            return if (c.moveToFirst()) c.getString(0) else null
        }
    }

    fun replaceProduk(items: List<Produk>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("produk", null, null)
            items.forEach { item ->
                val values = ContentValues().apply {
                    put("nama", item.nama)
                    put("jumlah", item.jumlah)
                    put("harga", item.harga)
                }
                db.insert("produk", null, values)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun loadProduk(): List<Produk> {
        val out = mutableListOf<Produk>()
        readableDatabase.rawQuery(
            "SELECT nama, jumlah, harga FROM produk ORDER BY id ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                out += Produk(c.getString(0), c.getInt(1), c.getLong(2))
            }
        }
        return out
    }

    fun addRiwayat(riwayat: Riwayat) {
        val values = ContentValues().apply {
            put("waktu", riwayat.waktu)
            put("no_trans", riwayat.noTrans)
            put("kasir", riwayat.kasir)
            put("total", riwayat.total)
            put("bayar", riwayat.bayar)
            put("isi", riwayat.isi)
        }
        writableDatabase.insert("riwayat", null, values)
    }

    fun countRiwayat(): Int {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM riwayat", null).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    // ---- Template ----

    fun loadTemplates(): List<Template> {
        val db = readableDatabase
        val linesByTemplate = mutableMapOf<Long, MutableList<TemplateLine>>()
        db.rawQuery(
            "SELECT id, template_id, urutan, jenis, teks, rata, tebal, garis_bawah " +
                "FROM template_baris ORDER BY template_id ASC, urutan ASC, id ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val line = TemplateLine(
                    id = c.getLong(0),
                    templateId = c.getLong(1),
                    urutan = c.getInt(2),
                    jenis = c.getInt(3),
                    teks = c.getString(4) ?: "",
                    rata = c.getInt(5),
                    tebal = c.getInt(6) != 0,
                    garisBawah = c.getInt(7) != 0
                )
                linesByTemplate.getOrPut(line.templateId) { mutableListOf() } += line
            }
        }
        val out = mutableListOf<Template>()
        db.rawQuery(
            "SELECT id, nama, aktif, sumber FROM template ORDER BY id ASC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                out += Template(
                    id = id,
                    nama = c.getString(1) ?: "",
                    aktif = c.getInt(2) != 0,
                    sumber = c.getString(3) ?: "lokal",
                    lines = linesByTemplate[id] ?: emptyList()
                )
            }
        }
        return out
    }

    fun insertTemplate(nama: String, line: TemplateLine? = null): Long {
        val db = writableDatabase
        val hasActive = db.rawQuery("SELECT COUNT(*) FROM template WHERE aktif = 1", null).use { c ->
            c.moveToFirst() && c.getInt(0) > 0
        }
        val id = db.insert(
            "template",
            null,
            ContentValues().apply {
                put("nama", nama)
                put("aktif", if (hasActive) 0 else 1)
                put("sumber", "lokal")
            }
        )
        if (line != null) {
            insertTemplateLine(id, line)
        }
        return id
    }

    fun renameTemplate(id: Long, nama: String) {
        writableDatabase.update(
            "template",
            ContentValues().apply { put("nama", nama) },
            "id = ?",
            arrayOf(id.toString())
        )
    }

    fun deleteTemplate(id: Long) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("template_baris", "template_id = ?", arrayOf(id.toString()))
            db.delete("template", "id = ?", arrayOf(id.toString()))
            ensureActiveTemplate(db)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun setActiveTemplate(id: Long) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("UPDATE template SET aktif = 0")
            db.execSQL("UPDATE template SET aktif = 1 WHERE id = ?", arrayOf(id.toString()))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun duplicateTemplate(sourceId: Long, newName: String): Long {
        val source = loadTemplates().firstOrNull { it.id == sourceId }
        val db = writableDatabase
        val newId = insertTemplate(newName)
        if (source != null) {
            source.lines.forEach { line ->
                insertTemplateLine(newId, line.copy(id = 0, templateId = newId))
            }
        }
        return newId
    }

    private fun ensureActiveTemplate(db: SQLiteDatabase) {
        val hasActive = db.rawQuery("SELECT COUNT(*) FROM template WHERE aktif = 1", null).use { c ->
            c.moveToFirst() && c.getInt(0) > 0
        }
        if (!hasActive) {
            db.execSQL("UPDATE template SET aktif = 1 WHERE id = (SELECT MIN(id) FROM template)")
        }
    }

    fun insertTemplateLine(templateId: Long, line: TemplateLine): Long {
        val db = writableDatabase
        val urutan = db.rawQuery(
            "SELECT COALESCE(MAX(urutan), -1) + 1 FROM template_baris WHERE template_id = ?",
            arrayOf(templateId.toString())
        ).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }
        return db.insert(
            "template_baris",
            null,
            ContentValues().apply {
                put("template_id", templateId)
                put("urutan", urutan)
                put("jenis", line.jenis)
                put("teks", line.teks)
                put("rata", line.rata)
                put("tebal", if (line.tebal) 1 else 0)
                put("garis_bawah", if (line.garisBawah) 1 else 0)
            }
        )
    }

    fun updateTemplateLine(line: TemplateLine) {
        writableDatabase.update(
            "template_baris",
            ContentValues().apply {
                put("jenis", line.jenis)
                put("teks", line.teks)
                put("rata", line.rata)
                put("tebal", if (line.tebal) 1 else 0)
                put("garis_bawah", if (line.garisBawah) 1 else 0)
                put("urutan", line.urutan)
            },
            "id = ?",
            arrayOf(line.id.toString())
        )
    }

    fun deleteTemplateLine(lineId: Long) {
        writableDatabase.delete("template_baris", "id = ?", arrayOf(lineId.toString()))
    }

    fun saveTemplateOrder(templateId: Long, lines: List<TemplateLine>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            lines.forEachIndexed { index, line ->
                db.update(
                    "template_baris",
                    ContentValues().apply { put("urutan", index) },
                    "id = ? AND template_id = ?",
                    arrayOf(line.id.toString(), templateId.toString())
                )
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    /** Tambah template hasil impor. Template pertama jadi aktif kalau belum ada yang aktif. */
    fun importTemplates(items: List<Pair<String, List<TemplateLine>>>): Int {
        val db = writableDatabase
        var added = 0
        db.beginTransaction()
        try {
            var hasActive = db.rawQuery("SELECT COUNT(*) FROM template WHERE aktif = 1", null).use { c ->
                c.moveToFirst() && c.getInt(0) > 0
            }
            for ((nama, lines) in items) {
                val templateId = db.insert(
                    "template",
                    null,
                    ContentValues().apply {
                        put("nama", nama)
                        put("aktif", if (hasActive) 0 else 1)
                        put("sumber", "thermer")
                    }
                )
                if (!hasActive) hasActive = true
                lines.forEachIndexed { index, line ->
                    db.insert("template_baris", null, ContentValues().apply {
                        put("template_id", templateId)
                        put("urutan", index)
                        put("jenis", line.jenis)
                        put("teks", line.teks)
                        put("rata", line.rata)
                        put("tebal", if (line.tebal) 1 else 0)
                        put("garis_bawah", if (line.garisBawah) 1 else 0)
                    })
                }
                added++
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return added
    }

    /** Tulis isi WAL ke file utama supaya file .db lengkap saat disalin. */
    fun checkpoint() {
        try {
            writableDatabase.rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).use { c ->
                c.moveToFirst()
            }
        } catch (e: Exception) {
            // Mode jurnal biasa tidak punya WAL. Abaikan.
        }
    }

    companion object {
        const val DB_NAME = "strukku.db"
        const val DB_VERSION = 2
        const val KEY_PRINTER = "printer"
    }
}
