package com.empa.facturasrapidas.data.local

import android.content.Context
import android.net.Uri
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.io.FileInputStream

object DatabaseBackup {
    private const val DATABASE_NAME = "facturas-rapidas.db"
    private const val ROOM_IDENTITY_HASH = "ae518b76f7f6b586c3c3b733135521be"
    private val requiredTables = setOf(
        "clients", "products", "invoices", "offers",
        "document_lines", "company_profile", "c3_batches", "room_master_table"
    )

    fun export(context: Context, database: AppDatabase, destination: Uri) {
        database.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { checkpoint ->
            if (checkpoint.moveToFirst() && checkpoint.getInt(0) != 0) {
                throw IllegalStateException("No se pudo consolidar la base de datos para crear el respaldo.")
            }
        }
        val source = context.getDatabasePath(DATABASE_NAME)
        require(source.exists() && source.length() > 0L) { "La base de datos todavía no contiene información." }
        validateDatabase(source)
        context.contentResolver.openOutputStream(destination, "w")?.use { output ->
            FileInputStream(source).use { input -> input.copyTo(output) }
        } ?: throw IllegalStateException("No se pudo crear el archivo de respaldo.")
    }

    fun restore(context: Context, database: AppDatabase, sourceUri: Uri) {
        val temporary = File(context.cacheDir, "restore-facturas-rapidas.tmp")
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            temporary.outputStream().use { output -> input.copyTo(output) }
        } ?: throw IllegalArgumentException("No se pudo leer el archivo seleccionado.")
        try {
            validateDatabase(temporary)
            val target = context.getDatabasePath(DATABASE_NAME)
            val rollback = File(context.cacheDir, "restore-facturas-rapidas-previous.db")
            database.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { checkpoint ->
                if (checkpoint.moveToFirst() && checkpoint.getInt(0) != 0) {
                    throw IllegalStateException("No se pudo preparar la base de datos actual para restaurar.")
                }
            }
            require(target.exists() && target.length() > 0L) { "No se encontró la base de datos actual para proteger la restauración." }
            target.copyTo(rollback, overwrite = true)
            database.close()
            try {
                File(target.path + "-wal").delete()
                File(target.path + "-shm").delete()
                temporary.copyTo(target, overwrite = true)
                File(target.path + "-wal").delete()
                File(target.path + "-shm").delete()
                rollback.delete()
            } catch (restoreError: Exception) {
                target.delete()
                if (rollback.exists()) rollback.copyTo(target, overwrite = true)
                File(target.path + "-wal").delete()
                File(target.path + "-shm").delete()
                throw IllegalStateException("No se pudo completar la restauración. Se conservó la base de datos anterior.", restoreError)
            }
        } finally {
            temporary.delete()
        }
    }

    private fun validateDatabase(file: File) {
        require(file.exists() && file.length() > 100L) { "El respaldo está vacío o incompleto." }
        val header = ByteArray(16)
        FileInputStream(file).use { input ->
            require(input.read(header) == 16 && String(header, Charsets.US_ASCII) == "SQLite format 3\u0000") {
                "El archivo no es un respaldo SQLite válido."
            }
        }
        val checkDb = SQLiteDatabase.openDatabase(file.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        try {
            checkDb.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                require(cursor.moveToFirst() && cursor.getString(0) == "ok") { "El respaldo está dañado." }
            }
            checkDb.rawQuery("PRAGMA user_version", null).use { cursor ->
                require(cursor.moveToFirst() && cursor.getInt(0) == 7) { "El respaldo no usa el esquema v7." }
            }
            val tables = mutableSetOf<String>()
            checkDb.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { cursor ->
                while (cursor.moveToNext()) tables.add(cursor.getString(0))
            }
            require(tables.containsAll(requiredTables)) { "El respaldo no pertenece a Facturas Rápidas o está incompleto." }
            val identityHash = checkDb.rawQuery(
                "SELECT identity_hash FROM room_master_table WHERE id=42 LIMIT 1", null
            ).use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
            require(identityHash == ROOM_IDENTITY_HASH) { "El respaldo usa una versión incompatible de la base de datos." }
        } finally {
            checkDb.close()
        }
    }
}
