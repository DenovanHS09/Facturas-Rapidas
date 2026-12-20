using System;
using System.Globalization;

namespace FacturasRapidas.Windows
{
    internal sealed class LineAmounts
    {
        public decimal Subtotal { get; private set; }
        public decimal Surcharge { get; private set; }
        public decimal Total { get { return Subtotal + Surcharge; } }
        public LineAmounts(decimal subtotal, decimal surcharge)
        {
            Subtotal = Decimal.Round(subtotal, 2, MidpointRounding.AwayFromZero);
            Surcharge = Decimal.Round(surcharge, 2, MidpointRounding.AwayFromZero);
        }
    }

    internal static class BillingRules
    {
        public static decimal Parse(string value, string field)
        {
            decimal parsed;
            if (!Decimal.TryParse((value ?? "").Trim().Replace(',', '.'), NumberStyles.Number, CultureInfo.InvariantCulture, out parsed))
                throw new ArgumentException(field + ": introduce un número válido.");
            return parsed;
        }

        public static LineAmounts Calculate(decimal quantity, decimal unitPrice, decimal surchargePercent, bool roundUnitPrice)
        {
            if (quantity <= 0) throw new ArgumentOutOfRangeException("quantity", "La cantidad debe ser mayor que cero.");
            if (unitPrice < 0 || surchargePercent < 0) throw new ArgumentOutOfRangeException("unitPrice", "Precio y recargo no pueden ser negativos.");
            var price = roundUnitPrice ? Decimal.Round(unitPrice, 2, MidpointRounding.AwayFromZero) : unitPrice;
            var subtotal = Decimal.Round(quantity * price, 2, MidpointRounding.AwayFromZero);
            var surcharge = Decimal.Round(subtotal * surchargePercent / 100m, 2, MidpointRounding.AwayFromZero);
            return new LineAmounts(subtotal, surcharge);
        }

        public static string Store(decimal value) { return value.ToString(CultureInfo.InvariantCulture); }
        public static string Money(decimal value) { return Decimal.Round(value, 2, MidpointRounding.AwayFromZero).ToString("0.00", CultureInfo.InvariantCulture); }
    }
}
