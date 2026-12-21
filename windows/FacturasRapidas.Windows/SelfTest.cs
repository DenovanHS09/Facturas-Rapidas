using System;
using System.Data;
using System.IO;
using FacturasRapidas.Windows.Data;
using PdfSharp.Pdf.IO;

namespace FacturasRapidas.Windows
{
    internal static class SelfTest
    {
        public static void Run()
        {
            Assert(DesktopLayoutMetrics.NavigationWidth(600) == 76, "Navegación compacta");
            Assert(DesktopLayoutMetrics.NavigationWidth(820) == 144, "Navegación intermedia");
            Assert(DesktopLayoutMetrics.NavigationWidth(1100) == 184, "Navegación amplia");
            Assert(DesktopLayoutMetrics.ContentPadding(600) == 8, "Margen compacto");
            Assert(DesktopLayoutMetrics.ContentPadding(900) == 14, "Margen normal");
            Assert(DesktopLayoutMetrics.DashboardCardWidth(520) >= 148 && DesktopLayoutMetrics.DashboardCardWidth(520) <= 220, "Ancho adaptable de tarjetas");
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
            var clientId=Guid.NewGuid().ToString();
            var c3Id=Guid.NewGuid().ToString();
            var invoiceId=Guid.NewGuid().ToString();
            var lineId=Guid.NewGuid().ToString();
            var pdfPath=Path.Combine(Path.GetTempPath(),Guid.NewGuid().ToString("N")+".pdf");
            var c3PdfPath=Path.Combine(Path.GetTempPath(),Guid.NewGuid().ToString("N")+".pdf");
            try
            {
                db.Execute("INSERT INTO clients(id,name,taxCode,address,phone,email,registrationNumber,bankAccount,paymentMethod,operation,contract,category) VALUES(@id,'Cliente de prueba','','','','','','','TRANSFERENCIA','MAYORISTA','','')",Database.P("@id",clientId));
                db.Execute("INSERT INTO c3_batches(id,number,clientId,issueDate,name) VALUES(@id,@number,@client,'2026-12-20','C3 de prueba')",Database.P("@id",c3Id),Database.P("@number","C3-TEST-"+Guid.NewGuid().ToString("N")),Database.P("@client",clientId));
                db.Execute("INSERT INTO invoices(id,number,clientId,issueDate,status,subtotal,total,notes,dueDate,paymentTerms,surchargeTotal,paymentMethod,operation,contract,totalInWords,c3Reference,c3Id) VALUES(@id,@number,@client,'2026-12-20','BORRADOR','25.00','27.00','Prueba PDF','','','2.00','','','','','',@c3)",Database.P("@id",invoiceId),Database.P("@number","FA-TEST-"+Guid.NewGuid().ToString("N")),Database.P("@client",clientId),Database.P("@c3",c3Id));
                db.Execute("INSERT INTO document_lines(id,documentId,documentType,productId,description,quantity,unitPrice,lineTotal,productCode,unit,surchargePercent,surchargeAmount,warehouse) VALUES(@id,@doc,'FACTURA',NULL,'Producto de prueba','2','12.50','25.00','P-01','UND','8','2.00','')",Database.P("@id",lineId),Database.P("@doc",invoiceId));
                var imageBytes=Convert.FromBase64String("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAIAAACQd1PeAAAADUlEQVR4nGP4z8AAAAMBAQDJ/pLvAAAAAElFTkSuQmCC");
                var imageUri="data:image/png;base64,"+Convert.ToBase64String(imageBytes);
                db.Execute("INSERT OR REPLACE INTO company_profile(id,legalName,address,ministry,phone,email,footer,logoUri,logoBytes,organism,companyCode,unitName,nit,bankPayee,bankAccount,bankBranch,preparedBy,preparedByRole,signatureUri,stampUri) VALUES(1,'Empresa de prueba','','MINCIN','','','Pie de prueba',@uri,@bytes,'MINCIN','','','','','','','Usuario de prueba','Cargo',@uri,@uri)",Database.P("@uri",imageUri),Database.P("@bytes",imageBytes));
                var pdf=new PdfService(db);
                pdf.ExportDocument(invoiceId,false,pdfPath);
                using(var generated=PdfReader.Open(pdfPath,PdfDocumentOpenMode.ReadOnly))Assert(generated.PageCount>0,"Generación de factura PDF");
                pdf.ExportC3(c3Id,c3PdfPath);
                using(var generatedC3=PdfReader.Open(c3PdfPath,PdfDocumentOpenMode.ReadOnly))Assert(generatedC3.PageCount>0,"PDF combinado de C3");
            }
            finally
            {
                db.Execute("DELETE FROM document_lines WHERE documentId=@id",Database.P("@id",invoiceId));
                db.Execute("DELETE FROM invoices WHERE id=@id",Database.P("@id",invoiceId));
                db.Execute("DELETE FROM c3_batches WHERE id=@id",Database.P("@id",c3Id));
                db.Execute("DELETE FROM clients WHERE id=@id",Database.P("@id",clientId));
                db.Execute("DELETE FROM company_profile WHERE id=1");
                if(File.Exists(pdfPath))File.Delete(pdfPath);
                if(File.Exists(c3PdfPath))File.Delete(c3PdfPath);
            }
            Console.WriteLine("Windows x86 self-tests passed.");
        }

        private static void Assert(bool condition, string name)
        {
            if (!condition) throw new InvalidOperationException("Self-test failed: " + name);
        }
    }
}