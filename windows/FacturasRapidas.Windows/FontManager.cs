using System;
using System.Collections.Generic;
using System.Drawing;
using System.IO;
using System.Runtime.InteropServices;

namespace FacturasRapidas.Windows
{
    // Loads bundled TTF data into the current process. Fonts are never installed system-wide,
    // so the portable x86 build works on Windows 7 without changing the user's environment.
    internal static class FontManager
    {
        private const string SansName = "IBM Plex Sans";
        private const string MonoName = "IBM Plex Mono";
        // Keep the GDI resource handles alive until process exit so every open form and PDF can use them.
        private static readonly List<IntPtr> FontHandles = new List<IntPtr>();
        private static readonly Dictionary<string, Font> CachedFonts = new Dictionary<string, Font>(StringComparer.OrdinalIgnoreCase);
        private static bool _initialized;
        private static bool _sansLoaded;
        private static bool _monoLoaded;

        [DllImport("gdi32.dll", SetLastError = true)]
        private static extern IntPtr AddFontMemResourceEx(IntPtr fontData, uint fontDataLength, IntPtr reserved, out uint fontsAdded);

        public static string SansFamily { get { return _sansLoaded ? SansName : "Segoe UI"; } }
        public static string SemiboldFamily { get { return _sansLoaded ? SansName : "Segoe UI Semibold"; } }
        public static string MonoFamily { get { return _monoLoaded ? MonoName : "Consolas"; } }

        public static void Initialize()
        {
            if (_initialized) return;
            _initialized = true;
            string directory = Path.Combine(AppDomain.CurrentDomain.BaseDirectory, "Fonts");
            _sansLoaded = LoadFont(Path.Combine(directory, "IBMPlexSans-Regular.ttf.b64")) &&
                          LoadFont(Path.Combine(directory, "IBMPlexSans-Medium.ttf.b64")) &&
                          LoadFont(Path.Combine(directory, "IBMPlexSans-SemiBold.ttf.b64"));
            _monoLoaded = LoadFont(Path.Combine(directory, "IBMPlexMono-Regular.ttf.b64"));
        }

        private static bool LoadFont(string path)
        {
            try
            {
                if (!File.Exists(path)) return false;
                byte[] bytes = Convert.FromBase64String(File.ReadAllText(path));
                IntPtr memory = Marshal.AllocCoTaskMem(bytes.Length);
                try
                {
                    Marshal.Copy(bytes, 0, memory, bytes.Length);
                    uint count;
                    IntPtr handle = AddFontMemResourceEx(memory, (uint)bytes.Length, IntPtr.Zero, out count);
                    if (handle == IntPtr.Zero || count == 0) return false;
                    FontHandles.Add(handle);
                    return true;
                }
                finally
                {
                    Marshal.FreeCoTaskMem(memory);
                }
            }
            catch
            {
                return false;
            }
        }

        public static Font CreateFont(float size, FontStyle style = FontStyle.Regular)
        {
            return CreateCached(SansFamily, size, style);
        }

        public static Font CreateMonoFont(float size, FontStyle style = FontStyle.Regular)
        {
            return CreateCached(MonoFamily, size, style);
        }

        private static Font CreateCached(string family, float size, FontStyle style)
        {
            string key = family + "|" + size.ToString("0.###", System.Globalization.CultureInfo.InvariantCulture) + "|" + (int)style;
            Font font;
            if (CachedFonts.TryGetValue(key, out font)) return font;
            try { font = new Font(family, size, style, GraphicsUnit.Point); }
            catch { font = new Font(SystemFonts.MessageBoxFont.FontFamily, size, style, GraphicsUnit.Point); }
            CachedFonts[key] = font;
            return font;
        }
    }
}
