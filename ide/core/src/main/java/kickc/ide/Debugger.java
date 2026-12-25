package kickc.ide;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.ServiceLoader;

/** Entry point for debugger modules contributed to the IDE at runtime. */
public final class Debugger {
   public interface Provider {
      boolean supports(String target);
      void open(Path program, String target) throws IOException;
   }

   private static final List<Provider> PROVIDERS = ServiceLoader.load(Provider.class).stream()
         .map(ServiceLoader.Provider::get).toList();

   private Debugger() {}

   private static Optional<Provider> provider(String target) {
      return PROVIDERS.stream().filter(provider -> provider.supports(target)).findFirst();
   }

   public static boolean supports(String target) {
      return provider(target).isPresent();
   }

   /** Launch the debugger for a successful build, retaining the matching source and symbol files. */
   public static void open(Path program, String target) throws IOException {
      provider(target).orElseThrow(() -> new IOException("No debugger available for target " + target))
            .open(program.toAbsolutePath().normalize(), target);
   }

   /** Open the machine at its firmware reset vector, without a compiler build. */
   public static void boot(String target) throws IOException {
      provider(target).orElseThrow(() -> new IOException("No debugger available for target " + target))
            .open(null, target);
   }
}
