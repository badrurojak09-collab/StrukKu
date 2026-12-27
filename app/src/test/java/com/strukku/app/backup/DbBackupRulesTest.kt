package com.strukku.app.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DbBackupRulesTest {

    private fun validTables(): Map<String, Set<String>> =
        DbBackupRules.REQUIRED_COLUMNS.mapValues { it.value + "id" }

    @Test
    fun validSchemaPasses() {
        assertNull(DbBackupRules.validateSchema(validTables()))
    }

    @Test
    fun missingTableIsRejected() {
        val tables = validTables().toMutableMap()
        tables.remove("produk")
        val msg = DbBackupRules.validateSchema(tables)
        assertNotNull(msg)
        assertTrue(msg!!.contains("produk"))
    }

    @Test
    fun missingColumnIsRejected() {
        val tables = validTables().toMutableMap()
        tables["riwayat"] = tables.getValue("riwayat") - "total"
        val msg = DbBackupRules.validateSchema(tables)
        assertNotNull(msg)
        assertTrue(msg!!.contains("total"))
    }

    @Test
    fun sqliteHeaderIsChecked() {
        val header = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
        assertTrue(DbBackupRules.isSqliteHeader(header))
        assertFalse(DbBackupRules.isSqliteHeader("bukan database".toByteArray()))
        assertFalse(DbBackupRules.isSqliteHeader(ByteArray(3)))
    }

    @Test
    fun exportFileNameUsesDbExtension() {
        val name = DbBackupRules.exportFileName(0L)
        assertTrue(name.startsWith("StrukKu-"))
        assertTrue(name.endsWith(".db"))
    }

    @Test
    fun requiredColumnsCoverDatabaseTables() {
        assertEquals(
            setOf("toko", "pengaturan", "produk", "riwayat"),
            DbBackupRules.REQUIRED_COLUMNS.keys
        )
    }
}
