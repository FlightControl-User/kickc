package kickc;

import kickc.model.TargetCpu;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Builds emulator arguments for the command line and IDE. */
public final class Emulator {
   private static final Set<String> VICE = Set.of("x64", "x64sc", "x128", "x64dtv", "xcbm2",
         "xcbm5x0", "xpet", "xplus4", "xscpu64", "xvic");

   private Emulator() {}

   /** Build a ProcessBuilder command. Pass null for symbols if no .vs file is available. */
   public static List<String> command(String command, Path binary, Path symbols) {
      return command(command, binary, symbols, null);
   }

   /** Supply RT with the compiled CPU unless the command already selects one. */
   public static List<String> command(String command, Path binary, Path symbols, TargetCpu cpu) {
      List<String> args = split(command);
      String executable = args.getFirst().replace('\\', '/').toLowerCase(Locale.ROOT);
      String name = executable.substring(executable.lastIndexOf('/') + 1).replaceFirst("\\.exe$", "");
      if (name.equals("c64debugger")) {
         if (symbols != null)
            args.addAll(List.of("-symbol", symbols.toString()));
         args.addAll(List.of("-autojmp", "-prg"));
      } else if (VICE.contains(name) && symbols != null) {
         args.addAll(List.of("-moncommands", symbols.toAbsolutePath().toString()));
      } else if (name.equals("runtime") && cpu != null && args.stream().noneMatch(arg -> arg.matches("--?cpu(=.*)?"))) {
         args.addAll(1, List.of("--cpu", cpu.getName()));
      }
      args.add(binary.toAbsolutePath().toString());
      return args;
   }

   /** Quotes group arguments. Backslashes and shell metacharacters are literal. */
   private static List<String> split(String command) {
      List<String> args = new ArrayList<>();
      StringBuilder arg = null;
      char quote = 0;
      for (char c : command.toCharArray()) {
         if (quote == 0 && Character.isWhitespace(c)) {
            if (arg != null) {
               args.add(arg.toString());
               arg = null;
            }
            continue;
         }
         if (arg == null)
            arg = new StringBuilder();
         if (quote == 0 && (c == '"' || c == '\''))
            quote = c;
         else if (c == quote)
            quote = 0;
         else
            arg.append(c);
      }
      if (quote != 0)
         throw new IllegalArgumentException("Unclosed quote in emulator command");
      if (arg != null)
         args.add(arg.toString());
      if (args.isEmpty() || args.getFirst().isBlank())
         throw new IllegalArgumentException("Missing emulator executable");
      return args;
   }
}
