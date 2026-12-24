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
            if (args != null && Array.Exists(args, a => String.Equals(a, "--startup-smoke-test", StringComparison.OrdinalIgnoreCase)))
            {
                try
                {
                    MaterialYouTheme.Initialize("adaptivo");
                    using (var smokeForm = new MainForm())
                    {
                        MaterialYouTheme.ApplyTo(smokeForm);
                        smokeForm.Show();
                        Application.DoEvents();
                        if (!smokeForm.IsHandleCreated || !smokeForm.Visible)
                            throw new InvalidOperationException("La ventana principal no llegó a mostrarse.");
                        if (!smokeForm.NavigationItemsLaidOut)
                            throw new InvalidOperationException("El menú lateral no mostró todas sus opciones durante la carga inicial.");

                        // Exercise the same resize path that previously left Windows 7 unresponsive.
                        foreach (var size in new[] {
                            new System.Drawing.Size(1100, 720),
                            new System.Drawing.Size(820, 600),
                            new System.Drawing.Size(600, 420),
                            new System.Drawing.Size(760, 520),
                            new System.Drawing.Size(1100, 720)
                        })
                        {
                            smokeForm.Size = size;
                            Application.DoEvents();
                            if (!smokeForm.NavigationItemsLaidOut)
                                throw new InvalidOperationException("El menú lateral perdió elementos al cambiar el tamaño de la ventana.");
                        }

                        smokeForm.Close();
                    }
                    Environment.Exit(0);
                }
                catch (Exception ex)
                {
                    Console.Error.WriteLine("Windows startup smoke test failed: " + ex);
                    Environment.Exit(1);
                }
            }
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