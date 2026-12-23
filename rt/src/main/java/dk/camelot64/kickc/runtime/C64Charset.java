package dk.camelot64.kickc.runtime;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Chargen-backed 8x8 charset provider for screen-code rendering in tests.
 * <p>
 * The default charset is the C64 uppercase ROM ({@code c64_us_upper.bin} from
 * <a href="https://github.com/mist64/c64ref/blob/main/src/charset/bin/c64_us_upper.bin">mist64/c64ref</a>),
 * hardcoded in {@link C64UppercaseCharsetData} — no external file is required.
 * An alternative charset can be supplied via the system property {@code kickc.runtime.chargen}.
 */
public final class C64Charset {

   public static final int CHAR_WIDTH = 8;
   public static final int CHAR_HEIGHT = 8;
   public static final int CHAR_COUNT = 256;
   public static final int TABLE_SIZE_BYTES = CHAR_COUNT * CHAR_HEIGHT;

   private static volatile byte[] chargenTable = C64UppercaseCharsetData.copy();
   private static volatile String activeCharsetSource = "builtin:c64-us-upper-rom";

   static {
      initializeDefaultChargen();
   }

   private C64Charset() {
   }

   public static byte[] glyphForScreenCode(int screenCode) {
      int code = screenCode & 0xff;
      int offset = code * CHAR_HEIGHT;
      byte[] glyph = new byte[CHAR_HEIGHT];
      System.arraycopy(chargenTable, offset, glyph, 0, CHAR_HEIGHT);
      return glyph;
   }

   /**
    * Initialises the default charset.
    * Priority: system property {@code kickc.runtime.chargen} path → built-in hardcoded ROM data.
    */
   public static synchronized void initializeDefaultChargen() {
      String propertyPath = System.getProperty("kickc.runtime.chargen");
      if(propertyPath != null && !propertyPath.isBlank()) {
         try {
            loadChargenTable(Path.of(propertyPath));
            activeCharsetSource = "property:" + propertyPath;
            return;
         } catch(IOException e) {
            throw new RuntimeException("Unable to load chargen table from " + propertyPath, e);
         }
      }
      // No override: use the hardcoded c64_us_upper.bin data.
      resetToDefault();
   }

   public static synchronized void loadChargenTable(Path tablePath) throws IOException {
      byte[] bytes = Files.readAllBytes(tablePath);
      setChargenTable(bytes);
   }

   public static synchronized void loadChargenTable(InputStream inputStream) throws IOException {
      if(inputStream == null) {
         throw new IllegalArgumentException("Input stream cannot be null");
      }
      byte[] bytes = inputStream.readAllBytes();
      setChargenTable(bytes);
   }

   /** Reset to the hardcoded {@code c64_us_upper.bin} ROM data. */
   public static synchronized void resetToDefault() {
      chargenTable = C64UppercaseCharsetData.copy();
      activeCharsetSource = "builtin:c64-us-upper-rom";
   }

   public static String getActiveCharsetSource() {
      return activeCharsetSource;
   }

   private static void setChargenTable(byte[] bytes) {
      if(bytes.length != TABLE_SIZE_BYTES) {
         throw new IllegalArgumentException(
               "Chargen table must be exactly " + TABLE_SIZE_BYTES + " bytes, but was " + bytes.length);
      }
      chargenTable = bytes;
   }

}

