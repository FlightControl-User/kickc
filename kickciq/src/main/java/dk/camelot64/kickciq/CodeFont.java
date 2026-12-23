package dk.camelot64.kickciq;

import java.awt.Font;
import java.awt.FontFormatException;
import java.io.IOException;

/** Keep listings and debugger values aligned, including on machines without IntelliJ. */
final class CodeFont {
   private CodeFont() {}

   static Font regular(int size) {
      try(var stream = CodeFont.class.getResourceAsStream("/fonts/JetBrainsMono-Regular.ttf")) {
         if(stream != null) return Font.createFont(Font.TRUETYPE_FONT, stream).deriveFont((float) size);
      } catch(FontFormatException | IOException ignored) {
         // A damaged or incomplete installation can still display code.
      }
      Font fallback = new Font("Consolas", Font.PLAIN, size);
      return "Consolas".equals(fallback.getFamily()) ? fallback : new Font(Font.MONOSPACED, Font.PLAIN, size);
   }
}
