using System;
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
            _database.Checkpoint();
            using (var source = new SQLiteConnection(new SQLiteConnectionStringBuilder { DataSource = _database.FilePath, ReadOnly = true, Pooling = false }.ToString()))
            {
                source.Open();
                using (var command = source.CreateCommand())
                {
                    command.CommandText = "PRAGMA integrity_check;";
                    var result = Convert.ToString(command.ExecuteScalar());
                    if (!String.Equals(result, "ok", StringComparison.OrdinalIgnoreCase)) throw new InvalidDataException("La base de datos local no superó integrity_check.");
                }
            }
            var temporary = destination + ".tmp";
            if (File.Exists(temporary)) File.Delete(temporary);
            File.Copy(_database.FilePath, temporary, true);
            if (File.Exists(destination)) File.Delete(destination);
            File.Move(temporary, destination);
        }

        public void Import(string sourcePath)
        {
            if (!File.Exists(sourcePath) || new FileInfo(sourcePath).Length < 100) throw new InvalidDataException("El archivo seleccionado está vacío o incompleto.");
            var temporary = _database.FilePath + ".restore.tmp";
            var rollback = _database.FilePath + ".previous";
            File.Copy(sourcePath, temporary, true);
            Validate(temporary);
            _database.Checkpoint();
            if (File.Exists(rollback)) File.Delete(rollback);
            if (File.Exists(_database.FilePath)) File.Copy(_database.FilePath, rollback, true);
            try
            {
                using (var check = new SQLiteConnection(new SQLiteConnectionStringBuilder { DataSource = temporary, ReadOnly = true, Pooling = false }.ToString()))
                {
                    check.Open();
                    using (var command = check.CreateCommand()) { command.CommandText = "PRAGMA integrity_check;"; if (!String.Equals(Convert.ToString(command.ExecuteScalar()), "ok", StringComparison.OrdinalIgnoreCase)) throw new InvalidDataException("El respaldo está dañado."); }
                }
                File.Copy(temporary, _database.FilePath, true);
                _database.EnsureDesktopSettings();
                using (var reopened = _database.Open())
                using (var command = reopened.CreateCommand()) { command.CommandText = "PRAGMA integrity_check;"; if (!String.Equals(Convert.ToString(command.ExecuteScalar()), "ok", StringComparison.OrdinalIgnoreCase)) throw new InvalidDataException("La base restaurada no superó la comprobación."); }
                if (File.Exists(rollback)) File.Delete(rollback);
            }
            catch
            {
                if (File.Exists(rollback)) File.Copy(rollback, _database.FilePath, true);
                throw;
            }
            finally
            {
                if (File.Exists(temporary)) File.Delete(temporary);
            }
        }

        private static void Validate(string path)
        {
            using (var connection = new SQLiteConnection(new SQLiteConnectionStringBuilder { DataSource = path, ReadOnly = true, Pooling = false }.ToString()))
            {
                connection.Open();
                using (var command = connection.CreateCommand())
                {
                    command.CommandText = "PRAGMA integrity_check;";
                    if (!String.Equals(Convert.ToString(command.ExecuteScalar()), "ok", StringComparison.OrdinalIgnoreCase)) throw new InvalidDataException("El respaldo SQLite está dañado.");
                    command.CommandText = "SELECT name FROM sqlite_master WHERE type='table';";
                    using (var reader = command.ExecuteReader())
                    {
                        var names = new System.Collections.Generic.HashSet<string>(StringComparer.OrdinalIgnoreCase);
                        while (reader.Read()) names.Add(reader.GetString(0));
                        var required = new[] { "clients", "products", "invoices", "offers", "document_lines", "company_profile", "c3_batches" };
                        foreach (var table in required) if (!names.Contains(table)) throw new InvalidDataException("El respaldo no contiene la tabla requerida: " + table);
                    }
                    command.CommandText = "PRAGMA user_version;";
                    if (Convert.ToInt32(command.ExecuteScalar()) != 7) throw new InvalidDataException("El respaldo no usa el esquema Android v7.");
                    command.CommandText = "SELECT identity_hash FROM room_master_table WHERE id=42 LIMIT 1;";
                    if (!String.Equals(Convert.ToString(command.ExecuteScalar()), Database.RoomIdentityHash, StringComparison.Ordinal))
                        throw new InvalidDataException("El respaldo pertenece a otra versión del esquema de Facturas Rápidas.");
                }
            }
        }
    }
}
