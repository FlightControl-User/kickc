package kickc.runtime.vic20;

import kickc.ic.VicI;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** A VIC-20 video standard and a set of independently fitted RAM expansion blocks. */
public record Vic20Model(VicI.Standard standard, Vic20Memory memory) {
   public static final Vic20Model PAL = new Vic20Model(VicI.Standard.PAL, Vic20Memory.NONE);
   public static final Vic20Model NTSC = new Vic20Model(VicI.Standard.NTSC, Vic20Memory.NONE);

   public Vic20Model {
      Objects.requireNonNull(standard);
      Objects.requireNonNull(memory);
   }

   public String id() {
      return "vic20" + (memory.mask() == 0 ? "" : "_" + memory.id())
            + (standard == VicI.Standard.NTSC ? "_ntsc" : "");
   }

   public String title() {
      String expansion = memory.mask() == 0 ? "unexpanded" : memory.id().startsWith("b")
            ? "blocks " + memory.blocks() : "+" + memory.id().toUpperCase(Locale.ROOT);
      return "VIC-20 " + standard + " (" + expansion + ")";
   }

   public int basicStart() {
      return memory.hasBlock(1) ? 0x1201 : memory.hasBlock(0) ? 0x0401 : 0x1001;
   }

   public String compilerTarget() {
      return switch(basicStart()) {
         case 0x0401 -> "vic20_3k";
         case 0x1201 -> "vic20_8k";
         default -> "vic20";
      };
   }

   public static Vic20Model parse(String value) {
      String name = value.strip().toLowerCase(Locale.ROOT).replace("vic-20", "vic20").replace('-', '_');
      if(name.equals("pal")) return PAL;
      if(name.equals("ntsc")) return NTSC;
      VicI.Standard standard = name.endsWith("_ntsc") ? VicI.Standard.NTSC : VicI.Standard.PAL;
      name = name.replaceFirst("_(ntsc|pal)$", "");
      if(name.equals("vic20")) return new Vic20Model(standard, Vic20Memory.NONE);
      if(!name.startsWith("vic20_")) throw new IllegalArgumentException("Unknown VIC-20 model " + value);
      return new Vic20Model(standard, Vic20Memory.parse(name.substring(6)));
   }

   public static List<Vic20Model> presets() {
      var models = new java.util.ArrayList<Vic20Model>();
      for(var standard : VicI.Standard.values())
         for(int mask : new int[]{0, 1, 2, 6, 14, 46, 47})
            models.add(new Vic20Model(standard, new Vic20Memory(mask)));
      return List.copyOf(models);
   }

   public static List<Vic20Model> all() {
      var models = new LinkedHashSet<>(presets());
      for(var standard : VicI.Standard.values())
         for(int mask = 0; mask <= Vic20Memory.ALL.mask(); mask++)
            if((mask & 16) == 0) models.add(new Vic20Model(standard, new Vic20Memory(mask)));
      return List.copyOf(models);
   }
}
