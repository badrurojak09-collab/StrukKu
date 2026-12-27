package com.strukku.app.backup

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.strukku.app.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Ekspor dan impor file database .db aplikasi. */
class DbBackup(private val context: Context, private val database: AppDatabase) {

    suspend fun export(): Result<File> = withContext(Dispatchers.IO) {
        try {
            database.checkpoint()
            val source = context.getDatabasePath(AppDatabase.DB_NAME)
            if (!source.exists()) {
                return@withContext Result.failure(IllegalStateException("Database belum ada."))
            }
            val dir = File(context.cacheDir, "export").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val target = File(dir, DbBackupRules.exportFileName(System.currentTimeMillis()))
            source.copyTo(target, overwrite = true)
            val problem = validateFile(target)
            if (problem != null) {
                target.delete()
                return@withContext Result.failure(IllegalStateException(problem))
            }
            Result.success(target)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun import(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        val temp = File(context.cacheDir, "import-strukku.db")
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("File tidak bisa dibuka."))
            input.use { src -> temp.outputStream().use { dst -> src.copyTo(dst) } }

            val header = ByteArray(16)
            val read = temp.inputStream().use { it.read(header) }
            if (read <= 0 || !DbBackupRules.isSqliteHeader(header.copyOf(read))) {
                temp.delete()
                return@withContext Result.failure(
                    IllegalArgumentException("File bukan database .db yang valid.")
                )
            }
            val problem = validateFile(temp)
            if (problem != null) {
                temp.delete()
                return@withContext Result.failure(IllegalArgumentException(problem))
            }

            val target = context.getDatabasePath(AppDatabase.DB_NAME)
            target.parentFile?.mkdirs()
            val old = File(context.cacheDir, "strukku-sebelum-impor.db")
            database.checkpoint()
            database.close()
            if (target.exists()) target.copyTo(old, overwrite = true)

            try {
                temp.copyTo(target, overwrite = true)
                deleteSideFiles(target)
                // Buka untuk memastikan file baru bisa dipakai aplikasi.
                database.writableDatabase
                temp.delete()
                Result.success(Unit)
            } catch (e: Exception) {
                // Kembalikan database lama supaya data tidak rusak.
                try {
                    if (old.exists()) old.copyTo(target, overwrite = true)
                    deleteSideFiles(target)
                    database.close()
                } catch (ignored: Exception) {
                    // abaikan
                }
                temp.delete()
                Result.failure(
                    IllegalStateException("Gagal mengganti database. Data lama tetap dipakai.")
                )
            }
        } catch (e: SecurityException) {
            temp.delete()
            Result.failure(IllegalStateException("File tidak bisa dibaca. Pilih file .db lain."))
        } catch (e: Exception) {
            temp.delete()
            Result.failure(e)
        }
    }

    private fun deleteSideFiles(dbFile: File) {
        listOf("-wal", "-shm", "-journal").forEach { File(dbFile.path + it).delete() }
    }

    private fun validateFile(file: File): String? {
        var db: SQLiteDatabase? = null
        try {
            val opened = SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
            db = opened
            val integrity = opened.rawQuery("PRAGMA integrity_check", null).use { c ->
                if (c.moveToFirst()) c.getString(0) else ""
            }
            if (!integrity.equals("ok", ignoreCase = true)) return "File database rusak."

            val tables = mutableMapOf<String, Set<String>>()
            for (table in DbBackupRules.REQUIRED_COLUMNS.keys) {
                val columns = mutableSetOf<String>()
                opened.rawQuery("PRAGMA table_info($table)", null).use { c ->
                    while (c.moveToNext()) columns += c.getString(1)
                }
                if (columns.isNotEmpty()) tables[table] = columns
            }
            return DbBackupRules.validateSchema(tables)
        } catch (e: Exception) {
            return "File bukan database .db yang valid."
        } finally {
            try {
                db?.close()
            } catch (e: Exception) {
                // abaikan
            }
        }
    }
}
