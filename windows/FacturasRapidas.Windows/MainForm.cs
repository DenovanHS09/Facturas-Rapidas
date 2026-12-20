using System.Drawing;
using System.Windows.Forms;

namespace FacturasRapidas.Windows
{
    public sealed class MainForm : Form
    {
        public MainForm()
        {
            Text = "Facturas Rápidas";
            StartPosition = FormStartPosition.CenterScreen;
            MinimumSize = new Size(900, 600);
            Size = new Size(1100, 720);
            Font = new Font("Segoe UI", 9F);
            BackColor = Color.FromArgb(246, 244, 250);

            var header = new Panel
            {
                Dock = DockStyle.Top,
                Height = 88,
                BackColor = Color.FromArgb(39, 18, 74),
                Padding = new Padding(24, 16, 24, 12)
            };

            var title = new Label
            {
                AutoSize = true,
                Text = "Facturas Rápidas",
                ForeColor = Color.White,
                Font = new Font("Segoe UI", 20F, FontStyle.Bold),
                Location = new Point(22, 12)
            };

            var subtitle = new Label
            {
                AutoSize = true,
                Text = "Gestión local de facturas, ofertas y C3",
                ForeColor = Color.FromArgb(224, 214, 245),
                Location = new Point(25, 52)
            };

            header.Controls.Add(title);
            header.Controls.Add(subtitle);

            var body = new TableLayoutPanel
            {
                Dock = DockStyle.Fill,
                Padding = new Padding(28),
                ColumnCount = 1,
                RowCount = 3,
                BackColor = BackColor
            };
            body.RowStyles.Add(new RowStyle(SizeType.AutoSize));
            body.RowStyles.Add(new RowStyle(SizeType.Percent, 100));
            body.RowStyles.Add(new RowStyle(SizeType.AutoSize));

            var welcome = new Label
            {
                AutoSize = true,
                Text = "Bienvenido",
                Font = new Font("Segoe UI", 18F, FontStyle.Bold),
                ForeColor = Color.FromArgb(35, 28, 48),
                Margin = new Padding(0, 0, 0, 18)
            };

            var notice = new Label
            {
                Dock = DockStyle.Fill,
                Text = "La base de escritorio para Windows está preparada.\r\n\r\n" +
                       "La primera versión priorizará Windows 7 SP1 de 32 bits y trabajará sin conexión. " +
                       "La gestión de documentos y el intercambio de respaldos se incorporarán por etapas.",
                Font = new Font("Segoe UI", 11F),
                ForeColor = Color.FromArgb(74, 66, 88),
                Padding = new Padding(20),
                BackColor = Color.White
            };

            var footer = new Label
            {
                AutoSize = true,
                Text = "Versión inicial de escritorio · Datos locales · Sin sincronización en línea",
                ForeColor = Color.FromArgb(100, 91, 112),
                Margin = new Padding(0, 16, 0, 0)
            };

            body.Controls.Add(welcome, 0, 0);
            body.Controls.Add(notice, 0, 1);
            body.Controls.Add(footer, 0, 2);

            Controls.Add(body);
            Controls.Add(header);
        }
    }
}
