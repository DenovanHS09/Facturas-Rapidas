package com.empa.facturasrapidas.data.local

import android.content.Context
import android.net.Uri
import android.database.sqlite.SQLiteDatabase
import java.io.File
import java.io.FileInputStream

object DatabaseBackup {
    private const val DATABASE_NAME = "facturas-rapidas.db"
    private val requiredTables = setOf("clients", "products", "invoices", "offers", "document_lines", "company_profile")

    fun export(context: Context, database: AppDatabase, destination: Uri) {
        val checkpoint = database.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)")
        checkpoint.use {
            if (it.moveToFirst() && it.getInt(0) != 0) {
                throw IllegalStateException("No se pudo consolidar la base de datos para crear el respaldo.")
            }
        }
        val source = context.getDatabasePath(DATABASE_NAME)
        require(source.exists() && source.length() > 0L) { "La base de datos todavía no contiene información." }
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
            val header = ByteArray(16)
            FileInputStream(temporary).use { input ->
                require(input.read(header) == 16 && String(header, Charsets.US_ASCII) == "SQLite format 3\u0000") {
                    "El archivo no es un respaldo SQLite válido."
                }
            }
            val checkDb = SQLiteDatabase.openDatabase(temporary.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
            try {
                checkDb.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                    require(cursor.moveToFirst() && cursor.getString(0) == "ok") { "El respaldo está dañado." }
                }
                val tables = mutableSetOf<String>()
                checkDb.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { cursor ->
                    while (cursor.moveToNext()) tables.add(cursor.getString(0))
                }
                require(tables.containsAll(requiredTables)) { "El respaldo no pertenece a Facturas Rápidas o está incompleto." }
            } finally {
                checkDb.close()
            }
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
}
