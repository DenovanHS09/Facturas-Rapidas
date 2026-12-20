using System;
using System.Data;
using System.Globalization;
using System.IO;
using PdfSharp.Drawing;
using PdfSharp.Pdf;
using PdfSharp.Pdf.IO;
using FacturasRapidas.Windows.Data;

namespace FacturasRapidas.Windows
{
    internal sealed class PdfService
    {
        private readonly Database _db;
        public PdfService(Database db) { _db = db; }

        public void ExportDocument(string id, bool offer, string destination)
        {
            var header = _db.Query(offer ? "SELECT * FROM offers WHERE id=@id" : "SELECT * FROM invoices WHERE id=@id", Database.P("@id", id));
            if (header.Rows.Count == 0) throw new InvalidOperationException("El documento ya no existe.");
            var h = header.Rows[0];
            var lines = _db.Query("SELECT * FROM document_lines WHERE documentId=@id AND documentType=@type ORDER BY rowid", Database.P("@id", id), Database.P("@type", offer ? "OFERTA" : "FACTURA"));
            var company = _db.Query("SELECT * FROM company_profile WHERE id=1");
            var client = _db.Query("SELECT * FROM clients WHERE id=@id", Database.P("@id", h["clientId"]));
            var textBrush=TextBrush();
            var dateFormat=Setting("pdf_date_format","dd/MM/yyyy");
            using (var document = new PdfDocument())
            {
                document.Info.Title = (offer ? "Oferta " : "Factura ") + h["number"];
                var page = document.AddPage(); page.Size = PdfSharp.PageSize.A4;
                var gfx = XGraphics.FromPdfPage(page);
                var normal = new XFont("Arial", 8.5);
                var bold = new XFont("Arial", 9, XFontStyle.Bold);
                var title = new XFont("Arial", 17, XFontStyle.Bold);
                double y = 35;
                if (company.Rows.Count > 0)
                {
                    var c = company.Rows[0];
                    gfx.DrawString(Convert.ToString(c["ministry"]) + " · " + Convert.ToString(c["legalName"]), bold, textBrush, new XRect(35, y, 500, 16)); y += 15;
                    gfx.DrawString(Convert.ToString(c["unitName"]), normal, XBrushes.Black, new XRect(35, y, 500, 14)); y += 13;
                    gfx.DrawString(Convert.ToString(c["address"]), normal, XBrushes.Black, new XRect(35, y, 420, 14)); y += 18;
                    var logoPath=Convert.ToString(c["logoUri"]);
                    if(!String.IsNullOrWhiteSpace(logoPath) && File.Exists(logoPath))
                    {
                        using(var logo=XImage.FromFile(logoPath)) gfx.DrawImage(logo,475,24,78,58);
                    }
                    else if(c["logoBytes"]!=DBNull.Value)
                    {
                        using(var stream=new MemoryStream((byte[])c["logoBytes"])) using(var logo=XImage.FromStream(stream)) gfx.DrawImage(logo,475,24,78,58);
                    }
                }
                gfx.DrawLine(XPens.Gray, 35, y, 560, y); y += 22;
                gfx.DrawString(offer ? "OFERTA" : "FACTURA", title, XBrushes.Black, new XRect(370, y, 190, 22));
                gfx.DrawString("Número: " + h["number"], bold, XBrushes.Black, new XRect(370, y + 22, 190, 15));
                gfx.DrawString("Fecha: " + FormatDate(Convert.ToString(h["issueDate"]),dateFormat), bold, XBrushes.Black, new XRect(35, y, 280, 16)); y += 35;
                if (client.Rows.Count > 0) gfx.DrawString("Cliente: " + client.Rows[0]["name"] + "   NIT: " + client.Rows[0]["taxCode"], normal, XBrushes.Black, new XRect(35, y, 520, 16));
                y += 25;
                gfx.DrawLine(XPens.Black, 35, y, 560, y); y += 14;
                gfx.DrawString("Código", bold, XBrushes.Black, new XRect(35,y,55,14));
                gfx.DrawString("Descripción", bold, XBrushes.Black, new XRect(90,y,190,14));
                gfx.DrawString("UM", bold, XBrushes.Black, new XRect(282,y,28,14));
                gfx.DrawString("Cant.", bold, XBrushes.Black, new XRect(312,y,45,14));
                gfx.DrawString("Precio", bold, XBrushes.Black, new XRect(360,y,55,14));
                gfx.DrawString("Rec.%", bold, XBrushes.Black, new XRect(416,y,35,14));
                gfx.DrawString("Recargo", bold, XBrushes.Black, new XRect(452,y,50,14));
                gfx.DrawString("Total", bold, XBrushes.Black, new XRect(505,y,55,14)); y += 17;
                decimal subtotal=0m, surcharge=0m;
                foreach (DataRow line in lines.Rows)
                {
                    if (y > 735) { gfx.DrawString("Continúa en página siguiente.", normal, XBrushes.Black, new XRect(35,y,400,14)); page = document.AddPage(); page.Size=PdfSharp.PageSize.A4; gfx=XGraphics.FromPdfPage(page); y=35; }
                    var baseAmount=Decimal.Parse(Convert.ToString(line["lineTotal"]),CultureInfo.InvariantCulture);
                    var sur=Decimal.Parse(Convert.ToString(line["surchargeAmount"]),CultureInfo.InvariantCulture);
                    subtotal+=baseAmount; surcharge+=sur;
                    gfx.DrawString(Convert.ToString(line["productCode"]),normal,XBrushes.Black,new XRect(35,y,55,14));
                    gfx.DrawString(Convert.ToString(line["description"]),normal,XBrushes.Black,new XRect(90,y,190,14));
                    gfx.DrawString(Convert.ToString(line["unit"]),normal,XBrushes.Black,new XRect(282,y,28,14));
                    gfx.DrawString(Convert.ToString(line["quantity"]),normal,XBrushes.Black,new XRect(312,y,45,14));
                    gfx.DrawString(Convert.ToString(line["unitPrice"]),normal,XBrushes.Black,new XRect(360,y,55,14));
                    gfx.DrawString(Convert.ToString(line["surchargePercent"]),normal,XBrushes.Black,new XRect(416,y,35,14));
                    gfx.DrawString(sur.ToString("0.00"),normal,XBrushes.Black,new XRect(452,y,50,14));
                    gfx.DrawString((baseAmount+sur).ToString("0.00"),normal,XBrushes.Black,new XRect(505,y,55,14)); y+=17;
                }
                y+=12; gfx.DrawLine(XPens.Gray,35,y,560,y); y+=20;
                gfx.DrawString("Subtotal: "+subtotal.ToString("0.00"),bold,XBrushes.Black,new XRect(370,y,185,15)); y+=17;
                gfx.DrawString("Recargos: "+surcharge.ToString("0.00"),normal,XBrushes.Black,new XRect(370,y,185,15)); y+=17;
                gfx.DrawString("TOTAL: "+(subtotal+surcharge).ToString("0.00"),bold,XBrushes.Black,new XRect(370,y,185,17)); y+=25;
                var notes=Convert.ToString(h["notes"]);
                if(!String.IsNullOrWhiteSpace(notes)) { gfx.DrawString("Observaciones: "+notes,normal,XBrushes.Black,new XRect(35,y,520,55)); y+=55; }
                if(company.Rows.Count>0)
                {
                    var profile=company.Rows[0];
                    var signature=Convert.ToString(profile["signatureUri"]);
                    var stamp=Convert.ToString(profile["stampUri"]);
                    if(!String.IsNullOrWhiteSpace(signature) && File.Exists(signature)) using(var image=XImage.FromFile(signature)) gfx.DrawImage(image,SettingInt("signature_x",45),SettingInt("signature_y",735),SettingInt("signature_width",110),SettingInt("signature_height",45));
                    if(!String.IsNullOrWhiteSpace(stamp) && File.Exists(stamp)) using(var image=XImage.FromFile(stamp)) gfx.DrawImage(image,SettingInt("stamp_x",170),SettingInt("stamp_y",720),SettingInt("stamp_width",75),SettingInt("stamp_height",75));
                    gfx.DrawString(Convert.ToString(profile["footer"]),normal,XBrushes.Black,new XRect(35,790,520,18));
                }
                document.Save(destination);
            }
        }

        public void ExportC3(string c3Id,string destination)
        {
            var batch=_db.Query("SELECT number FROM c3_batches WHERE id=@id",Database.P("@id",c3Id));
            if(batch.Rows.Count==0)throw new InvalidOperationException("El C3 ya no existe.");
            var invoices=_db.Query("SELECT id FROM invoices WHERE c3Id=@id ORDER BY issueDate,number",Database.P("@id",c3Id));
            if(invoices.Rows.Count==0)throw new InvalidOperationException("Este C3 todavía no contiene facturas.");
            var temporaryFiles=new System.Collections.Generic.List<string>();
            try
            {
                using(var combined=new PdfDocument())
                {
                    combined.Info.Title="C3 "+Convert.ToString(batch.Rows[0]["number"]);
                    foreach(DataRow invoice in invoices.Rows)
                    {
                        var temp=Path.Combine(Path.GetTempPath(),Guid.NewGuid().ToString("N")+".pdf");
                        temporaryFiles.Add(temp);
                        ExportDocument(Convert.ToString(invoice["id"]),false,temp);
                        using(var source=PdfReader.Open(temp,PdfDocumentOpenMode.Import))
                            for(int i=0;i<source.PageCount;i++)combined.AddPage(source.Pages[i]);
                    }
                    combined.Save(destination);
                }
            }
            finally{foreach(var file in temporaryFiles)if(File.Exists(file))File.Delete(file);}
        }

        private string Setting(string key,string fallback)
        {
            var result=_db.Query("SELECT value FROM desktop_settings WHERE key=@key",Database.P("@key",key));
            return result.Rows.Count==0?fallback:Convert.ToString(result.Rows[0][0]);
        }
        private int SettingInt(string key,int fallback)
        {
            int value;return Int32.TryParse(Setting(key,fallback.ToString(CultureInfo.InvariantCulture)),out value)?value:fallback;
        }
        private XBrush TextBrush()
        {
            var color=Setting("pdf_font_color","negro");
            if(color=="azul")return new XSolidBrush(XColor.FromArgb(35,65,105));
            if(color=="gris")return new XSolidBrush(XColor.FromArgb(75,82,90));
            return XBrushes.Black;
        }
        private static string FormatDate(string value,string pattern)
        {
            DateTime parsed;
            return DateTime.TryParseExact(value,"yyyy-MM-dd",CultureInfo.InvariantCulture,DateTimeStyles.None,out parsed)
                ?parsed.ToString(pattern,new CultureInfo("es-ES")):value;
        }
    }
}
