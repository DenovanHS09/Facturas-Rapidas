using System;
using System.Data;
using System.IO;
using FacturasRapidas.Windows.Data;

namespace FacturasRapidas.Windows
{
    internal static class SelfTest
    {
        public static void Run()
        {
            var rounded = BillingRules.Calculate(3m, 1.235m, 8m, true);
            Assert(rounded.Subtotal == 3.72m, "Redondeo de precio a dos decimales");
            Assert(rounded.Surcharge == 0.30m, "Recargo porcentual por línea");
            Assert(rounded.Total == 4.02m, "Total de línea");
            var precise = BillingRules.Calculate(3m, 1.235m, 8m, false);
            Assert(precise.Subtotal == 3.71m, "Conservación de precisión de precio");
            Assert(BillingRules.Parse("12,50", "Prueba") == 12.50m, "Parseo decimal con coma");
            var rejected = false;
            try { BillingRules.Calculate(0m, 1m, 0m, true); } catch (ArgumentOutOfRangeException) { rejected = true; }
            Assert(rejected, "Rechazo de cantidad cero");

            var db = new Database();
            var schema = db.Query("SELECT name FROM sqlite_master WHERE type='table'");
            foreach (var table in new[] { "clients", "products", "invoices", "offers", "document_lines", "company_profile", "c3_batches", "room_master_table", "desktop_settings" })
            {
                var found = false;
                foreach (DataRow row in schema.Rows) if (String.Equals(Convert.ToString(row[0]), table, StringComparison.OrdinalIgnoreCase)) found = true;
                Assert(found, "Tabla " + table);
            }
            Assert(Convert.ToInt32(db.Query("PRAGMA user_version").Rows[0][0]) == 7, "Versión Room v7");
            Assert(Convert.ToString(db.Query("SELECT identity_hash FROM room_master_table WHERE id=42").Rows[0][0]) == Database.RoomIdentityHash, "Room identity hash");
            Assert(Convert.ToString(db.Query("PRAGMA integrity_check").Rows[0][0]) == "ok", "Integridad SQLite");

            var backupPath = Path.Combine(Path.GetTempPath(), Guid.NewGuid().ToString("N") + ".db");
            var corruptPath = Path.Combine(Path.GetTempPath(), Guid.NewGuid().ToString("N") + ".db");
            try
            {
                var backups = new BackupService(db);
                backups.Export(backupPath);
                backups.Import(backupPath);
                Assert(Convert.ToString(db.Query("PRAGMA integrity_check").Rows[0][0]) == "ok", "Restauración de respaldo SQLite");
                File.WriteAllText(corruptPath, "not a sqlite database");
                var rejectedBackup = false;
                try { backups.Import(corruptPath); } catch (InvalidDataException) { rejectedBackup = true; }
                Assert(rejectedBackup, "Rechazo de respaldo corrupto");
                Assert(Convert.ToString(db.Query("PRAGMA integrity_check").Rows[0][0]) == "ok", "Conservación de base activa tras fallo de restauración");
            }
            finally
            {
                if (File.Exists(backupPath)) File.Delete(backupPath);
                if (File.Exists(corruptPath)) File.Delete(corruptPath);
            }
            Console.WriteLine("Windows x86 self-tests passed.");
        }

        private static void Assert(bool condition, string name)
        {
            if (!condition) throw new InvalidOperationException("Self-test failed: " + name);
        }
    }
}