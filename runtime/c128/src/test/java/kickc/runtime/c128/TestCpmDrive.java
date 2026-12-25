package kickc.runtime.c128;

import org.junit.jupiter.api.Test;

import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.*;

/** Exercise the device-8 boundary without a firmware or CP/M distribution. */
class TestCpmDrive {
   private static void place(byte[] image, int offset, String code) {
      byte[] bytes = HexFormat.of().parseHex(code.replace(" ", ""));
      System.arraycopy(bytes, 0, image, offset, bytes.length);
   }

   @Test void bootstrapAndSectorReadsThroughThe8502SurviveMidTransferRestore() {
      var kernal = new byte[16384];
      place(kernal, 0x1000, "0105d5 3e31 ed79"); // hand control to the 8502
      place(kernal, 0x3ffc, "00e0");
      place(kernal, 0x2000, "4c5ec2"); // enter editor
      var board = new InProcessC128Runtime(new C128Roms(new byte[16384], new byte[16384], kernal, new byte[8192]));
      var image = new byte[174848];
      place(image, 0, "43424d");
      place(image, 0x100, "abcd");
      place(image, 9,
            "a908 85ba a90f 85b8 85b9 20c0ff " +  // OPEN 15,8,15
            "a90b 85b8 a908 85b9 20c0ff " +       // OPEN 11,8,8
            "a20f 20c9ff a200 " +                  // CHKOUT 15
            "bd800b 20d2ff e8 e00b d0f5 20ccff " + // send command, CLRCHN
            "a20b 20c6ff 20cfff 8d0020 20cfff 8d0120 4c440b");
      place(image, 0x80, "55313a382030203120310d"); // U1:8 0 1 1, CR
      board.boot(new CpmDisk(image));
      for(int i = 0; i < 256 && board.bank(0)[0x2000] == 0; i++) board.step();
      assertEquals(0xab, board.peek(0x2000));
      var saved = board.fork();
      for(int i = 0; i < 3; i++) board.step();
      assertEquals(0xcd, board.peek(0x2001));
      long cycles = board.getCycles();
      board.restore(saved);
      assertEquals(0, board.peek(0x2001));
      for(int i = 0; i < 3; i++) board.step();
      assertEquals(0xcd, board.peek(0x2001));
      assertEquals(cycles, board.getCycles());
   }
}
