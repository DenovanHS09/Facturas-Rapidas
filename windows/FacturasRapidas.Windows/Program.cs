using System;
using System.Data;
using System.Windows.Forms;
using FacturasRapidas.Windows.Data;

namespace FacturasRapidas.Windows
{
    internal static class Program
    {
        [STAThread]
        private static void Main(string[] args)
        {
            if (args != null && Array.Exists(args, a => String.Equals(a, "--self-test", StringComparison.OrdinalIgnoreCase)))
            {
                try { SelfTest.Run(); Environment.Exit(0); }
                catch (Exception ex) { Console.Error.WriteLine(ex); Environment.Exit(1); }
            }
            Application.EnableVisualStyles();
            Application.SetCompatibleTextRenderingDefault(false);
            string theme = "adaptivo";
            try
            {
                var settings = new Database().Query("SELECT value FROM desktop_settings WHERE key='theme_mode'");
                if (settings.Rows.Count > 0) theme = Convert.ToString(settings.Rows[0][0]);
            }
            catch { }
            MaterialYouTheme.Initialize(theme);
            var mainForm = new MainForm();
            MaterialYouTheme.ApplyTo(mainForm);
            Application.Run(mainForm);
        }
    }
}