using System;
using System.Windows.Forms;

namespace FacturasRapidas.Windows
{
    internal static class Program
    {
        [STAThread]
        private static void Main(string[] args)
        {
            if (args != null && Array.Exists(args, a => String.Equals(a, "--self-test", StringComparison.OrdinalIgnoreCase)))
            {
                try { SelfTest.Run(); Environment.ExitCode = 0; return; }
                catch (Exception ex) { Console.Error.WriteLine(ex); Environment.ExitCode = 1; return; }
            }
            Application.EnableVisualStyles();
            Application.SetCompatibleTextRenderingDefault(false);
            Application.Run(new MainForm());
        }
    }
}