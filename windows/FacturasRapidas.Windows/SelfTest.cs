using System;
using System.Data;\nusing System.IO;
using FacturasRapidas.Windows.Data;

namespace FacturasRapidas.Windows
{
    internal static class SelfTest
    {
        public static void Run()
        {
            var amount = BillingRules.Calculate(3m, 1.235m, 8m, true);
            Assert(amount.Subtotal == 3.72m, "Redondeo de precio a dos decimales");
            Assert(amount.Surcharge == 0.30m, "Recargo porcentual por línea");
            Assert(amount.Total == 4.02m, "Total de línea");
            Assert(BillingRules.Parse("12,50", "Prueba") == 12.50m, "Parseo decimal con coma");
            var rejected = false;
            try { BillingRules.Calculate(0m, 1m, 0m, true); } catch (ArgumentOutOfRangeException) { rejected = true; }
            Assert(rejected, "Rechazo de cantidad cero");

            var db = new Database();
            var schema = db.Query("SELECT name FROM sqlite_master WHERE type='table'");
            foreach (var table in new[] { "clients", "products", "invoices", "offers", "document_lines", "company_profile", "c3_batches" })
            {
                var found = false;
                foreach (DataRow row in schema.Rows) if (String.Equals(Convert.ToString(row[0]), table, StringComparison.OrdinalIgnoreCase)) found = true;
                Assert(found, "Tabla " + table);
            }
            var integrity = Convert.ToString(db.Query("PRAGMA integrity_check").Rows[0][0]);
            Assert(integrity == "ok", "Integridad SQLite");
            Console.WriteLine("Windows x86 self-tests passed.");
        }

        private static void Assert(bool condition, string name)
        {
            if (!condition) throw new InvalidOperationException("Self-test failed: " + name);
        }
    }
}