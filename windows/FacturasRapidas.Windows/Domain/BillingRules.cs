using System;
using System.Globalization;

namespace FacturasRapidas.Windows.Domain
{
    public sealed class LineAmounts
    {
        public decimal Base { get; private set; }
        public decimal Surcharge { get; private set; }
        public decimal Total { get { return Base + Surcharge; } }

        public LineAmounts(decimal amount, decimal surcharge)
        {
            Base = Decimal.Round(amount, 2, MidpointRounding.AwayFromZero);
            Surcharge = Decimal.Round(surcharge, 2, MidpointRounding.AwayFromZero);
        }
    }

    public static class BillingRules
    {
        public static decimal Parse(string value, string fieldName)
        {
            decimal result;
            var normalized = (value ?? "").Trim().Replace(',', '.');
            if (!Decimal.TryParse(normalized, NumberStyles.Number, CultureInfo.InvariantCulture, out result))
                throw new ArgumentException(fieldName + ": introduce un número válido.");
            return result;
        }

        public static decimal Price(decimal value, bool roundToTwoDecimals)
        {
            if (value < 0) throw new ArgumentOutOfRangeException("value", "El precio no puede ser negativo.");
            return roundToTwoDecimals ? Decimal.Round(value, 2, MidpointRounding.AwayFromZero) : value;
        }

        public static LineAmounts CalculateLine(decimal quantity, decimal unitPrice, decimal surchargePercent, bool roundUnitPrice)
        {
            if (quantity <= 0) throw new ArgumentOutOfRangeException("quantity", "La cantidad debe ser mayor que cero.");
            if (surchargePercent < 0) throw new ArgumentOutOfRangeException("surchargePercent", "El recargo no puede ser negativo.");
            var price = Price(unitPrice, roundUnitPrice);
            var subtotal = Decimal.Round(quantity * price, 2, MidpointRounding.AwayFromZero);
            var surcharge = Decimal.Round(subtotal * surchargePercent / 100m, 2, MidpointRounding.AwayFromZero);
            return new LineAmounts(subtotal, surcharge);
        }

        public static string Store(decimal value)
        {
            return value.ToString(CultureInfo.InvariantCulture);
        }

        public static string Money(decimal value)
        {
            return Decimal.Round(value, 2, MidpointRounding.AwayFromZero).ToString("0.00", CultureInfo.InvariantCulture);
        }
    }
}
