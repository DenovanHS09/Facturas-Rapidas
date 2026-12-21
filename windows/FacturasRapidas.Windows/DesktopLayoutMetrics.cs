using System;

namespace FacturasRapidas.Windows
{
    /// <summary>
    /// Pure layout rules shared by the desktop shell and its automated tests.
    /// Keeps the WinForms interface usable on compact windows without changing business logic.
    /// </summary>
    internal static class DesktopLayoutMetrics
    {
        public static int NavigationWidth(int clientWidth)
        {
            if (clientWidth < 760) return 76;
            if (clientWidth < 1000) return 144;
            return 184;
        }

        public static int ContentPadding(int clientWidth)
        {
            return clientWidth < 760 ? 8 : 14;
        }

        public static int DashboardCardWidth(int availableWidth)
        {
            int width = Math.Max(148, availableWidth);
            int columns = Math.Max(1, Math.Min(5, (width + 12) / 202));
            int cardWidth = (width - ((columns - 1) * 12)) / columns;
            return Math.Max(148, Math.Min(220, cardWidth));
        }
    }
}
