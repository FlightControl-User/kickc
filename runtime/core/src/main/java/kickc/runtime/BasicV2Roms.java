package kickc.runtime;

/** The VIC-20 and C64 have the same three ROM socket sizes and different firmware. */
public abstract class BasicV2Roms {
   private final byte[] basic;
   private final byte[] kernal;
   private final byte[] chargen;

   protected BasicV2Roms(byte[] basic, byte[] kernal, byte[] chargen) {
      this.basic = CbmRoms.checked(basic, 8192, "BASIC");
      this.kernal = CbmRoms.checked(kernal, 8192, "KERNAL");
      this.chargen = CbmRoms.checked(chargen, 4096, "Character ROM");
   }

   public final int basic(int address) {
      return basic[address & 0x1fff] & 255;
   }

   public final int kernal(int address) {
      return kernal[address & 0x1fff] & 255;
   }

   public final int chargen(int address) {
      return chargen[address & 0xfff] & 255;
   }
}
