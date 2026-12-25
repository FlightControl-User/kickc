package kickc.runtime.pet;

import java.util.Locale;

/** The 6502 configurations selected by KickC's PET targets and VICE's xpet -model. */
public enum PetModel {
   PET2001 ( 8, 1, 40, false),
   PET3008 ( 8, 2, 40, false),
   PET3016 (16, 2, 40, false),
   PET3032 (32, 2, 40, false),
   PET3032B(32, 2, 40, true),
   PET4016 (16, 4, 40, false),
   PET4032 (32, 4, 40, false),
   PET4032B(32, 4, 40, true),
   PET8032 (32, 4, 80, true),
   PET8096 (32, 4, 80, true),
   PET8296 (32, 4, 80, true),
   SUPERPET(32, 4, 80, true);

   private final int ramSize;
   private final int basicVersion;
   private final int columns;
   private final boolean businessKeyboard;

   PetModel(int ramKiB, int basicVersion, int columns, boolean businessKeyboard) {
      this.ramSize = ramKiB * 1024;
      this.basicVersion = basicVersion;
      this.columns = columns;
      this.businessKeyboard = businessKeyboard;
   }

   public String id() { return name().toLowerCase(Locale.ROOT); }

   /** Main RAM below the screen, excluding banked expansion memory. */
   public int ramSize() { return ramSize; }
   public int basicVersion() { return basicVersion; }
   public int basicStart() { return basicVersion == 4 ? 0xb000 : 0xc000; }
   public int columns() { return columns; }
   public boolean businessKeyboard() { return businessKeyboard; }
   public boolean crtc() { return basicVersion == 4; }

   /** Nominal refresh rate with the stock editor ROM. */
   public int hz() { return crtc() ? 50 : 60; }

   /** Accept either the KickC target name or the corresponding xpet model name. */
   public static PetModel parse(String name) {
      for(PetModel model : values()) {
         if(model.name().equalsIgnoreCase(name)
               || model != SUPERPET && model.name().substring(3).equalsIgnoreCase(name))
            return model;
      }
      throw new IllegalArgumentException("Unknown PET model " + name);
   }
}
