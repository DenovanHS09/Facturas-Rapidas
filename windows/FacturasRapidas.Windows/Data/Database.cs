using System;
using System.Data;
using System.Data.SQLite;
using System.Globalization;
using System.IO;

namespace FacturasRapidas.Windows.Data
{
    public sealed class Database
    {
        private readonly string _connectionString;
        public string FilePath { get; private set; }

        public Database()
        {
            var folder = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData), "FacturasRapidas");
            Directory.CreateDirectory(folder);
            FilePath = Path.Combine(folder, "facturas-rapidas.sqlite");
            _connectionString = new SQLiteConnectionStringBuilder { DataSource = FilePath, ForeignKeys = true, JournalMode = SQLiteJournalModeEnum.Wal }.ToString();
            Initialize();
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
 id TEXT PRIMARY KEY, name TEXT NOT NULL, taxCode TEXT NOT NULL DEFAULT '', address TEXT NOT NULL DEFAULT '',
 phone TEXT NOT NULL DEFAULT '', email TEXT NOT NULL DEFAULT '', registrationNumber TEXT NOT NULL DEFAULT '',
 bankAccount TEXT NOT NULL DEFAULT '', paymentMethod TEXT NOT NULL DEFAULT 'TRANSFERENCIA',
 operation TEXT NOT NULL DEFAULT 'MAYORISTA', contract TEXT NOT NULL DEFAULT '', category TEXT NOT NULL DEFAULT '');
CREATE TABLE IF NOT EXISTS products (
 id TEXT PRIMARY KEY, code TEXT NOT NULL, name TEXT NOT NULL, unit TEXT NOT NULL DEFAULT '',
 unitPrice TEXT NOT NULL DEFAULT '0', surchargePercent TEXT NOT NULL DEFAULT '-1');
CREATE TABLE IF NOT EXISTS company_profile (
 id INTEGER PRIMARY KEY CHECK(id=1), legalName TEXT NOT NULL DEFAULT '', address TEXT NOT NULL DEFAULT '',
 ministry TEXT NOT NULL DEFAULT '', phone TEXT NOT NULL DEFAULT '', email TEXT NOT NULL DEFAULT '',
 footer TEXT NOT NULL DEFAULT '', logoUri TEXT, logoBytes BLOB, organism TEXT NOT NULL DEFAULT 'MINCIN',
 companyCode TEXT NOT NULL DEFAULT '', unitName TEXT NOT NULL DEFAULT '', nit TEXT NOT NULL DEFAULT '',
 bankPayee TEXT NOT NULL DEFAULT '', bankAccount TEXT NOT NULL DEFAULT '', bankBranch TEXT NOT NULL DEFAULT '',
 preparedBy TEXT NOT NULL DEFAULT '', preparedByRole TEXT NOT NULL DEFAULT '', signatureUri TEXT, stampUri TEXT);
CREATE TABLE IF NOT EXISTS c3_batches (
 id TEXT PRIMARY KEY, number TEXT NOT NULL UNIQUE, clientId TEXT NOT NULL, issueDate TEXT NOT NULL, name TEXT NOT NULL DEFAULT '',
 FOREIGN KEY(clientId) REFERENCES clients(id));
CREATE TABLE IF NOT EXISTS invoices (
 id TEXT PRIMARY KEY, number TEXT NOT NULL, clientId TEXT, issueDate TEXT NOT NULL, status TEXT NOT NULL DEFAULT 'BORRADOR',
 subtotal TEXT NOT NULL DEFAULT '0', total TEXT NOT NULL DEFAULT '0', notes TEXT NOT NULL DEFAULT '',
 dueDate TEXT NOT NULL DEFAULT '', paymentTerms TEXT NOT NULL DEFAULT '', surchargeTotal TEXT NOT NULL DEFAULT '0',
 paymentMethod TEXT NOT NULL DEFAULT '', operation TEXT NOT NULL DEFAULT '', contract TEXT NOT NULL DEFAULT '',
 totalInWords TEXT NOT NULL DEFAULT '', c3Reference TEXT NOT NULL DEFAULT '', c3Id TEXT);
CREATE TABLE IF NOT EXISTS offers (
 id TEXT PRIMARY KEY, number TEXT NOT NULL, clientId TEXT, issueDate TEXT NOT NULL, validUntil TEXT NOT NULL DEFAULT '',
 status TEXT NOT NULL DEFAULT 'BORRADOR', total TEXT NOT NULL DEFAULT '0', convertedInvoiceId TEXT, notes TEXT NOT NULL DEFAULT '',
 paymentTerms TEXT NOT NULL DEFAULT '', subtotal TEXT NOT NULL DEFAULT '0', surchargeTotal TEXT NOT NULL DEFAULT '0',
 paymentMethod TEXT NOT NULL DEFAULT '', operation TEXT NOT NULL DEFAULT '', contract TEXT NOT NULL DEFAULT '',
 totalInWords TEXT NOT NULL DEFAULT '', c3Id TEXT);
CREATE TABLE IF NOT EXISTS document_lines (
 id TEXT PRIMARY KEY, documentId TEXT NOT NULL, documentType TEXT NOT NULL, productId TEXT, description TEXT NOT NULL,
 quantity TEXT NOT NULL, unitPrice TEXT NOT NULL, lineTotal TEXT NOT NULL, productCode TEXT NOT NULL DEFAULT '',
 unit TEXT NOT NULL DEFAULT '', surchargePercent TEXT NOT NULL DEFAULT '0', surchargeAmount TEXT NOT NULL DEFAULT '0',
 warehouse TEXT NOT NULL DEFAULT '');
CREATE INDEX IF NOT EXISTS ix_document_lines_document ON document_lines(documentId, documentType);
";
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

        public static SQLiteParameter P(string name, object value)
        {
            return new SQLiteParameter(name, value ?? DBNull.Value);
        }

        public static string DecimalText(decimal value)
        {
            return value.ToString(CultureInfo.InvariantCulture);
        }
    }
}
