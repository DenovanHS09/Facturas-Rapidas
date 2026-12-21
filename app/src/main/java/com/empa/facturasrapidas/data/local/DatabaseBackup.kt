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
        checkpoint(database, "No se pudo consolidar la base de datos para crear el respaldo.")
        val source = context.getDatabasePath(DATABASE_NAME)
        require(source.exists() && source.length() > 0L) { "La base de datos todavía no contiene información." }
        validateDatabase(source)
        val snapshot = File(context.cacheDir, "export-facturas-rapidas.tmp")
        try {
            source.copyTo(snapshot, overwrite = true)
            validateDatabase(snapshot)
            context.contentResolver.openOutputStream(destination, "w")?.use { output ->
                FileInputStream(snapshot).use { input -> input.copyTo(output) }
                output.flush()
            } ?: throw IllegalStateException("No se pudo crear el archivo de respaldo.")
        } finally {
            snapshot.delete()
        }
    }

    /**
     * Recovers an interrupted atomic restore before Room opens the database.
     * If the old database was moved aside but the replacement was not installed,
     * restore the old file. If a database is already present, the swap completed
     * and the stale rollback can safely be removed.
     */
    fun recoverInterruptedRestore(context: Context) {
        val target = context.getDatabasePath(DATABASE_NAME)
        val parent = target.parentFile ?: return
        val temporary = File(parent, "$DATABASE_NAME.restore.tmp")
        val rollback = File(parent, "$DATABASE_NAME.restore.previous")
        if (!target.exists() && rollback.exists()) {
            if (!rollback.renameTo(target)) {
                throw IllegalStateException("No se pudo recuperar la base de datos anterior tras una restauración interrumpida.")
            }
        } else if (target.exists()) {
            rollback.delete()
        }
        temporary.delete()
    }

    fun restore(context: Context, database: AppDatabase, sourceUri: Uri) {
        val target = context.getDatabasePath(DATABASE_NAME)
        val parent = target.parentFile ?: throw IllegalStateException("No se pudo localizar la carpeta de la base de datos.")
        val temporary = File(parent, "$DATABASE_NAME.restore.tmp")
        val rollback = File(parent, "$DATABASE_NAME.restore.previous")
        var preserveRollback = false
        try {
            recoverInterruptedRestore(context)
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                temporary.outputStream().use { output -> input.copyTo(output) }
            } ?: throw IllegalArgumentException("No se pudo leer el archivo seleccionado.")
            validateDatabase(temporary)
            checkpoint(database, "No se pudo preparar la base de datos actual para restaurar.")
            require(target.exists() && target.length() > 0L) {
                "No se encontró la base de datos actual para proteger la restauración."
            }
            validateDatabase(target)
            database.close()
            try {
                deleteSidecars(target)
                if (!target.renameTo(rollback)) {
                    throw IllegalStateException("No se pudo proteger la base de datos actual antes de restaurar.")
                }
                if (!temporary.renameTo(target)) {
                    if (!rollback.renameTo(target)) {
                        preserveRollback = true
                        throw IllegalStateException("No se pudo instalar el respaldo ni recuperar la base anterior. Conserva el archivo .restore.previous.")
                    }
                    throw IllegalStateException("No se pudo instalar el respaldo. Se recuperó la base de datos anterior.")
                }
                validateDatabase(target)
                rollback.delete()
            } catch (restoreError: Exception) {
                if (rollback.exists()) {
                    target.delete()
                    if (!rollback.renameTo(target)) {
                        preserveRollback = true
                        throw IllegalStateException(
                            "Falló la restauración y no se pudo recuperar automáticamente la base anterior. Conserva el archivo .restore.previous.",
                            restoreError
                        )
                    }
                    validateDatabase(target)
                    throw IllegalStateException(
                        "No se pudo completar la restauración. Se recuperó la base de datos anterior.",
                        restoreError
                    )
                }
                throw restoreError
            }
        } finally {
            temporary.delete()
            if (!preserveRollback && target.exists()) rollback.delete()
        }
    }

    private fun checkpoint(database: AppDatabase, message: String) {
        database.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { checkpoint ->
            if (checkpoint.moveToFirst() && checkpoint.getInt(0) != 0) {
                throw IllegalStateException(message)
            }
        }
    }

    private fun deleteSidecars(database: File) {
        File(database.path + "-wal").delete()
        File(database.path + "-shm").delete()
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
            checkDb.rawQuery("PRAGMA foreign_key_check", null).use { cursor ->
                require(!cursor.moveToFirst()) { "El respaldo contiene relaciones entre tablas inconsistentes." }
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