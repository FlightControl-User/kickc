package kickc.ide.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.font.FontRenderContext;
import java.util.EnumMap;
import java.util.Map;
import java.util.prefs.Preferences;

/** User-wide appearance shared by the workbenches and standalone screen viewers. */
record Appearance(boolean light, Font editor, Font debug, Font info, int padding,
                  Map<Ink, Color> darkColors, Map<Ink, Color> lightColors) {
   static final Font CODE = CodeFont.regular(14);
   // Keep the resolved family so the chooser also round-trips the platform fallback.
   private static final Font INFO = new Font(new Font("Segoe UI", Font.PLAIN, 13).getFamily(), Font.PLAIN, 13);
   static final int MIN_SIZE = 10, MAX_CODE = 26, MAX_INFO = 20, MAX_PADDING = 24;

   enum Ink {
      BACKGROUND("Background", 0x10151F, 0xFFFFFF), TEXT("Text", 0xE2E9F4, 0x152338),
      PANEL("Panel", 0x18202D, 0xEFF3F9), DIM("Secondary text", 0xABBDD5, 0x3D506C),
      HEADER("Header", 0x1D2D2D, 0xDFEAE8), ACTIVE("Active tab", 0x324548, 0xFFFFFF),
      EDGE("Border", 0x2C394D, 0xCCD5E3), DIVIDER("Divider", 0x30353B, 0xC6CED6),
      SELECT("Selection", 0x253D5D, 0xDCEBFA), ACCENT("Accent", 0x58E1C0, 0x006959);

      final String label;
      final Color dark, light;
      Ink(String label, int dark, int light) {
         this.label = label;
         this.dark = new Color(dark);
         this.light = new Color(light);
      }
   }

   Appearance {
      darkColors = Map.copyOf(darkColors);
      lightColors = Map.copyOf(lightColors);
   }

   static Appearance defaults(boolean light) {
      return new Appearance(light, CODE, CODE, INFO, 6, colors(null, false), colors(null, true));
   }

   Appearance withLight(boolean enabled) {
      return new Appearance(enabled, editor, debug, info, padding, darkColors, lightColors);
   }

   Color color(Ink ink) {
      return (light ? lightColors : darkColors).get(ink);
   }

   private static Map<Ink, Color> colors(Preferences prefs, boolean light) {
      var colors = new EnumMap<Ink, Color>(Ink.class);
      for(Ink ink : Ink.values()) {
         Color fallback = light ? ink.light : ink.dark;
         colors.put(ink, prefs == null ? fallback :
               new Color(prefs.getInt((light ? "light." : "dark.") + ink, fallback.getRGB())));
      }
      return colors;
   }

   // Listings and gutters rely on every ASCII character occupying a single cell.
   static boolean fixedWidth(Font font) {
      var context = new FontRenderContext(null, false, true);
      String sample = "Wi.0 ";
      if(font.canDisplayUpTo(sample) >= 0) return false;
      var glyphs = font.createGlyphVector(context, sample);
      for(int i = 1; i < sample.length(); i++)
         if(glyphs.getGlyphMetrics(i).getAdvance() != glyphs.getGlyphMetrics(0).getAdvance()) return false;
      return true;
   }

   static Font font(String family, int size) {
      return CODE.getFamily().equals(family) ? CODE.deriveFont((float)size) : new Font(family, Font.PLAIN, size);
   }

   static Appearance load(Preferences prefs) {
      return new Appearance(prefs.getBoolean("light", false),
            readFont(prefs, "editor", CODE), readFont(prefs, "debug", CODE), readFont(prefs, "info", INFO),
            Math.clamp(prefs.getInt("padding", 6), 0, MAX_PADDING), colors(prefs, false), colors(prefs, true));
   }

   private static Font readFont(Preferences prefs, String key, Font fallback) {
      String family = prefs.get(key, fallback.getFamily());
      int size = Math.clamp(prefs.getInt(key + ".size", fallback.getSize()), MIN_SIZE, fallback == CODE ? MAX_CODE : MAX_INFO);
      Font font = font(family, size);
      if(!font.getFamily().equalsIgnoreCase(family) || fallback == CODE && !fixedWidth(font))
         return fallback.deriveFont((float)size);
      return font;
   }

   void save(Preferences prefs) {
      prefs.putBoolean("light", light);
      writeFont(prefs, "editor", editor);
      writeFont(prefs, "debug", debug);
      writeFont(prefs, "info", info);
      prefs.putInt("padding", padding);
      darkColors.forEach((ink, color) -> prefs.putInt("dark." + ink, color.getRGB()));
      lightColors.forEach((ink, color) -> prefs.putInt("light." + ink, color.getRGB()));
   }

   private static void writeFont(Preferences prefs, String key, Font font) {
      prefs.put(key, font.getFamily());
      prefs.putInt(key + ".size", font.getSize());
   }
}
