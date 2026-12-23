package dk.camelot64.kickciq;

import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** Explicitly saved workspaces contain configuration only. No snapshots or executable program. */
record Settings(Properties properties, boolean light, List<String> watches, Set<Integer> stops, BreakConditions conditions) {
   static Properties capture(Window window, Docking docks, boolean light, List<String> watches,
                             Set<Integer> stops, BreakConditions conditions) {
      Properties p = new Properties();
      p.setProperty("KickCIQ", "1");
      p.setProperty("theme", light ? "light" : "dark");
      p.setProperty("watches", String.join("\n", watches));
      p.setProperty("conditions", String.join("\n", conditions.expressions()));
      p.setProperty("breakpoints", stops.stream().map(Disassembler::hex).collect(Collectors.joining(",")));
      if(window != null) {
         Rectangle r = window.getBounds();
         p.setProperty("bounds", r.x + "," + r.y + "," + r.width + "," + r.height);
      }
      docks.save(p);
      return p;
   }

   static void save(Path path, Properties p) throws IOException {
      try(var out = Files.newBufferedWriter(path)) { p.store(out, "KickCIQ workspace"); }
   }

   static Settings load(Path path) throws IOException {
      Properties p = new Properties();
      try(var in = Files.newBufferedReader(path)) { p.load(in); }
      if(!"1".equals(p.getProperty("KickCIQ"))) throw new IOException("Unrecognized KickCIQ settings file");
      Set<Integer> stops = new TreeSet<>();
      for(String addr : p.getProperty("breakpoints", "").split(","))
         if(!addr.isBlank()) stops.add(Inspection.parseAddress(addr));
      return new Settings(p, "light".equals(p.getProperty("theme")),
            p.getProperty("watches", "").lines().toList(), stops,
            new BreakConditions(p.getProperty("conditions", "").lines().toList()));
   }

   static void restoreBounds(Window window, String bounds) {
      if(bounds == null || window == null) return;
      try {
         int[] d = Arrays.stream(bounds.split(",")).mapToInt(Integer::parseInt).toArray();
         if(d.length != 4 || d[2] < 160 || d[3] < 100) return;
         for(GraphicsDevice device : GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices()) {
            Rectangle screen = device.getDefaultConfiguration().getBounds();
            if(screen.contains(d[0] + 40, d[1] + 12)) {
               window.setBounds(d[0], d[1], Math.min(d[2], screen.width), Math.min(d[3], screen.height));
               window.validate();
               return;
            }
         }
      } catch(NumberFormatException ignored) { }
   }
}
