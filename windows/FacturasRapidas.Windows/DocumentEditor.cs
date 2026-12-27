using System;
using System.Data;
using System.Data.SQLite;
using System.Drawing;
using System.Globalization;
using System.Linq;
using System.Windows.Forms;
using Material3.WinForms.Controls;
using Material3.WinForms.Drawing;
using FacturasRapidas.Windows.Data;

namespace FacturasRapidas.Windows
{
    internal sealed class DocumentEditor : Form
    {
        private readonly Database _db;
        private readonly bool _offer;
        private readonly string _documentId;
        private readonly string _c3Id;
        private readonly bool _roundPrices;
        private readonly string _language;
        private string T(string es,string en){return _language=="en"?en:es;}
        private readonly ComboBox _client = new ComboBox();
        private readonly TextBox _number = new TextBox();
        private string _lastSuggestedNumber;
        private readonly TextBox _date = new TextBox();
        private readonly TextBox _due = new TextBox();
        private readonly TextBox _notes = new TextBox();
        private readonly TextBox _terms = new TextBox();
        private readonly TextBox _payment = new TextBox();
        private readonly TextBox _operation = new TextBox();
        private readonly TextBox _contract = new TextBox();
        private readonly DataGridView _lines = new MaterialDataGridView();
        private DataTable _products;
        private readonly Label _totals = new Label();
        private MaterialButton _termsButton;
        private MaterialButton _paymentButton;
        private MaterialButton _operationButton;
        private MaterialButton _contractButton;

        public string SavedIssueDate { get; private set; }
        public DocumentEditor(Database db, bool offer, string documentId, string c3Id, bool roundPrices,string language="es")
        {
            _db=db; _offer=offer; _documentId=documentId; _c3Id=c3Id; _roundPrices=roundPrices;_language=language;
            _number.Name="documentNumber"; _date.Name="issueDate"; _due.Name="dueDate";
            Text=offer?T("Editar oferta","Edit offer"):T("Editar factura","Edit invoice"); StartPosition=FormStartPosition.CenterParent; FormBorderStyle=FormBorderStyle.Sizable; MaximizeBox=true; MinimizeBox=true; Width=1050; Height=760; MinimumSize=new Size(680,520); AutoScaleMode=AutoScaleMode.Dpi; Font=new Font(FontManager.SansFamily,9);
            Build();
            _date.TextChanged+=delegate{if(_documentId==null&&!String.IsNullOrEmpty(_lastSuggestedNumber)&&_number.Text==_lastSuggestedNumber){_lastSuggestedNumber=NextNumber();_number.Text=_lastSuggestedNumber;}};
            LoadData();
            RefreshExtraButtons();
        }

        private void Build()
        {
            var root=new TableLayoutPanel{Dock=DockStyle.Fill,Padding=new Padding(10),ColumnCount=4,RowCount=5};
            root.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute,62)); root.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,50)); root.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute,62)); root.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,50));
            root.RowStyles.Add(new RowStyle(SizeType.Absolute,34)); root.RowStyles.Add(new RowStyle(SizeType.Absolute,34)); root.RowStyles.Add(new RowStyle(SizeType.Absolute,4)); root.RowStyles.Add(new RowStyle(SizeType.Percent,100)); root.RowStyles.Add(new RowStyle(SizeType.Absolute,260));
            AddField(root,T("Cliente","Customer"),_client,0,0); AddField(root,T("Número","Number"),_number,2,0); AddDateField(root,T("Fecha","Date"),_date,0,1); AddDateField(root,_offer?T("Válida hasta","Valid until"):T("Vence","Due date"),_due,2,1);
            _client.DropDownStyle=ComboBoxStyle.DropDownList;
            _lines.Dock=DockStyle.Fill; _lines.AllowUserToAddRows=true; _lines.AutoSizeColumnsMode=DataGridViewAutoSizeColumnsMode.Fill; _lines.RowHeadersVisible=false; _lines.BackgroundColor=Color.White; _lines.Columns.Add("description",T("Descripción","Description")); _lines.Columns.Add("quantity",T("Cantidad","Quantity")); _lines.Columns.Add("unitPrice",T("Precio","Price")); _lines.Columns.Add("surcharge",T("Recargo %","Surcharge %")); _lines.Columns.Add("code",T("Código interno","Internal code")); _lines.Columns["code"].Visible=false; _lines.Columns.Add("unit",T("UM","Unit")); _lines.Columns.Add("lineTotal",T("Importe","Amount")); _lines.Columns["lineTotal"].ReadOnly=true;
            var productCol=new DataGridViewComboBoxColumn{HeaderText=T("Producto","Product"),Name="product",DisplayStyle=DataGridViewComboBoxDisplayStyle.ComboBox,FlatStyle=FlatStyle.Flat,Width=280,MinimumWidth=150,AutoSizeMode=DataGridViewAutoSizeColumnMode.Fill,FillWeight=125};
            _products=_db.Query("SELECT id,code,name,CASE WHEN TRIM(COALESCE(code,''))='' THEN name ELSE code || ' · ' || name END AS displayName FROM products ORDER BY name");
            productCol.ValueMember="id"; productCol.DisplayMember="displayName"; productCol.DataSource=_products; productCol.DisplayStyleForCurrentCellOnly=true; productCol.DropDownWidth=380; productCol.MaxDropDownItems=18;
            _lines.Columns.Insert(0,productCol);
            _lines.Columns["description"].FillWeight=145; _lines.Columns["description"].MinimumWidth=120; _lines.Columns["quantity"].FillWeight=55; _lines.Columns["quantity"].MinimumWidth=58; _lines.Columns["unitPrice"].FillWeight=48; _lines.Columns["unitPrice"].MinimumWidth=68; _lines.Columns["surcharge"].FillWeight=42; _lines.Columns["surcharge"].MinimumWidth=62; _lines.Columns["unit"].FillWeight=35; _lines.Columns["unit"].MinimumWidth=42; _lines.Columns["lineTotal"].FillWeight=52; _lines.Columns["lineTotal"].MinimumWidth=76;
            _lines.DataError+=delegate(object sender,DataGridViewDataErrorEventArgs e){e.ThrowException=false;e.Cancel=true;};
            _lines.CellPainting+=delegate(object sender,DataGridViewCellPaintingEventArgs e)
            {
                if(e.RowIndex<0||e.ColumnIndex!=_lines.Columns["product"].Index)return;
                var rawId=e.Value==null?String.Empty:Convert.ToString(e.Value);
                if(String.IsNullOrWhiteSpace(rawId))return;
                DataRow selectedProduct=null;
                foreach(DataRow candidate in _products.Rows)
                {
                    if(String.Equals(Convert.ToString(candidate["id"]),rawId,StringComparison.Ordinal))
                    {
                        selectedProduct=candidate;
                        break;
                    }
                }
                e.Paint(e.CellBounds,DataGridViewPaintParts.All&~DataGridViewPaintParts.ContentForeground);
                var display=selectedProduct==null?T("Producto no disponible","Product unavailable"):
                    (String.IsNullOrWhiteSpace(Convert.ToString(selectedProduct["code"]))?
                    Convert.ToString(selectedProduct["name"]):Convert.ToString(selectedProduct["code"]));
                var textBounds=Rectangle.Inflate(e.CellBounds,-5,-1);
                TextRenderer.DrawText(e.Graphics,display,e.CellStyle.Font,textBounds,e.CellStyle.ForeColor,
                    TextFormatFlags.Left|TextFormatFlags.VerticalCenter|TextFormatFlags.EndEllipsis|TextFormatFlags.NoPrefix);
                e.Handled=true;
            };
            _lines.CurrentCellDirtyStateChanged+=delegate{if(_lines.IsCurrentCellDirty)_lines.CommitEdit(DataGridViewDataErrorContexts.Commit);}; _lines.CellValueChanged+=OnLineChanged; _lines.RowsRemoved+=delegate{Recalculate();};
            root.Controls.Add(_lines,0,3); root.SetColumnSpan(_lines,4);
            var bottom=new TableLayoutPanel{Dock=DockStyle.Fill,ColumnCount=1,RowCount=3,Padding=new Padding(0,8,0,0)};
            bottom.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,100));
            bottom.RowStyles.Add(new RowStyle(SizeType.Absolute,48));
            bottom.RowStyles.Add(new RowStyle(SizeType.Absolute,42));
            bottom.RowStyles.Add(new RowStyle(SizeType.Percent,100));
            var totalsPanel=new Panel{Dock=DockStyle.Fill,Padding=new Padding(8,3,10,3),BackColor=Color.FromArgb(240,244,248),MinimumSize=new Size(0,48)};
            _totals.Dock=DockStyle.Fill; _totals.AutoSize=false; _totals.TextAlign=ContentAlignment.MiddleRight; _totals.Font=new Font(FontManager.SansFamily,9F,FontStyle.Bold); _totals.AutoEllipsis=true;
            totalsPanel.Controls.Add(_totals); bottom.Controls.Add(totalsPanel,0,0);
            var details=new TableLayoutPanel{Dock=DockStyle.Fill,ColumnCount=4,RowCount=1,Padding=new Padding(0),Margin=new Padding(0)};
            for(int i=0;i<4;i++)details.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,25));
            details.RowStyles.Add(new RowStyle(SizeType.Percent,100));
            _termsButton=CreateExtraButton(T("Condiciones de pago","Payment terms"),_terms);
            _paymentButton=CreateExtraButton(T("Forma de pago","Payment method"),_payment);
            _operationButton=CreateExtraButton(T("Tipo de operación","Operation type"),_operation);
            _contractButton=CreateExtraButton(T("Contrato","Contract"),_contract);
            details.Controls.Add(_termsButton,0,0);
            details.Controls.Add(_paymentButton,1,0);
            details.Controls.Add(_operationButton,2,0);
            details.Controls.Add(_contractButton,3,0);
            bottom.Controls.Add(details,0,1);
            var notesPanel=new Panel{Dock=DockStyle.Fill,Padding=new Padding(0,1,0,1),MinimumSize=new Size(0,76)};
            var notesLabel=new Label{Text=T("Observaciones / Comentario","Notes / Comments"),Dock=DockStyle.Top,Height=23,ForeColor=Color.FromArgb(100,115,130),Font=new Font(FontManager.SansFamily,9F,FontStyle.Bold)};
            _notes.Multiline=true; _notes.ScrollBars=ScrollBars.Vertical; _notes.Dock=DockStyle.Fill; _notes.Font=new Font(FontManager.SansFamily,9F); _notes.AcceptsReturn=true; _notes.MinimumSize=new Size(0,54);
            notesPanel.Controls.Add(_notes); notesPanel.Controls.Add(notesLabel);
            bottom.Controls.Add(notesPanel,0,2);
            root.Controls.Add(bottom,0,4); root.SetColumnSpan(bottom,4);
            var footer=new TableLayoutPanel{Dock=DockStyle.Bottom,Height=84,Padding=new Padding(8,2,8,3),ColumnCount=1,RowCount=2,BackColor=Color.FromArgb(239,243,248)};
            footer.RowStyles.Add(new RowStyle(SizeType.Absolute,38));footer.RowStyles.Add(new RowStyle(SizeType.Percent,100));
            var editActions=new FlowLayoutPanel{Dock=DockStyle.Fill,FlowDirection=FlowDirection.LeftToRight,WrapContents=false,AutoScroll=true,Padding=new Padding(0,1,0,1),Margin=new Padding(0)};
            var addLine=new MaterialButton{Text=T("Añadir concepto","Add item"),Glyph=MaterialIcons.Add,Variant=MaterialButtonVariant.Tonal,Width=132,Height=30,ButtonHeight=30,CornerRadius=8,Margin=new Padding(3,2,3,2)};
            addLine.Click+=delegate{int index=_lines.Rows.Add();if(index>=0&&_lines.Columns.Contains("description"))_lines.CurrentCell=_lines.Rows[index].Cells["description"];};
            var removeLine=new MaterialButton{Text=T("Quitar seleccionado","Remove selected"),Glyph=MaterialIcons.Close,Variant=MaterialButtonVariant.Text,Width=140,Height=30,ButtonHeight=30,CornerRadius=8,Margin=new Padding(3,2,3,2)};
            removeLine.Click+=delegate{if(_lines.CurrentRow!=null&&!_lines.CurrentRow.IsNewRow)_lines.Rows.Remove(_lines.CurrentRow);};
            editActions.Controls.Add(addLine);editActions.Controls.Add(removeLine);
            var saveActions=new FlowLayoutPanel{Dock=DockStyle.Fill,FlowDirection=FlowDirection.RightToLeft,WrapContents=false,Padding=new Padding(0),Margin=new Padding(0)};
            var save=new MaterialButton{Text=T("Guardar","Save"),Glyph=MaterialIcons.Check,Variant=MaterialButtonVariant.Filled,Width=106,Height=30,ButtonHeight=30,CornerRadius=8,DialogResult=DialogResult.None,Margin=new Padding(2,1,2,1)};
            save.Click+=delegate{try{SaveDocument(); DialogResult=DialogResult.OK; Close();}catch(Exception ex){MessageBox.Show(this,ex.Message,T("No se pudo guardar","Could not save"),MessageBoxButtons.OK,MessageBoxIcon.Warning);}};
            var cancel=new MaterialButton{Text=T("Cancelar","Cancel"),Glyph=MaterialIcons.Close,Variant=MaterialButtonVariant.Text,Width=92,Height=30,ButtonHeight=30,CornerRadius=8,Margin=new Padding(2,1,2,1)};
            cancel.Click+=delegate{Close();};
            saveActions.Controls.Add(save);saveActions.Controls.Add(cancel);
            footer.Controls.Add(editActions,0,0);footer.Controls.Add(saveActions,0,1);
            Controls.Add(footer); Controls.Add(root); footer.BringToFront();
            _client.DataSource=_db.Query("SELECT id,name FROM clients ORDER BY name"); _client.DisplayMember="name"; _client.ValueMember="id";
        }

        private void OnLineChanged(object sender,DataGridViewCellEventArgs e)
        {
            if(e.RowIndex>=0 && e.ColumnIndex>=0 && _lines.Columns[e.ColumnIndex].Name=="product")
            {
                var productId=Convert.ToString(_lines.Rows[e.RowIndex].Cells["product"].Value);
                var product=_db.Query("SELECT * FROM products WHERE id=@id",Database.P("@id",productId));
                if(product.Rows.Count>0)
                {
                    var p=product.Rows[0];var row=_lines.Rows[e.RowIndex];
                    row.Cells["description"].Value=p["name"];
                    if(String.IsNullOrWhiteSpace(Convert.ToString(row.Cells["quantity"].Value)))row.Cells["quantity"].Value="1";
                    row.Cells["unitPrice"].Value=p["unitPrice"];
                    var storedSurcharge=Convert.ToString(p["surchargePercent"]);row.Cells["surcharge"].Value=storedSurcharge=="-1"||storedSurcharge=="0"?"":storedSurcharge;
                    row.Cells["code"].Value=p["code"];row.Cells["unit"].Value=p["unit"];
                }
            }
            Recalculate();
        }

        private MaterialButton CreateExtraButton(string label,TextBox value)
        {
            var button=new MaterialButton
            {
                Text=label,
                Variant=MaterialButtonVariant.Tonal,
                Dock=DockStyle.Fill,
                Height=30,
                ButtonHeight=28,
                CornerRadius=9,
                Font=new Font(FontManager.SansFamily,8.25F,FontStyle.Bold),
                Margin=new Padding(2,1,2,1),
            };
            button.Click+=delegate
            {
                using(var dialog=new Form())
                {
                    dialog.Text=label;
                    dialog.StartPosition=FormStartPosition.CenterParent;
                    dialog.FormBorderStyle=FormBorderStyle.FixedDialog;
                    dialog.MinimizeBox=false;
                    dialog.MaximizeBox=false;
                    dialog.ShowInTaskbar=false;
                    dialog.ClientSize=new Size(420,170);
                    dialog.MinimumSize=new Size(436,209);
                    dialog.Font=Font;
                    var editor=new TextBox
                    {
                        Multiline=true,
                        AcceptsReturn=true,
                        ScrollBars=ScrollBars.Vertical,
                        Dock=DockStyle.Fill,
                        Font=new Font(FontManager.SansFamily,10F),
                        Text=value.Text,
                        Margin=new Padding(10)
                    };
                    var actions=new FlowLayoutPanel
                    {
                        Dock=DockStyle.Bottom,
                        Height=46,
                        FlowDirection=FlowDirection.RightToLeft,
                        WrapContents=false,
                        Padding=new Padding(8,4,8,4)
                    };
                    var save=new MaterialButton
                    {
                        Text=T("Guardar","Save"),
                        Glyph=MaterialIcons.Check,
                        Variant=MaterialButtonVariant.Filled,
                        Width=104,
                        Height=32,
                        ButtonHeight=32,
                        CornerRadius=8,
                        DialogResult=DialogResult.OK,
                        Margin=new Padding(3)
                    };
                    var cancel=new MaterialButton
                    {
                        Text=T("Cancelar","Cancel"),
                        Glyph=MaterialIcons.Close,
                        Variant=MaterialButtonVariant.Text,
                        Width=100,
                        Height=32,
                        ButtonHeight=32,
                        CornerRadius=8,
                        DialogResult=DialogResult.Cancel,
                        Margin=new Padding(3)
                    };
                    actions.Controls.Add(save);
                    actions.Controls.Add(cancel);
                    dialog.Controls.Add(editor);
                    dialog.Controls.Add(actions);
                    dialog.AcceptButton=save;
                    dialog.CancelButton=cancel;
                    if(dialog.ShowDialog(this)==DialogResult.OK)
                    {
                        value.Text=editor.Text.Trim();
                        RefreshExtraButtons();
                    }
                }
            };
            return button;
        }

        private void RefreshExtraButtons()
        {
            SetExtraButtonText(_termsButton,T("Condiciones de pago","Payment terms"),_terms.Text);
            SetExtraButtonText(_paymentButton,T("Forma de pago","Payment method"),_payment.Text);
            SetExtraButtonText(_operationButton,T("Tipo de operación","Operation type"),_operation.Text);
            SetExtraButtonText(_contractButton,T("Contrato","Contract"),_contract.Text);
        }

        private static void SetExtraButtonText(MaterialButton button,string label,string value)
        {
            if(button==null)return;
            button.Text=String.IsNullOrWhiteSpace(value)?label:label+"  ✓";
        }

        private static void AddField(TableLayoutPanel root,string label,Control field,int col,int row)
        {
            root.Controls.Add(new Label{Text=label,TextAlign=ContentAlignment.MiddleLeft,Dock=DockStyle.Fill},col,row);
            field.Dock=DockStyle.Fill; root.Controls.Add(field,col+1,row);
        }

        private void AddDateField(TableLayoutPanel root,string label,TextBox field,int col,int row)
        {
            root.Controls.Add(new Label{Text=label,TextAlign=ContentAlignment.MiddleLeft,Dock=DockStyle.Fill},col,row);
            var host=new Panel{Dock=DockStyle.Fill,Margin=new Padding(0)};
            field.Dock=DockStyle.Fill;
            // El glifo Unicode anterior no existe en IBM Plex Sans y se mostraba como una cuadrícula vacía.
            // Dibujamos el calendario con GDI+ para que sea visible en Windows 7 y en equipos sin fuentes de iconos.
            var calendar=new Button
            {
                Text=String.Empty,
                AccessibleName=T("Elegir fecha","Choose date"),
                AccessibleDescription=T("Abrir el calendario para seleccionar una fecha","Open the calendar to choose a date"),
                FlatStyle=FlatStyle.Flat,
                BackColor=Color.FromArgb(232,240,247),
                ForeColor=Color.FromArgb(38,55,72),
                Width=38,Height=30,
                Dock=DockStyle.Right,
                Margin=new Padding(2),
                Cursor=Cursors.Hand,
                TabStop=true,
                UseVisualStyleBackColor=false
            };
            calendar.FlatAppearance.BorderSize=0;
            calendar.FlatAppearance.MouseOverBackColor=Color.FromArgb(215,229,240);
            calendar.FlatAppearance.MouseDownBackColor=Color.FromArgb(198,218,234);
            calendar.Paint+=delegate(object sender,PaintEventArgs e)
            {
                var g=e.Graphics;
                g.SmoothingMode=System.Drawing.Drawing2D.SmoothingMode.AntiAlias;
                var bounds=new Rectangle((calendar.ClientSize.Width-17)/2,(calendar.ClientSize.Height-17)/2,17,17);
                using(var outline=new Pen(Color.FromArgb(38,91,130),1.6F))
                using(var header=new SolidBrush(Color.FromArgb(38,91,130)))
                using(var mark=new Pen(Color.FromArgb(38,91,130),1.5F))
                using(var day=new SolidBrush(Color.FromArgb(38,91,130)))
                {
                    g.DrawRectangle(outline,bounds);
                    g.FillRectangle(header,bounds.Left+1,bounds.Top+1,bounds.Width-2,4);
                    g.DrawLine(mark,bounds.Left+4,bounds.Top-2,bounds.Left+4,bounds.Top+3);
                    g.DrawLine(mark,bounds.Right-4,bounds.Top-2,bounds.Right-4,bounds.Top+3);
                    g.FillEllipse(day,bounds.Left+4,bounds.Top+8,2,2);
                    g.FillEllipse(day,bounds.Left+8,bounds.Top+8,2,2);
                    g.FillEllipse(day,bounds.Left+12,bounds.Top+8,2,2);
                    g.FillEllipse(day,bounds.Left+4,bounds.Top+12,2,2);
                    g.FillEllipse(day,bounds.Left+8,bounds.Top+12,2,2);
                }
            };
            calendar.Click+=delegate
            {
                if(field.ReadOnly)return;
                DateTime initial;
                var iso=ParseDateToIso(field.Text);
                if(!DateTime.TryParseExact(iso??String.Empty,"yyyy-MM-dd",CultureInfo.InvariantCulture,DateTimeStyles.None,out initial))
                    initial=DateTime.Today;
                using(var dialog=new Form())
                {
                    dialog.Text=T("Elegir fecha","Choose date");dialog.StartPosition=FormStartPosition.CenterParent;
                    dialog.FormBorderStyle=FormBorderStyle.FixedDialog;dialog.MinimizeBox=false;dialog.MaximizeBox=false;
                    dialog.ShowInTaskbar=false;dialog.ClientSize=new Size(310,118);dialog.Font=Font;
                    var picker=new DateTimePicker{Dock=DockStyle.Top,Format=DateTimePickerFormat.Custom,
                        CustomFormat=DatePickerFormat(),Value=initial,Margin=new Padding(10)};
                    var actions=new FlowLayoutPanel{Dock=DockStyle.Bottom,Height=46,FlowDirection=FlowDirection.RightToLeft,Padding=new Padding(8,4,8,4)};
                    var accept=new MaterialButton{Text=T("Aceptar","OK"),Variant=MaterialButtonVariant.Filled,Width=92,Height=30,ButtonHeight=30,CornerRadius=8,DialogResult=DialogResult.OK};
                    var cancel=new MaterialButton{Text=T("Cancelar","Cancel"),Variant=MaterialButtonVariant.Text,Width=92,Height=30,ButtonHeight=30,CornerRadius=8,DialogResult=DialogResult.Cancel};
                    actions.Controls.Add(accept);actions.Controls.Add(cancel);dialog.Controls.Add(picker);dialog.Controls.Add(actions);
                    dialog.AcceptButton=accept;dialog.CancelButton=cancel;
                    if(dialog.ShowDialog(this)==DialogResult.OK)field.Text=picker.Value.ToString(GetDateFormat(),CultureInfo.InvariantCulture);
                }
            };
            host.Controls.Add(field);host.Controls.Add(calendar);root.Controls.Add(host,col+1,row);
        }

        private string GetDateFormat()
        {
            var result=_db.Query("SELECT value FROM desktop_settings WHERE key='pdf_date_format'");
            var format=result.Rows.Count==0?"dd/MM/yyyy":Convert.ToString(result.Rows[0][0]);
            return new[]{"dd/MM/yyyy","yyyy/MM/dd","MM/dd/yyyy","yyyy/dd/MM"}.Contains(format)?format:"dd/MM/yyyy";
        }

        private string DatePickerFormat()
        {
            return GetDateFormat().Replace("yyyy","yyyy").Replace("MM","MM").Replace("dd","dd");
        }

        private string FormatDateForInput(string raw)
        {
            if(String.IsNullOrWhiteSpace(raw))return String.Empty;
            DateTime parsed;
            return DateTime.TryParseExact(raw,"yyyy-MM-dd",CultureInfo.InvariantCulture,DateTimeStyles.None,out parsed)
                ? parsed.ToString(GetDateFormat(),CultureInfo.InvariantCulture) : raw;
        }

        private string ParseDateToIso(string value)
        {
            if(String.IsNullOrWhiteSpace(value))return String.Empty;
            DateTime parsed;
            if(DateTime.TryParseExact(value,"yyyy-MM-dd",CultureInfo.InvariantCulture,DateTimeStyles.None,out parsed))
                return parsed.ToString("yyyy-MM-dd",CultureInfo.InvariantCulture);
            return DateTime.TryParseExact(value,GetDateFormat(),CultureInfo.InvariantCulture,DateTimeStyles.None,out parsed)
                ? parsed.ToString("yyyy-MM-dd",CultureInfo.InvariantCulture) : null;
        }

        private void LoadData()
        {
            _date.Text=DateTime.Today.ToString(GetDateFormat(),CultureInfo.InvariantCulture);
            if(_documentId==null){if(_c3Id!=null){var batch=_db.Query("SELECT clientId,issueDate FROM c3_batches WHERE id=@id",Database.P("@id",_c3Id));if(batch.Rows.Count==0)throw new InvalidOperationException(T("El C3 ya no existe.","The C3 group no longer exists."));_client.SelectedValue=Convert.ToString(batch.Rows[0]["clientId"]);_client.Enabled=false;_date.Text=FormatDateForInput(Convert.ToString(batch.Rows[0]["issueDate"]));_date.ReadOnly=true;}_lastSuggestedNumber=NextNumber();_number.Text=_lastSuggestedNumber;return;}
            var h=_db.Query(_offer?"SELECT * FROM offers WHERE id=@id":"SELECT * FROM invoices WHERE id=@id",Database.P("@id",_documentId));
            if(h.Rows.Count==0)throw new InvalidOperationException(T("El documento no existe.","The document does not exist."));
            var r=h.Rows[0]; _number.Text=Convert.ToString(r["number"]); _date.Text=FormatDateForInput(Convert.ToString(r["issueDate"])); _due.Text=FormatDateForInput(Convert.ToString(r[_offer?"validUntil":"dueDate"])); _notes.Text=Convert.ToString(r["notes"]); _terms.Text=Convert.ToString(r["paymentTerms"]); _payment.Text=Convert.ToString(r["paymentMethod"]); _operation.Text=Convert.ToString(r["operation"]); _contract.Text=Convert.ToString(r["contract"]);
            if(r["clientId"]!=DBNull.Value)_client.SelectedValue=Convert.ToString(r["clientId"]);
            var lines=_db.Query("SELECT * FROM document_lines WHERE documentId=@id AND documentType=@type ORDER BY rowid",Database.P("@id",_documentId),Database.P("@type",_offer?"OFERTA":"FACTURA"));
            foreach(DataRow line in lines.Rows)
            {
                var productId=line["productId"]==DBNull.Value?null:Convert.ToString(line["productId"]);
                if(!String.IsNullOrWhiteSpace(productId)&&_products.Select("id='"+productId.Replace("'","''")+"'").Length==0)
                {
                    var archived=_products.NewRow();var code=Convert.ToString(line["productCode"]);var description=Convert.ToString(line["description"]);
                    archived["id"]=productId;archived["code"]=code;archived["name"]=description;archived["displayName"]=String.IsNullOrWhiteSpace(code)?description:code+" · "+description;_products.Rows.Add(archived);
                }
                _lines.Rows.Add(productId,Convert.ToString(line["description"]),Convert.ToString(line["quantity"]),Convert.ToString(line["unitPrice"]),Convert.ToString(line["surchargePercent"]),Convert.ToString(line["productCode"]),Convert.ToString(line["unit"]),Convert.ToString(line["lineTotal"]));
            }
            Recalculate();
        }

        private string NextNumber()
        {
            var iso=ParseDateToIso(_date.Text);
            var month=String.IsNullOrWhiteSpace(iso)?DateTime.Today.ToString("yyyy-MM"):iso.Substring(0,7);
            var table=_db.Query(_offer?"SELECT number FROM offers WHERE substr(issueDate,1,7)=@month":"SELECT number FROM invoices WHERE substr(issueDate,1,7)=@month",Database.P("@month",month));
            var prefix=_offer?"OF-":"FA-"; long max=0;
            foreach(DataRow row in table.Rows){var n=Convert.ToString(row["number"]); long value; var digits=new string(n.Reverse().TakeWhile(Char.IsDigit).Reverse().ToArray()); if(Int64.TryParse(digits,out value)&&value>max)max=value;}
            return prefix+(max+1).ToString("D6",CultureInfo.InvariantCulture);
        }

        private void Recalculate()
        {
            decimal subtotal=0m,surcharge=0m;
            foreach(DataGridViewRow row in _lines.Rows)
            {
                if(row.IsNewRow)continue;
                try
                {
                    var q=BillingRules.Parse(Convert.ToString(row.Cells["quantity"].Value),T("Cantidad","Quantity"));
                    var p=BillingRules.Parse(Convert.ToString(row.Cells["unitPrice"].Value),T("Precio","Price"));
                    var raw=Convert.ToString(row.Cells["surcharge"].Value);
                    var percent=String.IsNullOrWhiteSpace(raw)?0m:BillingRules.Parse(raw,T("Recargo","Surcharge"));
                    var amount=BillingRules.Calculate(q,p,percent,_roundPrices);
                    subtotal+=amount.Subtotal;surcharge+=amount.Surcharge;
                    row.Cells["lineTotal"].Value=BillingRules.Money(amount.Total);
                }
                catch { row.Cells["lineTotal"].Value=""; }
            }
            _totals.Text=T("Subtotal: ","Subtotal: ")+subtotal.ToString("0.00")+Environment.NewLine+T("Recargo: ","Surcharge: ")+surcharge.ToString("0.00")+Environment.NewLine+T("Total: ","Total: ")+(subtotal+surcharge).ToString("0.00");
        }

        private void SaveDocument()
        {
            if(String.IsNullOrWhiteSpace(_number.Text))throw new InvalidOperationException(T("El número es obligatorio.","The number is required."));
            var issueDateIso=ParseDateToIso(_date.Text);
            SavedIssueDate=issueDateIso;
            DateTime parsed;if(!DateTime.TryParseExact(issueDateIso??String.Empty,"yyyy-MM-dd",CultureInfo.InvariantCulture,DateTimeStyles.None,out parsed))throw new InvalidOperationException(T("La fecha no es válida según el formato configurado.","The date is invalid for the configured format."));
            var clientId=_client.SelectedValue==null?null:Convert.ToString(_client.SelectedValue);
            if(String.IsNullOrWhiteSpace(clientId))throw new InvalidOperationException(T("Selecciona un cliente.","Select a customer."));
            var lines=_lines.Rows.Cast<DataGridViewRow>().Where(r=>!r.IsNewRow).ToList(); if(lines.Count==0)throw new InvalidOperationException(T("Agrega al menos un concepto.","Add at least one item."));
            _db.Transaction((connection,transaction)=>{
                var id=_documentId??Guid.NewGuid().ToString(); var type=_offer?"OFERTA":"FACTURA";
                var subtotal=0m;var surTotal=0m;
                var normalized=new System.Collections.Generic.List<object[]>();
                foreach(var row in lines)
                {
                    var description=Convert.ToString(row.Cells["description"].Value); if(String.IsNullOrWhiteSpace(description))throw new InvalidOperationException(T("Cada línea necesita una descripción.","Each line requires a description."));
                    var q=BillingRules.Parse(Convert.ToString(row.Cells["quantity"].Value),T("Cantidad","Quantity"));var p=BillingRules.Parse(Convert.ToString(row.Cells["unitPrice"].Value),T("Precio","Price"));var s=String.IsNullOrWhiteSpace(Convert.ToString(row.Cells["surcharge"].Value))?0m:BillingRules.Parse(Convert.ToString(row.Cells["surcharge"].Value),T("Recargo","Surcharge"));
                    var amount=BillingRules.Calculate(q,p,s,_roundPrices);subtotal+=amount.Subtotal;surTotal+=amount.Surcharge;
                    var selected=Convert.ToString(row.Cells["product"].Value);
                    var productId=String.IsNullOrWhiteSpace(selected)?null:selected;
                    normalized.Add(new object[]{Guid.NewGuid().ToString(),id,type,productId,description.Trim(),BillingRules.Store(q),BillingRules.Store(p),BillingRules.Store(amount.Subtotal),Convert.ToString(row.Cells["code"].Value)??"",Convert.ToString(row.Cells["unit"].Value)??"",BillingRules.Store(s),BillingRules.Store(amount.Surcharge)});
                }
                using(var unique=new SQLiteCommand("SELECT (SELECT COUNT(*) FROM invoices WHERE number=@number AND id<>@id)+(SELECT COUNT(*) FROM offers WHERE number=@number AND id<>@id)",connection,transaction))
                {
                    unique.Parameters.AddWithValue("@number",_number.Text.Trim());unique.Parameters.AddWithValue("@id",id);
                    if(Convert.ToInt32(unique.ExecuteScalar())>0)throw new InvalidOperationException(T("Ese número ya está utilizado por otro documento.","That number is already used by another document."));
                }
                using(var cmd=new SQLiteCommand(connection))
                {
                    cmd.Transaction=transaction;
                    if(_offer)cmd.CommandText="INSERT OR REPLACE INTO offers(id,number,clientId,issueDate,validUntil,status,total,convertedInvoiceId,notes,paymentTerms,subtotal,surchargeTotal,paymentMethod,operation,contract,totalInWords,c3Id) VALUES(@id,@number,@client,@date,@due,'EMITIDA',@total,NULL,@notes,@terms,@subtotal,@surcharge,@payment,@operation,@contract,'',@c3)";
                    else cmd.CommandText="INSERT OR REPLACE INTO invoices(id,number,clientId,issueDate,status,subtotal,total,notes,dueDate,paymentTerms,surchargeTotal,paymentMethod,operation,contract,totalInWords,c3Reference,c3Id) VALUES(@id,@number,@client,@date,'EMITIDA',@subtotal,@total,@notes,@due,@terms,@surcharge,@payment,@operation,@contract,'','',@c3)";
                    cmd.Parameters.AddWithValue("@id",id);cmd.Parameters.AddWithValue("@number",_number.Text.Trim());cmd.Parameters.AddWithValue("@client",clientId);cmd.Parameters.AddWithValue("@date",issueDateIso);cmd.Parameters.AddWithValue("@due",ParseDateToIso(_due.Text));cmd.Parameters.AddWithValue("@notes",_notes.Text);cmd.Parameters.AddWithValue("@terms",_terms.Text);cmd.Parameters.AddWithValue("@payment",_payment.Text);cmd.Parameters.AddWithValue("@operation",_operation.Text);cmd.Parameters.AddWithValue("@contract",_contract.Text);cmd.Parameters.AddWithValue("@subtotal",BillingRules.Store(subtotal));cmd.Parameters.AddWithValue("@surcharge",BillingRules.Store(surTotal));cmd.Parameters.AddWithValue("@total",BillingRules.Store(subtotal+surTotal));cmd.Parameters.AddWithValue("@c3",_c3Id==null?(object)DBNull.Value:_c3Id);cmd.ExecuteNonQuery();
                    cmd.Parameters.Clear();cmd.CommandText="DELETE FROM document_lines WHERE documentId=@id AND documentType=@type";cmd.Parameters.AddWithValue("@id",id);cmd.Parameters.AddWithValue("@type",type);cmd.ExecuteNonQuery();
                    foreach(var line in normalized){cmd.Parameters.Clear();cmd.CommandText="INSERT INTO document_lines(id,documentId,documentType,productId,description,quantity,unitPrice,lineTotal,productCode,unit,surchargePercent,surchargeAmount,warehouse) VALUES(@id,@doc,@type,@product,@description,@quantity,@price,@total,@code,@unit,@percent,@surcharge,'')";cmd.Parameters.AddWithValue("@id",line[0]);cmd.Parameters.AddWithValue("@doc",line[1]);cmd.Parameters.AddWithValue("@type",line[2]);cmd.Parameters.AddWithValue("@product",line[3]??(object)DBNull.Value);cmd.Parameters.AddWithValue("@description",line[4]);cmd.Parameters.AddWithValue("@quantity",line[5]);cmd.Parameters.AddWithValue("@price",line[6]);cmd.Parameters.AddWithValue("@total",line[7]);cmd.Parameters.AddWithValue("@code",line[8]);cmd.Parameters.AddWithValue("@unit",line[9]);cmd.Parameters.AddWithValue("@percent",line[10]);cmd.Parameters.AddWithValue("@surcharge",line[11]);cmd.ExecuteNonQuery();}
                }
                return id;
            });
        }
    }
}
