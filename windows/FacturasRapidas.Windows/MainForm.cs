using System;
using System.Data;
using System.Drawing;
using System.Windows.Forms;
using FacturasRapidas.Windows.Data;

namespace FacturasRapidas.Windows
{
    public sealed class MainForm : Form
    {
        private readonly Database _database;
        private readonly Panel _navigation;
        private readonly Panel _content;
        private readonly Label _pageTitle;
        private readonly Label _pageSubtitle;
        private readonly Color _ink = Color.FromArgb(31, 42, 54);
        private readonly Color _muted = Color.FromArgb(111, 126, 140);
        private readonly Color _cyan = Color.FromArgb(36, 198, 217);
        private readonly Color _surface = Color.FromArgb(255, 255, 255);

        public MainForm()
        {
            _database = new Database();
            Text = "Facturas Rápidas";
            StartPosition = FormStartPosition.CenterScreen;
            MinimumSize = new Size(1024, 680);
            Size = new Size(1280, 820);
            Font = new Font("Segoe UI", 9F);
            BackColor = Color.FromArgb(242, 246, 249);

            _navigation = new Panel { Dock = DockStyle.Left, Width = 226, BackColor = Color.FromArgb(24, 34, 46), Padding = new Padding(14, 18, 14, 14) };
            var brand = new Label { Dock = DockStyle.Top, Height = 76, Text = "FACTURAS\r\nRÁPIDAS", Font = new Font("Segoe UI", 17F, FontStyle.Bold), ForeColor = Color.White, Padding = new Padding(12, 4, 0, 0) };
            _navigation.Controls.Add(brand);
            var navItems = new[] { "Inicio", "Facturas", "Ofertas", "C3", "Clientes", "Productos", "Empresa", "Respaldos" };
            var navPanel = new FlowLayoutPanel { Dock = DockStyle.Fill, FlowDirection = FlowDirection.TopDown, WrapContents = false, AutoScroll = true, Padding = new Padding(0, 12, 0, 0), BackColor = _navigation.BackColor };
            foreach (var item in navItems)
            {
                var button = new Button { Text = "   " + item, Width = 194, Height = 43, FlatStyle = FlatStyle.Flat, TextAlign = System.Drawing.ContentAlignment.MiddleLeft, Font = new Font("Segoe UI", 9.5F), ForeColor = Color.FromArgb(222, 231, 239), BackColor = _navigation.BackColor, Cursor = Cursors.Hand, Margin = new Padding(0, 2, 0, 3), Tag = item };
                button.FlatAppearance.BorderSize = 0;
                button.FlatAppearance.MouseOverBackColor = Color.FromArgb(43, 59, 75);
                button.Click += delegate { Navigate((string)button.Tag); };
                navPanel.Controls.Add(button);
            }
            _navigation.Controls.Add(navPanel);
            brand.BringToFront();

            var main = new Panel { Dock = DockStyle.Fill, BackColor = Color.FromArgb(242, 246, 249), Padding = new Padding(28, 22, 28, 24) };
            var top = new Panel { Dock = DockStyle.Top, Height = 78, BackColor = Color.Transparent };
            _pageTitle = new Label { AutoSize = true, Text = "Inicio", Font = new Font("Segoe UI", 22F, FontStyle.Bold), ForeColor = _ink, Location = new Point(0, 0) };
            _pageSubtitle = new Label { AutoSize = true, Text = "Gestión local de documentos y clientes", Font = new Font("Segoe UI", 9.5F), ForeColor = _muted, Location = new Point(2, 42) };
            top.Controls.Add(_pageTitle);
            top.Controls.Add(_pageSubtitle);
            _content = new Panel { Dock = DockStyle.Fill, BackColor = Color.Transparent, Padding = new Padding(0, 10, 0, 0) };
            main.Controls.Add(_content);
            main.Controls.Add(top);
            Controls.Add(main);
            Controls.Add(_navigation);
            Navigate("Inicio");
        }

        private void Navigate(string section)
        {
            _pageTitle.Text = section;
            _pageSubtitle.Text = section == "Inicio" ? "Resumen de tu actividad" : "Administración local · Sin conexión";
            _content.Controls.Clear();
            if (section == "Inicio") ShowDashboard();
            else if (section == "Clientes") ShowTable("clients", "Clientes", "name, taxCode, address, phone, email", "Nombre, NIT/Código, Dirección, Teléfono, Correo");
            else if (section == "Productos") ShowTable("products", "Productos", "code, name, unit, unitPrice, surchargePercent", "Código, Descripción, UM, Precio, Recargo %");
            else if (section == "Facturas") ShowTable("invoices", "Facturas", "number, issueDate, status, subtotal, surchargeTotal, total", "Número, Fecha, Estado, Subtotal, Recargo, Total");
            else if (section == "Ofertas") ShowTable("offers", "Ofertas", "number, issueDate, validUntil, status, total", "Número, Fecha, Válida hasta, Estado, Total");
            else if (section == "C3") ShowTable("c3_batches", "Grupos C3", "number, name, issueDate, clientId", "Número, Nombre, Fecha, Cliente");
            else if (section == "Empresa") ShowCompany();
            else ShowBackups();
        }

        private void ShowDashboard()
        {
            var table = _database.Query("SELECT (SELECT COUNT(*) FROM invoices) AS invoices, (SELECT COUNT(*) FROM offers) AS offers, (SELECT COUNT(*) FROM clients) AS clients, (SELECT COUNT(*) FROM products) AS products");
            var row = table.Rows[0];
            var cards = new FlowLayoutPanel { Dock = DockStyle.Top, Height = 142, WrapContents = true, BackColor = Color.Transparent };
            AddMetric(cards, "Facturas", row["invoices"].ToString(), "file-text");
            AddMetric(cards, "Ofertas", row["offers"].ToString(), "file-check");
            AddMetric(cards, "Clientes", row["clients"].ToString(), "users");
            AddMetric(cards, "Productos", row["products"].ToString(), "package");
            _content.Controls.Add(cards);

            var welcome = new Panel { Dock = DockStyle.Top, Height = 170, BackColor = _surface, Padding = new Padding(24), Margin = new Padding(0, 14, 0, 0) };
            var heading = new Label { Dock = DockStyle.Top, Height = 36, Text = "Tu espacio de trabajo", Font = new Font("Segoe UI", 17F, FontStyle.Bold), ForeColor = _ink };
            var description = new Label { Dock = DockStyle.Top, Height = 52, Text = "Administra facturas, ofertas, C3, clientes y productos desde una aplicación local. Los datos se guardan en este equipo.", Font = new Font("Segoe UI", 10F), ForeColor = _muted };
            var quick = new FlowLayoutPanel { Dock = DockStyle.Bottom, Height = 42, FlowDirection = FlowDirection.LeftToRight };
            AddAction(quick, "Nueva factura", delegate { Navigate("Facturas"); });
            AddAction(quick, "Nuevo cliente", delegate { EditClient(null); });
            AddAction(quick, "Nuevo producto", delegate { EditProduct(null); });
            welcome.Controls.Add(quick); welcome.Controls.Add(description); welcome.Controls.Add(heading);
            _content.Controls.Add(welcome);
        }

        private void AddMetric(FlowLayoutPanel panel, string title, string value, string icon)
        {
            var card = new Panel { Width = 220, Height = 112, BackColor = _surface, Margin = new Padding(0, 0, 14, 12), Padding = new Padding(17) };
            var caption = new Label { Dock = DockStyle.Top, Height = 24, Text = title, ForeColor = _muted, Font = new Font("Segoe UI", 9F) };
            var number = new Label { Dock = DockStyle.Fill, Text = value, ForeColor = _ink, Font = new Font("Segoe UI", 25F, FontStyle.Bold) };
            card.Controls.Add(number); card.Controls.Add(caption); panel.Controls.Add(card);
        }

        private void ShowTable(string table, string title, string columns, string headers)
        {
            var toolbar = new Panel { Dock = DockStyle.Top, Height = 52 };
            var grid = new DataGridView { Dock = DockStyle.Fill, ReadOnly = true, AllowUserToAddRows = false, AllowUserToDeleteRows = false, AutoSizeColumnsMode = DataGridViewAutoSizeColumnsMode.Fill, SelectionMode = DataGridViewSelectionMode.FullRowSelect, MultiSelect = false, BackgroundColor = _surface, BorderStyle = BorderStyle.None, RowHeadersVisible = false, EnableHeadersVisualStyles = false, ColumnHeadersHeight = 42, RowTemplate = { Height = 36 } };
            grid.ColumnHeadersDefaultCellStyle.BackColor = Color.FromArgb(232, 240, 245);
            grid.ColumnHeadersDefaultCellStyle.ForeColor = _ink;
            grid.ColumnHeadersDefaultCellStyle.Font = new Font("Segoe UI", 9F, FontStyle.Bold);
            grid.DefaultCellStyle.SelectionBackColor = Color.FromArgb(211, 243, 247);
            grid.DefaultCellStyle.SelectionForeColor = _ink;
            Action reload = delegate
            {
                grid.DataSource = _database.Query("SELECT " + columns + " FROM " + table + " ORDER BY rowid DESC");
                var labels = headers.Split(',');
                for (int i = 0; i < grid.Columns.Count && i < labels.Length; i++) grid.Columns[i].HeaderText = labels[i].Trim();
            };
            var add = MakeButton("＋  Nuevo", true); add.Location = new Point(0, 4);
            add.Click += delegate { if (table == "clients") EditClient(null); else if (table == "products") EditProduct(null); else MessageBox.Show("El editor de documentos se habilitará en la siguiente fase funcional.", "Facturas Rápidas", MessageBoxButtons.OK, MessageBoxIcon.Information); reload(); };
            var refresh = MakeButton("Actualizar", false); refresh.Location = new Point(122, 4); refresh.Click += delegate { reload(); };
            toolbar.Controls.Add(add); toolbar.Controls.Add(refresh);
            _content.Controls.Add(grid); _content.Controls.Add(toolbar);
            reload();
        }

        private void EditClient(DataRow existing)
        {
            using (var form = new RecordDialog("Cliente", new[] { "Nombre", "NIT / Código", "Dirección", "Teléfono", "Correo" }, existing == null ? null : new[] { existing["name"].ToString(), existing["taxCode"].ToString(), existing["address"].ToString(), existing["phone"].ToString(), existing["email"].ToString() }))
            {
                if (form.ShowDialog(this) != DialogResult.OK) return;
                var v = form.Values;
                if (String.IsNullOrWhiteSpace(v[0])) { MessageBox.Show("El nombre es obligatorio."); return; }
                if (existing == null)
                    _database.Execute("INSERT INTO clients(id,name,taxCode,address,phone,email) VALUES(@id,@name,@tax,@address,@phone,@email)", Database.P("@id", Guid.NewGuid().ToString()), Database.P("@name", v[0]), Database.P("@tax", v[1]), Database.P("@address", v[2]), Database.P("@phone", v[3]), Database.P("@email", v[4]));
                else
                    _database.Execute("UPDATE clients SET name=@name,taxCode=@tax,address=@address,phone=@phone,email=@email WHERE id=@id", Database.P("@id", existing["id"]), Database.P("@name", v[0]), Database.P("@tax", v[1]), Database.P("@address", v[2]), Database.P("@phone", v[3]), Database.P("@email", v[4]));
                Navigate("Clientes");
            }
        }

        private void EditProduct(DataRow existing)
        {
            using (var form = new RecordDialog("Producto", new[] { "Código", "Descripción", "Unidad de medida", "Precio", "Recargo %" }, existing == null ? null : new[] { existing["code"].ToString(), existing["name"].ToString(), existing["unit"].ToString(), existing["unitPrice"].ToString(), existing["surchargePercent"].ToString() }))
            {
                if (form.ShowDialog(this) != DialogResult.OK) return;
                var v = form.Values; decimal price, surcharge;
                if (String.IsNullOrWhiteSpace(v[1]) || !Decimal.TryParse(v[3].Replace(',', '.'), System.Globalization.NumberStyles.Number, System.Globalization.CultureInfo.InvariantCulture, out price) || price < 0 || (!String.IsNullOrWhiteSpace(v[4]) && v[4] != "-1" && (!Decimal.TryParse(v[4].Replace(',', '.'), System.Globalization.NumberStyles.Number, System.Globalization.CultureInfo.InvariantCulture, out surcharge) || surcharge < 0)))
                { MessageBox.Show("Revisa la descripción, el precio y el porcentaje de recargo."); return; }
                if (existing == null)
                    _database.Execute("INSERT INTO products(id,code,name,unit,unitPrice,surchargePercent) VALUES(@id,@code,@name,@unit,@price,@surcharge)", Database.P("@id", Guid.NewGuid().ToString()), Database.P("@code", v[0]), Database.P("@name", v[1]), Database.P("@unit", v[2]), Database.P("@price", price.ToString(System.Globalization.CultureInfo.InvariantCulture)), Database.P("@surcharge", String.IsNullOrWhiteSpace(v[4]) ? "-1" : v[4].Replace(',', '.')));
                else
                    _database.Execute("UPDATE products SET code=@code,name=@name,unit=@unit,unitPrice=@price,surchargePercent=@surcharge WHERE id=@id", Database.P("@id", existing["id"]), Database.P("@code", v[0]), Database.P("@name", v[1]), Database.P("@unit", v[2]), Database.P("@price", price.ToString(System.Globalization.CultureInfo.InvariantCulture)), Database.P("@surcharge", String.IsNullOrWhiteSpace(v[4]) ? "-1" : v[4].Replace(',', '.')));
                Navigate("Productos");
            }
        }

        private void ShowCompany()
        {
            var current = _database.Query("SELECT * FROM company_profile WHERE id=1");
            var values = current.Rows.Count == 0 ? new[] { "", "", "MINCIN", "", "", "", "", "", "", "", "", "", "", "", "" } :
                new[] { "legalName", "address", "ministry", "organism", "companyCode", "unitName", "nit", "phone", "email", "bankPayee", "bankAccount", "bankBranch", "preparedBy", "preparedByRole", "footer" };
            var defaults = current.Rows.Count == 0 ? values : Array.ConvertAll(values, key => current.Rows[0][key].ToString());
            using (var form = new RecordDialog("Datos de la empresa", new[] { "Nombre legal", "Dirección", "Ministerio", "Organismo", "Código empresa", "Unidad", "NIT", "Teléfono", "Correo", "Beneficiario bancario", "Cuenta bancaria", "Sucursal bancaria", "Preparado por", "Cargo", "Pie de página" }, defaults))
            {
                if (form.ShowDialog(this) != DialogResult.OK) return;
                var v = form.Values;
                _database.Execute(@"INSERT OR REPLACE INTO company_profile(id,legalName,address,ministry,organism,companyCode,unitName,nit,phone,email,bankPayee,bankAccount,bankBranch,preparedBy,preparedByRole,footer)
VALUES(1,@a,@b,@c,@d,@e,@f,@g,@h,@i,@j,@k,@l,@m,@n,@o)", Database.P("@a",v[0]),Database.P("@b",v[1]),Database.P("@c",v[2]),Database.P("@d",v[3]),Database.P("@e",v[4]),Database.P("@f",v[5]),Database.P("@g",v[6]),Database.P("@h",v[7]),Database.P("@i",v[8]),Database.P("@j",v[9]),Database.P("@k",v[10]),Database.P("@l",v[11]),Database.P("@m",v[12]),Database.P("@n",v[13]),Database.P("@o",v[14]));
                MessageBox.Show("Datos de la empresa guardados.", "Facturas Rápidas", MessageBoxButtons.OK, MessageBoxIcon.Information);
            }
        }

        private void ShowBackups()
        {
            var panel = new Panel { Dock = DockStyle.Top, Height = 190, BackColor = _surface, Padding = new Padding(24) };
            var title = new Label { Dock = DockStyle.Top, Height = 34, Text = "Respaldos e intercambio con Android", Font = new Font("Segoe UI", 15F, FontStyle.Bold), ForeColor = _ink };
            var text = new Label { Dock = DockStyle.Top, Height = 70, Text = "La base de datos local se encuentra en:\r\n" + _database.FilePath + "\r\n\r\nLa importación y exportación FRBK todavía no está habilitada.", ForeColor = _muted };
            panel.Controls.Add(text); panel.Controls.Add(title); _content.Controls.Add(panel);
        }

        private void AddAction(FlowLayoutPanel panel, string text, Action action)
        {
            var button = MakeButton(text, false); button.Width = 130; button.Click += delegate { action(); }; panel.Controls.Add(button);
        }

        private Button MakeButton(string text, bool primary)
        {
            var button = new Button { Text = text, Size = new Size(112, 36), FlatStyle = FlatStyle.Flat, BackColor = primary ? _cyan : Color.FromArgb(232, 240, 245), ForeColor = primary ? Color.FromArgb(15, 48, 57) : _ink, Font = new Font("Segoe UI", 9F, FontStyle.Bold), Cursor = Cursors.Hand };
            button.FlatAppearance.BorderSize = 0;
            return button;
        }
    }

    internal sealed class RecordDialog : Form
    {
        private readonly TextBox[] _fields;
        public string[] Values { get { var result = new string[_fields.Length]; for (int i = 0; i < _fields.Length; i++) result[i] = _fields[i].Text.Trim(); return result; } }

        public RecordDialog(string title, string[] labels, string[] initial)
        {
            Text = title; StartPosition = FormStartPosition.CenterParent; FormBorderStyle = FormBorderStyle.FixedDialog; MaximizeBox = false; MinimizeBox = false; ShowInTaskbar = false; Width = 520; Height = Math.Max(260, 125 + labels.Length * 42); BackColor = Color.FromArgb(247, 250, 252); Font = new Font("Segoe UI", 9F);
            var layout = new TableLayoutPanel { Dock = DockStyle.Fill, Padding = new Padding(18), ColumnCount = 2, RowCount = labels.Length + 1 };
            layout.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute, 150)); layout.ColumnStyles.Add(new ColumnStyle(SizeType.Percent, 100));
            _fields = new TextBox[labels.Length];
            for (int i = 0; i < labels.Length; i++)
            {
                layout.RowStyles.Add(new RowStyle(SizeType.Absolute, 38));
                layout.Controls.Add(new Label { Text = labels[i], TextAlign = ContentAlignment.MiddleLeft, Dock = DockStyle.Fill, ForeColor = Color.FromArgb(66, 82, 98) }, 0, i);
                _fields[i] = new TextBox { Dock = DockStyle.Fill, BorderStyle = BorderStyle.FixedSingle, Text = initial != null && i < initial.Length ? initial[i] : "" };
                layout.Controls.Add(_fields[i], 1, i);
            }
            var buttons = new FlowLayoutPanel { FlowDirection = FlowDirection.RightToLeft, Dock = DockStyle.Fill };
            var save = new Button { Text = "Guardar", DialogResult = DialogResult.OK, Width = 92, Height = 30, BackColor = Color.FromArgb(36, 198, 217), FlatStyle = FlatStyle.Flat };
            var cancel = new Button { Text = "Cancelar", DialogResult = DialogResult.Cancel, Width = 92, Height = 30 };
            buttons.Controls.Add(save); buttons.Controls.Add(cancel); layout.Controls.Add(buttons, 0, labels.Length); layout.SetColumnSpan(buttons, 2); Controls.Add(layout); AcceptButton = save; CancelButton = cancel;
        }
    }
}
