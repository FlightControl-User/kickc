package dk.camelot64.kickc.test.runtime;

import dk.camelot64.kickc.runtime.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

public class TestC64Charset {

   @AfterEach
   public void resetDefaultCharset() {
      C64Charset.resetToDefault();
   }

   @Test
   public void testDefaultGlyphShapeIs8x8() {
      byte[] glyph = C64Charset.glyphForScreenCode(0x01);
      assertEquals(8, glyph.length);
   }

   @Test
   public void testDefaultCharsetContainsExpectedRomBytes() {
      byte[] glyph0 = C64Charset.glyphForScreenCode(0x00);
      assertArrayEquals(new byte[]{
            (byte) 0x3C, (byte) 0x66, (byte) 0x6E, (byte) 0x6E,
            (byte) 0x60, (byte) 0x62, (byte) 0x3C, (byte) 0x00
      }, glyph0);
      assertEquals("builtin:c64-uppercase-rom", C64Charset.getActiveCharsetSource());
   }

   @Test
   public void testLoadChargenTableOverridesGlyph() throws IOException {
      byte[] table = new byte[C64Charset.TABLE_SIZE_BYTES];
      byte[] aPattern = new byte[]{
            (byte) 0b00011000,
            (byte) 0b00100100,
            (byte) 0b01000010,
            (byte) 0b01111110,
            (byte) 0b01000010,
            (byte) 0b01000010,
            (byte) 0b01000010,
            (byte) 0b00000000
      };
      System.arraycopy(aPattern, 0, table, C64Charset.CHAR_HEIGHT, C64Charset.CHAR_HEIGHT);

      C64Charset.loadChargenTable(new ByteArrayInputStream(table));

      assertArrayEquals(aPattern, C64Charset.glyphForScreenCode(0x01));
   }

   @Test
   public void testInvalidTableLengthThrows() {
      byte[] invalid = new byte[100];
      IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
            () -> C64Charset.loadChargenTable(new ByteArrayInputStream(invalid)));
      assertEquals("Chargen table must be exactly 2048 bytes, but was 100", exception.getMessage());
   }

   @Test
   public void testInitializeDefaultChargenFromPropertyPath() throws IOException {
      byte[] table = new byte[C64Charset.TABLE_SIZE_BYTES];
      byte[] testPattern = new byte[]{
            (byte) 0b10000001,
            (byte) 0b01000010,
            (byte) 0b00100100,
            (byte) 0b00011000,
            (byte) 0b00011000,
            (byte) 0b00100100,
            (byte) 0b01000010,
            (byte) 0b10000001
      };
      System.arraycopy(testPattern, 0, table, 2 * C64Charset.CHAR_HEIGHT, C64Charset.CHAR_HEIGHT);
      Path tempFile = Files.createTempFile("kickc-chargen-", ".bin");
      Files.write(tempFile, table);

      String previous = System.getProperty("kickc.runtime.chargen");
      try {
         System.setProperty("kickc.runtime.chargen", tempFile.toString());
         C64Charset.initializeDefaultChargen();
         assertArrayEquals(testPattern, C64Charset.glyphForScreenCode(0x02));
         assertEquals("property:" + tempFile, C64Charset.getActiveCharsetSource());
      } finally {
         if(previous == null) {
            System.clearProperty("kickc.runtime.chargen");
         } else {
            System.setProperty("kickc.runtime.chargen", previous);
         }
         Files.deleteIfExists(tempFile);
      }
   }

}







