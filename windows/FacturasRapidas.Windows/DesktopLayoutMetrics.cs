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

        public static int DashboardColumns(int availableWidth)
        {
            int width = Math.Max(132, availableWidth);
            return Math.Max(1, Math.Min(5, (width + 10) / 142));
        }

        public static int DashboardRows(int availableWidth, int itemCount)
        {
            if (itemCount <= 0) return 0;
            return (itemCount + DashboardColumns(availableWidth) - 1) / DashboardColumns(availableWidth);
        }

        public static int DashboardCardWidth(int availableWidth)
        {
            int width = Math.Max(132, availableWidth);
            int columns = DashboardColumns(width);
            return Math.Max(132, Math.Min(196, (width - ((columns - 1) * 10)) / columns));
        }

        public static int DashboardPanelHeight(int availableWidth, int itemCount)
        {
            const int cardHeight = 72;
            const int rowSpacing = 10;
            return DashboardRows(availableWidth, itemCount) * (cardHeight + rowSpacing) + 4;
        }
    }
}
