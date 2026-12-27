package com.strukku.app.backup

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.strukku.app.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class ThermerImportSummary(
    val templateCount: Int,
    val skippedLines: Int,
    val details: List<String>
)

/** Baca file .db Thermer lalu simpan isinya sebagai template Struk Toko. */
class ThermerImporter(private val context: Context, private val database: AppDatabase) {

    suspend fun import(uri: Uri): Result<ThermerImportSummary> = withContext(Dispatchers.IO) {
        val temp = File(context.cacheDir, "thermer-import.db")
        var db: SQLiteDatabase? = null
        try {
            val input = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("File tidak bisa dibuka."))
            input.use { src -> temp.outputStream().use { dst -> src.copyTo(dst) } }

            val header = ByteArray(16)
            val read = temp.inputStream().use { it.read(header) }
            if (read <= 0 || !DbBackupRules.isSqliteHeader(header.copyOf(read))) {
                return@withContext Result.failure(
                    IllegalArgumentException("File bukan database .db yang valid.")
                )
            }

            val opened = SQLiteDatabase.openDatabase(temp.path, null, SQLiteDatabase.OPEN_READONLY)
            db = opened

            val integrity = opened.rawQuery("PRAGMA integrity_check", null).use { c ->
                if (c.moveToFirst()) c.getString(0) else ""
            }
            if (!integrity.equals("ok", ignoreCase = true)) {
                return@withContext Result.failure(IllegalArgumentException("File database rusak."))
            }

            val columns = mutableMapOf<String, Set<String>>()
            for (table in ThermerRules.REQUIRED_COLUMNS.keys) {
                val cols = mutableSetOf<String>()
                opened.rawQuery("PRAGMA table_info($table)", null).use { c ->
                    while (c.moveToNext()) cols += c.getString(1)
                }
                if (cols.isNotEmpty()) columns[table] = cols
            }
            val problem = ThermerRules.validateSchema(columns)
            if (problem != null) {
                return@withContext Result.failure(IllegalArgumentException(problem))
            }

            val listCols = columns.getValue("savedlist")
            val entryCols = columns.getValue("savedentries")
            val listOrder = if ("sort" in listCols) "sort ASC, _id ASC" else "_id ASC"
            val lists = mutableListOf<ThermerListRow>()
            opened.rawQuery("SELECT _id, name FROM savedlist ORDER BY $listOrder", null).use { c ->
                while (c.moveToNext()) {
                    lists += ThermerListRow(c.getLong(0), c.getString(1) ?: "")
                }
            }

            val boldCol = if ("boldstatus" in entryCols) "boldstatus" else "0"
            val underlineCol = if ("underlinestatus" in entryCols) "underlinestatus" else "0"
            val entries = mutableListOf<ThermerEntryRow>()
            opened.rawQuery(
                "SELECT _id, savedlistid, type, content, align, $boldCol, $underlineCol, sort " +
                    "FROM savedentries ORDER BY savedlistid ASC, sort ASC, _id ASC",
                null
            ).use { c ->
                while (c.moveToNext()) {
                    entries += ThermerEntryRow(
                        id = c.getLong(0),
                        savedListId = c.getLong(1),
                        type = c.getInt(2),
                        content = c.getString(3) ?: "",
                        align = if (c.isNull(4)) 0 else c.getInt(4),
                        bold = if (c.isNull(5)) false else c.getInt(5) != 0,
                        underline = if (c.isNull(6)) false else c.getInt(6) != 0,
                        sort = if (c.isNull(7)) 0 else c.getInt(7)
                    )
                }
            }

            val converted = ThermerConverter.convert(lists, entries)
            if (converted.isEmpty()) {
                return@withContext Result.failure(
                    IllegalArgumentException("File Thermer tidak berisi template.")
                )
            }

            val added = database.importTemplates(
                converted.map { it.name to it.lines }
            )
            val skipped = converted.sumOf { it.skippedCount }
            val details = converted
                .filter { it.skippedCount > 0 }
                .map { "Template \"${it.name}\": ${it.skippedCount} baris gambar/tidak didukung dilewati." }
            Result.success(ThermerImportSummary(added, skipped, details))
        } catch (e: SecurityException) {
            Result.failure(IllegalStateException("File tidak bisa dibaca. Pilih file .db lain."))
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try {
                db?.close()
            } catch (e: Exception) {
                // abaikan
            }
            temp.delete()
        }
    }
}
