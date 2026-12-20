using System;
using System.Data;
using System.Globalization;
using System.IO;
using PdfSharp.Drawing;
using PdfSharp.Pdf;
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
                    gfx.DrawString(Convert.ToString(c["ministry"]) + " · " + Convert.ToString(c["legalName"]), bold, XBrushes.Black, new XRect(35, y, 500, 16)); y += 15;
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
                gfx.DrawString("Fecha: " + h["issueDate"], bold, XBrushes.Black, new XRect(35, y, 280, 16)); y += 35;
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
                    if(!String.IsNullOrWhiteSpace(signature) && File.Exists(signature)) using(var image=XImage.FromFile(signature)) gfx.DrawImage(image,45,718,112,46);
                    if(!String.IsNullOrWhiteSpace(stamp) && File.Exists(stamp)) using(var image=XImage.FromFile(stamp)) gfx.DrawImage(image,170,705,76,76);
                    gfx.DrawString(Convert.ToString(profile["footer"]),normal,XBrushes.Black,new XRect(35,790,520,18));
                }
                document.Save(destination);
            }
        }
    }
}
