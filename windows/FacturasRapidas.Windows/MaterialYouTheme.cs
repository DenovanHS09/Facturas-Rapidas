using System;
using System.Collections.Generic;
using System.Drawing;
using System.Windows.Forms;
using Material3.Core;
using Material3.WinForms.Controls;
using Material3.WinForms.Theming;
using Material3.WinForms.Typography;

namespace FacturasRapidas.Windows
{
    // Material 3 theme bridge. Native WinForms controls remain available for compatibility,
    // while interactive surfaces use the owner-drawn Material 3 controls.
    internal static class MaterialYouTheme
    {
        private static readonly HashSet<Form> Attached = new HashSet<Form>();
        private static readonly HashSet<Control> Hooked = new HashSet<Control>();
        private static readonly HashSet<DataGridView> StyledGrids = new HashSet<DataGridView>();
        private static string _mode = "adaptivo";
        private static bool _dark;
        private static string _accentName = "cian";
        public static Color ScrollbarColor { get { return AccentColor(_accentName); } }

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

        public static void Initialize(string mode)
        {
            _mode = String.IsNullOrWhiteSpace(mode) ? "adaptivo" : mode.Trim().ToLowerInvariant();
            _dark = _mode == "oscuro" || (_mode == "adaptivo" && SystemColors.Window.GetBrightness() < 0.48F);
            FontManager.Initialize();
            TypeScale.SetFontFamily(FontManager.SansFamily, FontManager.SemiboldFamily);
            ApplyMaterialTheme();
            Application.Idle += RefreshOpenForms;
        }

        public static void SetAccent(string accentName)
        {
            _accentName = String.IsNullOrWhiteSpace(accentName) ? "cian" : accentName.Trim().ToLowerInvariant();
            ApplyMaterialTheme();
            RefreshForms();
        }

        public static void SetMode(string mode)
        {
            _mode = String.IsNullOrWhiteSpace(mode) ? "adaptivo" : mode.Trim().ToLowerInvariant();
            _dark = _mode == "oscuro" || (_mode == "adaptivo" && SystemColors.Window.GetBrightness() < 0.48F);
            ThemeManager.IsDark = _dark;
            RefreshForms();
        }

        public static void ApplyTo(Form form)
        {
            if (form == null || form.IsDisposed) return;
            if (Attached.Contains(form)) Apply(form);
            else Attach(form);
        }

        private static void ApplyMaterialTheme()
        {
            Color seed = AccentColor(_accentName);
            ThemeManager.Apply(MaterialTheme.FromSeed(Argb.FromArgb(seed.R, seed.G, seed.B)), _dark);
        }

        private static void RefreshForms()
        {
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
            if (control is DataGridView) StyledGrids.Remove((DataGridView)control);
        }

        private static void Apply(Form form)
        {
            form.BackColor = MaterialColors.Surface;
            form.ForeColor = MaterialColors.OnSurface;
            if (form.Font == null || !String.Equals(form.Font.Name, FontManager.SansFamily, StringComparison.OrdinalIgnoreCase))
                form.Font = TypeScale.BodyMedium;
            ApplyChildren(form);
        }

        private static void ApplyChildren(Control parent)
        {
            if (Hooked.Add(parent)) parent.ControlAdded += OnControlAdded;
            foreach (Control child in parent.Controls) ApplyControl(child);
        }

        private static void ApplyControl(Control control)
        {
            if (control == null) return;
            if (Hooked.Add(control)) control.ControlAdded += OnControlAdded;

            if (control is DataGridView)
            {
                StyleGrid((DataGridView)control);
            }
            else if (control is MaterialButton)
            {
                var button = (MaterialButton)control;
                // Compact, restrained M3 geometry instead of the library's pill-shaped default.
                button.CornerRadius = 8;
                button.ButtonHeight = 34;
                if (button.Height > 38) button.Height = 36;
            }
            else if (control is Button)
            {
                var button = (Button)control;
                button.FlatStyle = FlatStyle.Flat;
                button.FlatAppearance.BorderSize = 0;
                button.BackColor = Color.Transparent;
                button.ForeColor = MaterialColors.Primary;
                button.Cursor = Cursors.Hand;
            }
            else if (control is TextBox)
            {
                control.BackColor = MaterialColors.SurfaceContainerHighest;
                control.ForeColor = MaterialColors.OnSurface;
                string inputKey = (control.Name ?? "").ToLowerInvariant();
                bool monospacedInput = inputKey.Contains("number") || inputKey.Contains("date") ||
                    inputKey.Contains("code") || inputKey.Contains("price") || inputKey.Contains("quantity") ||
                    inputKey.Contains("amount") || inputKey.Contains("total");
                control.Font = monospacedInput
                    ? FontManager.CreateMonoFont(TypeScale.BodyMedium.Size)
                    : TypeScale.BodyMedium;
                ((TextBox)control).BorderStyle = BorderStyle.FixedSingle;
            }
            else if (control is ComboBox)
            {
                control.BackColor = MaterialColors.SurfaceContainerHighest;
                control.ForeColor = MaterialColors.OnSurface;
                control.Font = TypeScale.BodyMedium;
                ((ComboBox)control).FlatStyle = FlatStyle.Flat;
            }
            else if (control is CheckBox || control is RadioButton)
            {
                control.ForeColor = MaterialColors.OnSurface;
                control.BackColor = Color.Transparent;
                control.Font = TypeScale.BodyMedium;
            }
            else if (control is DateTimePicker || control is NumericUpDown || control is ListBox || control is CheckedListBox)
            {
                control.BackColor = MaterialColors.SurfaceContainerHighest;
                control.ForeColor = MaterialColors.OnSurface;
                control.Font = TypeScale.BodyMedium;
                if (control is ListBox) ((ListBox)control).BorderStyle = BorderStyle.FixedSingle;
            }
            else if (control is LinkLabel)
            {
                control.BackColor = Color.Transparent;
                control.ForeColor = MaterialColors.Primary;
                ((LinkLabel)control).ActiveLinkColor = MaterialColors.Primary;
                ((LinkLabel)control).LinkColor = MaterialColors.Primary;
                ((LinkLabel)control).VisitedLinkColor = MaterialColors.Primary;
            }
            else if (control is GroupBox)
            {
                control.BackColor = MaterialColors.Surface;
                control.ForeColor = MaterialColors.OnSurface;
            }
            else if (control is SplitContainer)
            {
                control.BackColor = MaterialColors.Surface;
                control.ForeColor = MaterialColors.OnSurface;
                ((SplitContainer)control).Panel1.BackColor = MaterialColors.Surface;
                ((SplitContainer)control).Panel2.BackColor = MaterialColors.Surface;
            }
            else if (control is TabControl)
            {
                control.BackColor = MaterialColors.Surface;
                control.ForeColor = MaterialColors.OnSurface;
                foreach (TabPage page in ((TabControl)control).TabPages)
                {
                    page.BackColor = MaterialColors.Surface;
                    page.ForeColor = MaterialColors.OnSurface;
                    ApplyChildren(page);
                }
            }
            else if (control is Label)
            {
                var label = (Label)control;
                control.ForeColor = control.Parent is Panel && control.Parent.Dock == DockStyle.Left
                    ? MaterialColors.OnSurface
                    : (label.Font != null && label.Font.Size < 10F ? MaterialColors.OnSurfaceVariant : MaterialColors.OnSurface);
                if (label.Font != null && !String.Equals(label.Font.Name, FontManager.SansFamily, StringComparison.OrdinalIgnoreCase))
                    label.Font = FontManager.CreateFont(label.Font.Size, label.Font.Style);
                if (control.BackColor != Color.Transparent) control.BackColor = Color.Transparent;
            }
            else if (control is MaterialCard)
            {
                // MaterialCard owns its fill, outline and rounded geometry.
            }
            else if (control is Panel || control is TableLayoutPanel || control is FlowLayoutPanel)
            {
                bool navigation = control is Panel && control.Dock == DockStyle.Left && control.Width >= 70 && control.Width <= 260;
                bool navigationMenu = control is FlowLayoutPanel && control.Parent is Panel && control.Parent.Dock == DockStyle.Left;
                control.BackColor = navigation || navigationMenu
                    ? MaterialColors.SurfaceContainer
                    : (control.BackColor == Color.Transparent ? Color.Transparent : MaterialColors.Surface);
                control.ForeColor = MaterialColors.OnSurface;
            }
            else
            {
                control.ForeColor = MaterialColors.OnSurface;
            }

            ApplyChildren(control);
        }

        private static void StyleGrid(DataGridView grid)
        {
            if (StyledGrids.Add(grid))
            {
                grid.DataBindingComplete += delegate { TuneGridColumns(grid); };
                grid.Resize += delegate { TuneGridColumns(grid); };
            }

            TuneGridColumns(grid);
            grid.BackgroundColor = MaterialColors.Surface;
            grid.GridColor = MaterialColors.OutlineVariant;
            grid.ForeColor = MaterialColors.OnSurface;
            grid.BorderStyle = BorderStyle.None;
            grid.EnableHeadersVisualStyles = false;
            grid.ColumnHeadersHeight = 36;
            grid.RowTemplate.Height = 34;
            grid.ColumnHeadersDefaultCellStyle.BackColor = MaterialColors.SurfaceContainer;
            grid.ColumnHeadersDefaultCellStyle.ForeColor = MaterialColors.OnSurface;
            grid.ColumnHeadersDefaultCellStyle.Font = TypeScale.LabelLarge;
            grid.DefaultCellStyle.BackColor = MaterialColors.Surface;
            grid.DefaultCellStyle.ForeColor = MaterialColors.OnSurface;
            grid.DefaultCellStyle.Font = TypeScale.BodyMedium;
            foreach (DataGridViewColumn column in grid.Columns)
            {
                string key = ((column.Name ?? "") + " " + (column.HeaderText ?? "")).ToLowerInvariant();
                if (key.Contains("cantidad") || key.Contains("quantity") || key.Contains("precio") ||
                    key.Contains("price") || key.Contains("importe") || key.Contains("total") ||
                    key.Contains("recargo") || key.Contains("surcharge") || key.Contains("código") ||
                    key.Contains("codigo") || key.Contains("número") || key.Contains("numero") ||
                    key.Contains("reference") || key.Contains("referencia"))
                    column.DefaultCellStyle.Font = FontManager.CreateMonoFont(TypeScale.BodyMedium.Size);
            }
            grid.DefaultCellStyle.SelectionBackColor = MaterialColors.PrimaryContainer;
            grid.DefaultCellStyle.SelectionForeColor = MaterialColors.OnPrimaryContainer;
            grid.AlternatingRowsDefaultCellStyle.BackColor = MaterialColors.SurfaceContainerLow;
        }

        private static void TuneGridColumns(DataGridView grid)
        {
            bool compact = grid.ClientSize.Width < 680;
            foreach (DataGridViewColumn column in grid.Columns)
            {
                string heading = (column.HeaderText ?? "").ToLowerInvariant();
                if (heading.Contains("cliente") || heading.Contains("descrip") || heading.Contains("nombre") || heading.Contains("producto"))
                { column.FillWeight = compact ? 125 : 155; column.MinimumWidth = compact ? 88 : 125; }
                else if (heading.Contains("fecha") || heading.Contains("vence") || heading.Contains("issuedate"))
                { column.FillWeight = compact ? 70 : 78; column.MinimumWidth = compact ? 72 : 82; }
                else if (heading.Contains("total") || heading.Contains("importe") || heading.Contains("precio") || heading.Contains("recargo"))
                { column.FillWeight = compact ? 70 : 82; column.MinimumWidth = compact ? 62 : 76; }
                else if (heading.Contains("estado") || heading.Contains("status") || heading.Contains("unidad") || heading == "um")
                { column.FillWeight = compact ? 62 : 72; column.MinimumWidth = compact ? 52 : 68; }
                else if (heading.Contains("número") || heading.Contains("numero") || heading.Contains("código") || heading.Contains("codigo") || heading.Contains("taxcode") || heading == "code")
                { column.FillWeight = compact ? 76 : 92; column.MinimumWidth = compact ? 60 : 82; }
                else
                { column.FillWeight = compact ? 72 : 100; column.MinimumWidth = compact ? 56 : 76; }
            }
        }
    }
}
