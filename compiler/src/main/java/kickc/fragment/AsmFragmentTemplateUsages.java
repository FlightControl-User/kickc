package kickc.fragment;

import kickc.CompileLog;
import kickc.fragment.synthesis.AsmFragmentSynthesisResult;
import kickc.fragment.synthesis.FragmentAssembly;

/** Formats a selected template for the -fragment command. */
public final class AsmFragmentTemplateUsages {
   private AsmFragmentTemplateUsages() {}

   public static void logTemplate(CompileLog log, AsmFragmentSynthesisResult template, String indent) {
      String prefix = template.isFile() ? "loaded " : "synthesized ";
      log.append(indent + prefix + template.getName() + " - clobber:" + template.getClobber() + " cycles:" + template.getCycles());
      String source = FragmentAssembly.source(template.getFragment());
      log.append(indent + "  " + source.replace("\n", "\n" + indent + "  "));
   }
}
