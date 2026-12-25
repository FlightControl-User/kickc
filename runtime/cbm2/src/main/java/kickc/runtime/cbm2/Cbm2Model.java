package kickc.runtime.cbm2;

import java.util.Locale;

/** PAL CBM-II board straps. The P500 uses VIC-II video, the business line a CRTC. */
public enum Cbm2Model {
   CBM510(128, "P500"),
   CBM610(128, "B128"),
   CBM620(256, "B256"),
   CBM710(128, "B128-80HP"),
   CBM720(256, "B256-80HP");

   private final int ram;
   private final String alias;

   Cbm2Model(int ram, String alias) {
      this.ram = ram;
      this.alias = alias;
   }

   public String id() { return name().toLowerCase(Locale.ROOT); }
   public String title() { return "CBM " + name().substring(3) + " (" + alias + ")"; }
   public int ramKiB() { return ram; }
   public boolean vic() { return this == CBM510; }
   public boolean highProfile() { return this == CBM710 || this == CBM720; }
   public int columns() { return vic() ? 40 : 80; }
   public int programBank() { return vic() ? 0 : 1; }
   public int clockHz() { return vic() ? 985248 : 2_000_000; }

   public boolean hasRam(int bank) {
      return bank >= programBank() && bank < programBank() + ram / 64;
   }

   public static Cbm2Model parse(String name) {
      String key = name.trim().replace(" ", "").replace("-", "");
      for(Cbm2Model model : values()) {
         if(model.name().equalsIgnoreCase(key) || model.name().substring(3).equals(key)
               || model.alias.replace("-", "").equalsIgnoreCase(key)) return model;
      }
      throw new IllegalArgumentException("Unknown CBM-II model " + name);
   }
}
