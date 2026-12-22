package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.model.TargetCpu;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Shares a synthesizer for each platform and CPU used during compilation. */
public class AsmFragmentTemplateMasterSynthesizer {
   private final Path baseFragmentFolder;
   private final Supplier<String> platform;
   private record Target(String platform, TargetCpu cpu) {}
   private final Map<Target, AsmFragmentTemplateSynthesizer> synthesizers = new HashMap<>();

   public AsmFragmentTemplateMasterSynthesizer(Path baseFragmentFolder) {
      this(baseFragmentFolder, () -> null);
   }

   /** A source pragma can select a different platform after pipeline initialization. */
   public AsmFragmentTemplateMasterSynthesizer(Path baseFragmentFolder, Supplier<String> platform) {
      this.baseFragmentFolder = baseFragmentFolder;
      this.platform = platform;
   }

   public AsmFragmentTemplateSynthesizer getSynthesizer(TargetCpu targetCpu) {
      return synthesizers.computeIfAbsent(new Target(platform.get(), targetCpu), key ->
            new AsmFragmentTemplateSynthesizer(key.cpu(), baseFragmentFolder, key.platform()));
   }
}
