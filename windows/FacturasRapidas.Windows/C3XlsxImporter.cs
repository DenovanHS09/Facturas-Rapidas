using System;
using System.Collections.Generic;
using System.Globalization;
using System.IO;
using System.IO.Compression;
using System.Linq;
using System.Text.RegularExpressions;
using System.Xml.Linq;

namespace FacturasRapidas.Windows
{
    internal sealed class ImportedC3Invoice
    {
        public string C3Number { get; set; }
        public string IssueDate { get; set; }
        public string ClientName { get; set; }
        public string AccountCode { get; set; }
        public string ProductName { get; set; }
        public string ProductCode { get; set; }
        public string Unit { get; set; }
        public string Quantity { get; set; }
        public string UnitPrice { get; set; }
        public string Warehouse { get; set; }
        public string Comment { get; set; }
        public string SurchargePercent { get; set; }
    }

    /// <summary>Reads the same multi-sheet Versat C3 XLSX layout supported by Android.</summary>
    internal static class C3XlsxImporter
    {
        public static List<ImportedC3Invoice> Read(string path)
        {
            if (String.IsNullOrWhiteSpace(path) || !File.Exists(path))
                throw new FileNotFoundException("No se encontró el archivo C3 seleccionado.", path);

            var entries = new Dictionary<string, byte[]>(StringComparer.OrdinalIgnoreCase);
            using (var stream = File.OpenRead(path))
            using (var archive = new ZipArchive(stream, ZipArchiveMode.Read, false))
            {
                foreach (var entry in archive.Entries)
                {
                    if (String.IsNullOrEmpty(entry.Name)) continue;
                    using (var input = entry.Open())
                    using (var memory = new MemoryStream())
                    {
                        input.CopyTo(memory);
                        entries[entry.FullName] = memory.ToArray();
                    }
                }
            }

            List<string> shared = entries.ContainsKey("xl/sharedStrings.xml")
                ? ReadSharedStrings(entries["xl/sharedStrings.xml"]) : new List<string>();
            var sheets = entries.Keys
                .Where(x => Regex.IsMatch(x, @"^xl/worksheets/sheet\d+\.xml$", RegexOptions.IgnoreCase))
                .OrderBy(x => { var match = Regex.Match(x, @"sheet(\d+)\.xml$", RegexOptions.IgnoreCase); int n; return match.Success && Int32.TryParse(match.Groups[1].Value, out n) ? n : Int32.MaxValue; })
                .ToList();
            if (sheets.Count == 0) throw new InvalidDataException("El archivo no contiene hojas de facturas.");

            var result = new List<ImportedC3Invoice>();
            foreach (var sheet in sheets)
            {
                var cells = ReadSheet(entries[sheet], shared);
                bool threeColumn = String.Equals(Get(cells, "B1"), "Campo", StringComparison.OrdinalIgnoreCase)
                    && String.Equals(Get(cells, "C1"), "Valor", StringComparison.OrdinalIgnoreCase);
                var rows = cells.Keys.Select(x => Regex.Match(x, @"\d+").Value)
                    .Where(x => x.Length > 0).Select(x => Int32.Parse(x, CultureInfo.InvariantCulture)).Distinct().OrderBy(x => x);
                var fields = new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase);
                foreach (int row in rows)
                {
                    string key = Get(cells, (threeColumn ? "B" : "A") + row).Trim().TrimEnd(':').ToUpperInvariant();
                    string value = Get(cells, (threeColumn ? "C" : "B") + row).Trim();
                    if (key.Length > 0 && value.Length > 0) fields[key] = value;
                }
                string product = Field(fields, "PRODUCTO");
                if (String.IsNullOrWhiteSpace(product)) continue;
                var surchargeEntry = fields.FirstOrDefault(x => x.Key.StartsWith("RECARGO", StringComparison.OrdinalIgnoreCase));
                string surcharge = "0";
                if (!String.IsNullOrEmpty(surchargeEntry.Key))
                {
                    var labelPercent = Regex.Match(surchargeEntry.Key, @"RECARGO\s*([0-9]+(?:[.,][0-9]+)?)\s*%", RegexOptions.IgnoreCase);
                    string candidate = labelPercent.Success ? labelPercent.Groups[1].Value : surchargeEntry.Value.Replace("%", "").Replace(',', '.');
                    decimal parsed;
                    if (Decimal.TryParse(candidate, NumberStyles.Number, CultureInfo.InvariantCulture, out parsed)) surcharge = candidate;
                }
                var quantityEntry = fields.FirstOrDefault(x => x.Key.StartsWith("CANTIDAD", StringComparison.OrdinalIgnoreCase));
                var unitMatch = Regex.Match(quantityEntry.Key ?? "", @"\(([^)]+)\)");
                string warehouse = String.Join(" · ", new[] { Field(fields, "BODEGA"), Field(fields, "NOMBRE BODEGA"), String.IsNullOrWhiteSpace(Field(fields, "ZONA")) ? "" : "Zona " + Field(fields, "ZONA") }.Where(x => !String.IsNullOrWhiteSpace(x)));
                string comment = String.Join(Environment.NewLine, new[] { Field(fields, "COMENTARIO"), Field(fields, "OBSERVACIÓN"), Field(fields, "OBSERVACION") }.Where(x => !String.IsNullOrWhiteSpace(x)).Distinct());
                result.Add(new ImportedC3Invoice
                {
                    C3Number = First(fields, "C3", "FACTURA"),
                    IssueDate = NormalizeDate(Field(fields, "FECHA")),
                    ClientName = Field(fields, "CLIENTE"),
                    AccountCode = Field(fields, "CUENTA"),
                    ProductName = product,
                    ProductCode = First(fields, "CÓDIGO", "CODIGO"),
                    Unit = String.IsNullOrWhiteSpace(Field(fields, "UM")) && unitMatch.Success ? unitMatch.Groups[1].Value : Field(fields, "UM"),
                    Quantity = quantityEntry.Value ?? "",
                    UnitPrice = First(fields, "PRECIO UNITARIO", "PRECIO"),
                    Warehouse = warehouse,
                    Comment = comment,
                    SurchargePercent = surcharge
                });
            }
            if (result.Count == 0) throw new InvalidDataException("No se encontraron hojas C3 con datos de productos.");
            return result;
        }

        private static List<string> ReadSharedStrings(byte[] bytes)
        {
            var document = XDocument.Load(new MemoryStream(bytes));
            return document.Descendants().Where(x => x.Name.LocalName == "si")
                .Select(x => String.Concat(x.Descendants().Where(t => t.Name.LocalName == "t").Select(t => t.Value))).ToList();
        }

        private static Dictionary<string, string> ReadSheet(byte[] bytes, IList<string> shared)
        {
            var document = XDocument.Load(new MemoryStream(bytes));
            var cells = new Dictionary<string, string>(StringComparer.OrdinalIgnoreCase);
            foreach (var cell in document.Descendants().Where(x => x.Name.LocalName == "c"))
            {
                string reference = (string)cell.Attribute("r");
                if (String.IsNullOrWhiteSpace(reference)) continue;
                string type = (string)cell.Attribute("t") ?? "";
                string value = cell.Descendants().Where(x => x.Name.LocalName == "v" || x.Name.LocalName == "t")
                    .Select(x => x.Value).Aggregate("", (current, next) => current + next);
                if (type == "s")
                {
                    int index;
                    value = Int32.TryParse(value, out index) && index >= 0 && index < shared.Count ? shared[index] : "";
                }
                cells[reference] = value;
            }
            return cells;
        }

        private static string NormalizeDate(string value)
        {
            if (String.IsNullOrWhiteSpace(value)) return DateTime.Today.ToString("yyyy-MM-dd", CultureInfo.InvariantCulture);
            foreach (string format in new[] { "dd/MM/yyyy", "d/M/yyyy", "yyyy-MM-dd" })
            {
                DateTime parsed;
                if (DateTime.TryParseExact(value, format, CultureInfo.InvariantCulture, DateTimeStyles.None, out parsed))
                    return parsed.ToString("yyyy-MM-dd", CultureInfo.InvariantCulture);
            }
            throw new InvalidDataException("Fecha C3 no válida: " + value);
        }

        private static string Get(IDictionary<string, string> cells, string key)
        {
            string value;
            return cells.TryGetValue(key, out value) ? value : "";
        }

        private static string Field(IDictionary<string, string> fields, string key)
        {
            string value;
            return fields.TryGetValue(key, out value) ? value : "";
        }

        private static string First(IDictionary<string, string> fields, string first, string second)
        {
            string value = Field(fields, first);
            return String.IsNullOrWhiteSpace(value) ? Field(fields, second) : value;
        }
    }
}
