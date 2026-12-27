using System;
using System.Collections.Generic;
using System.Data;
using System.Data.SQLite;
using System.Diagnostics;
using System.Drawing;
using System.Globalization;
using System.IO;
using System.Linq;
using System.Windows.Forms;
using Material3.WinForms.Controls;
using Material3.WinForms.Drawing;
using Material3.WinForms.Theming;
using Material3.WinForms.Typography;
using FacturasRapidas.Windows.Data;

namespace FacturasRapidas.Windows
{
    public sealed class MainForm : Form
    {
        private static readonly Dictionary<string,string> _licenseTextCache = new Dictionary<string,string>(StringComparer.OrdinalIgnoreCase);
        private readonly Database _db = new Database();
        private readonly Panel _content = new Panel();
        private readonly Label _title = new Label();
        private readonly Label _subtitle = new Label();
        private Color _ink=Color.FromArgb(31,42,54), _muted=Color.FromArgb(111,126,140), _cyan=Color.FromArgb(36,198,217), _surface=Color.White, _background=Color.FromArgb(242,246,249), _navBackground=Color.FromArgb(24,34,46);
        private bool _roundToTwoDecimals;
        private string _themeMode="adaptivo";
        private string _accentMode="cian";
        private string _language="es";
        private string T(string es,string en){return _language=="en"?en:es;}
        private string NavigationText(string key){switch(key){case "Inicio":return T("Inicio","Home");case "Facturas":return T("Facturas","Invoices");case "Ofertas":return T("Ofertas","Offers");case "Clientes":return T("Clientes","Clients");case "Productos":return T("Productos","Products");case "Empresa":return T("Empresa","Company");case "Configuración":return T("Configuración","Settings");case "Respaldos":return T("Respaldos","Backups");case "Info":return T("Info","About");default:return key;}}
        private readonly System.Collections.Generic.List<Button> _navigationButtons=new System.Collections.Generic.List<Button>();
        public MainForm()
        {
            try
            {
                var preferences=_db.Query("SELECT key,value FROM desktop_settings");
                foreach(DataRow preference in preferences.Rows)
                {
                    var key=Convert.ToString(preference["key"]);var value=Convert.ToString(preference["value"]);
                    if(key=="round_prices_to_two_decimals")_roundToTwoDecimals=String.Equals(value,"true",StringComparison.OrdinalIgnoreCase);
                    else if(key=="theme_mode"&&!String.IsNullOrWhiteSpace(value))_themeMode=value;
                    else if(key=="accent_mode"&&!String.IsNullOrWhiteSpace(value))_accentMode=value;
                    else if(key=="language"&&(value=="es"||value=="en"))_language=value;
                }
            }
            catch { }
            ApplyPalette();
            MaterialYouTheme.SetAccent(_accentMode);
            Text="Facturas Rápidas"; try { Icon = Icon.ExtractAssociatedIcon(Application.ExecutablePath); } catch { } StartPosition=FormStartPosition.CenterScreen; FormBorderStyle=FormBorderStyle.Sizable; MinimizeBox=true; MaximizeBox=true; MinimumSize=new Size(560,360); Size=new Size(1100,720); AutoScaleMode=AutoScaleMode.Dpi; AutoScroll=false;
            Font=new Font(FontManager.SansFamily,9F); BackColor=Color.FromArgb(242,246,249);
            var nav=new Panel{Dock=DockStyle.Left,Width=172,MinimumSize=new Size(76,0),BackColor=Color.FromArgb(24,34,46),Padding=new Padding(6,10,6,6)};
            var brand=new Label{Dock=DockStyle.Top,Height=78,Text="FACTURAS\r\nRÁPIDAS",Font=TypeScale.TitleLarge,ForeColor=Color.White,Padding=new Padding(10,5,0,0)};
            var navScroll=new MaterialScrollPanel{Dock=DockStyle.Fill,BackColor=nav.BackColor};
            var menu=new FlowLayoutPanel{Dock=DockStyle.Top,AutoSize=true,AutoSizeMode=AutoSizeMode.GrowAndShrink,FlowDirection=FlowDirection.TopDown,WrapContents=false,AutoScroll=false,BackColor=nav.BackColor,Padding=new Padding(0,8,0,0)};
            var navigationToolTip=new ToolTip();
            foreach(var item in new[]{"Inicio","Facturas","Ofertas","C3","Clientes","Productos","Empresa","Configuración","Respaldos","Info"})
            {
                var b=new MaterialButton{Text=NavigationText(item),Glyph=NavigationGlyph(item),Tag=item,AccessibleName=NavigationText(item),Width=150,Height=40,ButtonHeight=36,CornerRadius=18,Variant=MaterialButtonVariant.Text,TextAlign=ContentAlignment.MiddleLeft,Padding=new Padding(10,0,0,0),Margin=new Padding(0,2,0,2),Cursor=Cursors.Hand};
                navigationToolTip.SetToolTip(b,NavigationText(item));
                b.Click+=delegate{Navigate(Convert.ToString(b.Tag));};_navigationButtons.Add(b);menu.Controls.Add(b);
            }
            navScroll.ContentPanel.Controls.Add(menu);nav.Controls.Add(navScroll);nav.Controls.Add(brand);
            var main=new Panel{Dock=DockStyle.Fill,Padding=new Padding(14,14,14,14),BackColor=BackColor};
            var header=new Panel{Dock=DockStyle.Top,Height=76};
            _title.AutoSize=true;_title.Font=TypeScale.HeadlineMedium;_title.ForeColor=_ink;_title.Location=new Point(0,0);
            _subtitle.AutoSize=true;_subtitle.Font=TypeScale.BodySmall;_subtitle.ForeColor=_muted;_subtitle.Location=new Point(2,42);
            header.Controls.Add(_title);header.Controls.Add(_subtitle);_content.Dock=DockStyle.Fill;_content.BackColor=Color.Transparent;_content.Padding=new Padding(0,10,0,0);
            main.Controls.Add(_content);main.Controls.Add(header);Controls.Add(main);Controls.Add(nav);
            Action applyResponsiveLayout=delegate
            {
                int width=ClientSize.Width;
                bool collapsed=width<760;
                nav.Width=DesktopLayoutMetrics.NavigationWidth(width);
                main.Padding=new Padding(DesktopLayoutMetrics.ContentPadding(width));
                brand.Text=collapsed?"FR":"FACTURAS\r\nRÁPIDAS";
                brand.TextAlign=collapsed?ContentAlignment.MiddleCenter:ContentAlignment.MiddleLeft;
                brand.Padding=collapsed?new Padding(0):new Padding(10,5,0,0);
                float brandSize=collapsed?16F:(width<1000?12F:16F);
                if(Math.Abs(brand.Font.Size-brandSize)>0.01F)brand.Font=new Font(FontManager.SansFamily,brandSize,FontStyle.Bold);
                float titleSize=width<760?17F:22F;
                if(Math.Abs(_title.Font.Size-titleSize)>0.01F)_title.Font=new Font(FontManager.SansFamily,titleSize,FontStyle.Bold);
                foreach(Control control in menu.Controls)
                {
                    var button=control as MaterialButton;
                    if(button==null)continue;
                    string item=Convert.ToString(button.Tag);
                    button.Width=Math.Max(54,navScroll.ClientSize.Width-12);
                    button.Text=collapsed?String.Empty:NavigationText(item);
                    button.TextAlign=collapsed?ContentAlignment.MiddleCenter:ContentAlignment.MiddleLeft;
                    button.Padding=collapsed?new Padding(0):new Padding(10,0,0,0);
                    button.ButtonHeight=36;button.Height=40;button.CornerRadius=18;
                    navigationToolTip.SetToolTip(button,NavigationText(item));
                }
            };
            Resize+=delegate{applyResponsiveLayout();};
            Shown+=delegate{
                menu.PerformLayout();
                applyResponsiveLayout();
                navScroll.RefreshContentLayout();
            };
            Navigate("Inicio");
        }
        internal bool NavigationItemsLaidOut { get { return _navigationButtons.Count==10 && _navigationButtons.All(b=>b.Visible && b.Parent!=null && b.Width>0 && b.Height>0); } }

        private void Navigate(string page)
        {
            _title.Text=NavigationText(page);_subtitle.Text=page=="Inicio"?T("Resumen de actividad y documentos","Activity and documents overview"):T("Administración local · Sin conexión","Local management · Offline");foreach(Control old in _content.Controls.Cast<Control>().ToArray()){_content.Controls.Remove(old);old.Dispose();}
            foreach(var item in _navigationButtons){item.Text=NavigationText(Convert.ToString(item.Tag));var active=String.Equals(Convert.ToString(item.Tag),page,StringComparison.OrdinalIgnoreCase);var material=item as MaterialButton;if(material!=null){material.Variant=active?MaterialButtonVariant.Filled:MaterialButtonVariant.Text;material.CornerRadius=22;material.ButtonHeight=40;material.Height=42;material.OutlineColor=Color.Transparent;}}
            if(page=="Inicio")Dashboard();else if(page=="Clientes")ShowClients();else if(page=="Productos")ShowProducts();else if(page=="Empresa")ShowCompany();else if(page=="Respaldos")ShowBackups();else if(page=="Configuración")ShowSettings();else if(page=="Info")ShowAbout();else if(page=="C3")ShowC3();else ShowDocuments(page=="Ofertas");
        }
        private void Dashboard()
        {
            var counts=_db.Query("SELECT (SELECT COUNT(*) FROM invoices) invoices,(SELECT COUNT(*) FROM offers) offers,(SELECT COUNT(*) FROM clients) clients,(SELECT COUNT(*) FROM products) products,(SELECT COUNT(*) FROM c3_batches) c3");
            var r=counts.Rows[0];var cards=new FlowLayoutPanel{Dock=DockStyle.Top,Height=DesktopLayoutMetrics.DashboardPanelHeight(760,5),WrapContents=true,AutoScroll=false,Margin=new Padding(0)};
            foreach(var pair in new[]{new[]{T("Facturas","Invoices"),r["invoices"].ToString()},new[]{T("Ofertas","Offers"),r["offers"].ToString()},new[]{"C3",r["c3"].ToString()},new[]{T("Clientes","Customers"),r["clients"].ToString()},new[]{T("Productos","Products"),r["products"].ToString()}})
            {var card=new MaterialCard(12){Width=160,Height=72,Variant=MaterialCardVariant.Elevated,Margin=new Padding(0,0,10,10),Padding=new Padding(11,7,11,7)};card.Controls.Add(new Label{Dock=DockStyle.Fill,Text=pair[1],Font=new Font(FontManager.SansFamily,22F,FontStyle.Bold),ForeColor=_ink});card.Controls.Add(new Label{Dock=DockStyle.Top,Height=19,Text=pair[0],ForeColor=_muted,Font=new Font(FontManager.SansFamily,8.5F,FontStyle.Regular)});cards.Controls.Add(card);}
            Action resizeCards=delegate{int cardWidth=DesktopLayoutMetrics.DashboardCardWidth(cards.ClientSize.Width);foreach(Control card in cards.Controls)card.Width=cardWidth;cards.Height=DesktopLayoutMetrics.DashboardPanelHeight(cards.ClientSize.Width,cards.Controls.Count);};
            cards.Resize+=delegate{resizeCards();};
            resizeCards();
            var recent=Grid();var recentData=_db.Query("SELECT number,issueDate,total FROM invoices ORDER BY rowid DESC LIMIT 12");foreach(DataRow row in recentData.Rows)row["issueDate"]=FormatUiDate(Convert.ToString(row["issueDate"]));recent.DataSource=recentData;if(recent.Columns.Count>=3){recent.Columns[0].HeaderText=T("Número","Number");recent.Columns[1].HeaderText=T("Fecha","Date");recent.Columns[2].HeaderText=T("Total","Total");}
            var actions=new FlowLayoutPanel{Dock=DockStyle.Top,Height=72,WrapContents=true,AutoScroll=false,BackColor=Color.Transparent,Padding=new Padding(0,3,0,3)};
            actions.Controls.Add(Button(T("Importar C3 XLSX","Import C3 XLSX"),true,ImportC3Xlsx));
            _content.Controls.Add(recent);_content.Controls.Add(new Label{Dock=DockStyle.Top,Height=32,Text=T("Facturas recientes","Recent invoices"),Font=TypeScale.TitleMedium,ForeColor=_ink});_content.Controls.Add(actions);_content.Controls.Add(cards);
        }

        private void ImportC3Xlsx()
        {
            using(var picker=new OpenFileDialog{Title=T("Importar comprobantes C3","Import C3 batches"),Filter="Libro Excel C3 (*.xlsx)|*.xlsx",CheckFileExists=true,Multiselect=false})
            {
                if(picker.ShowDialog(this)!=DialogResult.OK)return;
                List<ImportedC3Invoice> imported;
                try { imported=C3XlsxImporter.Read(picker.FileName); }
                catch(Exception ex) { MessageBox.Show(ex.Message,T("No se pudo leer el C3","Could not read the C3 file"),MessageBoxButtons.OK,MessageBoxIcon.Error);return; }
                int created=0,skipped=0,unmatched=0;
                var importedBatches=new Dictionary<string,string>(StringComparer.OrdinalIgnoreCase);
                foreach(var item in imported)
                {
                    try
                    {
                        string reference=("C3 "+item.C3Number+" · "+item.Warehouse+" · "+item.ProductCode).Trim();
                        if(Convert.ToInt32(_db.Query("SELECT COUNT(*) FROM invoices WHERE c3Reference=@reference",Database.P("@reference",reference)).Rows[0][0])>0){skipped++;continue;}
                        var client=_db.Query("SELECT id FROM clients WHERE (@name<>'' AND lower(trim(name))=lower(trim(@name))) OR (@account<>'' AND trim(taxCode)=trim(@account)) ORDER BY CASE WHEN @name<>'' AND lower(trim(name))=lower(trim(@name)) THEN 0 ELSE 1 END LIMIT 1",Database.P("@name",item.ClientName),Database.P("@account",item.AccountCode));
                        if(client.Rows.Count==0||String.IsNullOrWhiteSpace(item.C3Number)){unmatched++;continue;}
                        string clientId=Convert.ToString(client.Rows[0]["id"]);
                        string batchKey=item.C3Number.Trim()+"|"+clientId+"|"+item.IssueDate;
                        string c3Id;
                        if(!importedBatches.TryGetValue(batchKey,out c3Id))
                        {
                            var existingBatch=_db.Query("SELECT id FROM c3_batches WHERE name=@name AND clientId=@client AND issueDate=@date ORDER BY rowid LIMIT 1",Database.P("@name",item.C3Number.Trim()),Database.P("@client",clientId),Database.P("@date",item.IssueDate));
                            if(existingBatch.Rows.Count>0)c3Id=Convert.ToString(existingBatch.Rows[0]["id"]);
                            else
                            {
                                long maxC3=0;
                                foreach(DataRow row in _db.Query("SELECT number FROM c3_batches").Rows)
                                {
                                    var digits=new string(Convert.ToString(row[0]).Reverse().TakeWhile(Char.IsDigit).Reverse().ToArray());
                                    long parsed;if(Int64.TryParse(digits,out parsed)&&parsed>maxC3)maxC3=parsed;
                                }
                                c3Id=Guid.NewGuid().ToString();
                                _db.Execute("INSERT INTO c3_batches(id,number,clientId,issueDate,name) VALUES(@id,@number,@client,@date,@name)",
                                    Database.P("@id",c3Id),Database.P("@number","C3-"+(maxC3+1).ToString("D6",CultureInfo.InvariantCulture)),
                                    Database.P("@client",clientId),Database.P("@date",item.IssueDate),Database.P("@name",item.C3Number.Trim()));
                            }
                            importedBatches[batchKey]=c3Id;
                        }
                        var product=_db.Query("SELECT id,code,unit FROM products WHERE (@code<>'' AND lower(trim(code))=lower(trim(@code))) OR lower(trim(name))=lower(trim(@product)) ORDER BY CASE WHEN @code<>'' AND lower(trim(code))=lower(trim(@code)) THEN 0 ELSE 1 END LIMIT 1",Database.P("@code",item.ProductCode),Database.P("@product",item.ProductName));
                        decimal quantity=BillingRules.Parse(item.Quantity,"Cantidad");
                        decimal price=BillingRules.Parse(item.UnitPrice,"Precio unitario");
                        decimal percent=BillingRules.Parse(item.SurchargePercent,"Recargo");
                        var amounts=BillingRules.Calculate(quantity,price,percent,_roundToTwoDecimals);
                        decimal storedPrice=_roundToTwoDecimals?Decimal.Round(price,2,MidpointRounding.AwayFromZero):price;
                        string notes=String.Join(Environment.NewLine,new[]{item.Comment,String.IsNullOrWhiteSpace(item.AccountCode)?"":"Cuenta C3: "+item.AccountCode}.Where(x=>!String.IsNullOrWhiteSpace(x)));
                        string invoiceId=Guid.NewGuid().ToString();
                        string invoiceNumber=NextNumber(false,item.IssueDate);
                        string productId=product.Rows.Count==0?null:Convert.ToString(product.Rows[0]["id"]);
                        string productCode=String.IsNullOrWhiteSpace(item.ProductCode)&&product.Rows.Count>0?Convert.ToString(product.Rows[0]["code"]):item.ProductCode;
                        string unit=String.IsNullOrWhiteSpace(item.Unit)&&product.Rows.Count>0?Convert.ToString(product.Rows[0]["unit"]):item.Unit;
                        _db.Transaction((connection,transaction)=>
                        {
                            using(var command=new SQLiteCommand("INSERT INTO invoices(id,number,clientId,issueDate,status,subtotal,total,notes,dueDate,paymentTerms,surchargeTotal,paymentMethod,operation,contract,totalInWords,c3Reference,c3Id) VALUES(@id,@number,@client,@date,'EMITIDA',@subtotal,@total,@notes,'','','','','','','',@reference,@c3)",connection,transaction))
                            {
                                command.Parameters.AddWithValue("@id",invoiceId);command.Parameters.AddWithValue("@number",invoiceNumber);command.Parameters.AddWithValue("@client",clientId);command.Parameters.AddWithValue("@date",item.IssueDate);command.Parameters.AddWithValue("@subtotal",BillingRules.Store(amounts.Subtotal));command.Parameters.AddWithValue("@total",BillingRules.Store(amounts.Total));command.Parameters.AddWithValue("@notes",notes);command.Parameters.AddWithValue("@reference",reference);command.Parameters.AddWithValue("@c3",c3Id);command.ExecuteNonQuery();
                            }
                            using(var command=new SQLiteCommand("INSERT INTO document_lines(id,documentId,documentType,productId,description,quantity,unitPrice,lineTotal,productCode,unit,surchargePercent,surchargeAmount,warehouse) VALUES(@id,@doc,'FACTURA',@product,@description,@quantity,@price,@total,@code,@unit,@percent,@surcharge,@warehouse)",connection,transaction))
                            {
                                command.Parameters.AddWithValue("@id",Guid.NewGuid().ToString());command.Parameters.AddWithValue("@doc",invoiceId);command.Parameters.AddWithValue("@product",productId??(object)DBNull.Value);command.Parameters.AddWithValue("@description",item.ProductName);command.Parameters.AddWithValue("@quantity",BillingRules.Store(quantity));command.Parameters.AddWithValue("@price",BillingRules.Store(storedPrice));command.Parameters.AddWithValue("@total",BillingRules.Store(amounts.Subtotal));command.Parameters.AddWithValue("@code",productCode??"");command.Parameters.AddWithValue("@unit",unit??"");command.Parameters.AddWithValue("@percent",BillingRules.Store(percent));command.Parameters.AddWithValue("@surcharge",BillingRules.Store(amounts.Surcharge));command.Parameters.AddWithValue("@warehouse",item.Warehouse??"");command.ExecuteNonQuery();
                            }
                            return 0;
                        });
                        created++;
                    }
                    catch { skipped++; }
                }
                MessageBox.Show(T("Importación C3 terminada. Facturas creadas: ","C3 import completed. Invoices created: ")+created+T(". Ya existentes o con datos no válidos: ",". Already existing or invalid records: ")+skipped+T(". Sin cliente coincidente: ",". No matching customer: ")+unmatched+".",T("Importación C3","C3 import"),MessageBoxButtons.OK,MessageBoxIcon.Information);
                Navigate("Inicio");
            }
        }

        private DataGridView Grid()
        {
            var g=new MaterialDataGridView{Dock=DockStyle.Fill,ReadOnly=true,AllowUserToAddRows=false,AllowUserToDeleteRows=false,AutoSizeColumnsMode=DataGridViewAutoSizeColumnsMode.Fill,AllowUserToResizeColumns=true,SelectionMode=DataGridViewSelectionMode.FullRowSelect,MultiSelect=false,BackgroundColor=_surface,BorderStyle=BorderStyle.None,RowHeadersVisible=false,EnableHeadersVisualStyles=false,ColumnHeadersHeight=40,RowTemplate={Height=34}};
            g.DataBindingComplete+=delegate{bool compact=g.ClientSize.Width<680;foreach(DataGridViewColumn column in g.Columns){var key=(column.Name+" "+column.HeaderText).ToLowerInvariant();if(key.Contains("precio")||key.Contains("unitprice")||key.Contains("total")||key.Contains("importe")){column.FillWeight=compact?62:55;column.MinimumWidth=compact?64:76;}else if((key.Contains("fecha")||key.Contains("date"))){column.FillWeight=compact?70:65;column.MinimumWidth=compact?74:88;}else if(key.Contains("código")||key.Contains("codigo")||key.Contains("taxcode")||key.Contains("um")||key.Contains("recargo")){column.FillWeight=compact?58:50;column.MinimumWidth=compact?54:58;}else if(key.Contains("descripción")||key.Contains("descripcion")||key.Contains("dirección")||key.Contains("direccion")||key.Contains("cliente")||key.Contains("nombre")){column.FillWeight=compact?125:150;column.MinimumWidth=compact?88:110;}else{column.FillWeight=compact?78:85;column.MinimumWidth=compact?60:72;}}};
            g.AlternatingRowsDefaultCellStyle.BackColor=Color.FromArgb(247,250,252);g.GridColor=Color.FromArgb(232,238,243);g.ColumnHeadersDefaultCellStyle.BackColor=Color.FromArgb(232,240,245);g.ColumnHeadersDefaultCellStyle.ForeColor=_ink;g.ColumnHeadersDefaultCellStyle.Font=new Font(FontManager.SansFamily,9F,FontStyle.Bold);g.DefaultCellStyle.SelectionBackColor=Color.FromArgb(211,243,247);g.DefaultCellStyle.SelectionForeColor=_ink;return g;
        }
        private static string NavigationGlyph(string item)
        {
            switch(item)
            {
                case "Inicio":return MaterialIcons.Layers;
                case "Facturas":return MaterialIcons.DeployedCode;
                case "Ofertas":return MaterialIcons.FolderOpen;
                case "C3":return MaterialIcons.Layers;
                case "Clientes":return MaterialIcons.TravelExplore;
                case "Productos":return MaterialIcons.Folder;
                case "Empresa":return MaterialIcons.Info;
                case "Configuración":return MaterialIcons.Settings;
                case "Respaldos":return MaterialIcons.Cloud;
                case "Info":return MaterialIcons.Info;
                default:return MaterialIcons.Layers;
            }
        }
        private static string ActionGlyph(string text)
        {
            string value=(text??"").ToLowerInvariant();
            if(value.Contains("nuevo")||value.Contains("añadir")||value.Contains("crear")||value.Contains("new")||value.Contains("add")||value.Contains("create"))return MaterialIcons.Add;
            if(value.Contains("editar")||value.Contains("edit"))return String.Empty;
            if(value.Contains("eliminar")||value.Contains("remove")||value.Contains("delete")||value.Contains("quitar")||value.Contains("cancelar")||value.Contains("cancel")||value.Contains("cerrar")||value.Contains("close"))return MaterialIcons.Close;
            if(value.Contains("actualizar")||value.Contains("refresh"))return MaterialIcons.Refresh;
            if(value.Contains("guardar")||value.Contains("save"))return MaterialIcons.Check;
            if(value.Contains("importar")||value.Contains("import")||value.Contains("descargar")||value.Contains("download"))return MaterialIcons.Download;
            if(value.Contains("exportar")||value.Contains("export"))return MaterialIcons.OpenInNew;
            if(value.Contains("pdf"))return MaterialIcons.DeployedCode;
            if(value.Contains("buscar")||value.Contains("search"))return MaterialIcons.Search;
            if(value.Contains("restaurar")||value.Contains("restore"))return MaterialIcons.Restore;
            if(value.Contains("respaldo")||value.Contains("copia")||value.Contains("backup"))return MaterialIcons.Cloud;
            if(value.Contains("examinar")||value.Contains("browse"))return MaterialIcons.FolderOpen;
            return MaterialIcons.Info;
        }
        private Button Button(string text,bool primary,Action action)
        {
            int buttonWidth=Math.Max(116,Math.Min(176,TextRenderer.MeasureText(text,TypeScale.LabelLarge).Width+48));
            var b=new MaterialButton{Text=text,Glyph=ActionGlyph(text),Width=buttonWidth,Height=34,ButtonHeight=34,CornerRadius=8,Variant=primary?MaterialButtonVariant.Filled:MaterialButtonVariant.Tonal,Cursor=Cursors.Hand,Margin=new Padding(0,3,8,3)};
            b.Click+=delegate{action();};return b;
        }
        private void Toolbar(DataGridView grid,params Button[] buttons){var bar=new FlowLayoutPanel{Dock=DockStyle.Top,Height=76,WrapContents=true,AutoScroll=false,BackColor=Color.Transparent,Padding=new Padding(0,2,0,2)};foreach(var b in buttons)bar.Controls.Add(b);_content.Controls.Add(grid);_content.Controls.Add(bar);}
        private string Selected(DataGridView g){return g.CurrentRow==null||!g.Columns.Contains("id")?null:Convert.ToString(g.CurrentRow.Cells["id"].Value);}
        private void ShowClients()
        {
            var g=Grid();Action reload=delegate{g.DataSource=_db.Query("SELECT id,name,taxCode,address FROM clients ORDER BY name");g.Columns["id"].Visible=false;string[] h={T("Cliente","Customer"),T("NIT / Código","Tax ID / Code"),T("Dirección","Address")};for(int i=0;i<h.Length;i++)g.Columns[i+1].HeaderText=h[i];};
            Toolbar(g,Button(T("Nuevo","New"),true,delegate{EditClient(null);reload();}),Button(T("Editar","Edit"),false,delegate{var id=Selected(g);if(id!=null){EditClient(id);reload();}}),Button(T("Eliminar","Delete"),false,delegate{var id=Selected(g);if(id!=null&&MessageBox.Show(T("¿Eliminar el cliente seleccionado?","Delete the selected customer?"),T("Confirmar","Confirm"),MessageBoxButtons.YesNo)==DialogResult.Yes){_db.Execute("DELETE FROM clients WHERE id=@id",Database.P("@id",id));reload();}}),Button(T("Actualizar","Refresh"),false,reload));reload();
        }
        private void EditClient(string id)
        {
            var fields=new[]{T("Nombre","Name"),T("NIT / Código","Tax ID / Code"),T("Dirección","Address"),T("Teléfono","Phone"),T("Correo","Email"),T("Número inscripción RCC","RCC registration number"),T("Cuenta bancaria","Bank account"),T("Forma de pago","Payment method"),T("Operación","Operation"),T("Contrato","Contract"),T("Categoría","Category")};var keys=new[]{"name","taxCode","address","phone","email","registrationNumber","bankAccount","paymentMethod","operation","contract","category"};
            var old=id==null?null:_db.Query("SELECT * FROM clients WHERE id=@id",Database.P("@id",id)).Rows[0];var vals=keys.Select(k=>old==null?(k=="paymentMethod"?"TRANSFERENCIA":k=="operation"?"MAYORISTA":""):Convert.ToString(old[k])).ToArray();
            using(var d=new TextRecordDialog(T("Datos del cliente","Customer details"),fields,vals,"dd/MM/yyyy",_language)){if(d.ShowDialog(this)!=DialogResult.OK)return;var v=d.Values;if(String.IsNullOrWhiteSpace(v[0]))throw new InvalidOperationException(T("El nombre es obligatorio.","Name is required."));
                if(id==null){id=Guid.NewGuid().ToString();_db.Execute("INSERT INTO clients(id,name,taxCode,address,phone,email,registrationNumber,bankAccount,paymentMethod,operation,contract,category) VALUES(@id,@v0,@v1,@v2,@v3,@v4,@v5,@v6,@v7,@v8,@v9,@v10)",Database.P("@id",id),Database.P("@v0",v[0]),Database.P("@v1",v[1]),Database.P("@v2",v[2]),Database.P("@v3",v[3]),Database.P("@v4",v[4]),Database.P("@v5",v[5]),Database.P("@v6",v[6]),Database.P("@v7",v[7]),Database.P("@v8",v[8]),Database.P("@v9",v[9]),Database.P("@v10",v[10]));}
                else _db.Execute("UPDATE clients SET name=@v0,taxCode=@v1,address=@v2,phone=@v3,email=@v4,registrationNumber=@v5,bankAccount=@v6,paymentMethod=@v7,operation=@v8,contract=@v9,category=@v10 WHERE id=@id",Database.P("@id",id),Database.P("@v0",v[0]),Database.P("@v1",v[1]),Database.P("@v2",v[2]),Database.P("@v3",v[3]),Database.P("@v4",v[4]),Database.P("@v5",v[5]),Database.P("@v6",v[6]),Database.P("@v7",v[7]),Database.P("@v8",v[8]),Database.P("@v9",v[9]),Database.P("@v10",v[10]));}
        }
        private void ShowProducts()
        {
            var g=Grid();Action reload=delegate{g.DataSource=_db.Query("SELECT id,code,name,unit,unitPrice,CASE WHEN surchargePercent IN ('-1','0') THEN '' ELSE surchargePercent END AS surchargePercent FROM products ORDER BY name");g.Columns["id"].Visible=false;string[] h={T("Código","Code"),T("Descripción","Description"),T("UM","Unit"),T("Precio","Price"),T("Recargo %","Surcharge %")};for(int i=0;i<h.Length;i++)g.Columns[i+1].HeaderText=h[i];};
            Toolbar(g,Button(T("＋ Nuevo","＋ New"),true,delegate{EditProduct(null);reload();}),Button(T("Editar","Edit"),false,delegate{var id=Selected(g);if(id!=null){EditProduct(id);reload();}}),Button(T("Eliminar","Delete"),false,delegate{var id=Selected(g);if(id!=null&&MessageBox.Show(T("¿Eliminar el producto?","Delete this product?"),T("Confirmar","Confirm"),MessageBoxButtons.YesNo)==DialogResult.Yes){_db.Execute("DELETE FROM products WHERE id=@id",Database.P("@id",id));reload();}}),Button(T("Actualizar","Refresh"),false,reload));reload();
        }
        private void EditProduct(string id)
        {
            var labels=new[]{T("Código","Code"),T("Descripción","Description"),T("Unidad de medida","Unit of measure"),T("Precio","Price"),T("Recargo predeterminado (%)","Default surcharge (%)")};var old=id==null?null:_db.Query("SELECT * FROM products WHERE id=@id",Database.P("@id",id)).Rows[0];var storedSurcharge=old==null?"":Convert.ToString(old["surchargePercent"]);var vals=old==null?new[]{"","","","0",""}:new[]{Convert.ToString(old["code"]),Convert.ToString(old["name"]),Convert.ToString(old["unit"]),Convert.ToString(old["unitPrice"]),storedSurcharge=="-1"||storedSurcharge=="0"?"":storedSurcharge};
            using(var d=new TextRecordDialog(T("Datos del producto","Product details"),labels,vals,"dd/MM/yyyy",_language)){if(d.ShowDialog(this)!=DialogResult.OK)return;var v=d.Values;var price=BillingRules.Parse(v[3],T("Precio","Price"));if(price<0||String.IsNullOrWhiteSpace(v[1]))throw new InvalidOperationException(T("Descripción y precio válido son obligatorios.","Description and a valid price are required."));var surcharge=String.IsNullOrWhiteSpace(v[4])?"0":BillingRules.Store(BillingRules.Parse(v[4],T("Recargo","Surcharge")));if(id==null){id=Guid.NewGuid().ToString();_db.Execute("INSERT INTO products(id,code,name,unit,unitPrice,surchargePercent) VALUES(@id,@c,@n,@u,@p,@s)",Database.P("@id",id),Database.P("@c",v[0]),Database.P("@n",v[1]),Database.P("@u",v[2]),Database.P("@p",BillingRules.Store(price)),Database.P("@s",surcharge));}else _db.Execute("UPDATE products SET code=@c,name=@n,unit=@u,unitPrice=@p,surchargePercent=@s WHERE id=@id",Database.P("@id",id),Database.P("@c",v[0]),Database.P("@n",v[1]),Database.P("@u",v[2]),Database.P("@p",BillingRules.Store(price)),Database.P("@s",surcharge));}
        }
        private void ShowDocuments(bool offer)
        {
            var table=offer?"offers":"invoices";
            var latest=_db.Query("SELECT MAX(substr(issueDate,1,7)) FROM "+table);
            var initialMonth=latest.Rows.Count>0?Convert.ToString(latest.Rows[0][0]):String.Empty;
            DateTime selectedMonth;
            if(!DateTime.TryParseExact((initialMonth??"")+"-01","yyyy-MM-dd",CultureInfo.InvariantCulture,DateTimeStyles.None,out selectedMonth))
                selectedMonth=new DateTime(DateTime.Today.Year,DateTime.Today.Month,1);
            var g=Grid();
            Action reload=null;
            Button monthButton=null;
            monthButton=Button(T("Cambiar mes","Change month"),false,delegate{
                var chosen=PickMonth(selectedMonth);
                if(chosen.HasValue){selectedMonth=new DateTime(chosen.Value.Year,chosen.Value.Month,1);monthButtonText(monthButton,selectedMonth,_language);if(reload!=null)reload();}
            });
            monthButton.Width=220;
            monthButtonText(monthButton,selectedMonth,_language);
            reload=delegate{
                var data=_db.Query("SELECT d.id,d.number,d.issueDate,c.name AS client,d.total FROM "+table+" d LEFT JOIN clients c ON c.id=d.clientId WHERE substr(d.issueDate,1,7)=@month ORDER BY d.rowid DESC",
                    Database.P("@month",selectedMonth.ToString("yyyy-MM",CultureInfo.InvariantCulture)));
                foreach(DataRow row in data.Rows)row["issueDate"]=FormatUiDate(Convert.ToString(row["issueDate"]));
                g.DataSource=data;g.Columns["id"].Visible=false;string[] h={T("Número","Number"),T("Fecha","Date"),T("Cliente","Customer"),"Total"};for(int i=0;i<h.Length;i++)g.Columns[i+1].HeaderText=h[i];
            };
            Toolbar(g,monthButton,Button(T("＋ Nuevo","＋ New"),true,delegate{
                using(var e=new DocumentEditor(_db,offer,null,null,_roundToTwoDecimals,_language))
                    if(e.ShowDialog(this)==DialogResult.OK){selectedMonth=SetSelectedMonth(e.SavedIssueDate,selectedMonth,monthButton);reload();}
            }),Button(T("Editar","Edit"),false,delegate{
                var id=Selected(g);if(id!=null)using(var e=new DocumentEditor(_db,offer,id,null,_roundToTwoDecimals,_language))
                    if(e.ShowDialog(this)==DialogResult.OK){selectedMonth=SetSelectedMonth(e.SavedIssueDate,selectedMonth,monthButton);reload();}
            }),Button(T("Duplicar","Duplicate"),false,delegate{var id=Selected(g);if(id!=null){DuplicateDocument(id,offer);reload();}}),Button(T("Eliminar","Delete"),false,delegate{var id=Selected(g);if(id!=null){DeleteDocument(id,offer);reload();}}),Button(T("PDF","PDF"),false,delegate{var id=Selected(g);if(id!=null)ExportPdf(id,offer);}),offer?Button(T("Convertir","Convert"),true,delegate{var id=Selected(g);if(id!=null){ConvertOffer(id);reload();}}):Button(T("Actualizar","Refresh"),false,reload));
            reload();
        }
        private static void monthButtonText(Control button,DateTime month,string language)
        {
            var culture=language=="en"?new CultureInfo("en-US"):new CultureInfo("es");
            button.Text=(language=="en"?"Change month: ":"Cambiar mes: ")+month.ToString("MMMM yyyy",culture);
        }
        private DateTime SetSelectedMonth(string isoDate,DateTime selectedMonth,Control button)
        {
            DateTime parsed;
            if(DateTime.TryParseExact(isoDate,"yyyy-MM-dd",CultureInfo.InvariantCulture,DateTimeStyles.None,out parsed))
            {
                selectedMonth=new DateTime(parsed.Year,parsed.Month,1);
                monthButtonText(button,selectedMonth,_language);
            }
            return selectedMonth;
        }
        private DateTime? PickMonth(DateTime initial)
        {
            using(var dialog=new Form())
            {
                dialog.Text=T("Cambiar mes","Change month");dialog.StartPosition=FormStartPosition.CenterParent;
                dialog.FormBorderStyle=FormBorderStyle.FixedDialog;dialog.MinimizeBox=false;dialog.MaximizeBox=false;
                dialog.ShowInTaskbar=false;dialog.ClientSize=new Size(320,118);dialog.Font=Font;
                var picker=new DateTimePicker{Dock=DockStyle.Top,Format=DateTimePickerFormat.Custom,CustomFormat="MMMM yyyy",
                    ShowUpDown=true,Value=initial,Margin=new Padding(10)};
                var actions=new FlowLayoutPanel{Dock=DockStyle.Bottom,Height=46,FlowDirection=FlowDirection.RightToLeft,Padding=new Padding(8,4,8,4)};
                var accept=new MaterialButton{Text=T("Aceptar","OK"),Variant=MaterialButtonVariant.Filled,Width=92,Height=30,ButtonHeight=30,CornerRadius=8,DialogResult=DialogResult.OK};
                var cancel=new MaterialButton{Text=T("Cancelar","Cancel"),Variant=MaterialButtonVariant.Text,Width=92,Height=30,ButtonHeight=30,CornerRadius=8,DialogResult=DialogResult.Cancel};
                actions.Controls.Add(accept);actions.Controls.Add(cancel);dialog.Controls.Add(picker);dialog.Controls.Add(actions);
                dialog.AcceptButton=accept;dialog.CancelButton=cancel;
                return dialog.ShowDialog(this)==DialogResult.OK?(DateTime?)picker.Value:null;
            }
        }
        private string FormatUiDate(string raw)
        {
            DateTime parsed;
            if(DateTime.TryParseExact(raw,"yyyy-MM-dd",CultureInfo.InvariantCulture,DateTimeStyles.None,out parsed))
                return parsed.ToString(GetSetting("pdf_date_format","dd/MM/yyyy"),CultureInfo.InvariantCulture);
            return raw;
        }
        private void DeleteDocument(string id,bool offer)
        {
            var table=offer?"offers":"invoices";var type=offer?"OFERTA":"FACTURA";var s=_db.Query(offer?"SELECT convertedInvoiceId FROM offers WHERE id=@id":"SELECT NULL AS convertedInvoiceId FROM invoices WHERE id=@id",Database.P("@id",id));if(s.Rows.Count==0)return;
            if(offer&&s.Rows[0]["convertedInvoiceId"]!=DBNull.Value){MessageBox.Show(T("No se puede eliminar una oferta que ya fue convertida.","An offer that has already been converted cannot be deleted."));return;}if(MessageBox.Show(T("¿Eliminar este documento y sus líneas?","Delete this document and its line items?"),T("Confirmar","Confirm"),MessageBoxButtons.YesNo)!=DialogResult.Yes)return;
            _db.Transaction((c,t)=>{using(var q=new SQLiteCommand("DELETE FROM document_lines WHERE documentId=@id AND documentType=@type",c,t)){q.Parameters.AddWithValue("@id",id);q.Parameters.AddWithValue("@type",type);q.ExecuteNonQuery();}using(var q=new SQLiteCommand("DELETE FROM "+table+" WHERE id=@id",c,t)){q.Parameters.AddWithValue("@id",id);q.ExecuteNonQuery();}return 0;});
        }
        private string NextNumber(bool offer,string issueDate)
        {
            if(String.IsNullOrWhiteSpace(issueDate)||issueDate.Length<7)throw new InvalidOperationException(T("La fecha del documento no es válida.","The document date is invalid."));
            var month=issueDate.Substring(0,7);
            var t=_db.Query(offer?"SELECT number FROM offers WHERE substr(issueDate,1,7)=@month":"SELECT number FROM invoices WHERE substr(issueDate,1,7)=@month",Database.P("@month",month));
            long max=0;foreach(DataRow r in t.Rows){var digits=new string(Convert.ToString(r[0]).Reverse().TakeWhile(Char.IsDigit).Reverse().ToArray());long n;if(Int64.TryParse(digits,out n)&&n>max)max=n;}
            return (offer?"OF-":"FA-")+(max+1).ToString("D6",CultureInfo.InvariantCulture);
        }
        private void DuplicateDocument(string id,bool offer)
        {
            var table=offer?"offers":"invoices";var type=offer?"OFERTA":"FACTURA";var old=_db.Query("SELECT * FROM "+table+" WHERE id=@id",Database.P("@id",id));if(old.Rows.Count==0)return;var r=old.Rows[0];var newId=Guid.NewGuid().ToString();var number=NextNumber(offer,Convert.ToString(r["issueDate"]));
            _db.Transaction((c,t)=>{string sql=offer?
"INSERT INTO offers(id,number,clientId,issueDate,validUntil,status,total,convertedInvoiceId,notes,paymentTerms,subtotal,surchargeTotal,paymentMethod,operation,contract,totalInWords,c3Id) VALUES(@id,@number,@client,@date,@valid,'EMITIDA',@total,NULL,@notes,@terms,@subtotal,@sur,@payment,@operation,@contract,@words,@c3)":
"INSERT INTO invoices(id,number,clientId,issueDate,status,subtotal,total,notes,dueDate,paymentTerms,surchargeTotal,paymentMethod,operation,contract,totalInWords,c3Reference,c3Id) VALUES(@id,@number,@client,@date,'EMITIDA',@subtotal,@total,@notes,@due,@terms,@sur,@payment,@operation,@contract,@words,@reference,@c3)";
                using(var q=new SQLiteCommand(sql,c,t)){q.Parameters.AddWithValue("@id",newId);q.Parameters.AddWithValue("@number",number);q.Parameters.AddWithValue("@client",r["clientId"]);q.Parameters.AddWithValue("@date",r["issueDate"]);q.Parameters.AddWithValue("@total",r["total"]);q.Parameters.AddWithValue("@notes",r["notes"]);q.Parameters.AddWithValue("@terms",r["paymentTerms"]);q.Parameters.AddWithValue("@subtotal",r["subtotal"]);q.Parameters.AddWithValue("@sur",r["surchargeTotal"]);q.Parameters.AddWithValue("@payment",r["paymentMethod"]);q.Parameters.AddWithValue("@operation",r["operation"]);q.Parameters.AddWithValue("@contract",r["contract"]);q.Parameters.AddWithValue("@words",r["totalInWords"]);q.Parameters.AddWithValue("@c3",r["c3Id"]);if(offer)q.Parameters.AddWithValue("@valid",r["validUntil"]);else{q.Parameters.AddWithValue("@due",r["dueDate"]);q.Parameters.AddWithValue("@reference",r["c3Reference"]);}q.ExecuteNonQuery();}
                using(var q=new SQLiteCommand("INSERT INTO document_lines(id,documentId,documentType,productId,description,quantity,unitPrice,lineTotal,productCode,unit,surchargePercent,surchargeAmount,warehouse) SELECT lower(hex(randomblob(16))),@new,@type,productId,description,quantity,unitPrice,lineTotal,productCode,unit,surchargePercent,surchargeAmount,warehouse FROM document_lines WHERE documentId=@old AND documentType=@type",c,t)){q.Parameters.AddWithValue("@new",newId);q.Parameters.AddWithValue("@old",id);q.Parameters.AddWithValue("@type",type);q.ExecuteNonQuery();}return 0;});
        }
        private void ConvertOffer(string id)
        {
            var o=_db.Query("SELECT * FROM offers WHERE id=@id",Database.P("@id",id));if(o.Rows.Count==0)return;var r=o.Rows[0];if(r["convertedInvoiceId"]!=DBNull.Value){MessageBox.Show(T("Esta oferta ya fue convertida.","This offer has already been converted."));return;}
            var invoiceId=Guid.NewGuid().ToString();var suggested=NextNumber(false,DateTime.Today.ToString("yyyy-MM-dd"));string number,invoiceDate;
            var dateFormat=GetSetting("pdf_date_format","dd/MM/yyyy");
            using(var dialog=new TextRecordDialog(T("Convertir oferta en factura","Convert offer to invoice"),new[]{T("Fecha de factura","Invoice date"),T("Número de factura","Invoice number")},new[]{DateTime.Today.ToString(dateFormat,CultureInfo.InvariantCulture),suggested},dateFormat,_language))
            {
                if(dialog.ShowDialog(this)!=DialogResult.OK)return;
                invoiceDate=ParseConfiguredDate(dialog.Values[0]);
                if(String.IsNullOrWhiteSpace(invoiceDate)){MessageBox.Show(T("La fecha no es válida según el formato configurado.","The date is invalid for the configured format."));return;}
                number=dialog.Values[1].Trim();
                if(number==suggested)number=NextNumber(false,invoiceDate);
                if(String.IsNullOrWhiteSpace(number)||Convert.ToInt32(_db.Query("SELECT COUNT(*) FROM invoices WHERE number=@n",Database.P("@n",number)).Rows[0][0])>0){MessageBox.Show(T("El número de factura está vacío o ya existe.","The invoice number is empty or already exists."));return;}
            }
            _db.Transaction((c,t)=>{using(var q=new SQLiteCommand("INSERT INTO invoices(id,number,clientId,issueDate,status,subtotal,total,notes,dueDate,paymentTerms,surchargeTotal,paymentMethod,operation,contract,totalInWords,c3Reference,c3Id) SELECT @id,@number,clientId,@date,'EMITIDA',subtotal,total,notes,'',paymentTerms,surchargeTotal,paymentMethod,operation,contract,totalInWords,'',c3Id FROM offers WHERE id=@offer",c,t)){q.Parameters.AddWithValue("@id",invoiceId);q.Parameters.AddWithValue("@number",number);q.Parameters.AddWithValue("@date",invoiceDate);q.Parameters.AddWithValue("@offer",id);q.ExecuteNonQuery();}using(var q=new SQLiteCommand("INSERT INTO document_lines(id,documentId,documentType,productId,description,quantity,unitPrice,lineTotal,productCode,unit,surchargePercent,surchargeAmount,warehouse) SELECT lower(hex(randomblob(16))),@new,'FACTURA',productId,description,quantity,unitPrice,lineTotal,productCode,unit,surchargePercent,surchargeAmount,warehouse FROM document_lines WHERE documentId=@old AND documentType='OFERTA'",c,t)){q.Parameters.AddWithValue("@new",invoiceId);q.Parameters.AddWithValue("@old",id);q.ExecuteNonQuery();}using(var q=new SQLiteCommand("UPDATE offers SET status='CONVERTIDA',convertedInvoiceId=@invoice WHERE id=@id",c,t)){q.Parameters.AddWithValue("@invoice",invoiceId);q.Parameters.AddWithValue("@id",id);q.ExecuteNonQuery();}return 0;});MessageBox.Show(T("Oferta convertida en factura ","Offer converted to invoice ")+number+".");
        }
        private void ExportPdf(string id,bool offer)
        {
            var num=_db.Query(offer?"SELECT number FROM offers WHERE id=@id":"SELECT number FROM invoices WHERE id=@id",Database.P("@id",id));if(num.Rows.Count==0)return;
            using(var s=new SaveFileDialog{Filter=T("Documento PDF (*.pdf)|*.pdf","PDF document (*.pdf)|*.pdf"),FileName=(offer?"Oferta-":"Factura-")+Convert.ToString(num.Rows[0][0])+".pdf"})if(s.ShowDialog(this)==DialogResult.OK)try{new PdfService(_db).ExportDocument(id,offer,s.FileName);MessageBox.Show(T("PDF creado correctamente.","PDF created successfully."));Process.Start(s.FileName);}catch(Exception ex){MessageBox.Show(ex.Message,T("Error PDF","PDF error"));}
        }
        private void ShowC3()
        {
            var latest=_db.Query("SELECT MAX(substr(issueDate,1,7)) FROM c3_batches");
            var initialMonth=latest.Rows.Count>0?Convert.ToString(latest.Rows[0][0]):String.Empty;
            DateTime selectedMonth;
            if(!DateTime.TryParseExact((initialMonth??"")+"-01","yyyy-MM-dd",CultureInfo.InvariantCulture,DateTimeStyles.None,out selectedMonth))
                selectedMonth=new DateTime(DateTime.Today.Year,DateTime.Today.Month,1);
            var g=Grid();Action reload=null;
            Button monthButton=null;
            monthButton=Button(T("Cambiar mes","Change month"),false,delegate{
                var chosen=PickMonth(selectedMonth);
                if(chosen.HasValue){selectedMonth=new DateTime(chosen.Value.Year,chosen.Value.Month,1);monthButtonText(monthButton,selectedMonth,_language);if(reload!=null)reload();}
            });
            monthButton.Width=220;monthButtonText(monthButton,selectedMonth,_language);
            reload=delegate{
                var data=_db.Query("SELECT b.id,b.number,b.name,b.issueDate,c.name AS client,(SELECT COUNT(*) FROM invoices i WHERE i.c3Id=b.id) AS invoices,(SELECT COUNT(*) FROM offers o WHERE o.c3Id=b.id) AS offers FROM c3_batches b LEFT JOIN clients c ON c.id=b.clientId WHERE substr(b.issueDate,1,7)=@month ORDER BY b.rowid DESC",
                    Database.P("@month",selectedMonth.ToString("yyyy-MM",CultureInfo.InvariantCulture)));
                foreach(DataRow row in data.Rows)row["issueDate"]=FormatUiDate(Convert.ToString(row["issueDate"]));
                g.DataSource=data;g.Columns["id"].Visible=false;string[] h={T("Número","Number"),T("Nombre","Name"),T("Fecha","Date"),T("Cliente","Customer"),T("Facturas","Invoices"),T("Ofertas","Offers")};for(int i=0;i<h.Length;i++)g.Columns[i+1].HeaderText=h[i];
            };
            g.CellDoubleClick+=delegate(object sender,DataGridViewCellEventArgs e){if(e.RowIndex>=0){var id=Selected(g);if(id!=null)OpenC3Detail(id);}};
            Toolbar(g,monthButton,Button(T("Nuevo C3","New C3"),true,delegate{
                CreateC3();
                var created=_db.Query("SELECT issueDate FROM c3_batches ORDER BY rowid DESC LIMIT 1");
                if(created.Rows.Count>0)selectedMonth=SetSelectedMonth(Convert.ToString(created.Rows[0]["issueDate"]),selectedMonth,monthButton);
                reload();
            }),Button(T("Abrir grupo","Open group"),true,delegate{var id=Selected(g);if(id!=null)OpenC3Detail(id);}),Button(T("Editar C3","Edit C3"),false,delegate{
                var id=Selected(g);if(id!=null){EditC3(id);var updated=_db.Query("SELECT issueDate FROM c3_batches WHERE id=@id",Database.P("@id",id));if(updated.Rows.Count>0)selectedMonth=SetSelectedMonth(Convert.ToString(updated.Rows[0]["issueDate"]),selectedMonth,monthButton);reload();}
            }),Button(T("Añadir factura","Add invoice"),true,delegate{var id=Selected(g);if(id!=null){using(var e=new DocumentEditor(_db,false,null,id,_roundToTwoDecimals,_language))if(e.ShowDialog(this)==DialogResult.OK)reload();}}),Button(T("Añadir oferta","Add offer"),false,delegate{var id=Selected(g);if(id!=null){using(var e=new DocumentEditor(_db,true,null,id,_roundToTwoDecimals,_language))if(e.ShowDialog(this)==DialogResult.OK)reload();}}),Button(T("PDF C3","C3 PDF"),false,delegate{var id=Selected(g);if(id!=null)ExportC3(id);}),Button(T("Importar XLSX","Import XLSX"),true,ImportC3Xlsx),Button(T("Eliminar grupo","Delete group"),false,delegate{var id=Selected(g);if(id!=null){var n=Convert.ToInt32(_db.Query("SELECT (SELECT COUNT(*) FROM invoices WHERE c3Id=@id)+(SELECT COUNT(*) FROM offers WHERE c3Id=@id)",Database.P("@id",id)).Rows[0][0]);if(n>0)MessageBox.Show(T("El C3 contiene documentos. Elimina primero sus documentos.","This C3 group contains documents. Delete its documents first."));else if(MessageBox.Show(T("¿Eliminar el grupo C3?","Delete this C3 group?"),T("Confirmar","Confirm"),MessageBoxButtons.YesNo)==DialogResult.Yes){_db.Execute("DELETE FROM c3_batches WHERE id=@id",Database.P("@id",id));reload();}}}),Button(T("Actualizar","Refresh"),false,reload));
            reload();
        }
        private void OpenC3Detail(string id)
        {
            using(var dialog=new C3DetailDialog(_db,id,_roundToTwoDecimals,_language))
                dialog.ShowDialog(this);
        }

        private void EditC3(string id)
        {
            var batch=_db.Query("SELECT * FROM c3_batches WHERE id=@id",Database.P("@id",id));
            if(batch.Rows.Count==0)return;
            var clients=_db.Query("SELECT id,name FROM clients ORDER BY name");
            using(var dialog=new C3Dialog(_db,clients,batch.Rows[0],_language))
            {
                if(dialog.ShowDialog(this)!=DialogResult.OK)return;
                DateTime parsed;
                if(!DateTime.TryParseExact(dialog.IssueDate,"yyyy-MM-dd",CultureInfo.InvariantCulture,DateTimeStyles.None,out parsed))
                {MessageBox.Show(T("Fecha no válida.","Invalid date."));return;}
                _db.Transaction((connection,transaction)=>{
                    using(var command=new SQLiteCommand("UPDATE c3_batches SET clientId=@client,issueDate=@date,name=@name WHERE id=@id",connection,transaction))
                    {command.Parameters.AddWithValue("@client",dialog.ClientId);command.Parameters.AddWithValue("@date",dialog.IssueDate);command.Parameters.AddWithValue("@name",dialog.BatchName);command.Parameters.AddWithValue("@id",id);command.ExecuteNonQuery();}
                    using(var command=new SQLiteCommand("UPDATE invoices SET clientId=@client,issueDate=@date WHERE c3Id=@id",connection,transaction))
                    {command.Parameters.AddWithValue("@client",dialog.ClientId);command.Parameters.AddWithValue("@date",dialog.IssueDate);command.Parameters.AddWithValue("@id",id);command.ExecuteNonQuery();}
                    using(var command=new SQLiteCommand("UPDATE offers SET clientId=@client,issueDate=@date WHERE c3Id=@id",connection,transaction))
                    {command.Parameters.AddWithValue("@client",dialog.ClientId);command.Parameters.AddWithValue("@date",dialog.IssueDate);command.Parameters.AddWithValue("@id",id);command.ExecuteNonQuery();}
                    return 0;
                });
            }
        }

        private void CreateC3()
        {
            var clients=_db.Query("SELECT id,name FROM clients ORDER BY name");if(clients.Rows.Count==0){MessageBox.Show(T("Registra primero un cliente.","Register a customer first."));return;}using(var d=new C3Dialog(_db,clients,_language)){if(d.ShowDialog(this)!=DialogResult.OK)return;DateTime dt;if(!DateTime.TryParseExact(d.IssueDate,"yyyy-MM-dd",CultureInfo.InvariantCulture,DateTimeStyles.None,out dt)){MessageBox.Show(T("Fecha no válida.","Invalid date."));return;}var nums=_db.Query("SELECT number FROM c3_batches");long max=0;foreach(DataRow r in nums.Rows){long n;if(Int64.TryParse(Convert.ToString(r[0]).Replace("C3-",""),out n)&&n>max)max=n;}_db.Execute("INSERT INTO c3_batches(id,number,clientId,issueDate,name) VALUES(@id,@num,@client,@date,@name)",Database.P("@id",Guid.NewGuid().ToString()),Database.P("@num","C3-"+(max+1).ToString("D6")),Database.P("@client",d.ClientId),Database.P("@date",d.IssueDate),Database.P("@name",d.BatchName));}
        }
        private void ShowCompany()
        {
            var old=_db.Query("SELECT * FROM company_profile WHERE id=1");
            var keys=new[]{"legalName","address","ministry","organism","companyCode","unitName","nit","phone","email","bankPayee","bankAccount","bankBranch","preparedBy","preparedByRole","footer","logoUri","signatureUri","stampUri"};
            var labels=new[]{T("Nombre legal","Legal name"),T("Dirección","Address"),T("Ministerio","Ministry"),T("Organismo","Organization"),T("Código empresa","Company code"),T("Unidad","Unit"),"NIT",T("Teléfono","Phone"),T("Correo","Email"),T("Beneficiario bancario","Bank beneficiary"),T("Cuenta bancaria","Bank account"),T("Sucursal bancaria","Bank branch"),T("Preparado por","Prepared by"),T("Cargo","Role"),T("Pie de página","Footer"),T("Logotipo","Logo"),T("Firma","Signature"),T("Cuño","Stamp")};
            var values=old.Rows.Count==0?new string[keys.Length]:keys.Select(k=>Convert.ToString(old.Rows[0][k])).ToArray();
            for(int i=15;i<18;i++)if(values[i].StartsWith("data:image/",StringComparison.OrdinalIgnoreCase))values[i]="[Imagen incrustada]";else if(values[i].StartsWith("content://",StringComparison.OrdinalIgnoreCase))values[i]="[Imagen vinculada en Android]";
            var page=new MaterialScrollPanel{Dock=DockStyle.Fill,BackColor=_background,Padding=new Padding(4)};
            var intro=new Label{Text=T("Perfil de empresa","Company profile"),Dock=DockStyle.Top,Height=30,Font=new Font(FontManager.SansFamily,15F,FontStyle.Bold),ForeColor=_ink};
            var hint=new Label{Text=T("Datos fiscales, bancarios y elementos gráficos utilizados en facturas, ofertas y documentos PDF.","Tax, banking and graphic details used in invoices, offers and PDF documents."),Dock=DockStyle.Top,Height=38,ForeColor=_muted};
            var fields=new TableLayoutPanel{Dock=DockStyle.Top,AutoSize=true,ColumnCount=4,Padding=new Padding(14),BackColor=_surface};
            var controls=new TextBox[keys.Length];
            var fieldLabels=new Label[keys.Length];
            var fieldEditors=new Control[keys.Length];
            for(int i=0;i<keys.Length;i++)
            {
                var fieldLabel=labels[i];
                fieldLabels[i]=new Label{Text=fieldLabel,Dock=DockStyle.Fill,TextAlign=ContentAlignment.MiddleLeft,ForeColor=_muted};
                controls[i]=new TextBox{Dock=DockStyle.Fill,Text=values[i],Margin=new Padding(4,8,10,8)};
                Control editor=controls[i];
                if(i>=15)
                {
                    var holder=new Panel{Dock=DockStyle.Fill,Margin=new Padding(4,5,8,5)};
                    var browse=new MaterialButton{Text=T("Examinar…","Browse…"),Glyph=MaterialIcons.FolderOpen,Variant=MaterialButtonVariant.Text,CornerRadius=8,ButtonHeight=32,Height=32,Dock=DockStyle.Right,Width=92};
                    var preview=new MaterialButton{Text=T("Ver","View"),Variant=MaterialButtonVariant.Text,CornerRadius=8,ButtonHeight=32,Height=32,Dock=DockStyle.Left,Width=56};
                    var field=controls[i];
                    browse.Click+=delegate{using(var picker=new OpenFileDialog{Filter=T("Imágenes|*.png;*.jpg;*.jpeg;*.bmp;*.gif|Todos los archivos|*.*","Images|*.png;*.jpg;*.jpeg;*.bmp;*.gif|All files|*.*"),Title=T("Seleccionar ","Select ")+fieldLabel.ToLowerInvariant()})if(picker.ShowDialog(this)==DialogResult.OK)field.Text=picker.FileName;};
                    preview.Click+=delegate{
                        var previewValue=field.Text;
                        if((previewValue=="[Imagen incrustada]"||previewValue=="[Imagen vinculada en Android]")&&old.Rows.Count>0)
                            previewValue=Convert.ToString(old.Rows[0][keys[Array.IndexOf(controls,field)]]);
                        ShowCompanyImagePreview(previewValue,fieldLabel);
                    };
                    holder.Controls.Add(field);holder.Controls.Add(browse);holder.Controls.Add(preview);editor=holder;
                }
                fieldEditors[i]=editor;
            }
            Action layoutFields=delegate
            {
                bool compact=page.ClientSize.Width<850;
                fields.SuspendLayout();fields.Controls.Clear();fields.ColumnStyles.Clear();fields.RowStyles.Clear();
                fields.ColumnCount=compact?2:4;fields.Padding=new Padding(compact?8:14);
                if(compact){fields.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,32));fields.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,68));}
                else{fields.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,16));fields.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,34));fields.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,16));fields.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,34));}
                for(int i=0;i<keys.Length;i++)
                {
                    int row=compact?i:i/2,col=compact?0:(i%2)*2;
                    if(col==0)fields.RowStyles.Add(new RowStyle(SizeType.Absolute,compact?58:54));
                    fields.Controls.Add(fieldLabels[i],col,row);fields.Controls.Add(fieldEditors[i],col+1,row);
                }
                fields.ResumeLayout(true);
            };
            page.Resize+=delegate{layoutFields();};
            layoutFields();
            var actions=new FlowLayoutPanel{Dock=DockStyle.Top,Height=54,FlowDirection=FlowDirection.RightToLeft,Padding=new Padding(4,8,4,4)};
            var save=Button(T("Guardar cambios","Save changes"),true,delegate{
                try{
                    var v=controls.Select(x=>x.Text.Trim()).ToArray();
                    var logoUri=ResolveCompanyAsset(old,"logoUri",v[15]);var signatureUri=ResolveCompanyAsset(old,"signatureUri",v[16]);var stampUri=ResolveCompanyAsset(old,"stampUri",v[17]);
                    object logoBytes=old.Rows.Count==0?(object)DBNull.Value:old.Rows[0]["logoBytes"];
                    if(String.IsNullOrWhiteSpace(v[15]))logoBytes=DBNull.Value;else if(File.Exists(v[15]))logoBytes=File.ReadAllBytes(v[15]);
                    _db.Execute("INSERT OR REPLACE INTO company_profile(id,legalName,address,ministry,organism,companyCode,unitName,nit,phone,email,bankPayee,bankAccount,bankBranch,preparedBy,preparedByRole,footer,logoUri,logoBytes,signatureUri,stampUri) VALUES(1,@0,@1,@2,@3,@4,@5,@6,@7,@8,@9,@10,@11,@12,@13,@14,@15,@bytes,@16,@17)",
                        Database.P("@0",v[0]),Database.P("@1",v[1]),Database.P("@2",v[2]),Database.P("@3",v[3]),Database.P("@4",v[4]),Database.P("@5",v[5]),Database.P("@6",v[6]),Database.P("@7",v[7]),Database.P("@8",v[8]),Database.P("@9",v[9]),Database.P("@10",v[10]),Database.P("@11",v[11]),Database.P("@12",v[12]),Database.P("@13",v[13]),Database.P("@14",v[14]),Database.P("@15",logoUri),Database.P("@bytes",logoBytes),Database.P("@16",signatureUri),Database.P("@17",stampUri));
                    MessageBox.Show(this,T("Perfil de empresa guardado.","Company profile saved."),"Facturas Rápidas",MessageBoxButtons.OK,MessageBoxIcon.Information);
                }catch(Exception ex){MessageBox.Show(this,ex.Message,T("No se pudo guardar","Could not save"),MessageBoxButtons.OK,MessageBoxIcon.Warning);}
            });
            actions.Controls.Add(save);page.ContentPanel.Controls.Add(fields);page.ContentPanel.Controls.Add(actions);page.ContentPanel.Controls.Add(hint);page.ContentPanel.Controls.Add(intro);_content.Controls.Add(page);
        }
        private static string ResolveCompanyAsset(DataTable old,string column,string input)
        {
            if(input=="[Imagen incrustada]"||input=="[Imagen vinculada en Android]")
                return old.Rows.Count==0?"":Convert.ToString(old.Rows[0][column]);
            if(String.IsNullOrWhiteSpace(input))return "";
            if(!File.Exists(input))return input;
            var extension=Path.GetExtension(input).ToLowerInvariant();
            var mime=extension==".jpg"||extension==".jpeg"?"image/jpeg":extension==".gif"?"image/gif":extension==".bmp"?"image/bmp":"image/png";
            return "data:"+mime+";base64,"+Convert.ToBase64String(File.ReadAllBytes(input));
        }

        private void ShowCompanyImagePreview(string source,string title)
        {
            if(String.IsNullOrWhiteSpace(source))
            {
                MessageBox.Show(this,T("Todavía no hay una imagen configurada para ","No image has been configured for ")+title.ToLowerInvariant()+".",T("Vista previa","Preview"),MessageBoxButtons.OK,MessageBoxIcon.Information);
                return;
            }
            try
            {
                byte[] bytes;
                if(source.StartsWith("data:image/",StringComparison.OrdinalIgnoreCase))
                    bytes=Convert.FromBase64String(source.Substring(source.IndexOf("base64,",StringComparison.OrdinalIgnoreCase)+7));
                else if(File.Exists(source))bytes=File.ReadAllBytes(source);
                else throw new InvalidOperationException(T("No se encuentra el archivo de imagen configurado.","The configured image file could not be found."));
                using(var stream=new MemoryStream(bytes))
                using(var image=Image.FromStream(stream))
                using(var dialog=new Form())
                {
                    dialog.Text=T("Vista previa · ","Preview · ")+title;dialog.StartPosition=FormStartPosition.CenterParent;
                    dialog.FormBorderStyle=FormBorderStyle.SizableToolWindow;dialog.MinimizeBox=false;dialog.MaximizeBox=true;
                    dialog.Size=new Size(560,500);dialog.MinimumSize=new Size(360,300);dialog.BackColor=_surface;
                    var picture=new PictureBox{Dock=DockStyle.Fill,SizeMode=PictureBoxSizeMode.Zoom,BackColor=_surface,Padding=new Padding(14),Image=(Image)image.Clone()};
                    var close=Button(T("Cerrar","Close"),true,delegate{dialog.Close();});close.Dock=DockStyle.Bottom;close.Height=42;
                    dialog.Controls.Add(picture);dialog.Controls.Add(close);dialog.ShowDialog(this);
                    if(picture.Image!=null)picture.Image.Dispose();
                }
            }
            catch(Exception ex){MessageBox.Show(this,ex.Message,T("No se pudo mostrar la imagen","Could not display image"),MessageBoxButtons.OK,MessageBoxIcon.Warning);}
        }

        private string GetSetting(string key,string fallback)
        {
            var result=_db.Query("SELECT value FROM desktop_settings WHERE key=@key",Database.P("@key",key));
            return result.Rows.Count==0?fallback:Convert.ToString(result.Rows[0][0]);
        }
        private void SaveSetting(string key,string value)
        {
            _db.Execute("INSERT OR REPLACE INTO desktop_settings(key,value) VALUES(@key,@value)",Database.P("@key",key),Database.P("@value",value));
        }
        private string ParseConfiguredDate(string value)
        {
            var format=GetSetting("pdf_date_format","dd/MM/yyyy");
            DateTime parsed;
            if(DateTime.TryParseExact(value,format,CultureInfo.InvariantCulture,DateTimeStyles.None,out parsed))
                return parsed.ToString("yyyy-MM-dd",CultureInfo.InvariantCulture);
            return DateTime.TryParseExact(value,"yyyy-MM-dd",CultureInfo.InvariantCulture,DateTimeStyles.None,out parsed)
                ? parsed.ToString("yyyy-MM-dd",CultureInfo.InvariantCulture) : String.Empty;
        }
        private static Color AccentFromName(string name)
        {
            switch((name??"cian").ToLowerInvariant())
            {
                case "violeta":return Color.FromArgb(125,105,245);
                case "azul":return Color.FromArgb(66,133,244);
                case "verde":return Color.FromArgb(46,160,110);
                case "naranja":return Color.FromArgb(235,139,52);
                case "rosa":return Color.FromArgb(218,91,157);
                default:return Color.FromArgb(36,198,217);
            }
        }
        private void ApplyPalette()
        {
            var dark=_themeMode=="oscuro"||(_themeMode=="adaptivo"&&SystemColors.Window.GetBrightness()<0.48F);
            if(dark){_ink=Color.FromArgb(232,239,246);_muted=Color.FromArgb(163,178,192);_cyan=AccentFromName(_accentMode);_surface=Color.FromArgb(42,55,69);_background=Color.FromArgb(27,38,50);_navBackground=Color.FromArgb(17,27,39);}
            else{_ink=Color.FromArgb(31,42,54);_muted=Color.FromArgb(111,126,140);_cyan=AccentFromName(_accentMode);_surface=Color.White;_background=Color.FromArgb(242,246,249);_navBackground=Color.FromArgb(24,34,46);}
        }
        private void ShowSettings()
        {
            var previousMode=_themeMode;
            var previousAccent=_accentMode;
            var page=new MaterialScrollPanel{Dock=DockStyle.Fill,BackColor=_background,Padding=new Padding(4)};
            var heading=new Label{Text=T("Configuración","Settings"),Dock=DockStyle.Top,Height=32,Font=new Font("Segoe UI",15F,FontStyle.Bold),ForeColor=_ink};
            var description=new Label{Text=T("Personaliza la apariencia de escritorio y las opciones de generación de documentos.","Customize the desktop appearance and document generation options."),Dock=DockStyle.Top,Height=38,ForeColor=_muted};
            var card=new TableLayoutPanel{Dock=DockStyle.Top,AutoSize=true,ColumnCount=2,RowCount=9,Padding=new Padding(16),BackColor=_surface};
            card.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,34));card.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,66));
            AddSettingHeader(card,T("Apariencia","Appearance"),0);
            var modes=new FlowLayoutPanel{Dock=DockStyle.Fill,Height=96,WrapContents=true,AutoScroll=false};
            var themeChoices=new List<ThemeModeButton>();
            foreach(var item in new[]{new[]{"claro",T("Claro","Light")},new[]{"oscuro",T("Oscuro","Dark")},new[]{"adaptivo",T("Adaptativo","System")}})
            {
                var choice=new ThemeModeButton(item[0],item[1],_themeMode==item[0],_cyan){Width=96,Height=46,Margin=new Padding(3)};
                choice.Click+=delegate{
                    _themeMode=choice.Mode;MaterialYouTheme.SetMode(_themeMode);ApplyPalette();page.BackColor=_background;card.BackColor=_surface;
                    foreach(var option in themeChoices)option.SetSelected(option.Mode==_themeMode,_cyan);
                };
                themeChoices.Add(choice);modes.Controls.Add(choice);
            }
            AddSettingRow(card,T("Tema visual","Theme"),modes,1);
            var accents=new ComboBox{DropDownStyle=ComboBoxStyle.DropDownList,Dock=DockStyle.Fill};
            accents.Items.AddRange(new object[]{T("Cian","Cyan"),T("Violeta","Violet"),T("Azul","Blue"),T("Verde","Green"),T("Naranja","Orange"),T("Rosa","Pink")});
            var accentLabels=new[]{"cian","violeta","azul","verde","naranja","rosa"};
            accents.SelectedIndex=Array.IndexOf(accentLabels,_accentMode);
            if(accents.SelectedIndex<0)accents.SelectedIndex=0;
            accents.SelectedIndexChanged+=delegate{_accentMode=accentLabels[Math.Max(0,accents.SelectedIndex)];MaterialYouTheme.SetAccent(_accentMode);ApplyPalette();page.BackColor=_background;card.BackColor=_surface;};
            AddSettingRow(card,T("Color de acento","Accent color"),accents,2);
            AddSettingHeader(card,T("Documentos","Documents"),4);
            var language=new ComboBox{DropDownStyle=ComboBoxStyle.DropDownList,Dock=DockStyle.Fill};language.Items.AddRange(new object[]{"Español","English"});language.SelectedIndex=_language=="en"?1:0;
            AddSettingRow(card,T("Idioma","Language"),language,3);
            var round=new CheckBox{Text=T("Redondear los precios de productos a dos decimales","Round product prices to two decimal places"),Checked=_roundToTwoDecimals,AutoSize=true};
            AddSettingRow(card,T("Precisión de precios","Price precision"),round,5);
            var fontColor=new ComboBox{DropDownStyle=ComboBoxStyle.DropDownList,Dock=DockStyle.Fill};fontColor.Items.AddRange(new object[]{T("Negro","Black"),T("Azul","Blue"),T("Rojo","Red")});
            var storedFontColor=GetSetting("pdf_font_color","negro");fontColor.SelectedIndex=storedFontColor=="azul"?1:storedFontColor=="rojo"||storedFontColor=="gris"?2:0;
            if(fontColor.SelectedIndex<0)fontColor.SelectedIndex=0;
            AddSettingRow(card,T("Color de texto de facturas","Invoice text color"),fontColor,6);
            var dateFormat=new ComboBox{DropDownStyle=ComboBoxStyle.DropDownList,Dock=DockStyle.Fill};dateFormat.Items.AddRange(new object[]{"dd/MM/yyyy","yyyy/MM/dd","MM/dd/yyyy","yyyy/dd/MM"});
            var storedDateFormat=GetSetting("pdf_date_format","dd/MM/yyyy");dateFormat.SelectedItem=dateFormat.Items.Contains(storedDateFormat)?storedDateFormat:"dd/MM/yyyy";
            AddSettingRow(card,T("Formato de fecha","Date format"),dateFormat,7);
            var layout=Button(T("Ubicación y tamaño de firma y cuño","Signature and stamp position and size"),false,delegate{using(var editor=new PdfLayoutEditorForm(_db,_language))editor.ShowDialog(this);});
            AddSettingRow(card,T("Diseño de PDF","PDF layout"),layout,8);
            var helper=new Label{Text=T("El cambio de tema se previsualiza inmediatamente. Guarda para conservarlo; Cancelar restaura el tema anterior.","Theme changes are previewed immediately. Save to keep them; Cancel restores the previous theme."),Dock=DockStyle.Top,Height=48,ForeColor=_muted};
            var actions=new FlowLayoutPanel{Dock=DockStyle.Top,Height=54,FlowDirection=FlowDirection.RightToLeft,Padding=new Padding(4,8,4,4)};
            actions.Controls.Add(Button(T("Guardar configuración","Save settings"),true,delegate{
                _language=language.SelectedIndex==1?"en":"es";SaveSetting("language",_language);
                _roundToTwoDecimals=round.Checked;SaveSetting("round_prices_to_two_decimals",_roundToTwoDecimals?"true":"false");
                SaveSetting("theme_mode",_themeMode);SaveSetting("accent_mode",_accentMode);SaveSetting("pdf_font_color",new[]{"negro","azul","rojo"}[Math.Max(0,fontColor.SelectedIndex)]);SaveSetting("pdf_date_format",Convert.ToString(dateFormat.SelectedItem));
                MaterialYouTheme.SetMode(_themeMode);MaterialYouTheme.SetAccent(_accentMode);ApplyPalette();MessageBox.Show(this,T("Configuración guardada.","Settings saved."),"Facturas Rápidas",MessageBoxButtons.OK,MessageBoxIcon.Information);Navigate("Configuración");
            }));
            actions.Controls.Add(Button(T("Cancelar","Cancel"),false,delegate{_themeMode=previousMode;_accentMode=previousAccent;MaterialYouTheme.SetMode(previousMode);MaterialYouTheme.SetAccent(previousAccent);ApplyPalette();Navigate("Configuración");}));
            page.ContentPanel.Controls.Add(card);page.ContentPanel.Controls.Add(actions);page.ContentPanel.Controls.Add(helper);page.ContentPanel.Controls.Add(description);page.ContentPanel.Controls.Add(heading);_content.Controls.Add(page);
        }

        private void AddSettingHeader(TableLayoutPanel card,string text,int row)
        {
            card.RowStyles.Add(new RowStyle(SizeType.Absolute,32));
            var label=new Label{Text=text,Dock=DockStyle.Fill,TextAlign=ContentAlignment.MiddleLeft,ForeColor=_cyan,Font=new Font(FontManager.SansFamily,10F,FontStyle.Bold)};
            card.Controls.Add(label,0,row);card.SetColumnSpan(label,2);
        }
        private static void AddSettingRow(TableLayoutPanel card,string label,Control control,int row)
        {
            card.RowStyles.Add(new RowStyle(SizeType.Absolute,control is FlowLayoutPanel?94:68));
            card.Controls.Add(new Label{Text=label,Dock=DockStyle.Fill,TextAlign=ContentAlignment.MiddleLeft,ForeColor=MaterialColors.OnSurfaceVariant},0,row);
            control.Dock=DockStyle.Fill;card.Controls.Add(control,1,row);
        }
        private void ExportC3(string id)
        {
            var batch=_db.Query("SELECT number FROM c3_batches WHERE id=@id",Database.P("@id",id));if(batch.Rows.Count==0)return;
            using(var save=new SaveFileDialog{Filter=T("Documento PDF (*.pdf)|*.pdf","PDF document (*.pdf)|*.pdf"),FileName=Convert.ToString(batch.Rows[0][0])+".pdf"})
                if(save.ShowDialog(this)==DialogResult.OK)try{new PdfService(_db).ExportC3(id,save.FileName);Process.Start(save.FileName);}catch(Exception ex){MessageBox.Show(ex.Message,T("No se pudo generar el PDF del C3","Could not generate the C3 PDF"));}
        }

        private void ShowAbout()
        {
            var page=new MaterialScrollPanel{Dock=DockStyle.Fill,BackColor=_background,Padding=new Padding(4)};
            var heading=new Label{Text=T("Info","About"),Dock=DockStyle.Top,Height=38,Font=TypeScale.HeadlineSmall,ForeColor=_ink};
            var intro=new MaterialCard(12){Dock=DockStyle.Top,Height=160,Variant=MaterialCardVariant.Outlined,Padding=new Padding(20)};
            intro.Controls.Add(new Label{Dock=DockStyle.Top,Height=34,Text="Facturas Rápidas",Font=TypeScale.TitleLarge,ForeColor=_ink});
            intro.Controls.Add(new Label{Dock=DockStyle.Top,Height=72,Text=T("Aplicación local y sin conexión para gestionar facturas, ofertas, comprobantes C3, clientes y productos, además de generar documentos PDF e intercambiar copias de seguridad entre Android y Windows.","Offline desktop and mobile invoicing app to manage invoices, offers, C3 batches, customers and products, generate PDF documents and exchange backups between Android and Windows."),ForeColor=_muted});
            intro.Controls.Add(new Label{Dock=DockStyle.Top,Height=28,Text=T("Creado por: Daniel Antonio García Gutiérrez","Created by: Daniel Antonio García Gutiérrez"),Font=TypeScale.TitleSmall,ForeColor=_ink});
            var licenseTitle=new Label{Text=T("Licencias de código abierto","Open-source licenses"),Dock=DockStyle.Top,Height=38,Font=TypeScale.TitleMedium,ForeColor=_ink};
            var licenses=new TableLayoutPanel{Dock=DockStyle.Top,AutoSize=true,ColumnCount=1,Padding=new Padding(14),BackColor=_surface};
            licenses.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,100));
            AddLicense(licenses,"MIT License · Material3 WinForms/Core",T("Material3.WinForms y Material3.Core para la interfaz Windows.","Material3.WinForms and Material3.Core for the Windows interface."));
            AddLicense(licenses,"Apache License 2.0",T("Material Symbols integrados en Material3.WinForms.","Material Symbols included in Material3.WinForms."));
            AddLicense(licenses,"MIT License",T("PDFsharp para la generación de documentos PDF en Windows.","PDFsharp for generating PDF documents on Windows."));
            AddLicense(licenses,"IBM Plex · SIL Open Font License 1.1",T("IBM Plex Sans y IBM Plex Mono, incluidas en la aplicación para la interfaz y los documentos PDF.","IBM Plex Sans and IBM Plex Mono, bundled with the app for the interface and PDF documents."));
            AddLicense(licenses,T("Dominio público","Public domain"),"SQLite y System.Data.SQLite.");
            var note=new Label{Text=T("Se mantienen los avisos y condiciones de las bibliotecas de terceros. Las marcas y componentes externos pertenecen a sus respectivos titulares.","Third-party notices and license terms are retained. External trademarks and components belong to their respective owners."),Dock=DockStyle.Top,Height=44,ForeColor=_muted};
            page.ContentPanel.Controls.Add(licenses);page.ContentPanel.Controls.Add(note);page.ContentPanel.Controls.Add(licenseTitle);page.ContentPanel.Controls.Add(intro);page.ContentPanel.Controls.Add(heading);_content.Controls.Add(page);
        }
        private void AddLicense(TableLayoutPanel parent,string title,string description)
        {
            int row=parent.RowCount++;parent.RowStyles.Add(new RowStyle(SizeType.Absolute,58));
            var card=new MaterialCard(10){Dock=DockStyle.Fill,Variant=MaterialCardVariant.Filled,Padding=new Padding(8,4,8,4),Cursor=Cursors.Hand};
            var detail=new Label{Text=description,Dock=DockStyle.Fill,ForeColor=MaterialColors.OnSurfaceVariant,Cursor=Cursors.Hand};
            var heading=new Label{Text=title+"  ·  "+T("Ver licencia","View license"),Dock=DockStyle.Top,Height=22,Font=new Font(FontManager.SansFamily,9.5F,FontStyle.Bold),ForeColor=MaterialColors.OnSurface,Cursor=Cursors.Hand};
            Action open=delegate{ShowLicenseDialog(title,LicenseText(title));};
            card.Click+=delegate{open();};detail.Click+=delegate{open();};heading.Click+=delegate{open();};
            card.Controls.Add(detail);card.Controls.Add(heading);parent.Controls.Add(card,0,row);
        }

        private string LicenseText(string title)
        {
            string file=title.StartsWith("IBM Plex",StringComparison.OrdinalIgnoreCase)?"IBM-Plex-OFL.txt":
                title.StartsWith("Apache",StringComparison.OrdinalIgnoreCase)?"Apache-2.0.txt":
                title.StartsWith("Eclipse",StringComparison.OrdinalIgnoreCase)?"EPL-1.0.txt":
                title.IndexOf("Material3",StringComparison.OrdinalIgnoreCase)>=0?"MIT-Material3.txt":
                (title.StartsWith("Dominio público",StringComparison.OrdinalIgnoreCase)||title.StartsWith("Public domain",StringComparison.OrdinalIgnoreCase))?"Public-Domain-SQLite.txt":"MIT.txt";
            string path=Path.Combine(AppDomain.CurrentDomain.BaseDirectory,"Licenses",file);
            string cached;
            if(_licenseTextCache.TryGetValue(path,out cached))return cached;
            if(!File.Exists(path))throw new FileNotFoundException(T("No se encontró el texto completo de la licencia ","The full license text was not found for ")+title+".",path);
            string text=File.ReadAllText(path);
            _licenseTextCache[path]=text;
            return text;
        }

        private void ShowLicenseDialog(string title,string text)
        {
            using(var dialog=new Form())
            {
                dialog.Text=title;dialog.StartPosition=FormStartPosition.CenterParent;dialog.FormBorderStyle=FormBorderStyle.SizableToolWindow;
                dialog.MinimizeBox=false;dialog.MaximizeBox=true;dialog.Size=new Size(620,760);dialog.MinimumSize=new Size(460,480);
                var content=new RichTextBox
                {
                    Dock=DockStyle.Fill,
                    ReadOnly=true,
                    WordWrap=true,
                    DetectUrls=false,
                    BorderStyle=BorderStyle.FixedSingle,
                    ScrollBars=RichTextBoxScrollBars.Vertical,
                    Text=text,
                    Padding=new Padding(12),
                    Font=new Font(FontManager.SansFamily,10.5F),
                    BackColor=MaterialColors.Surface,
                    ForeColor=MaterialColors.OnSurface
                };
                content.SelectAll();
                content.SelectionColor=MaterialColors.OnSurface;
                content.SelectionBackColor=MaterialColors.SurfaceContainerHighest;
                content.SelectionLength=0;
                var close=new Button{Text=T("Cerrar","Close"),Dock=DockStyle.Bottom,Height=38,DialogResult=DialogResult.OK};
                dialog.Controls.Add(content);dialog.Controls.Add(close);dialog.AcceptButton=close;dialog.ShowDialog();
            }
        }
        private void ShowBackups()
        {
            var panel=new MaterialCard(12){Dock=DockStyle.Top,Height=220,Variant=MaterialCardVariant.Outlined,Padding=new Padding(22)};panel.Controls.Add(new Label{Dock=DockStyle.Top,Height=56,Text=T("Respaldo SQLite · Copias de Android","SQLite backup · Android copies"),Font=new Font(FontManager.SansFamily,14F,FontStyle.Bold),ForeColor=_ink});
            panel.Controls.Add(new Label{Dock=DockStyle.Top,Height=60,Text=T("Base local: ","Local database: ")+_db.FilePath+"\r\n"+T("Importa una copia SQLite Android o exporta la base de Windows. Se valida integridad y tablas antes de sustituir datos.","Import an Android SQLite backup or export the Windows database. Integrity and tables are validated before replacing data."),ForeColor=_muted});
            var row=new FlowLayoutPanel{Dock=DockStyle.Top,Height=48};row.Controls.Add(Button(T("Exportar respaldo","Export backup"),true,delegate{using(var s=new SaveFileDialog{Filter=T("Respaldo SQLite (*.db)|*.db","SQLite backup (*.db)|*.db"),FileName="facturas-rapidas.db"})if(s.ShowDialog(this)==DialogResult.OK)try{new BackupService(_db).Export(s.FileName);MessageBox.Show(T("Respaldo exportado.","Backup exported."));}catch(Exception ex){MessageBox.Show(ex.Message,T("Error de respaldo","Backup error"));}}));
            row.Controls.Add(Button(T("Importar respaldo","Import backup"),false,delegate{using(var o=new OpenFileDialog{Filter=T("Respaldo SQLite (*.db)|*.db|Todos los archivos|*.*","SQLite backup (*.db)|*.db|All files|*.*")})if(o.ShowDialog(this)==DialogResult.OK&&MessageBox.Show(T("Se reemplazarán los datos locales. ¿Continuar?","Local data will be replaced. Continue?"),T("Restaurar respaldo","Restore backup"),MessageBoxButtons.YesNo,MessageBoxIcon.Warning)==DialogResult.Yes)try{new BackupService(_db).Import(o.FileName);var currentPage=_title.Text;Navigate(String.IsNullOrWhiteSpace(currentPage)?"Inicio":currentPage);MessageBox.Show(T("Respaldo restaurado correctamente. Los datos ya están actualizados.","Backup restored successfully. Your data is up to date."));}catch(Exception ex){MessageBox.Show(ex.Message,T("No se pudo restaurar","Could not restore backup"));}}));panel.Controls.Add(row);_content.Controls.Add(panel);
        }
    }
    internal sealed class TextRecordDialog:Form
    {
        private readonly TextBox[] _fields;private readonly string _dateFormat;private readonly string _language;
        private string T(string es,string en){return _language=="en"?en:es;}
        public string[] Values{get{return _fields.Select(x=>x.Text.Trim()).ToArray();}}
        public TextRecordDialog(string title,string[] labels,string[] initial,string dateFormat="dd/MM/yyyy",string language="es")
        {
            _language=language;_dateFormat=dateFormat;
            Text=title;StartPosition=FormStartPosition.CenterParent;FormBorderStyle=FormBorderStyle.Sizable;MinimizeBox=false;MaximizeBox=true;ShowInTaskbar=false;Width=600;Height=Math.Min(760,Math.Max(300,150+labels.Length*38));MinimumSize=new Size(380,280);AutoScaleMode=AutoScaleMode.Dpi;Font=new Font(FontManager.SansFamily,9F);
            var scroll=new MaterialScrollPanel{Dock=DockStyle.Fill,Padding=new Padding(0)};
            var root=new TableLayoutPanel{Dock=DockStyle.Top,AutoSize=true,AutoSizeMode=AutoSizeMode.GrowAndShrink,Padding=new Padding(16),ColumnCount=2,RowCount=labels.Length+1};root.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute,145));root.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,100));_fields=new TextBox[labels.Length];
            for(int i=0;i<labels.Length;i++)
            {
                root.RowStyles.Add(new RowStyle(SizeType.Absolute,36));
                root.Controls.Add(new Label{Text=labels[i],Dock=DockStyle.Fill,TextAlign=ContentAlignment.MiddleLeft},0,i);
                _fields[i]=new TextBox{Dock=DockStyle.Fill,Text=initial!=null&&i<initial.Length?initial[i]:""};
                if(labels[i].StartsWith("Ruta ",StringComparison.OrdinalIgnoreCase)||labels[i].StartsWith("Path ",StringComparison.OrdinalIgnoreCase))
                {
                    var holder=new Panel{Dock=DockStyle.Fill};
                    var field=_fields[i];
                    var browse=new MaterialButton{Text="…",Variant=MaterialButtonVariant.Text,CornerRadius=8,ButtonHeight=32,Height=32,Dock=DockStyle.Right,Width=38};
                    browse.Click+=delegate
                    {
                        using(var dialog=new OpenFileDialog{Filter="Imágenes|*.png;*.jpg;*.jpeg;*.bmp;*.gif|Todos los archivos|*.*",Title=T("Seleccionar imagen","Select image")})
                            if(dialog.ShowDialog(this)==DialogResult.OK)field.Text=dialog.FileName;
                    };
                    holder.Controls.Add(_fields[i]);holder.Controls.Add(browse);root.Controls.Add(holder,1,i);
                }
                else if((labels[i].StartsWith("Fecha",StringComparison.OrdinalIgnoreCase)||labels[i].StartsWith("Date",StringComparison.OrdinalIgnoreCase)||labels[i].EndsWith(" date",StringComparison.OrdinalIgnoreCase)))
                {
                    var holder=new Panel{Dock=DockStyle.Fill};var field=_fields[i];
                    var calendar=new MaterialButton{Text="▦",AccessibleName=T("Elegir fecha","Choose date"),Variant=MaterialButtonVariant.Text,CornerRadius=8,ButtonHeight=30,Height=30,Dock=DockStyle.Right,Width=38};
                    calendar.Click+=delegate{
                        DateTime initialDate;if(!DateTime.TryParseExact(field.Text,_dateFormat,CultureInfo.InvariantCulture,DateTimeStyles.None,out initialDate))initialDate=DateTime.Today;
                        using(var pickerDialog=new Form()){
                            pickerDialog.Text=T("Elegir fecha","Choose date");pickerDialog.StartPosition=FormStartPosition.CenterParent;pickerDialog.FormBorderStyle=FormBorderStyle.FixedDialog;pickerDialog.MinimizeBox=false;pickerDialog.MaximizeBox=false;pickerDialog.ShowInTaskbar=false;pickerDialog.ClientSize=new Size(310,118);
                            var picker=new DateTimePicker{Dock=DockStyle.Top,Format=DateTimePickerFormat.Custom,CustomFormat=_dateFormat,Value=initialDate};
                            var actions=new FlowLayoutPanel{Dock=DockStyle.Bottom,Height=46,FlowDirection=FlowDirection.RightToLeft,Padding=new Padding(8,4,8,4)};
                            var accept=new MaterialButton{Text=T("Aceptar","OK"),Variant=MaterialButtonVariant.Filled,Width=92,Height=30,ButtonHeight=30,CornerRadius=8,DialogResult=DialogResult.OK};
                            var cancel=new MaterialButton{Text=T("Cancelar","Cancel"),Variant=MaterialButtonVariant.Text,Width=92,Height=30,ButtonHeight=30,CornerRadius=8,DialogResult=DialogResult.Cancel};
                            actions.Controls.Add(accept);actions.Controls.Add(cancel);pickerDialog.Controls.Add(picker);pickerDialog.Controls.Add(actions);pickerDialog.AcceptButton=accept;pickerDialog.CancelButton=cancel;
                            if(pickerDialog.ShowDialog(this)==DialogResult.OK)field.Text=picker.Value.ToString(_dateFormat,CultureInfo.InvariantCulture);
                        }
                    };
                    holder.Controls.Add(field);holder.Controls.Add(calendar);root.Controls.Add(holder,1,i);
                }
                else root.Controls.Add(_fields[i],1,i);
            }
            var buttons=new FlowLayoutPanel{Dock=DockStyle.Fill,FlowDirection=FlowDirection.RightToLeft};var ok=new MaterialButton{Text=T("Guardar","Save"),Glyph=MaterialIcons.Check,Variant=MaterialButtonVariant.Filled,CornerRadius=8,ButtonHeight=34,Height=34,DialogResult=DialogResult.OK,Width=108};var cancelButton=new MaterialButton{Text=T("Cancelar","Cancel"),Glyph=MaterialIcons.Close,Variant=MaterialButtonVariant.Text,CornerRadius=8,ButtonHeight=34,Height=34,DialogResult=DialogResult.Cancel,Width=100};buttons.Controls.Add(ok);buttons.Controls.Add(cancelButton);root.Controls.Add(buttons,0,labels.Length);root.SetColumnSpan(buttons,2);scroll.ContentPanel.Controls.Add(root);Controls.Add(scroll);AcceptButton=ok;CancelButton=cancelButton;
        }
    }
    internal sealed class C3Dialog:Form
    {
        private readonly Database _db;private readonly string _language;
        private string T(string es,string en){return _language=="en"?en:es;}
        private readonly ComboBox _client=new ComboBox();private readonly TextBox _date=new TextBox();private readonly TextBox _name=new TextBox();
        public string ClientId{get{return Convert.ToString(_client.SelectedValue);}}
        public string IssueDate{get{DateTime parsed;return DateTime.TryParseExact(_date.Text.Trim(),GetDateFormat(),CultureInfo.InvariantCulture,DateTimeStyles.None,out parsed)?parsed.ToString("yyyy-MM-dd",CultureInfo.InvariantCulture):String.Empty;}}
        public string BatchName{get{return _name.Text.Trim();}}
        public C3Dialog(Database db,DataTable clients,string language="es")
        {
            _db=db;_language=language;
            Text=T("Nuevo comprobante C3","New C3 group");StartPosition=FormStartPosition.CenterParent;Width=520;Height=300;MinimumSize=new Size(380,250);FormBorderStyle=FormBorderStyle.Sizable;AutoScaleMode=AutoScaleMode.Dpi;MaximizeBox=true;MinimizeBox=false;_client.DataSource=clients;_client.DisplayMember="name";_client.ValueMember="id";_client.Dock=DockStyle.Fill;_date.Text=DateTime.Today.ToString(GetDateFormat(),CultureInfo.InvariantCulture);
            var grid=new TableLayoutPanel{Dock=DockStyle.Fill,Padding=new Padding(18),ColumnCount=2,RowCount=4};grid.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute,120));grid.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,100));Add(grid,T("Cliente","Customer"),_client,0);
            var dateHost=new Panel{Dock=DockStyle.Fill};_date.Dock=DockStyle.Fill;
            var calendar=new MaterialButton{Text="▦",AccessibleName=T("Elegir fecha","Choose date"),Variant=MaterialButtonVariant.Text,Width=38,Height=30,ButtonHeight=28,CornerRadius=8,Dock=DockStyle.Right};
            calendar.Click+=delegate{
                DateTime initial;if(!DateTime.TryParseExact(_date.Text,GetDateFormat(),CultureInfo.InvariantCulture,DateTimeStyles.None,out initial))initial=DateTime.Today;
                using(var pickerDialog=new Form()){
                    pickerDialog.Text=T("Elegir fecha","Choose date");pickerDialog.StartPosition=FormStartPosition.CenterParent;pickerDialog.FormBorderStyle=FormBorderStyle.FixedDialog;pickerDialog.MinimizeBox=false;pickerDialog.MaximizeBox=false;pickerDialog.ShowInTaskbar=false;pickerDialog.ClientSize=new Size(310,118);
                    var picker=new DateTimePicker{Dock=DockStyle.Top,Format=DateTimePickerFormat.Custom,CustomFormat=GetDateFormat(),Value=initial};
                    var actions=new FlowLayoutPanel{Dock=DockStyle.Bottom,Height=46,FlowDirection=FlowDirection.RightToLeft,Padding=new Padding(8,4,8,4)};
                    var accept=new MaterialButton{Text=T("Aceptar","OK"),Variant=MaterialButtonVariant.Filled,Width=92,Height=30,ButtonHeight=30,CornerRadius=8,DialogResult=DialogResult.OK};
                    var cancel=new MaterialButton{Text=T("Cancelar","Cancel"),Variant=MaterialButtonVariant.Text,Width=92,Height=30,ButtonHeight=30,CornerRadius=8,DialogResult=DialogResult.Cancel};
                    actions.Controls.Add(accept);actions.Controls.Add(cancel);pickerDialog.Controls.Add(picker);pickerDialog.Controls.Add(actions);pickerDialog.AcceptButton=accept;pickerDialog.CancelButton=cancel;
                    if(pickerDialog.ShowDialog(this)==DialogResult.OK)_date.Text=picker.Value.ToString(GetDateFormat(),CultureInfo.InvariantCulture);
                }
            };
            dateHost.Controls.Add(_date);dateHost.Controls.Add(calendar);grid.Controls.Add(new Label{Text=T("Fecha","Date"),Dock=DockStyle.Fill,TextAlign=ContentAlignment.MiddleLeft},0,1);grid.Controls.Add(dateHost,1,1);
            Add(grid,T("Nombre","Name"),_name,2);
            var buttons=new FlowLayoutPanel{Dock=DockStyle.Fill,FlowDirection=FlowDirection.RightToLeft};var ok=new MaterialButton{Text=T("Crear C3","Create C3"),Glyph=MaterialIcons.Add,Variant=MaterialButtonVariant.Filled,CornerRadius=8,ButtonHeight=34,Height=34,DialogResult=DialogResult.OK,Width=112};var cancelButton=new MaterialButton{Text=T("Cancelar","Cancel"),Glyph=MaterialIcons.Close,Variant=MaterialButtonVariant.Text,CornerRadius=8,ButtonHeight=34,Height=34,DialogResult=DialogResult.Cancel,Width=100};buttons.Controls.Add(ok);buttons.Controls.Add(cancelButton);grid.Controls.Add(buttons,0,3);grid.SetColumnSpan(buttons,2);Controls.Add(grid);AcceptButton=ok;CancelButton=cancelButton;
        }
        public C3Dialog(Database db,DataTable clients,DataRow existing,string language="es"):this(db,clients,language)
        {
            Text=T("Editar comprobante C3","Edit C3 group");
            _client.SelectedValue=Convert.ToString(existing["clientId"]);
            DateTime parsed;
            _date.Text=DateTime.TryParseExact(Convert.ToString(existing["issueDate"]),"yyyy-MM-dd",CultureInfo.InvariantCulture,DateTimeStyles.None,out parsed)
                ? parsed.ToString(GetDateFormat(),CultureInfo.InvariantCulture) : Convert.ToString(existing["issueDate"]);
            _name.Text=Convert.ToString(existing["name"]);
        }
        private string GetDateFormat()
        {
            var result=_db.Query("SELECT value FROM desktop_settings WHERE key='pdf_date_format'");
            var format=result.Rows.Count==0?"dd/MM/yyyy":Convert.ToString(result.Rows[0][0]);
            return new[]{"dd/MM/yyyy","yyyy/MM/dd","MM/dd/yyyy","yyyy/dd/MM"}.Contains(format)?format:"dd/MM/yyyy";
        }
        private static void Add(TableLayoutPanel p,string label,Control c,int row){p.Controls.Add(new Label{Text=label,TextAlign=ContentAlignment.MiddleLeft,Dock=DockStyle.Fill},0,row);c.Dock=DockStyle.Fill;p.Controls.Add(c,1,row);}
    }

    internal sealed class ThemeModeButton : Control
    {
        public string Mode { get; private set; }
        private bool _selected;
        private Color _accent;
        public ThemeModeButton(string mode,string text,bool selected,Color accent)
        {
            Mode=mode;Text=text;_selected=selected;_accent=accent;Font=new Font("Segoe UI",9F,FontStyle.Bold);
            SetStyle(ControlStyles.UserPaint|ControlStyles.AllPaintingInWmPaint|ControlStyles.OptimizedDoubleBuffer|ControlStyles.ResizeRedraw,true);
            Cursor=Cursors.Hand;
        }
        public void SetSelected(bool selected,Color accent){_selected=selected;_accent=accent;Invalidate();}
        protected override void OnPaint(PaintEventArgs e)
        {
            base.OnPaint(e);
            var g=e.Graphics;g.SmoothingMode=System.Drawing.Drawing2D.SmoothingMode.AntiAlias;
            var rect=new Rectangle(2,2,Width-5,Height-5);
            using(var path=Rounded(rect,10))
            using(var border=new Pen(_selected?_accent:Color.FromArgb(190,198,208),_selected?2.5F:1F))
            {
                if(Mode=="adaptivo")
                {
                    var clipState=g.Save();
                    g.SetClip(path);
                    using(var light=new SolidBrush(Color.White))g.FillRectangle(light,rect.Left,rect.Top,rect.Width/2,rect.Height);
                    using(var dark=new SolidBrush(Color.FromArgb(32,35,42)))g.FillRectangle(dark,rect.Left+rect.Width/2,rect.Top,rect.Width-rect.Width/2,rect.Height);
                    g.Restore(clipState);
                    var flags=StringFormatFlags.NoWrap;
                    using(var format=new StringFormat{Alignment=StringAlignment.Center,LineAlignment=StringAlignment.Center,FormatFlags=flags})
                    {
                        var state=g.Save();g.SetClip(new Rectangle(rect.Left,rect.Top,rect.Width/2,rect.Height));
                        using(var textBrush=new SolidBrush(Color.Black))g.DrawString(Text,Font,textBrush,new RectangleF(rect.Left,rect.Top,rect.Width,rect.Height),format);
                        g.Restore(state);state=g.Save();g.SetClip(new Rectangle(rect.Left+rect.Width/2,rect.Top,rect.Width-rect.Width/2,rect.Height));
                        using(var textBrush=new SolidBrush(Color.White))g.DrawString(Text,Font,textBrush,new RectangleF(rect.Left,rect.Top,rect.Width,rect.Height),format);
                        g.Restore(state);
                    }
                }
                else
                {
                    using(var fill=new SolidBrush(Mode=="oscuro"?Color.FromArgb(32,35,42):Color.White))g.FillPath(fill,path);
                    using(var textBrush=new SolidBrush(Mode=="oscuro"?Color.White:Color.Black))
                    using(var format=new StringFormat{Alignment=StringAlignment.Center,LineAlignment=StringAlignment.Center})
                        g.DrawString(Text,Font,textBrush,new RectangleF(rect.Left,rect.Top,rect.Width,rect.Height),format);
                }
                g.DrawPath(border,path);
            }
        }
        private static System.Drawing.Drawing2D.GraphicsPath Rounded(Rectangle rect,int radius)
        {
            var path=new System.Drawing.Drawing2D.GraphicsPath();int d=radius*2;
            path.AddArc(rect.Left,rect.Top,d,d,180,90);path.AddArc(rect.Right-d,rect.Top,d,d,270,90);
            path.AddArc(rect.Right-d,rect.Bottom-d,d,d,0,90);path.AddArc(rect.Left,rect.Bottom-d,d,d,90,90);path.CloseFigure();return path;
        }
    }

    internal sealed class C3DetailDialog : Form
    {
        private readonly Database _db;
        private readonly string _id;
        private readonly bool _roundPrices;private readonly string _language;
        private string T(string es,string en){return _language=="en"?en:es;}
        private readonly DataGridView _invoices = new MaterialDataGridView();
        private readonly DataGridView _offers = new MaterialDataGridView();
        private readonly Label _summary = new Label();

        public C3DetailDialog(Database db,string id,bool roundPrices,string language="es")
        {
            _db=db;_id=id;_roundPrices=roundPrices;_language=language;
            Text=T("Detalle del grupo C3","C3 group details");StartPosition=FormStartPosition.CenterParent;
            FormBorderStyle=FormBorderStyle.Sizable;MinimizeBox=false;MaximizeBox=true;
            MinimumSize=new Size(420,320);Size=new Size(920,620);
            BackColor=Color.FromArgb(244,247,250);Font=new Font("Segoe UI",9F);
            var header=new Panel{Dock=DockStyle.Top,Height=94,Padding=new Padding(20,14,20,10),BackColor=Color.White};
            var title=new Label{Dock=DockStyle.Top,Height=34,Font=new Font(FontManager.SansFamily,17F,FontStyle.Bold),ForeColor=Color.FromArgb(31,42,54),Text=T("Grupo C3","C3 group")};
            _summary.Dock=DockStyle.Fill;_summary.ForeColor=Color.FromArgb(105,120,135);
            header.Controls.Add(_summary);header.Controls.Add(title);
            var tabs=new TabControl{Dock=DockStyle.Fill,Padding=new Point(14,5)};
            var invoicePage=new TabPage(T("Facturas","Invoices"));var offerPage=new TabPage(T("Ofertas","Offers"));
            StyleGrid(_invoices);StyleGrid(_offers);
            invoicePage.Controls.Add(_invoices);offerPage.Controls.Add(_offers);tabs.TabPages.Add(invoicePage);tabs.TabPages.Add(offerPage);
            var footer=new FlowLayoutPanel{Dock=DockStyle.Bottom,Height=84,Padding=new Padding(12,7,12,5),FlowDirection=FlowDirection.LeftToRight,WrapContents=true,AutoScroll=false,BackColor=Color.White};
            footer.Controls.Add(ActionButton(T("Añadir factura","Add invoice"),true,delegate{AddDocument(false);}));
            footer.Controls.Add(ActionButton(T("Añadir oferta","Add offer"),false,delegate{AddDocument(true);}));
            footer.Controls.Add(ActionButton(T("Editar documento","Edit document"),false,delegate{EditSelected();}));
            footer.Controls.Add(ActionButton(T("Duplicar","Duplicate"),false,delegate{DuplicateSelected();}));
            footer.Controls.Add(ActionButton(T("Exportar PDF C3","Export C3 PDF"),false,ExportBatch));
            footer.Controls.Add(ActionButton(T("Cerrar","Close"),false,delegate{Close();}));
            Controls.Add(tabs);Controls.Add(footer);Controls.Add(header);
            _invoices.CellDoubleClick+=delegate(object s,DataGridViewCellEventArgs e){if(e.RowIndex>=0)EditSelected(false);};
            _offers.CellDoubleClick+=delegate(object s,DataGridViewCellEventArgs e){if(e.RowIndex>=0)EditSelected(true);};
            Reload();
        }
        private static void StyleGrid(DataGridView g)
        {
            g.Dock=DockStyle.Fill;g.ReadOnly=true;g.AllowUserToAddRows=false;g.AllowUserToDeleteRows=false;
            g.AutoSizeColumnsMode=DataGridViewAutoSizeColumnsMode.Fill;g.AllowUserToResizeColumns=true;g.SelectionMode=DataGridViewSelectionMode.FullRowSelect;
            Action tuneColumns=delegate{bool compact=g.ClientSize.Width<680;foreach(DataGridViewColumn column in g.Columns){var key=(column.Name+" "+column.HeaderText).ToLowerInvariant();if(key.Contains("precio")||key.Contains("unitprice")||key.Contains("total")||key.Contains("importe")){column.FillWeight=compact?62:55;column.MinimumWidth=compact?64:76;}else if(key.Contains("fecha")){column.FillWeight=compact?70:65;column.MinimumWidth=compact?74:88;}else if(key.Contains("código")||key.Contains("codigo")||key.Contains("taxcode")||key.Contains("um")||key.Contains("recargo")){column.FillWeight=compact?58:50;column.MinimumWidth=compact?54:58;}else if(key.Contains("descripción")||key.Contains("descripcion")||key.Contains("dirección")||key.Contains("direccion")||key.Contains("cliente")||key.Contains("nombre")){column.FillWeight=compact?125:150;column.MinimumWidth=compact?88:110;}else{column.FillWeight=compact?78:85;column.MinimumWidth=compact?60:72;}}};
            g.DataBindingComplete+=delegate{tuneColumns();};g.Resize+=delegate{tuneColumns();};
            g.MultiSelect=false;g.RowHeadersVisible=false;g.BorderStyle=BorderStyle.None;g.BackgroundColor=Color.White;
            g.EnableHeadersVisualStyles=false;g.ColumnHeadersHeight=38;g.RowTemplate.Height=34;
            g.ColumnHeadersDefaultCellStyle.BackColor=Color.FromArgb(232,240,245);
            g.ColumnHeadersDefaultCellStyle.ForeColor=Color.FromArgb(31,42,54);
            g.ColumnHeadersDefaultCellStyle.Font=new Font("Segoe UI",9F,FontStyle.Bold);
            g.DefaultCellStyle.SelectionBackColor=Color.FromArgb(211,243,247);
            g.DefaultCellStyle.SelectionForeColor=Color.FromArgb(31,42,54);
        }
        private static string ActionGlyph(string text)
        {
            string value=(text??"").ToLowerInvariant();
            if(value.Contains("añadir")||value.Contains("add")||value.Contains("nuevo")||value.Contains("new")||value.Contains("crear")||value.Contains("create"))return MaterialIcons.Add;
            if(value.Contains("eliminar")||value.Contains("quitar")||value.Contains("cancelar")||value.Contains("cerrar"))return MaterialIcons.Close;
            if(value.Contains("guardar"))return MaterialIcons.Check;
            if(value.Contains("exportar")||value.Contains("export")||value.Contains("pdf"))return MaterialIcons.OpenInNew;
            if(value.Contains("duplicar")||value.Contains("duplicate"))return MaterialIcons.Copy;
            if(value.Contains("editar"))return String.Empty;
            return MaterialIcons.Info;
        }
        private Button ActionButton(string text,bool primary,Action action)
        {
            int actionWidth=Math.Max(112,Math.Min(174,TextRenderer.MeasureText(text,TypeScale.LabelLarge).Width+46));
            var b=new MaterialButton{Text=text,Glyph=ActionGlyph(text),AutoSize=false,Width=actionWidth,Height=32,ButtonHeight=32,CornerRadius=8,
                Variant=primary?MaterialButtonVariant.Filled:MaterialButtonVariant.Tonal,
                Padding=new Padding(8,0,8,0),Margin=new Padding(4)};
            b.Click+=delegate{action();};return b;
        }
        private string BatchClient()
        {
            var t=_db.Query("SELECT clientId FROM c3_batches WHERE id=@id",Database.P("@id",_id));
            return t.Rows.Count==0?null:Convert.ToString(t.Rows[0][0]);
        }
        private void Reload()
        {
            var b=_db.Query("SELECT b.number,b.name,b.issueDate,c.name AS client FROM c3_batches b LEFT JOIN clients c ON c.id=b.clientId WHERE b.id=@id",Database.P("@id",_id));
            if(b.Rows.Count==0){Close();return;}
            var r=b.Rows[0];Text="C3 "+Convert.ToString(r["number"]);
            _summary.Text=Convert.ToString(r["number"])+"   ·   "+Convert.ToString(r["name"])+"   ·   "+FormatUiDate(Convert.ToString(r["issueDate"]))+"   ·   "+Convert.ToString(r["client"]);
            Bind(_invoices,"SELECT i.id,i.number AS ["+T("Número","Number")+"],i.issueDate AS ["+T("Fecha","Date")+"],i.total AS ["+T("Total","Total")+"] FROM invoices i WHERE i.c3Id=@id ORDER BY i.rowid DESC");
            Bind(_offers,"SELECT o.id,o.number AS ["+T("Número","Number")+"],o.issueDate AS ["+T("Fecha","Date")+"],o.total AS ["+T("Total","Total")+"] FROM offers o WHERE o.c3Id=@id ORDER BY o.rowid DESC");
        }
        private string FormatUiDate(string raw)
        {
            DateTime parsed;
            var setting=_db.Query("SELECT value FROM desktop_settings WHERE key='pdf_date_format'");
            var format=setting.Rows.Count==0?"dd/MM/yyyy":Convert.ToString(setting.Rows[0][0]);
            if(!new[]{"dd/MM/yyyy","yyyy/MM/dd","MM/dd/yyyy","yyyy/dd/MM"}.Contains(format))format="dd/MM/yyyy";
            return DateTime.TryParseExact(raw,"yyyy-MM-dd",CultureInfo.InvariantCulture,DateTimeStyles.None,out parsed)
                ? parsed.ToString(format,CultureInfo.InvariantCulture) : raw;
        }
        private void Bind(DataGridView g,string sql)
        {
            var data=_db.Query(sql,Database.P("@id",_id));
            foreach(DataColumn column in data.Columns)
                if(String.Equals(column.ColumnName,"Fecha",StringComparison.OrdinalIgnoreCase)||String.Equals(column.ColumnName,"Date",StringComparison.OrdinalIgnoreCase)||String.Equals(column.ColumnName,"issueDate",StringComparison.OrdinalIgnoreCase))
                    foreach(DataRow row in data.Rows)row[column]=FormatUiDate(Convert.ToString(row[column]));
            g.DataSource=data;
            if(g.Columns.Contains("id"))g.Columns["id"].Visible=false;
        }
        private void AddDocument(bool offer)
        {
            using(var editor=new DocumentEditor(_db,offer,null,_id,_roundPrices,_language))
                if(editor.ShowDialog(this)==DialogResult.OK)Reload();
        }
        private void EditSelected(bool? offer=null)
        {
            bool isOffer=offer??(Controls.OfType<TabControl>().First().SelectedIndex==1);
            var g=isOffer?_offers:_invoices;
            if(g.CurrentRow==null||!g.Columns.Contains("id"))return;
            var documentId=Convert.ToString(g.CurrentRow.Cells["id"].Value);
            using(var editor=new DocumentEditor(_db,isOffer,documentId,null,_roundPrices,_language))
                if(editor.ShowDialog(this)==DialogResult.OK)Reload();
        }
        private void DuplicateSelected()
        {
            bool offer=Controls.OfType<TabControl>().First().SelectedIndex==1;
            var grid=offer?_offers:_invoices;
            if(grid.CurrentRow==null||!grid.Columns.Contains("id"))return;
            var oldId=Convert.ToString(grid.CurrentRow.Cells["id"].Value);
            var table=offer?"offers":"invoices";var type=offer?"OFERTA":"FACTURA";
            var old=_db.Query("SELECT * FROM "+table+" WHERE id=@id",Database.P("@id",oldId));
            if(old.Rows.Count==0)return;
            var row=old.Rows[0];var issueDate=Convert.ToString(row["issueDate"]);
            var month=issueDate.Length>=7?issueDate.Substring(0,7):DateTime.Today.ToString("yyyy-MM");
            var numbers=_db.Query(offer?"SELECT number FROM offers WHERE substr(issueDate,1,7)=@month":"SELECT number FROM invoices WHERE substr(issueDate,1,7)=@month",Database.P("@month",month));
            long max=0;
            foreach(DataRow item in numbers.Rows){var digits=new string(Convert.ToString(item[0]).Reverse().TakeWhile(Char.IsDigit).Reverse().ToArray());long n;if(Int64.TryParse(digits,out n)&&n>max)max=n;}
            var newId=Guid.NewGuid().ToString();var number=(offer?"OF-":"FA-")+(max+1).ToString("D6",CultureInfo.InvariantCulture);
            _db.Transaction((connection,transaction)=>{
                string sql=offer?
                    "INSERT INTO offers(id,number,clientId,issueDate,validUntil,status,total,convertedInvoiceId,notes,paymentTerms,subtotal,surchargeTotal,paymentMethod,operation,contract,totalInWords,c3Id) VALUES(@id,@number,@client,@date,@valid,'EMITIDA',@total,NULL,@notes,@terms,@subtotal,@sur,@payment,@operation,@contract,@words,@c3)":
                    "INSERT INTO invoices(id,number,clientId,issueDate,status,subtotal,total,notes,dueDate,paymentTerms,surchargeTotal,paymentMethod,operation,contract,totalInWords,c3Reference,c3Id) VALUES(@id,@number,@client,@date,'EMITIDA',@subtotal,@total,@notes,@due,@terms,@sur,@payment,@operation,@contract,@words,@reference,@c3)";
                using(var command=new SQLiteCommand(sql,connection,transaction)){
                    command.Parameters.AddWithValue("@id",newId);command.Parameters.AddWithValue("@number",number);command.Parameters.AddWithValue("@client",row["clientId"]);command.Parameters.AddWithValue("@date",issueDate);command.Parameters.AddWithValue("@total",row["total"]);command.Parameters.AddWithValue("@notes",row["notes"]);command.Parameters.AddWithValue("@terms",row["paymentTerms"]);command.Parameters.AddWithValue("@subtotal",row["subtotal"]);command.Parameters.AddWithValue("@sur",row["surchargeTotal"]);command.Parameters.AddWithValue("@payment",row["paymentMethod"]);command.Parameters.AddWithValue("@operation",row["operation"]);command.Parameters.AddWithValue("@contract",row["contract"]);command.Parameters.AddWithValue("@words",row["totalInWords"]);command.Parameters.AddWithValue("@c3",row["c3Id"]);
                    if(offer)command.Parameters.AddWithValue("@valid",row["validUntil"]);else{command.Parameters.AddWithValue("@due",row["dueDate"]);command.Parameters.AddWithValue("@reference",row["c3Reference"]);}
                    command.ExecuteNonQuery();
                }
                using(var command=new SQLiteCommand("INSERT INTO document_lines(id,documentId,documentType,productId,description,quantity,unitPrice,lineTotal,productCode,unit,surchargePercent,surchargeAmount,warehouse) SELECT lower(hex(randomblob(16))),@new,@type,productId,description,quantity,unitPrice,lineTotal,productCode,unit,surchargePercent,surchargeAmount,warehouse FROM document_lines WHERE documentId=@old AND documentType=@type",connection,transaction)){
                    command.Parameters.AddWithValue("@new",newId);command.Parameters.AddWithValue("@old",oldId);command.Parameters.AddWithValue("@type",type);command.ExecuteNonQuery();
                }
                return 0;
            });
            Reload();
        }

        private void ExportBatch()
        {
            var number=_db.Query("SELECT number FROM c3_batches WHERE id=@id",Database.P("@id",_id));
            if(number.Rows.Count==0)return;
            using(var save=new SaveFileDialog{Filter=T("Documento PDF (*.pdf)|*.pdf","PDF document (*.pdf)|*.pdf"),FileName=Convert.ToString(number.Rows[0][0])+".pdf"})
                if(save.ShowDialog(this)==DialogResult.OK)
                    try{new PdfService(_db).ExportC3(_id,save.FileName);Process.Start(save.FileName);}
                    catch(Exception ex){MessageBox.Show(this,ex.Message,T("No se pudo generar el PDF C3","Could not generate C3 PDF"),MessageBoxButtons.OK,MessageBoxIcon.Warning);}
        }
    }
}