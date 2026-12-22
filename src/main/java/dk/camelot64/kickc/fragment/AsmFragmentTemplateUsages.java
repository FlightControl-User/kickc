package dk.camelot64.kickc.fragment;

import dk.camelot64.kickc.CompileLog;
import dk.camelot64.kickc.fragment.synthesis.AsmFragmentSynthesisResult;

/** Formats a selected template for the -fragment command. */
public final class AsmFragmentTemplateUsages {
   private AsmFragmentTemplateUsages() {}

   public static void logTemplate(CompileLog log, AsmFragmentSynthesisResult template, String indent) {
      String prefix = template.isFile() ? "loaded " : "synthesized ";
      log.append(indent + prefix + template.getName() + " - clobber:" + template.getClobber() + " cycles:" + template.getCycles());
      log.append(indent + "  " + template.getBody().replace("\n", "\n" + indent + "  "));
   }
}
