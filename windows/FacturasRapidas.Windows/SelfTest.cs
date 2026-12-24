using System;
using System.Data;
using System.IO;
using System.IO.Compression;
using System.Text;
using System.Windows.Forms;
using FacturasRapidas.Windows.Data;
using PdfSharp.Pdf.IO;
using Material3.WinForms.Controls;
using Material3.WinForms.Drawing;

namespace FacturasRapidas.Windows
{
    internal static class SelfTest
    {
        public static void Run()
        {
            FontManager.Initialize();
            Assert(FontManager.SansFamily == "IBM Plex Sans", "Fuente IBM Plex Sans privada disponible en Windows");
            Assert(FontManager.MonoFamily == "IBM Plex Mono", "Fuente IBM Plex Mono privada disponible en Windows");
            using (var scrollBar = new MaterialScrollBar())
            {
                Assert(scrollBar.BackColor == System.Drawing.Color.Transparent, "Barra Material You admite fondo transparente");
            }
            using (var scrollPanel = new MaterialScrollPanel())
            {
                Assert(scrollPanel.ContentPanel != null, "Panel desplazable Material You se inicializa");
                Assert(!scrollPanel.ContentPanel.AutoSize, "Panel desplazable usa altura controlada para evitar ciclos de AutoSize");
            }
            using (var grid = new MaterialDataGridView())
            {
                Assert(grid.ScrollBars == ScrollBars.None, "Tabla con barras Material You se inicializa");
            }
            using (var materialButton = new MaterialButton())
            {
                materialButton.Text = "Guardar";
                materialButton.Glyph = MaterialIcons.Check;
                materialButton.Variant = MaterialButtonVariant.Filled;
                materialButton.CornerRadius = 8;
                materialButton.ButtonHeight = 34;
                Assert(materialButton.CornerRadius == 8 && materialButton.ButtonHeight == 34, "Botón Material 3 compacto");
                Assert(materialButton.Glyph == MaterialIcons.Check, "Icono Material Symbols integrado");
            }
            using (var materialCard = new MaterialCard(12))
            {
                materialCard.Variant = MaterialCardVariant.Outlined;
                Assert(materialCard.CornerRadius == 12, "Tarjeta Material 3 con radio moderado");
            }
            Assert(DesktopLayoutMetrics.NavigationWidth(600) == 76, "Navegación compacta");
            Assert(DesktopLayoutMetrics.NavigationWidth(820) == 136, "Navegación intermedia compacta");
            Assert(DesktopLayoutMetrics.NavigationWidth(1100) == 172, "Navegación amplia compacta");
            Assert(DesktopLayoutMetrics.ContentPadding(600) == 8, "Margen compacto");
            Assert(DesktopLayoutMetrics.ContentPadding(900) == 14, "Margen normal");
            Assert(DesktopLayoutMetrics.DashboardCardWidth(520) >= 148 && DesktopLayoutMetrics.DashboardCardWidth(520) <= 220, "Ancho adaptable de tarjetas");
            Assert(DesktopLayoutMetrics.DashboardColumns(520) >= 1 && DesktopLayoutMetrics.DashboardColumns(520) <= 5, "Columnas adaptables del Inicio");
            Assert(DesktopLayoutMetrics.DashboardRows(520, 5) * DesktopLayoutMetrics.DashboardColumns(520) >= 5, "Todas las tarjetas del Inicio tienen espacio");
            Assert(DesktopLayoutMetrics.DashboardPanelHeight(520, 5) >= 72, "Altura dinámica del panel de tarjetas");
            Assert(DesktopLayoutMetrics.DashboardPanelHeight(1400, 5) < DesktopLayoutMetrics.DashboardPanelHeight(520, 5), "Panel de Inicio compacto en pantalla amplia");
            Assert(DesktopLayoutMetrics.DashboardCardWidth(1400) <= 196, "Tarjetas del Inicio no crecen excesivamente en pantalla completa");
            var rounded = BillingRules.Calculate(3m, 1.235m, 8m, true);
            Assert(rounded.Subtotal == 3.72m, "Redondeo de precio a dos decimales");
            Assert(rounded.Surcharge == 0.30m, "Recargo porcentual por línea");
            Assert(rounded.Total == 4.02m, "Total de línea");
            var precise = BillingRules.Calculate(3m, 1.235m, 8m, false);
            Assert(precise.Subtotal == 3.71m, "Conservación de precisión de precio");
            Assert(BillingRules.Parse("12,50", "Prueba") == 12.50m, "Parseo decimal con coma");
            Assert(PdfService.ResolveStoredAmount("125.40", 125.39m) == 125.40m, "PDF respeta el subtotal almacenado del documento");
            Assert(PdfService.ResolveStoredAmount("2.15", 2.14m) == 2.15m, "PDF respeta el recargo almacenado del documento");
            Assert(PdfService.ResolveStoredAmount("", 127.55m) == 127.55m, "PDF calcula el total cuando el encabezado no lo contiene");
            using (var samplePdf = new PdfSharp.Pdf.PdfDocument())
            {
                var samplePage = samplePdf.AddPage();
                using (var graphics = PdfSharp.Drawing.XGraphics.FromPdfPage(samplePage))
                {
                    var sampleFont = new PdfSharp.Drawing.XFont(FontManager.SansFamily, 8);
                    var longWord = "PalabraExtremadamenteLargaSinEspacios";
                    var wrapped = PdfService.WrapText(graphics, longWord, sampleFont, 24);
                    Assert(String.Concat(wrapped) == longWord, "PDF conserva palabras largas al ajustar texto");
                    Assert(wrapped.Count > 1, "PDF divide palabras que exceden el ancho disponible");
                    Assert(wrapped.TrueForAll(part => graphics.MeasureString(part, sampleFont).Width <= 24.5), "PDF respeta el ancho máximo de línea");
                    var paragraphs = PdfService.WrapText(graphics, "Primera línea\n\nTercera línea", sampleFont, 100);
                    Assert(paragraphs.Count >= 3 && paragraphs[1] == "", "PDF conserva párrafos vacíos en observaciones");
                }
            }
            var rejected = false;
            try { BillingRules.Calculate(0m, 1m, 0m, true); } catch (ArgumentOutOfRangeException) { rejected = true; }
            Assert(rejected, "Rechazo de cantidad cero");
            TestC3XlsxImport();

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

            var portableImageBytes = Convert.FromBase64String("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAIAAACQd1PeAAAADUlEQVR4nGP4z8AAAAMBAQDJ/pLvAAAAAElFTkSuQmCC");
            var portableImageUri = "data:image/png;base64," + Convert.ToBase64String(portableImageBytes);
            db.Execute("INSERT OR REPLACE INTO company_profile(id,legalName,address,ministry,phone,email,footer,logoUri,logoBytes,organism,companyCode,unitName,nit,bankPayee,bankAccount,bankBranch,preparedBy,preparedByRole,signatureUri,stampUri) VALUES(1,'Empresa respaldo','','MINCIN','','','',@uri,@bytes,'MINCIN','','','','','','','','',@uri,@uri)", Database.P("@uri", portableImageUri), Database.P("@bytes", portableImageBytes));
            var backupPath = Path.Combine(Path.GetTempPath(), Guid.NewGuid().ToString("N") + ".db");
            var corruptPath = Path.Combine(Path.GetTempPath(), Guid.NewGuid().ToString("N") + ".db");
            try
            {
                var backups = new BackupService(db);
                var backupSentinel = Guid.NewGuid().ToString();
                backups.Export(backupPath);
                db.Execute("INSERT INTO clients(id,name,taxCode,address,phone,email) VALUES(@id,'Registro posterior al respaldo','','','','')", Database.P("@id", backupSentinel));
                backups.Import(backupPath);
                Assert(Convert.ToInt32(db.Query("SELECT COUNT(*) FROM clients WHERE id=@id", Database.P("@id", backupSentinel)).Rows[0][0]) == 0, "Restauración recupera exactamente el estado respaldado");
                var restoredCompany = db.Query("SELECT logoUri,logoBytes,signatureUri,stampUri FROM company_profile WHERE id=1");
                Assert(restoredCompany.Rows.Count == 1, "Restauración conserva el perfil de empresa");
                Assert(Convert.ToString(restoredCompany.Rows[0]["logoUri"]) == portableImageUri, "Respaldo conserva el logotipo portable");
                Assert(((byte[])restoredCompany.Rows[0]["logoBytes"]).Length == portableImageBytes.Length, "Respaldo conserva los bytes del logotipo");
                Assert(Convert.ToString(restoredCompany.Rows[0]["signatureUri"]) == portableImageUri, "Respaldo conserva la firma portable");
                Assert(Convert.ToString(restoredCompany.Rows[0]["stampUri"]) == portableImageUri, "Respaldo conserva el cuño portable");
                Assert(Convert.ToString(db.Query("PRAGMA integrity_check").Rows[0][0]) == "ok", "Restauración de respaldo SQLite");
                Assert(db.Query("PRAGMA foreign_key_check").Rows.Count == 0, "Integridad de relaciones tras restaurar");
                File.WriteAllText(corruptPath, "not a sqlite database");
                var rejectedBackup = false;
                try { backups.Import(corruptPath); } catch (InvalidDataException) { rejectedBackup = true; }
                Assert(rejectedBackup, "Rechazo de respaldo corrupto");
                Assert(Convert.ToString(db.Query("PRAGMA integrity_check").Rows[0][0]) == "ok", "Conservación de base activa tras fallo de restauración");
                var interruptedRollback = db.FilePath + ".restore.previous";
                try
                {
                    File.Copy(db.FilePath, interruptedRollback, true);
                    File.WriteAllText(db.FilePath, "replacement interrupted before validation");
                    BackupService.RecoverInterruptedRestore(db.FilePath);
                    Assert(Convert.ToString(db.Query("PRAGMA integrity_check").Rows[0][0]) == "ok", "Recuperación de restauración interrumpida antes del inicio");
                    Assert(!File.Exists(interruptedRollback), "Limpieza de rollback después de recuperación correcta");
                }
                finally
                {
                    if (File.Exists(interruptedRollback)) File.Delete(interruptedRollback);
                }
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

        private static void TestC3XlsxImport()
        {
            string path=Path.Combine(Path.GetTempPath(),Guid.NewGuid().ToString("N")+".xlsx");
            string[] fields={"C3","FECHA","CLIENTE","CUENTA","PRODUCTO","CODIGO","CANTIDAD (UND)","PRECIO UNITARIO","BODEGA","COMENTARIO","RECARGO 8%"};
            string[] values={"C3-000123","20/12/2026","Cliente de prueba","12345","Producto de prueba","P-01","2","12.50","7","Prueba de importación","8"};
            try
            {
                var shared=new StringBuilder("<sst xmlns='http://schemas.openxmlformats.org/spreadsheetml/2006/main'>");
                for(int i=0;i<fields.Length;i++){shared.Append("<si><t>").Append(fields[i]).Append("</t></si><si><t>").Append(values[i]).Append("</t></si>");}
                shared.Append("</sst>");
                var sheet=new StringBuilder("<worksheet xmlns='http://schemas.openxmlformats.org/spreadsheetml/2006/main'><sheetData>");
                for(int i=0;i<fields.Length;i++)
                {
                    int row=i+1;
                    sheet.Append("<row r='").Append(row).Append("'><c r='A").Append(row).Append("' t='s'><v>").Append(i*2).Append("</v></c><c r='B").Append(row).Append("' t='s'><v>").Append(i*2+1).Append("</v></c></row>");
                }
                sheet.Append("</sheetData></worksheet>");
                using(var stream=File.Create(path))
                using(var archive=new ZipArchive(stream,ZipArchiveMode.Create))
                {
                    WriteZipEntry(archive,"xl/sharedStrings.xml",shared.ToString());
                    WriteZipEntry(archive,"xl/worksheets/sheet1.xml",sheet.ToString());
                }
                var imported=C3XlsxImporter.Read(path);
                Assert(imported.Count==1,"Lectura de una hoja C3 XLSX");
                Assert(imported[0].C3Number=="C3-000123","Número C3 importado");
                Assert(imported[0].IssueDate=="2026-12-20","Normalización de fecha C3");
                Assert(imported[0].ClientName=="Cliente de prueba","Cliente C3 importado");
                Assert(imported[0].ProductCode=="P-01"&&imported[0].Quantity=="2","Datos de producto C3 importados");
                Assert(imported[0].Warehouse=="7"&&imported[0].SurchargePercent=="8","Bodega y recargo C3 importados");
            }
            finally { if(File.Exists(path))File.Delete(path); }
        }

        private static void WriteZipEntry(ZipArchive archive,string path,string content)
        {
            var entry=archive.CreateEntry(path);
            using(var stream=entry.Open())
            using(var writer=new StreamWriter(stream,new UTF8Encoding(false)))writer.Write(content);
        }

        private static void Assert(bool condition, string name)
        {
            if (!condition) throw new InvalidOperationException("Self-test failed: " + name);
        }
    }
}