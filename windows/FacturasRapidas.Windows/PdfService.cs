using System;
using System.Collections.Generic;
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
        public PdfService(Database db) { _db=db; }

        public void ExportDocument(string id,bool offer,string destination)
        {
            var header=_db.Query(offer?"SELECT * FROM offers WHERE id=@id":"SELECT * FROM invoices WHERE id=@id",Database.P("@id",id));
            if(header.Rows.Count==0)throw new InvalidOperationException("El documento ya no existe.");
            var h=header.Rows[0];
            var type=offer?"OFERTA":"FACTURA";
            var lines=_db.Query("SELECT * FROM document_lines WHERE documentId=@id AND documentType=@type ORDER BY rowid",Database.P("@id",id),Database.P("@type",type));
            var company=_db.Query("SELECT * FROM company_profile WHERE id=1");
            var client=_db.Query("SELECT * FROM clients WHERE id=@id",Database.P("@id",h["clientId"]));
            var profile=company.Rows.Count>0?company.Rows[0]:null;
            var customer=client.Rows.Count>0?client.Rows[0]:null;
            var brush=TextBrush();
            var dateFormat=Setting("pdf_date_format","dd/MM/yyyy");
            var normal=new XFont(FontManager.SansFamily,8.5);
            var small=new XFont(FontManager.SansFamily,7.5);
            var bold=new XFont(FontManager.SansFamily,9,XFontStyle.Bold);
            var title=new XFont(FontManager.SansFamily,17,XFontStyle.Bold);
            var mono=new XFont(FontManager.MonoFamily,7.5);
            using(var document=new PdfDocument())
            {
                document.Info.Title=type+" "+Convert.ToString(h["number"]);
                PdfPage page=document.AddPage();page.Size=PdfSharp.PageSize.A4;
                XGraphics gfx=XGraphics.FromPdfPage(page);
                double y=32;
                if(profile!=null)
                {
                    var ministry=Value(profile,"ministry");if(String.IsNullOrWhiteSpace(ministry))ministry="MINCIN";
                    Draw(gfx,"Organismo: "+ministry,35,y,bold,brush,500);y+=13;
                    var companyLine=(Value(profile,"companyCode")+"  "+Value(profile,"legalName")).Trim();
                    if(!String.IsNullOrWhiteSpace(companyLine)){Draw(gfx,"Empresa: "+companyLine,35,y,bold,brush,420);y+=13;}
                    if(!String.IsNullOrWhiteSpace(Value(profile,"unitName"))){Draw(gfx,Value(profile,"unitName"),35,y,bold,brush,420);y+=12;}
                    if(!String.IsNullOrWhiteSpace(Value(profile,"address")))y+=DrawWrapped(gfx,"Dirección: "+Value(profile,"address"),35,y,small,brush,420,11);
                    DrawLogo(gfx,profile);
                }
                y+=5;gfx.DrawLine(XPens.Gray,35,y,560,y);y+=22;
                Draw(gfx,type,370,y,title,brush,190);
                Draw(gfx,"Número: "+Value(h,"number"),370,y+21,mono,brush,190);
                Draw(gfx,"Fecha emisión: "+FormatDate(Value(h,"issueDate"),dateFormat),35,y,bold,brush,300);
                if(offer&&!String.IsNullOrWhiteSpace(Value(h,"validUntil")))Draw(gfx,"Válida hasta: "+FormatDate(Value(h,"validUntil"),dateFormat),35,y+15,small,brush,300);
                if(!offer&&!String.IsNullOrWhiteSpace(Value(h,"dueDate")))Draw(gfx,"Vence: "+FormatDate(Value(h,"dueDate"),dateFormat),35,y+15,small,brush,300);
                y+=42;
                Draw(gfx,"NIT: "+Value(profile,"nit")+"    Contrato: "+Value(h,"contract"),35,y,normal,brush,520);y+=14;
                y+=DrawWrapped(gfx,"Código cliente: —    Cliente: "+(customer==null?"VENTA SIN CLIENTE":Value(customer,"name")),35,y,bold,brush,520,12);
                if(customer!=null)
                {
                    if(!String.IsNullOrWhiteSpace(Value(customer,"address")))y+=DrawWrapped(gfx,"Dirección: "+Value(customer,"address"),35,y,small,brush,520,11);
                    Draw(gfx,"NIT: "+Value(customer,"taxCode")+"    Número Ins. RCC: "+Value(customer,"registrationNumber"),35,y,small,brush,520);y+=12;
                    Draw(gfx,"Cuenta bancaria: "+Value(customer,"bankAccount"),35,y,small,brush,520);y+=12;
                }
                var payment=FirstNonBlank(Value(h,"paymentMethod"),Value(customer,"paymentMethod"));
                var operation=FirstNonBlank(Value(h,"operation"),Value(customer,"operation"));
                Draw(gfx,"Forma de Pago: "+payment+"    Operación: "+operation,35,y,normal,brush,520);y+=15;
                gfx.DrawLine(XPens.Black,35,y,560,y);y+=16;
                DrawTableHeader(gfx,y,bold,brush);y+=18;
                decimal subtotal=0m,surcharge=0m;
                foreach(DataRow line in lines.Rows)
                {
                    var baseAmount=ParseDecimal(Value(line,"lineTotal"));
                    var sur=ParseDecimal(Value(line,"surchargeAmount"));
                    subtotal+=baseAmount;surcharge+=sur;
                    var description=WrapText(gfx,Value(line,"description"),normal,185);
                    var rowHeight=Math.Max(16,description.Count*11);
                    if(y+rowHeight>735)
                    {
                        page=document.AddPage();page.Size=PdfSharp.PageSize.A4;gfx=XGraphics.FromPdfPage(page);y=38;
                        Draw(gfx,type+" "+Value(h,"number")+" (continuación)",35,y,bold,brush,520);y+=22;
                        DrawTableHeader(gfx,y,bold,brush);y+=18;
                    }
                    for(int i=0;i<description.Count;i++)Draw(gfx,description[i],90,y+i*11,small,brush,185);
                    Draw(gfx,Value(line,"productCode"),35,y,mono,brush,52);
                    Draw(gfx,Value(line,"unit"),282,y,small,brush,28);
                    Draw(gfx,Value(line,"quantity"),312,y,mono,brush,45);
                    Draw(gfx,Value(line,"unitPrice"),360,y,mono,brush,55);
                    Draw(gfx,Value(line,"surchargePercent"),416,y,mono,brush,35);
                    Draw(gfx,sur.ToString("0.00"),452,y,mono,brush,50);
                    Draw(gfx,(baseAmount+sur).ToString("0.00"),505,y,mono,brush,55);
                    y+=rowHeight+3;
                }
                if(y+125>690){page=document.AddPage();page.Size=PdfSharp.PageSize.A4;gfx=XGraphics.FromPdfPage(page);y=40;Draw(gfx,type+" "+Value(h,"number")+" (continuación) — Totales",35,y,bold,brush,520);y+=22;}
                subtotal=ResolveStoredAmount(Value(h,"subtotal"),subtotal);
                surcharge=ResolveStoredAmount(Value(h,"surchargeTotal"),surcharge);
                var total=ResolveStoredAmount(Value(h,"total"),subtotal+surcharge);
                y+=8;gfx.DrawLine(XPens.Gray,35,y,560,y);y+=18;
                Draw(gfx,"Subtotal productos",370,y,normal,brush,125);Draw(gfx,Money(subtotal),500,y,mono,brush,55);y+=14;
                Draw(gfx,"Subtotal",370,y,normal,brush,125);Draw(gfx,Money(subtotal),500,y,normal,brush,55);y+=14;
                Draw(gfx,"Rec./Desc.",370,y,normal,brush,125);Draw(gfx,Money(surcharge),500,y,mono,brush,55);y+=17;
                Draw(gfx,"Total Factura CUP",370,y,bold,brush,130);Draw(gfx,Money(total),500,y,mono,brush,55);y+=20;
                var words=Value(h,"totalInWords");
                if(String.IsNullOrWhiteSpace(words))words=AmountWords(total);
                y+=DrawWrapped(gfx,"Total en CUP: "+words,35,y,bold,brush,520,12)+8;
                if(profile!=null)
                {
                    var bank=String.Join("  ",new[]{Value(profile,"bankPayee"),String.IsNullOrWhiteSpace(Value(profile,"bankAccount"))?"":"Cuenta: "+Value(profile,"bankAccount"),String.IsNullOrWhiteSpace(Value(profile,"bankBranch"))?"":"Sucursal: "+Value(profile,"bankBranch")});
                    if(!String.IsNullOrWhiteSpace(bank.Trim()))y+=DrawWrapped(gfx,"Páguese CUP a "+bank,35,y,small,brush,520,11)+8;
                }
                var notes=Value(h,"notes");
                if(!String.IsNullOrWhiteSpace(notes))
                {
                    if(y+25>690){page=document.AddPage();page.Size=PdfSharp.PageSize.A4;gfx=XGraphics.FromPdfPage(page);y=40;Draw(gfx,type+" "+Value(h,"number")+" (continuación) — Observaciones",35,y,bold,brush,520);y+=22;}
                    Draw(gfx,"Comentario / Observaciones:",35,y,bold,brush,520);y+=13;
                    foreach(var paragraph in notes.Replace("\r","").Split('\n'))
                        foreach(var part in WrapText(gfx,paragraph,small,520))
                        {
                            if(y+11>690){page=document.AddPage();page.Size=PdfSharp.PageSize.A4;gfx=XGraphics.FromPdfPage(page);y=40;Draw(gfx,type+" "+Value(h,"number")+" (continuación) — Observaciones",35,y,bold,brush,520);y+=22;}
                            Draw(gfx,part,35,y,small,brush,520);y+=11;
                        }
                    y+=8;
                }
                if(y+125>690){page=document.AddPage();page.Size=PdfSharp.PageSize.A4;gfx=XGraphics.FromPdfPage(page);y=40;Draw(gfx,type+" "+Value(h,"number")+" (continuación) — Firmas",35,y,bold,brush,520);y+=22;}
                Draw(gfx,"Realizada por: "+Value(profile,"preparedBy"),35,y,bold,brush,175);
                Draw(gfx,"Transportado por:",225,y,bold,brush,170);
                Draw(gfx,"Contabilizada por:",410,y,bold,brush,150);y+=14;
                Draw(gfx,Value(profile,"preparedByRole"),35,y,small,brush,175);
                Draw(gfx,"________________________",225,y,small,brush,170);
                Draw(gfx,"________________________",410,y,small,brush,150);y+=22;
                Draw(gfx,"Firma: __________________  Fecha: __________",35,y,small,brush,180);
                Draw(gfx,"CH: __________  Lic: __________",225,y,small,brush,170);
                Draw(gfx,"Firma: __________  Fecha: ______",410,y,small,brush,150);y+=32;
                Draw(gfx,"Recibido por: __________________________",35,y,bold,brush,245);
                Draw(gfx,"Entregada por: __________________________",310,y,bold,brush,245);y+=16;
                Draw(gfx,"Nombre: _______________________________",35,y,small,brush,245);
                Draw(gfx,"Nombre: _______________________________",310,y,small,brush,245);y+=14;
                Draw(gfx,"Cargo: ______________  CI: _____________",35,y,small,brush,245);
                Draw(gfx,"Firma: ______________  Fecha: __________",310,y,small,brush,245);y+=14;
                Draw(gfx,"Firma: ______________  Fecha: __________",35,y,small,brush,245);
                if(profile!=null)
                {
                    DrawProfileImage(gfx,Value(profile,"signatureUri"),"signature",45,735,110,45);
                    DrawProfileImage(gfx,Value(profile,"stampUri"),"stamp",170,720,75,75);
                    Draw(gfx,Value(profile,"footer"),35,815,small,brush,520);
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
            var temporaryFiles=new List<string>();
            try
            {
                using(var combined=new PdfDocument())
                {
                    combined.Info.Title="C3 "+Value(batch.Rows[0],"number");
                    foreach(DataRow invoice in invoices.Rows)
                    {
                        var temp=Path.Combine(Path.GetTempPath(),Guid.NewGuid().ToString("N")+".pdf");
                        temporaryFiles.Add(temp);
                        ExportDocument(Value(invoice,"id"),false,temp);
                        using(var source=PdfReader.Open(temp,PdfDocumentOpenMode.Import))
                            for(int i=0;i<source.PageCount;i++)combined.AddPage(source.Pages[i]);
                    }
                    combined.Save(destination);
                }
            }
            finally{foreach(var file in temporaryFiles)if(File.Exists(file))File.Delete(file);}
        }

        private void DrawTableHeader(XGraphics gfx,double y,XFont font,XBrush brush)
        {
            Draw(gfx,"Código",35,y,font,brush,55);Draw(gfx,"Descripción",90,y,font,brush,190);
            Draw(gfx,"UM",282,y,font,brush,28);Draw(gfx,"Cant.",312,y,font,brush,45);
            Draw(gfx,"Precio",360,y,font,brush,55);Draw(gfx,"Rec.%",416,y,font,brush,35);
            Draw(gfx,"Recargo",452,y,font,brush,50);Draw(gfx,"Total",505,y,font,brush,55);
        }

        private void Draw(XGraphics gfx,string value,double x,double y,XFont font,XBrush brush,double width)
        {
            gfx.DrawString(value??"",font,brush,new XRect(x,y,width,14),XStringFormats.TopLeft);
        }
        private double DrawWrapped(XGraphics gfx,string value,double x,double y,XFont font,XBrush brush,double width,double lineHeight)
        {
            var lines=WrapText(gfx,value,font,width);
            for(int i=0;i<lines.Count;i++)Draw(gfx,lines[i],x,y+i*lineHeight,font,brush,width);
            return Math.Max(1,lines.Count)*lineHeight;
        }

        private void DrawLogo(XGraphics gfx,DataRow profile)
        {
            var path=Value(profile,"logoUri");
            if(path.StartsWith("data:image/",StringComparison.OrdinalIgnoreCase))
            {var bytes=Convert.FromBase64String(path.Substring(path.IndexOf(',')+1));using(var stream=new MemoryStream(bytes))using(var image=XImage.FromStream(stream))gfx.DrawImage(image,475,22,80,60);}
            else if(!String.IsNullOrWhiteSpace(path)&&File.Exists(path))
            {using(var image=XImage.FromFile(path))gfx.DrawImage(image,475,22,80,60);}
            else if(profile["logoBytes"]!=DBNull.Value)
            {using(var stream=new MemoryStream((byte[])profile["logoBytes"]))using(var image=XImage.FromStream(stream))gfx.DrawImage(image,475,22,80,60);}
        }

        private void DrawProfileImage(XGraphics gfx,string path,string prefix,int defaultX,int defaultY,int defaultWidth,int defaultHeight)
        {
            if(String.IsNullOrWhiteSpace(path))return;
            var x=SettingInt(prefix+"_x",defaultX);var y=SettingInt(prefix+"_y",defaultY);var width=SettingInt(prefix+"_width",defaultWidth);var height=SettingInt(prefix+"_height",defaultHeight);
            if(path.StartsWith("data:image/",StringComparison.OrdinalIgnoreCase))
            {var bytes=Convert.FromBase64String(path.Substring(path.IndexOf(',')+1));using(var stream=new MemoryStream(bytes))using(var image=XImage.FromStream(stream))gfx.DrawImage(image,x,y,width,height);}
            else if(File.Exists(path))using(var image=XImage.FromFile(path))gfx.DrawImage(image,x,y,width,height);
        }

        private static string Value(DataRow row,string column)
        {
            return row==null||row[column]==DBNull.Value?"":Convert.ToString(row[column]);
        }
        private static string FirstNonBlank(params string[] values)
        {
            foreach(var value in values)if(!String.IsNullOrWhiteSpace(value))return value;
            return "";
        }
        private static decimal ParseDecimal(string value)
        {
            decimal result;return Decimal.TryParse(value,NumberStyles.Number,CultureInfo.InvariantCulture,out result)?result:0m;
        }
        internal static decimal ResolveStoredAmount(string storedValue,decimal calculated)
        {
            decimal result;
            return Decimal.TryParse(storedValue,NumberStyles.Number,CultureInfo.InvariantCulture,out result)?result:calculated;
        }
        private static string Money(decimal value){return Decimal.Round(value,2,MidpointRounding.AwayFromZero).ToString("0.00",CultureInfo.InvariantCulture);}
        internal static List<string> WrapText(XGraphics gfx,string value,XFont font,double maxWidth)
        {
            var result=new List<string>();
            foreach(var paragraph in (value??"").Replace("\r","").Split('\n'))
            {
                var current="";
                foreach(var word in paragraph.Split(new[]{' '},StringSplitOptions.RemoveEmptyEntries))
                {
                    var candidate=String.IsNullOrEmpty(current)?word:current+" "+word;
                    if(gfx.MeasureString(candidate,font).Width<=maxWidth){current=candidate;continue;}
                    if(!String.IsNullOrEmpty(current)){result.Add(current);current="";}
                    var remaining=word;
                    while(remaining.Length>0&&gfx.MeasureString(remaining,font).Width>maxWidth)
                    {
                        var cut=1;
                        while(cut<remaining.Length&&gfx.MeasureString(remaining.Substring(0,cut+1),font).Width<=maxWidth)cut++;
                        result.Add(remaining.Substring(0,cut));
                        remaining=remaining.Substring(cut);
                    }
                    current=remaining;
                }
                if(current.Length>0)result.Add(current);
                if(paragraph.Length==0)result.Add("");
            }
            if(result.Count==0)result.Add("");
            return result;
        }
        private static IEnumerable<string> Chunk(string value,int size)
        {
            if(String.IsNullOrEmpty(value)){yield return "";yield break;}
            for(int i=0;i<value.Length;i+=size)yield return value.Substring(i,Math.Min(size,value.Length-i));
        }
        private static string AmountWords(decimal amount)
        {
            amount=Decimal.Round(amount,2,MidpointRounding.AwayFromZero);
            var integer=Decimal.ToInt64(Decimal.Truncate(Math.Abs(amount)));
            var cents=Decimal.ToInt32(Math.Abs(amount-Decimal.Truncate(amount))*100m);
            return (amount<0?"MENOS ":"")+NumberWords(integer)+" PESOS CON "+cents.ToString("D2",CultureInfo.InvariantCulture)+"/100";
        }
        private static string NumberWords(long number)
        {
            string[] units={"CERO","UNO","DOS","TRES","CUATRO","CINCO","SEIS","SIETE","OCHO","NUEVE","DIEZ","ONCE","DOCE","TRECE","CATORCE","QUINCE","DIECISÉIS","DIECISIETE","DIECIOCHO","DIECINUEVE","VEINTE","VEINTIUNO","VEINTIDÓS","VEINTITRÉS","VEINTICUATRO","VEINTICINCO","VEINTISÉIS","VEINTISIETE","VEINTIOCHO","VEINTINUEVE"};
            string[] tens={"","","VEINTE","TREINTA","CUARENTA","CINCUENTA","SESENTA","SETENTA","OCHENTA","NOVENTA"};
            string[] hundreds={"","CIENTO","DOSCIENTOS","TRESCIENTOS","CUATROCIENTOS","QUINIENTOS","SEISCIENTOS","SETECIENTOS","OCHOCIENTOS","NOVECIENTOS"};
            if(number<0)return "MENOS "+NumberWords(-number);
            if(number<30)return units[(int)number];
            if(number<100){var t=(int)(number/10);var u=(int)(number%10);return u==0?tens[t]:tens[t]+" Y "+units[u];}
            if(number==100)return "CIEN";
            if(number<1000){var h=(int)(number/100);var rest=number%100;return (hundreds[h]+(rest>0?" "+NumberWords(rest):"")).Trim();}
            if(number<1000000){var thousands=number/1000;var rest=number%1000;var head=thousands==1?"MIL":NumberWords(thousands)+" MIL";return (head+(rest>0?" "+NumberWords(rest):"")).Trim();}
            var millions=number/1000000;var remainder=number%1000000;var millionHead=millions==1?"UN MILLÓN":NumberWords(millions)+" MILLONES";return (millionHead+(remainder>0?" "+NumberWords(remainder):"")).Trim();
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
            if(color=="rojo"||color=="gris")return new XSolidBrush(XColor.FromArgb(190,35,45));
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