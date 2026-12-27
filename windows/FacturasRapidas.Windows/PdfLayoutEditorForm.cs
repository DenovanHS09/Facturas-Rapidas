using System;
using System.Collections.Generic;
using System.Drawing;
using System.Windows.Forms;
using Material3.WinForms.Controls;
using Material3.WinForms.Drawing;
using FacturasRapidas.Windows.Data;

namespace FacturasRapidas.Windows
{
    internal sealed class PdfLayoutEditorForm : Form
    {
        private const double PageScale=420.0/595.0;
        private readonly Database _db;
        private readonly string _language;
        private string T(string es,string en){return _language=="en"?en:es;}
        private readonly Panel _page=new Panel();
        private LayoutBox _signature;
        private LayoutBox _stamp;
        private LayoutBox _active;
        private Point _offset;
        private bool _resizing;
        private readonly Label _coordinates=new Label();

        public PdfLayoutEditorForm(Database db,string language="es")
        {
            _db=db;_language=language;Text=T("Ubicación y tamaño de firma y cuño","Signature and stamp position and size");StartPosition=FormStartPosition.CenterParent;FormBorderStyle=FormBorderStyle.Sizable;MinimizeBox=false;MaximizeBox=true;Width=640;Height=760;MinimumSize=new Size(520,560);AutoScaleMode=AutoScaleMode.Dpi;AutoScroll=false;Font=new Font(FontManager.SansFamily,9F);BackColor=Color.FromArgb(242,246,249);
            var instructions=new Label{Dock=DockStyle.Top,Height=58,Text=T("MOVER: arrastra el interior del recuadro.\r\nREDIMENSIONAR: arrastra el tirador azul grande de la esquina inferior derecha.","MOVE: drag inside the box.\r\nRESIZE: drag the large blue handle in the lower-right corner."),Padding=new Padding(14,9,12,0),ForeColor=Color.FromArgb(45,58,72),Font=new Font(FontManager.SansFamily,9.5F,FontStyle.Bold)};
            var pageScroll=new MaterialScrollPanel{Dock=DockStyle.Fill,BackColor=Color.FromArgb(242,246,249)};
            _page.Size=new Size(420,594);_page.BackColor=Color.White;_page.BorderStyle=BorderStyle.FixedSingle;_page.Location=new Point(Math.Max(12,(pageScroll.ClientSize.Width-420)/2),0);_page.Anchor=AnchorStyles.Top;
            _page.Paint+=DrawSamplePage;
            _signature=CreateBox(T("FIRMA","SIGNATURE"),Color.FromArgb(100,103,80,190),"signature",GetInt("signature_x",45),GetInt("signature_y",735),GetInt("signature_width",110),GetInt("signature_height",45));
            _stamp=CreateBox(T("CUÑO","STAMP"),Color.FromArgb(105,190,145,45),"stamp",GetInt("stamp_x",170),GetInt("stamp_y",720),GetInt("stamp_width",75),GetInt("stamp_height",75));
            _page.Controls.Add(_signature);_page.Controls.Add(_stamp);
            _coordinates.Dock=DockStyle.Bottom;_coordinates.Height=42;_coordinates.TextAlign=ContentAlignment.MiddleCenter;_coordinates.ForeColor=Color.FromArgb(25,42,58);_coordinates.BackColor=Color.FromArgb(225,235,242);_coordinates.Font=new Font(FontManager.SansFamily,9F,FontStyle.Bold);
            var buttons=new FlowLayoutPanel{Dock=DockStyle.Bottom,Height=48,FlowDirection=FlowDirection.RightToLeft,Padding=new Padding(8)};
            var save=new MaterialButton{Text=T("Guardar","Save"),Glyph=MaterialIcons.Check,Variant=MaterialButtonVariant.Filled,CornerRadius=8,ButtonHeight=34,Height=34,Width=112,DialogResult=DialogResult.OK};var cancel=new MaterialButton{Text=T("Cancelar","Cancel"),Glyph=MaterialIcons.Close,Variant=MaterialButtonVariant.Text,CornerRadius=8,ButtonHeight=34,Height=34,Width=100,DialogResult=DialogResult.Cancel};buttons.Controls.Add(save);buttons.Controls.Add(cancel);
            pageScroll.ContentPanel.Controls.Add(_page);
            Controls.Add(pageScroll);Controls.Add(_coordinates);Controls.Add(buttons);Controls.Add(instructions);AcceptButton=save;CancelButton=cancel;
            Resize+=delegate{_page.Left=Math.Max(12,(pageScroll.ClientSize.Width-_page.Width)/2);UpdateCoordinates();};pageScroll.Resize+=delegate{_page.Left=Math.Max(12,(pageScroll.ClientSize.Width-_page.Width)/2);};_page.Resize+=delegate{UpdateCoordinates();};UpdateCoordinates();
        }

        private LayoutBox CreateBox(string title,Color color,string prefix,int x,int y,int width,int height)
        {
            var box=new LayoutBox(title,color){Size=new Size(Px(width),Px(height)),Location=new Point(Px(x),Px(y)),Cursor=Cursors.SizeAll,MinimumSize=new Size(38,24)};
            box.MouseDown+=delegate(object sender,MouseEventArgs e){_active=box;_offset=e.Location;_resizing=e.X>=box.Width-30&&e.Y>=box.Height-30;box.BringToFront();};
            box.MouseMove+=delegate(object sender,MouseEventArgs e)
            {
                if(_active!=box||e.Button!=MouseButtons.Left){box.Cursor=e.X>=box.Width-30&&e.Y>=box.Height-30?Cursors.SizeNWSE:Cursors.SizeAll;return;}
                if(_resizing){box.Width=Math.Max(38,e.X);box.Height=Math.Max(24,e.Y);}
                else{box.Left=Math.Max(0,Math.Min(_page.ClientSize.Width-box.Width,box.Left+e.X-_offset.X));box.Top=Math.Max(0,Math.Min(_page.ClientSize.Height-box.Height,box.Top+e.Y-_offset.Y));}
                UpdateCoordinates();
            };
            box.MouseUp+=delegate{_active=null;_resizing=false;};
            return box;
        }

        private static int Px(int points){return (int)Math.Round(points*PageScale);}
        private static int Pt(int pixels){return (int)Math.Round(pixels/PageScale);}

        private void DrawSamplePage(object sender,PaintEventArgs e)
        {
            using(var pen=new Pen(Color.FromArgb(225,230,235)))
            using(var brush=new SolidBrush(Color.FromArgb(65,80,95)))
            using(var font=new Font(FontManager.SansFamily,9F,FontStyle.Bold))
            {
                e.Graphics.DrawString("FACTURAS RÁPIDAS · EMPRESA DE EJEMPLO",font,brush,22,22);
                e.Graphics.DrawString("FACTURA  FA-000001",font,brush,22,68);
                for(int i=0;i<10;i++)e.Graphics.DrawLine(pen,22,120+i*28,398,120+i*28);
                e.Graphics.DrawLine(pen,22,470,398,470);
                e.Graphics.DrawString("TOTAL: 1 250.00",font,brush,270,485);
            }
        }

        private void UpdateCoordinates()
        {
            _coordinates.Text=String.Format(T("Firma: X {0} · Y {1} · {2}×{3} pt     Cuño: X {4} · Y {5} · {6}×{7} pt","Signature: X {0} · Y {1} · {2}×{3} pt     Stamp: X {4} · Y {5} · {6}×{7} pt"),
                Pt(_signature.Left),Pt(_signature.Top),Pt(_signature.Width),Pt(_signature.Height),
                Pt(_stamp.Left),Pt(_stamp.Top),Pt(_stamp.Width),Pt(_stamp.Height));
        }

        protected override void OnFormClosing(FormClosingEventArgs e)
        {
            if(DialogResult==DialogResult.OK)
            {
                Save("signature_x",Pt(_signature.Left));Save("signature_y",Pt(_signature.Top));Save("signature_width",Pt(_signature.Width));Save("signature_height",Pt(_signature.Height));
                Save("stamp_x",Pt(_stamp.Left));Save("stamp_y",Pt(_stamp.Top));Save("stamp_width",Pt(_stamp.Width));Save("stamp_height",Pt(_stamp.Height));
            }
            base.OnFormClosing(e);
        }

        private int GetInt(string key,int fallback)
        {
            var result=_db.Query("SELECT value FROM desktop_settings WHERE key=@key",Database.P("@key",key));int value;return result.Rows.Count>0&&Int32.TryParse(Convert.ToString(result.Rows[0][0]),out value)?value:fallback;
        }

        private void Save(string key,int value)
        {
            _db.Execute("INSERT OR REPLACE INTO desktop_settings(key,value) VALUES(@key,@value)",Database.P("@key",key),Database.P("@value",value.ToString()));
        }
    }

    internal sealed class LayoutBox:Panel
    {
        private readonly string _title;
        public LayoutBox(string title,Color color){_title=title;BackColor=color;BorderStyle=BorderStyle.FixedSingle;}
        protected override void OnPaint(PaintEventArgs e)
        {
            base.OnPaint(e);
            using(var font=new Font(FontManager.SansFamily,9F,FontStyle.Bold))
            using(var brush=new SolidBrush(Color.FromArgb(24,38,52)))
            using(var outline=new Pen(Color.FromArgb(28,92,125),3F))
            using(var handleBrush=new SolidBrush(Color.FromArgb(0,145,190)))
            using(var handlePen=new Pen(Color.White,2F))
            {
                e.Graphics.SmoothingMode=System.Drawing.Drawing2D.SmoothingMode.AntiAlias;
                e.Graphics.DrawRectangle(outline,2,2,Width-5,Height-5);
                var size=e.Graphics.MeasureString(_title,font);e.Graphics.DrawString(_title,font,brush,(Width-size.Width)/2,(Height-size.Height)/2);
                var handle=new Rectangle(Math.Max(0,Width-27),Math.Max(0,Height-27),24,24);
                e.Graphics.FillRectangle(handleBrush,handle);e.Graphics.DrawRectangle(handlePen,handle);
                for(int offset=7;offset<=17;offset+=5)e.Graphics.DrawLine(handlePen,handle.Right-offset,handle.Bottom-3,handle.Right-3,handle.Bottom-offset);
            }
        }
    }
}