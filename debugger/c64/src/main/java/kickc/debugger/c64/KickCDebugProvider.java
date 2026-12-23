package kickc.debugger.c64;

import kickc.debugger.KickCIQ;
import kickc.ide.Debugger;

import javax.swing.SwingUtilities;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/** The full KickC-Debug distribution includes both RT and C64 machines. */
public final class KickCDebugProvider implements Debugger.Provider {
   private static final Map<String, String> RUNTIMES = Map.of("rt", "rt", "rtx", "rt", "c64", "c64");

   @Override public boolean supports(String target) {
      return target != null && RUNTIMES.containsKey(target);
   }

   @Override public void open(Path program, String target) throws IOException {
      if(!Files.isRegularFile(program))
         throw new IOException("Build did not produce a program to debug at " + program);
      String name = program.getFileName().toString();
      if(!name.endsWith(".prg"))
         throw new IOException("KickC-Debug requires a PRG file: " + name);
      String stem = name.substring(0, name.lastIndexOf('.'));
      for(String extension : new String[]{".asm", ".dbg", ".vs"}) {
         Path companion = program.resolveSibling(stem + extension);
         if(!Files.isRegularFile(companion))
            throw new IOException("Missing " + companion + ". Rebuild with -g for source debugging.");
      }
      SwingUtilities.invokeLater(() -> KickCIQ.open(program, RUNTIMES.get(target)));
   }
}
