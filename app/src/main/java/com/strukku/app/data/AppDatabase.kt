package com.strukku.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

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

/** Database SQLite aplikasi: data toko, pengaturan, produk, dan riwayat cetak. */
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
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Versi pertama. Belum ada migrasi.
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
        const val DB_VERSION = 1
        const val KEY_PRINTER = "printer"
    }
}
