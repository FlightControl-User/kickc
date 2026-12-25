package kickc.debugger.c64;

import kickc.debugger.KickCIQ;
import kickc.ide.Debugger;

import javax.swing.SwingUtilities;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

/** Match compiler target IDs to the runtime profiles installed with KickC-Debug. */
public final class KickCDebugProvider implements Debugger.Provider {
   private static final Set<String> RUNTIMES = Set.copyOf(KickCIQ.runtimeIds());

   private static String runtime(String target) {
      return "rtx".equals(target) ? "rt" : target;
   }

   @Override public boolean supports(String target) {
      return target != null && RUNTIMES.contains(runtime(target));
   }

   @Override public void open(Path program, String target) throws IOException {
      boolean standalone = "plus4".equals(target) || "c16".equals(target) ||
            target != null && (target.startsWith("vic20") || target.startsWith("cbm")) && supports(target);
      if("superpet-6809".equals(target) || standalone && program == null) {
         if(program != null && !Files.isRegularFile(program)) throw new IOException("Cannot open " + program);
         SwingUtilities.invokeLater(() -> KickCIQ.open(program, target));
         return;
      }
      if(program == null) throw new IOException("A built program is required for " + target);
      if(!Files.isRegularFile(program))
         throw new IOException("Build did not produce a program to debug at " + program);
      String name = program.getFileName().toString();
      if(!name.endsWith(".prg"))
         throw new IOException("KickC-Debug requires a PRG file: " + name);
      if(!standalone) requireSourceFiles(program, name);
      SwingUtilities.invokeLater(() -> KickCIQ.open(program, runtime(target)));
   }

   private static void requireSourceFiles(Path program, String name) throws IOException {
      String stem = name.substring(0, name.lastIndexOf('.'));
      for(String extension : new String[]{".asm", ".dbg", ".vs"}) {
         Path companion = program.resolveSibling(stem + extension);
         if(!Files.isRegularFile(companion))
            throw new IOException("Missing " + companion + ". Rebuild with -g for source debugging.");
      }
   }
}
