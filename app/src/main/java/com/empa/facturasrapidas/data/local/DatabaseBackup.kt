package com.empa.facturasrapidas.data.local

import android.content.Context
import android.net.Uri
import android.database.sqlite.SQLiteDatabase
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream

object DatabaseBackup {
    // Keep the complete company-profile row well below Android's SQLite CursorWindow limit.
    private const val MAX_PROFILE_IMAGE_BYTES = 180 * 1024
    private const val MAX_PROFILE_IMAGE_DIMENSION = 1200

    /**
     * Stores profile images as bounded, normalized PNG data instead of embedding
     * arbitrarily large originals. This protects Room reads after saving/restoring.
     */
    fun persistProfileImage(context: Context, sourceUri: Uri): String {
        val source = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
            ?: throw IllegalStateException("No se pudo leer la imagen seleccionada. Elige un archivo local accesible.")
        require(source.isNotEmpty()) { "La imagen seleccionada está vacía." }
        val compact = compactProfileImage(source)
        val encoded = android.util.Base64.encodeToString(compact, android.util.Base64.NO_WRAP)
        return "data:image/png;base64,$encoded"
    }

    /**
     * Repairs profiles written by older builds before Room creates its observable
     * query. SQL length() avoids loading an oversized value into CursorWindow.
     * Only oversized embedded images are removed; invoices and other profile data remain.
     */
    fun sanitizeStoredProfileImages(context: Context) {
        val databaseFile = context.getDatabasePath(DATABASE_NAME)
        if (!databaseFile.exists() || databaseFile.length() == 0L) return
        val database = SQLiteDatabase.openDatabase(databaseFile.absolutePath, null, SQLiteDatabase.OPEN_READWRITE)
        try {
            val hasProfileTable = database.rawQuery(
                "SELECT 1 FROM sqlite_master WHERE type='table' AND name='company_profile' LIMIT 1", null
            ).use { it.moveToFirst() }
            if (!hasProfileTable) return
            val columns = database.rawQuery("PRAGMA table_info(company_profile)", null).use { cursor ->
                buildSet {
                    val nameIndex = cursor.getColumnIndex("name")
                    while (cursor.moveToNext()) if (nameIndex >= 0) add(cursor.getString(nameIndex))
                }
            }
            val assignments = mutableListOf<String>()
            val arguments = mutableListOf<Any>()
            listOf("logoUri", "signatureUri", "stampUri").forEach { column ->
                if (column in columns) {
                    assignments += "$column=CASE WHEN $column LIKE 'data:image/%' AND length($column)>? THEN NULL ELSE $column END"
                    arguments += MAX_PROFILE_IMAGE_BYTES * 2
                }
            }
            if ("logoBytes" in columns) {
                assignments += "logoBytes=CASE WHEN length(logoBytes)>? THEN NULL ELSE logoBytes END"
                arguments += MAX_PROFILE_IMAGE_BYTES
            }
            if (assignments.isNotEmpty()) {
                database.execSQL("UPDATE company_profile SET " + assignments.joinToString(", "), arguments.toTypedArray())
            }
        } finally {
            database.close()
        }
    }

    private fun compactProfileImage(source: ByteArray): ByteArray {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(source, 0, source.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "El archivo seleccionado no contiene una imagen válida." }
        var sample = 1
        while (maxOf(bounds.outWidth / sample, bounds.outHeight / sample) > MAX_PROFILE_IMAGE_DIMENSION) sample *= 2
        var bitmap = BitmapFactory.decodeByteArray(
            source, 0, source.size, BitmapFactory.Options().apply { inSampleSize = sample }
        ) ?: throw IllegalArgumentException("No se pudo procesar la imagen seleccionada.")
        try {
            for (attempt in 0 until 8) {
                val output = ByteArrayOutputStream()
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                    "No se pudo optimizar la imagen seleccionada."
                }
                val bytes = output.toByteArray()
                if (bytes.size <= MAX_PROFILE_IMAGE_BYTES) return bytes
                val nextWidth = (bitmap.width * 0.72f).toInt().coerceAtLeast(1)
                val nextHeight = (bitmap.height * 0.72f).toInt().coerceAtLeast(1)
                if (nextWidth == bitmap.width && nextHeight == bitmap.height) break
                val smaller = Bitmap.createScaledBitmap(bitmap, nextWidth, nextHeight, true)
                if (smaller !== bitmap) bitmap.recycle()
                bitmap = smaller
            }
            throw IllegalArgumentException("La imagen sigue siendo demasiado grande después de optimizarla. Selecciona una imagen más sencilla o pequeña.")
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }
    private const val DATABASE_NAME = "facturas-rapidas.db"
    private const val ROOM_IDENTITY_HASH = "ae518b76f7f6b586c3c3b733135521be"
    private val requiredTables = setOf(
        "clients", "products", "invoices", "offers",
        "document_lines", "company_profile", "c3_batches", "room_master_table"
    )

    fun export(context: Context, database: AppDatabase, destination: Uri) {
        persistPdfLayoutPreferences(context)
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
        if (rollback.exists()) {
            if (!target.exists()) {
                deleteSidecars(target)
                if (!rollback.renameTo(target)) {
                    throw IllegalStateException("No se pudo recuperar la base de datos anterior tras una restauración interrumpida.")
                }
            } else {
                // A crash may leave the replacement at the target path before its
                // validation completed. Never discard the rollback until the target
                // has passed the same SQLite/schema checks as an imported backup.
                val replacementIsValid = runCatching { validateDatabase(target) }.isSuccess
                if (replacementIsValid) {
                    rollback.delete()
                } else {
                    target.delete()
                    deleteSidecars(target)
                    if (!rollback.renameTo(target)) {
                        throw IllegalStateException("La base restaurada quedó dañada y no se pudo recuperar la copia anterior. Conserva el archivo .restore.previous.")
                    }
                    validateDatabase(target)
                }
            }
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
                restorePdfLayoutPreferences(context)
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

    private val pdfLayoutKeys = listOf(
        "signature_x", "signature_y", "signature_width", "signature_height",
        "stamp_x", "stamp_y", "stamp_width", "stamp_height"
    )

    private fun persistPdfLayoutPreferences(context: Context) {
        val preferences = context.getSharedPreferences("pdf_layout_preferences", Context.MODE_PRIVATE)
        val databaseFile = context.getDatabasePath(DATABASE_NAME)
        val settingsDb = SQLiteDatabase.openDatabase(databaseFile.absolutePath, null, SQLiteDatabase.OPEN_READWRITE)
        try {
            settingsDb.execSQL("CREATE TABLE IF NOT EXISTS desktop_settings (key TEXT NOT NULL PRIMARY KEY, value TEXT NOT NULL)")
            pdfLayoutKeys.forEach { key ->
                val fallback = when {
                    key == "signature_x" -> 45
                    key == "signature_y" -> 735
                    key == "signature_width" -> 110
                    key == "signature_height" -> 45
                    key == "stamp_x" -> 170
                    key == "stamp_y" -> 720
                    key == "stamp_width" -> 75
                    else -> 75
                }
                settingsDb.execSQL(
                    "INSERT OR REPLACE INTO desktop_settings(key,value) VALUES(?,?)",
                    arrayOf(key, preferences.getInt(key, fallback).toString())
                )
            }
        } finally {
            settingsDb.close()
        }
    }

    private fun restorePdfLayoutPreferences(context: Context) {
        val databaseFile = context.getDatabasePath(DATABASE_NAME)
        if (!databaseFile.exists()) return
        val settingsDb = SQLiteDatabase.openDatabase(databaseFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
        try {
            val hasSettings = settingsDb.rawQuery(
                "SELECT 1 FROM sqlite_master WHERE type='table' AND name='desktop_settings' LIMIT 1", null
            ).use { it.moveToFirst() }
            if (!hasSettings) return
            val editor = context.getSharedPreferences("pdf_layout_preferences", Context.MODE_PRIVATE).edit()
            settingsDb.rawQuery("SELECT key,value FROM desktop_settings", null).use { cursor ->
                while (cursor.moveToNext()) {
                    val key = cursor.getString(0)
                    if (key in pdfLayoutKeys) cursor.getString(1).toIntOrNull()?.let { editor.putInt(key, it) }
                }
            }
            editor.apply()
        } finally {
            settingsDb.close()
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