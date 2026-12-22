using System;
using System.Data;
using System.Data.SQLite;
using System.Globalization;
using System.IO;

namespace FacturasRapidas.Windows.Data
{
    public sealed class Database
    {
        public const string RoomIdentityHash = "ae518b76f7f6b586c3c3b733135521be";
        private readonly string _connectionString;
        public string FilePath { get; private set; }

        public Database()
        {
            var folder = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "FacturasRapidas");
            Directory.CreateDirectory(folder);
            FilePath = Path.Combine(folder, "facturas-rapidas.db");
            _connectionString = new SQLiteConnectionStringBuilder { DataSource = FilePath, ForeignKeys = true, JournalMode = SQLiteJournalModeEnum.Delete, Pooling = false }.ToString();
            BackupService.RecoverInterruptedRestore(FilePath);
            Initialize();
            EnsureDesktopSettings();
        }

        public SQLiteConnection Open()
        {
            var connection = new SQLiteConnection(_connectionString);
            connection.Open();
            using (var command = connection.CreateCommand())
            {
                command.CommandText = "PRAGMA foreign_keys=ON; PRAGMA busy_timeout=5000;";
                command.ExecuteNonQuery();
            }
            return connection;
        }

        private void Initialize()
        {
            using (var connection = Open())
            using (var command = connection.CreateCommand())
            {
                command.CommandText = @"
CREATE TABLE IF NOT EXISTS clients (
 id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, taxCode TEXT NOT NULL, address TEXT NOT NULL, phone TEXT NOT NULL, email TEXT NOT NULL,
 registrationNumber TEXT NOT NULL DEFAULT '', bankAccount TEXT NOT NULL DEFAULT '', paymentMethod TEXT NOT NULL DEFAULT 'TRANSFERENCIA',
 operation TEXT NOT NULL DEFAULT 'MAYORISTA', contract TEXT NOT NULL DEFAULT '', category TEXT NOT NULL DEFAULT '');
CREATE TABLE IF NOT EXISTS products (
 id TEXT NOT NULL PRIMARY KEY, code TEXT NOT NULL, name TEXT NOT NULL, unit TEXT NOT NULL, unitPrice TEXT NOT NULL, surchargePercent TEXT NOT NULL DEFAULT '0');
CREATE TABLE IF NOT EXISTS invoices (
 id TEXT NOT NULL PRIMARY KEY, number TEXT NOT NULL, clientId TEXT, issueDate TEXT NOT NULL, status TEXT NOT NULL, subtotal TEXT NOT NULL,
 total TEXT NOT NULL, notes TEXT NOT NULL, dueDate TEXT NOT NULL DEFAULT '', paymentTerms TEXT NOT NULL DEFAULT '',
 surchargeTotal TEXT NOT NULL DEFAULT '0', paymentMethod TEXT NOT NULL DEFAULT '', operation TEXT NOT NULL DEFAULT '',
 contract TEXT NOT NULL DEFAULT '', totalInWords TEXT NOT NULL DEFAULT '', c3Reference TEXT NOT NULL DEFAULT '', c3Id TEXT);
CREATE TABLE IF NOT EXISTS offers (
 id TEXT NOT NULL PRIMARY KEY, number TEXT NOT NULL, clientId TEXT, issueDate TEXT NOT NULL, validUntil TEXT NOT NULL, status TEXT NOT NULL,
 total TEXT NOT NULL, convertedInvoiceId TEXT, notes TEXT NOT NULL DEFAULT '', paymentTerms TEXT NOT NULL DEFAULT '',
 subtotal TEXT NOT NULL DEFAULT '0', surchargeTotal TEXT NOT NULL DEFAULT '0', paymentMethod TEXT NOT NULL DEFAULT '',
 operation TEXT NOT NULL DEFAULT '', contract TEXT NOT NULL DEFAULT '', totalInWords TEXT NOT NULL DEFAULT '', c3Id TEXT);
CREATE TABLE IF NOT EXISTS document_lines (
 id TEXT NOT NULL PRIMARY KEY, documentId TEXT NOT NULL, documentType TEXT NOT NULL, productId TEXT, description TEXT NOT NULL,
 quantity TEXT NOT NULL, unitPrice TEXT NOT NULL, lineTotal TEXT NOT NULL, productCode TEXT NOT NULL DEFAULT '',
 unit TEXT NOT NULL DEFAULT '', surchargePercent TEXT NOT NULL DEFAULT '0', surchargeAmount TEXT NOT NULL DEFAULT '0',
 warehouse TEXT NOT NULL DEFAULT '');
CREATE INDEX IF NOT EXISTS index_document_lines_documentId_documentType ON document_lines(documentId, documentType);
CREATE TABLE IF NOT EXISTS company_profile (
 id INTEGER NOT NULL PRIMARY KEY, legalName TEXT NOT NULL, address TEXT NOT NULL, ministry TEXT NOT NULL, phone TEXT NOT NULL, email TEXT NOT NULL,
 footer TEXT NOT NULL, logoUri TEXT, logoBytes BLOB, organism TEXT NOT NULL DEFAULT 'MINCIN', companyCode TEXT NOT NULL DEFAULT '',
 unitName TEXT NOT NULL DEFAULT '', nit TEXT NOT NULL DEFAULT '', bankPayee TEXT NOT NULL DEFAULT '', bankAccount TEXT NOT NULL DEFAULT '',
 bankBranch TEXT NOT NULL DEFAULT '', preparedBy TEXT NOT NULL DEFAULT '', preparedByRole TEXT NOT NULL DEFAULT '',
 signatureUri TEXT, stampUri TEXT);
CREATE TABLE IF NOT EXISTS c3_batches (
 id TEXT NOT NULL PRIMARY KEY, number TEXT NOT NULL, clientId TEXT NOT NULL, issueDate TEXT NOT NULL, name TEXT NOT NULL DEFAULT '');
CREATE UNIQUE INDEX IF NOT EXISTS index_c3_batches_number ON c3_batches(number);
CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT);
INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42,'ae518b76f7f6b586c3c3b733135521be');
UPDATE products SET surchargePercent='0' WHERE surchargePercent='-1' OR surchargePercent IS NULL OR TRIM(surchargePercent)='';
PRAGMA user_version=7;";
                command.ExecuteNonQuery();
            }
        }

        public void EnsureDesktopSettings()
        {
            using(var connection=Open())
            using(var command=connection.CreateCommand())
            {
                command.CommandText="CREATE TABLE IF NOT EXISTS desktop_settings (key TEXT NOT NULL PRIMARY KEY, value TEXT NOT NULL);";
                command.ExecuteNonQuery();
            }
        }

        public DataTable Query(string sql, params SQLiteParameter[] parameters)
        {
            using (var connection = Open())
            using (var command = new SQLiteCommand(sql, connection))
            {
                if (parameters != null) command.Parameters.AddRange(parameters);
                using (var adapter = new SQLiteDataAdapter(command))
                {
                    var table = new DataTable();
                    adapter.Fill(table);
                    return table;
                }
            }
        }

        public int Execute(string sql, params SQLiteParameter[] parameters)
        {
            using (var connection = Open())
            using (var transaction = connection.BeginTransaction())
            using (var command = new SQLiteCommand(sql, connection, transaction))
            {
                if (parameters != null) command.Parameters.AddRange(parameters);
                var changed = command.ExecuteNonQuery();
                transaction.Commit();
                return changed;
            }
        }

        public T Transaction<T>(Func<SQLiteConnection, SQLiteTransaction, T> action)
        {
            using (var connection = Open())
            using (var transaction = connection.BeginTransaction())
            {
                var result = action(connection, transaction);
                transaction.Commit();
                return result;
            }
        }

        public void Checkpoint()
        {
            using (var connection = Open())
            using (var command = connection.CreateCommand())
            {
                command.CommandText = "PRAGMA wal_checkpoint(TRUNCATE);";
                command.ExecuteNonQuery();
            }
        }

        public static SQLiteParameter P(string name, object value) { return new SQLiteParameter(name, value ?? DBNull.Value); }
        public static string DecimalText(decimal value) { return value.ToString(CultureInfo.InvariantCulture); }
    }
}