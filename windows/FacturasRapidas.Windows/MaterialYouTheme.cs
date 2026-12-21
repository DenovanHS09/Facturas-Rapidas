using System;
using System.Collections.Generic;
using System.Drawing;
using System.Drawing.Drawing2D;
using System.Windows.Forms;

namespace FacturasRapidas.Windows
{
    // Lightweight Material You-inspired WinForms theme. No external UI dependency:
    // keeps the Windows 7 SP1 / .NET Framework 4.8 x86 target intact.
    internal static class MaterialYouTheme
    {
        private static readonly HashSet<Form> Attached = new HashSet<Form>();
        private static readonly HashSet<Control> Rounded = new HashSet<Control>();
        private static readonly HashSet<Control> Outlined = new HashSet<Control>();
        private static readonly HashSet<Control> Hooked = new HashSet<Control>();
        private static readonly HashSet<DataGridView> StyledGrids = new HashSet<DataGridView>();
        // Reuse GDI font instances instead of allocating a new Font on every theme refresh.
        // Cached fonts live for the process lifetime and are intentionally not disposed while controls use them.
        private static readonly Dictionary<string, Font> FontCache = new Dictionary<string, Font>();
        private static string _mode = "adaptivo";
        private static bool _dark;
        private static string _accentName = "cian";

        private static Font ThemeFont(float size, FontStyle style)
        {
            string key = size.ToString(System.Globalization.CultureInfo.InvariantCulture) + "|" + (int)style;
            Font font;
            if (!FontCache.TryGetValue(key, out font))
            {
                font = new Font("Segoe UI", size, style, GraphicsUnit.Point);
                FontCache.Add(key, font);
            }
            return font;
        }

        private static Color Background { get { return _dark ? Color.FromArgb(24, 31, 42) : Color.FromArgb(246, 247, 251); } }
        private static Color Surface { get { return _dark ? Color.FromArgb(35, 44, 58) : Color.FromArgb(255, 255, 255); } }
        private static Color SurfaceAlt { get { return _dark ? Color.FromArgb(45, 56, 71) : Color.FromArgb(239, 243, 248); } }
        private static Color Ink { get { return _dark ? Color.FromArgb(235, 239, 246) : Color.FromArgb(31, 41, 55); } }
        private static Color Muted { get { return _dark ? Color.FromArgb(167, 180, 196) : Color.FromArgb(104, 116, 132); } }
        private static Color Accent { get { return AccentColor(_accentName); } }
        private static Color AccentSoft { get { var a = Accent; return _dark ? Color.FromArgb((a.R + 24) / 2, (a.G + 31) / 2, (a.B + 42) / 2) : Color.FromArgb((a.R + 255) / 2, (a.G + 255) / 2, (a.B + 255) / 2); } }
        private static Color Border { get { return _dark ? Color.FromArgb(65, 78, 96) : Color.FromArgb(222, 228, 236); } }

        public static void Initialize(string mode)
        {
            _mode = String.IsNullOrWhiteSpace(mode) ? "adaptivo" : mode.Trim().ToLowerInvariant();
            _dark = _mode == "oscuro" || (_mode == "adaptivo" && SystemColors.Window.GetBrightness() < 0.48F);
            Application.Idle += RefreshOpenForms;
        }

        public static void SetAccent(string accentName)
        {
            _accentName = String.IsNullOrWhiteSpace(accentName) ? "cian" : accentName.Trim().ToLowerInvariant();
            foreach (Form form in Application.OpenForms)
                if (form != null && !form.IsDisposed) Apply(form);
        }

        private static Color AccentColor(string name)
        {
            switch ((name ?? "cian").ToLowerInvariant())
            {
                case "violeta": return Color.FromArgb(125, 105, 245);
                case "azul": return Color.FromArgb(66, 133, 244);
                case "verde": return Color.FromArgb(46, 160, 110);
                case "naranja": return Color.FromArgb(235, 139, 52);
                case "rosa": return Color.FromArgb(218, 91, 157);
                default: return Color.FromArgb(36, 198, 217);
            }
        }

        public static void SetMode(string mode)
        {
            _mode = String.IsNullOrWhiteSpace(mode) ? "adaptivo" : mode.Trim().ToLowerInvariant();
            _dark = _mode == "oscuro" || (_mode == "adaptivo" && SystemColors.Window.GetBrightness() < 0.48F);
            foreach (Form form in Application.OpenForms)
                if (form != null && !form.IsDisposed) Apply(form);
        }

        private static void RefreshOpenForms(object sender, EventArgs e)
        {
            foreach (Form form in Application.OpenForms)
                if (form != null && !form.IsDisposed && !Attached.Contains(form))
                    Attach(form);
        }

        private static void Attach(Form form)
        {
            Attached.Add(form);
            form.ControlAdded += OnControlAdded;
            form.Disposed += delegate { DetachTree(form); Attached.Remove(form); };
            Apply(form);
        }

        private static void OnControlAdded(object sender, ControlEventArgs e)
        {
            ApplyControl(e.Control);
        }
        private static void DetachTree(Control control)
        {
            if (control == null) return;
            foreach (Control child in control.Controls) DetachTree(child);
            Hooked.Remove(control);
            Rounded.Remove(control);
            Outlined.Remove(control);
            if (control is DataGridView) StyledGrids.Remove((DataGridView)control);
        }


        private static void Apply(Form form)
        {
            form.BackColor = Background;
            form.ForeColor = Ink;
            if (form.Font == null || form.Font.Name != "Segoe UI")
                form.Font = ThemeFont(9F, FontStyle.Regular);
            ApplyChildren(form);
        }

        private static void ApplyChildren(Control parent)
        {
            if (Hooked.Add(parent)) parent.ControlAdded += OnControlAdded;
            foreach (Control child in parent.Controls) ApplyControl(child);
        }

        private static void ApplyControl(Control c)
        {
            if (c == null) return;
            if (Hooked.Add(c)) c.ControlAdded += OnControlAdded;
            if (c is DataGridView)
            {
                StyleGrid((DataGridView)c);
            }
            else if (c is Button)
            {
                var b = (Button)c;
                bool navigationItem = b.Tag is string;
                bool wasActive = navigationItem && b.Font != null && b.Font.Bold;
                b.FlatStyle = FlatStyle.Flat;
                b.FlatAppearance.BorderColor = Border;
                b.FlatAppearance.BorderSize = 1;
                b.UseCompatibleTextRendering = true;
                b.Padding = new Padding(8, 2, 8, 2);
                b.Font = ThemeFont(9.5F, b.Font != null && b.Font.Bold ? FontStyle.Bold : FontStyle.Regular);
                b.FlatAppearance.MouseOverBackColor = AccentSoft;
                b.FlatAppearance.MouseDownBackColor = Accent;
                if (navigationItem)
                {
                    b.BackColor = wasActive ? Accent : (_dark ? Color.FromArgb(17, 27, 39) : Color.FromArgb(24, 34, 46));
                    b.ForeColor = wasActive ? Color.FromArgb(12, 45, 53) : Color.FromArgb(226, 234, 243);
                    b.FlatAppearance.BorderSize = 0;
                    b.FlatAppearance.MouseOverBackColor = _dark ? Color.FromArgb(55, 69, 86) : Color.FromArgb(52, 70, 88);
                    b.Font = ThemeFont(9.5F, wasActive ? FontStyle.Bold : FontStyle.Regular);
                }
                else if (b.DialogResult == DialogResult.OK || IsPrimaryText(b.Text))
                {
                    b.BackColor = Accent; b.ForeColor = Color.FromArgb(12, 45, 53);
                    b.FlatAppearance.BorderColor = Accent;
                    b.FlatAppearance.BorderSize = 1;
                    b.Font = ThemeFont(10F, FontStyle.Bold);
                }
                else
                {
                    b.BackColor = SurfaceAlt; b.ForeColor = Ink;
                    b.FlatAppearance.BorderColor = Border;
                    b.FlatAppearance.BorderSize = 1;
                }
                b.Cursor = Cursors.Hand;
                ApplyRounded(b, navigationItem ? 16 : 10);
            }
            else if (c is TextBox)
            {
                c.BackColor = Surface; c.ForeColor = Ink;
                ((TextBox)c).BorderStyle = BorderStyle.FixedSingle;
            }
            else if (c is ComboBox)
            {
                c.BackColor = Surface; c.ForeColor = Ink;
                ((ComboBox)c).FlatStyle = FlatStyle.Flat;
            }
            else if (c is RadioButton && ((RadioButton)c).Appearance == Appearance.Button)
            {
                var option = (RadioButton)c;
                option.FlatStyle = FlatStyle.Flat;
                option.FlatAppearance.BorderSize = option.Checked ? 2 : 1;
                option.FlatAppearance.BorderColor = option.Checked ? Accent : Border;
                option.BackColor = option.Checked ? AccentSoft : SurfaceAlt;
                option.ForeColor = Ink;
                option.Font = ThemeFont(9F, option.Checked ? FontStyle.Bold : FontStyle.Regular);
                ApplyRounded(option, 14);
            }
            else if (c is CheckBox || c is RadioButton)
            {
                c.ForeColor = Ink; c.BackColor = Color.Transparent;
                c.Font = ThemeFont(9F, c.Font.Bold ? FontStyle.Bold : FontStyle.Regular);
            }
            else if (c is DateTimePicker || c is NumericUpDown || c is ListBox || c is CheckedListBox)
            {
                c.BackColor = Surface; c.ForeColor = Ink;
                if (c is ListBox) ((ListBox)c).BorderStyle = BorderStyle.FixedSingle;
            }
            else if (c is LinkLabel)
            {
                c.BackColor = Color.Transparent; c.ForeColor = Accent;
                ((LinkLabel)c).ActiveLinkColor = Accent; ((LinkLabel)c).LinkColor = Accent; ((LinkLabel)c).VisitedLinkColor = Accent;
            }
            else if (c is GroupBox)
            {
                c.BackColor = Surface; c.ForeColor = Ink;
                c.Font = new Font("Segoe UI", 9F, FontStyle.Bold);
            }
            else if (c is SplitContainer)
            {
                c.BackColor = Background; c.ForeColor = Ink;
                ((SplitContainer)c).Panel1.BackColor = Surface; ((SplitContainer)c).Panel2.BackColor = Surface;
            }
            else if (c is TabControl)
            {
                c.BackColor = Background; c.ForeColor = Ink;
                foreach (TabPage page in ((TabControl)c).TabPages)
                { page.BackColor = Surface; page.ForeColor = Ink; ApplyChildren(page); }
            }
            else if (c is Label)
            {
                c.ForeColor = c.Parent is Panel && c.Parent.Dock == DockStyle.Left ? Color.White : (IsMutedLabel((Label)c) ? Muted : Ink);
                if (c.BackColor != Color.Transparent) c.BackColor = Color.Transparent;
            }
            else if (c is Panel || c is GroupBox || c is TableLayoutPanel || c is FlowLayoutPanel)
            {
                bool navigation = c is Panel && c.Dock == DockStyle.Left && c.Width >= 88 && c.Width <= 260;
                bool navigationMenu = c is FlowLayoutPanel && c.Parent is Panel && c.Parent.Dock == DockStyle.Left;
                if (c.BackColor != Color.Transparent && c.BackColor != Color.Empty)
                    c.BackColor = (navigation || navigationMenu) ? (_dark ? Color.FromArgb(17, 27, 39) : Color.FromArgb(24, 34, 46)) : Surface;
                c.ForeColor = (navigation || navigationMenu) ? Color.White : Ink;
            }
            else
            {
                c.ForeColor = Ink;
            }
            if (c is Panel && c.Dock != DockStyle.Fill && c.Dock != DockStyle.Left) { ApplyRounded(c, 16); ApplyOutline(c); }
            ApplyChildren(c);
        }

        private static void ApplyOutline(Control control)
        {
            if (!Outlined.Add(control)) return;
            control.Paint += delegate(object sender, PaintEventArgs e)
            {
                if (control.Width < 5 || control.Height < 5) return;
                e.Graphics.SmoothingMode = SmoothingMode.AntiAlias;
                int radius = Math.Min(16, Math.Min(control.Width, control.Height) / 3);
                int diameter = radius * 2;
                using (var path = new GraphicsPath())
                using (var pen = new Pen(Border, 1F))
                {
                    path.AddArc(0, 0, diameter, diameter, 180, 90);
                    path.AddArc(control.Width - diameter - 1, 0, diameter, diameter, 270, 90);
                    path.AddArc(control.Width - diameter - 1, control.Height - diameter - 1, diameter, diameter, 0, 90);
                    path.AddArc(0, control.Height - diameter - 1, diameter, diameter, 90, 90);
                    path.CloseFigure();
                    e.Graphics.DrawPath(pen, path);
                }
            };
        }

        private static void ApplyRounded(Control control, int radius)
        {
            if (control.Width < 4 || control.Height < 4) return;
            if (Rounded.Add(control)) control.Resize += delegate { ApplyRounded(control, radius); };
            int d = Math.Min(radius * 2, Math.Min(control.Width, control.Height));
            using (var path = new GraphicsPath())
            {
                path.AddArc(0, 0, d, d, 180, 90);
                path.AddArc(control.Width - d - 1, 0, d, d, 270, 90);
                path.AddArc(control.Width - d - 1, control.Height - d - 1, d, d, 0, 90);
                path.AddArc(0, control.Height - d - 1, d, d, 90, 90);
                path.CloseFigure();
                var previous = control.Region;
                control.Region = new Region(path);
                if (previous != null) previous.Dispose();
            }
        }

        private static bool IsPrimaryText(string text)
        {
            if (String.IsNullOrEmpty(text)) return false;
            string t = text.ToLowerInvariant();
            return t.Contains("guardar") || t.Contains("crear ") || t.Contains("＋ nuevo") || t.Contains("nuevo ");
        }

        private static bool IsMutedLabel(Label label)
        {
            return label.Font != null && label.Font.Size < 10F;
        }

        private static void TuneGridColumns(DataGridView grid)
        {
            foreach (DataGridViewColumn column in grid.Columns)
            {
                var heading = (column.HeaderText ?? "").ToLowerInvariant();
                if (heading.Contains("cliente") || heading.Contains("descrip") || heading.Contains("nombre") || heading.Contains("producto"))
                { column.FillWeight = 155; column.MinimumWidth = 125; }
                else if (heading.Contains("fecha") || heading.Contains("vence") || heading.Contains("issuedate"))
                { column.FillWeight = 78; column.MinimumWidth = 82; }
                else if (heading.Contains("total") || heading.Contains("importe") || heading.Contains("precio") || heading.Contains("recargo"))
                { column.FillWeight = 82; column.MinimumWidth = 76; }
                else if (heading.Contains("estado") || heading.Contains("status") || heading.Contains("unidad") || heading == "um")
                { column.FillWeight = 72; column.MinimumWidth = 68; }
                else if (heading.Contains("número") || heading.Contains("numero") || heading.Contains("código") || heading.Contains("codigo") || heading.Contains("taxcode") || heading == "code")
                { column.FillWeight = 92; column.MinimumWidth = 82; }
                else
                { column.FillWeight = 100; column.MinimumWidth = 76; }
            }
        }

        private static void StyleGrid(DataGridView g)
        {
            if (StyledGrids.Add(g)) g.DataBindingComplete += delegate { TuneGridColumns(g); };
            TuneGridColumns(g);
            g.BackgroundColor = Surface;
            g.GridColor = Border;
            g.ForeColor = Ink;
            g.RowHeadersVisible = false;
            g.ColumnHeadersHeight = Math.Max(g.ColumnHeadersHeight, 38);
            g.RowTemplate.Height = Math.Max(g.RowTemplate.Height, 34);
            foreach (DataGridViewRow row in g.Rows) if (!row.IsNewRow) row.Height = Math.Max(row.Height, 34);
            g.AutoSizeRowsMode = DataGridViewAutoSizeRowsMode.None;
            g.BorderStyle = BorderStyle.None;
            g.EnableHeadersVisualStyles = false;
            g.ColumnHeadersDefaultCellStyle.BackColor = SurfaceAlt;
            g.ColumnHeadersDefaultCellStyle.ForeColor = Ink;
            g.ColumnHeadersDefaultCellStyle.SelectionBackColor = SurfaceAlt;
            g.ColumnHeadersDefaultCellStyle.SelectionForeColor = Ink;
            g.ColumnHeadersDefaultCellStyle.Font = new Font("Segoe UI", 9F, FontStyle.Bold);
            g.DefaultCellStyle.BackColor = Surface;
            g.DefaultCellStyle.ForeColor = Ink;
            g.DefaultCellStyle.SelectionBackColor = AccentSoft;
            g.DefaultCellStyle.SelectionForeColor = Ink;
            g.DefaultCellStyle.Padding = new Padding(5, 2, 5, 2);
            g.DefaultCellStyle.Font = new Font("Segoe UI", 9F, FontStyle.Regular);
            g.ColumnHeadersDefaultCellStyle.Padding = new Padding(6, 3, 6, 3);
            g.AlternatingRowsDefaultCellStyle.BackColor = _dark ? Color.FromArgb(39, 49, 64) : Color.FromArgb(248, 250, 253);
            g.AlternatingRowsDefaultCellStyle.ForeColor = Ink;
            g.RowHeadersDefaultCellStyle.BackColor = SurfaceAlt;
            g.RowHeadersDefaultCellStyle.ForeColor = Ink;
        }
    }
}