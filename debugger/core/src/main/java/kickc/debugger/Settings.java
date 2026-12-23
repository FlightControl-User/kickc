package kickc.debugger;

import kickc.ide.ui.Docking;

import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** Explicitly saved workspaces contain configuration only. No snapshots or executable program. */
record Settings(Properties properties, boolean light, List<String> watches, Set<Integer> stops, BreakConditions conditions) {
   // The existing .kiq format uses this key to identify the workspace version.
   private static final String FORMAT_KEY = "KickCIQ";

   static Properties capture(Window window, Docking docks, boolean light, List<String> watches,
                             Set<Integer> stops, BreakConditions conditions) {
      Properties p = new Properties();
      p.setProperty(FORMAT_KEY, "1");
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
      try(var out = Files.newBufferedWriter(path)) { p.store(out, KickCIQ.PRODUCT + " workspace"); }
   }

   static Settings load(Path path) throws IOException {
      Properties p = new Properties();
      try(var in = Files.newBufferedReader(path)) { p.load(in); }
      if(!"1".equals(p.getProperty(FORMAT_KEY))) throw new IOException("Unrecognized " + KickCIQ.PRODUCT + " settings file");
      Set<Integer> stops = new TreeSet<>();
      for(String addr : p.getProperty("breakpoints", "").split(","))
         if(!addr.isBlank()) stops.add(Inspection.parseAddress(addr));
      return new Settings(p, "light".equals(p.getProperty("theme")),
            p.getProperty("watches", "").lines().toList(), stops,
            new BreakConditions(p.getProperty("conditions", "").lines().toList()));
   }
}
