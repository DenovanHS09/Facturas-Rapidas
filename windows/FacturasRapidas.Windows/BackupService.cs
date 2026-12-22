using System;
using System.Collections.Generic;
using System.Data.SQLite;
using System.IO;
using FacturasRapidas.Windows.Data;

namespace FacturasRapidas.Windows
{
    internal sealed class BackupService
    {
        private readonly Database _database;
        public BackupService(Database database) { _database = database; }

        public void Export(string destination)
        {
            if (String.IsNullOrWhiteSpace(destination)) throw new ArgumentException("Selecciona un destino para el respaldo.", "destination");
            var fullDestination = Path.GetFullPath(destination);
            var directory = Path.GetDirectoryName(fullDestination);
            if (String.IsNullOrWhiteSpace(directory)) throw new InvalidOperationException("No se pudo determinar la carpeta de destino.");
            Directory.CreateDirectory(directory);
            _database.Checkpoint();
            Validate(_database.FilePath);
            var temporary = fullDestination + "." + Guid.NewGuid().ToString("N") + ".tmp";
            try
            {
                File.Copy(_database.FilePath, temporary, false);
                Validate(temporary);
                if (File.Exists(fullDestination))
                    File.Replace(temporary, fullDestination, null);
                else
                    File.Move(temporary, fullDestination);
            }
            finally
            {
                if (File.Exists(temporary)) File.Delete(temporary);
            }
        }

        public void Import(string sourcePath)
        {
            if (String.IsNullOrWhiteSpace(sourcePath) || !File.Exists(sourcePath) || new FileInfo(sourcePath).Length < 100)
                throw new InvalidDataException("El archivo seleccionado está vacío o incompleto.");
            var temporary = _database.FilePath + ".restore.tmp";
            var rollback = _database.FilePath + ".restore.previous";
            var rollbackCreated = false;
            var preserveRollback = false;
            try
            {
                File.Copy(sourcePath, temporary, false);
                Validate(temporary);
                _database.Checkpoint();
                if (File.Exists(_database.FilePath))
                {
                    File.Copy(_database.FilePath, rollback, false);
                    rollbackCreated = true;
                }
                try
                {
                    File.Copy(temporary, _database.FilePath, true);
                    DeleteSidecars(_database.FilePath);
                    _database.EnsureDesktopSettings();
                    Validate(_database.FilePath);
                }
                catch (Exception restoreError)
                {
                    if (rollbackCreated)
                    {
                        try
                        {
                            File.Copy(rollback, _database.FilePath, true);
                            DeleteSidecars(_database.FilePath);
                            Validate(_database.FilePath);
                        }
                        catch (Exception rollbackError)
                        {
                            preserveRollback = rollbackCreated;
                            throw new InvalidOperationException("Falló la restauración y también la recuperación automática de la copia anterior. Conserva el archivo .previous para recuperarlo manualmente.", new AggregateException(restoreError, rollbackError));
                        }
                    }
                    throw new InvalidOperationException("No se pudo completar la restauración. Se recuperó la base de datos anterior.", restoreError);
                }
            }
            finally
            {
                if (File.Exists(temporary)) File.Delete(temporary);
                if (!preserveRollback && File.Exists(rollback)) File.Delete(rollback);
            }
        }

        public static void RecoverInterruptedRestore(string databasePath)
        {
            var temporary = databasePath + ".restore.tmp";
            var rollback = databasePath + ".restore.previous";
            if (File.Exists(rollback))
            {
                if (!File.Exists(databasePath))
                {
                    DeleteSidecars(databasePath);
                    File.Move(rollback, databasePath);
                }
                else
                {
                    var replacementIsValid = true;
                    try { Validate(databasePath); }
                    catch { replacementIsValid = false; }
                    if (replacementIsValid)
                    {
                        File.Delete(rollback);
                    }
                    else
                    {
                        File.Delete(databasePath);
                        DeleteSidecars(databasePath);
                        File.Move(rollback, databasePath);
                        Validate(databasePath);
                    }
                }
            }
            if (File.Exists(temporary)) File.Delete(temporary);
        }

        private static void DeleteSidecars(string path)
        {
            var wal = path + "-wal";
            var shm = path + "-shm";
            if (File.Exists(wal)) File.Delete(wal);
            if (File.Exists(shm)) File.Delete(shm);
        }

        private static void Validate(string path)
        {
            if (!File.Exists(path) || new FileInfo(path).Length < 100)
                throw new InvalidDataException("El respaldo está vacío o incompleto.");
            using (var connection = new SQLiteConnection(new SQLiteConnectionStringBuilder { DataSource = path, ReadOnly = true, Pooling = false }.ToString()))
            {
                connection.Open();
                using (var command = connection.CreateCommand())
                {
                    command.CommandText = "PRAGMA integrity_check;";
                    if (!String.Equals(Convert.ToString(command.ExecuteScalar()), "ok", StringComparison.OrdinalIgnoreCase))
                        throw new InvalidDataException("El respaldo SQLite está dañado.");
                    command.CommandText = "PRAGMA foreign_key_check;";
                    using (var reader = command.ExecuteReader())
                    {
                        if (reader.Read()) throw new InvalidDataException("El respaldo contiene relaciones entre tablas inconsistentes.");
                    }
                    command.CommandText = "SELECT name FROM sqlite_master WHERE type='table';";
                    using (var reader = command.ExecuteReader())
                    {
                        var names = new HashSet<string>(StringComparer.OrdinalIgnoreCase);
                        while (reader.Read()) names.Add(reader.GetString(0));
                        var required = new[] { "clients", "products", "invoices", "offers", "document_lines", "company_profile", "c3_batches", "room_master_table" };
                        foreach (var table in required)
                            if (!names.Contains(table)) throw new InvalidDataException("El respaldo no contiene la tabla requerida: " + table);
                    }
                    command.CommandText = "PRAGMA user_version;";
                    if (Convert.ToInt32(command.ExecuteScalar()) != 7)
                        throw new InvalidDataException("El respaldo no usa el esquema Android v7.");
                    command.CommandText = "SELECT identity_hash FROM room_master_table WHERE id=42 LIMIT 1;";
                    if (!String.Equals(Convert.ToString(command.ExecuteScalar()), Database.RoomIdentityHash, StringComparison.Ordinal))
                        throw new InvalidDataException("El respaldo pertenece a otra versión del esquema de Facturas Rápidas.");
                }
            }
        }
    }
}