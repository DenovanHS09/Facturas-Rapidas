using System;
using System.Drawing;
using System.Windows.Forms;
using FacturasRapidas.Windows.Data;

namespace FacturasRapidas.Windows
{
    internal sealed class SettingsForm : Form
    {
        private readonly ComboBox _theme=new ComboBox();
        private readonly ComboBox _fontColor=new ComboBox();
        private readonly ComboBox _dateFormat=new ComboBox();
        private readonly CheckBox _roundPrices=new CheckBox();
        private readonly Database _db;

        public bool RoundPrices { get { return _roundPrices.Checked; } }
        public string ThemeMode { get { return Convert.ToString(_theme.SelectedItem); } }
        public string FontColor { get { return Convert.ToString(_fontColor.SelectedItem); } }
        public string DateFormat { get { return Convert.ToString(_dateFormat.SelectedItem); } }

        public SettingsForm(Database db,bool roundPrices,string theme,string fontColor,string dateFormat)
        {
            _db=db;Text="Configuración";StartPosition=FormStartPosition.CenterParent;Width=620;Height=520;FormBorderStyle=FormBorderStyle.FixedDialog;MaximizeBox=false;MinimizeBox=false;Font=new Font("Segoe UI",9F);BackColor=Color.FromArgb(245,248,250);
            var root=new TableLayoutPanel{Dock=DockStyle.Fill,Padding=new Padding(22),ColumnCount=2,RowCount=7};
            root.ColumnStyles.Add(new ColumnStyle(SizeType.Absolute,210));root.ColumnStyles.Add(new ColumnStyle(SizeType.Percent,100));
            Add(root,"Tema de la aplicación",_theme,0);_theme.Items.AddRange(new object[]{"adaptivo","claro","oscuro"});_theme.DropDownStyle=ComboBoxStyle.DropDownList;_theme.SelectedItem=theme;
            _roundPrices.Text="Redondear precios de productos a dos decimales";_roundPrices.Checked=roundPrices;_roundPrices.Dock=DockStyle.Fill;root.Controls.Add(_roundPrices,0,1);root.SetColumnSpan(_roundPrices,2);
            Add(root,"Color de fuente PDF",_fontColor,2);_fontColor.Items.AddRange(new object[]{"negro","azul","gris"});_fontColor.DropDownStyle=ComboBoxStyle.DropDownList;_fontColor.SelectedItem=fontColor;
            Add(root,"Formato de fecha PDF",_dateFormat,3);_dateFormat.Items.AddRange(new object[]{"dd/MM/yyyy","yyyy-MM-dd","MM/dd/yyyy"});_dateFormat.DropDownStyle=ComboBoxStyle.DropDownList;_dateFormat.SelectedItem=dateFormat;
            var layout=new Button{Text="Ubicación y tamaño de firma y cuño",Dock=DockStyle.Fill,Height=38};layout.Click+=delegate{using(var editor=new PdfLayoutEditorForm(_db))editor.ShowDialog(this);};root.Controls.Add(layout,0,4);root.SetColumnSpan(layout,2);
            var hint=new Label{Text="El tema visual se actualiza al guardar. Las opciones de color y fecha se aplican a los documentos PDF.",Dock=DockStyle.Fill,ForeColor=Color.DimGray};root.Controls.Add(hint,0,5);root.SetColumnSpan(hint,2);
            var buttons=new FlowLayoutPanel{Dock=DockStyle.Fill,FlowDirection=FlowDirection.RightToLeft};var ok=new Button{Text="Guardar",DialogResult=DialogResult.OK,Width=100};ok.Click+=delegate{MaterialYouTheme.SetMode(ThemeMode);};var cancel=new Button{Text="Cancelar",DialogResult=DialogResult.Cancel,Width=100};buttons.Controls.Add(ok);buttons.Controls.Add(cancel);root.Controls.Add(buttons,0,6);root.SetColumnSpan(buttons,2);Controls.Add(root);AcceptButton=ok;CancelButton=cancel;
        }

        private static void Add(TableLayoutPanel root,string label,Control field,int row)
        {
            root.Controls.Add(new Label{Text=label,Dock=DockStyle.Fill,TextAlign=ContentAlignment.MiddleLeft},0,row);
            field.Dock=DockStyle.Fill;root.Controls.Add(field,1,row);
        }
    }
}