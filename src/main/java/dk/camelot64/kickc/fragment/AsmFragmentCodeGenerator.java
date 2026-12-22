package dk.camelot64.kickc.fragment;

import dk.camelot64.kickc.asm.AsmProgram;
import dk.camelot64.kickc.fragment.synthesis.AsmFragmentTemplateSynthesizer;
import dk.camelot64.kickc.model.Program;

public class AsmFragmentCodeGenerator {

    /**
     * Generate ASM code for an ASM fragment instance
     *
     * @param asm The ASM program to generate into
     * @param fragmentInstanceSpec The ASM fragment instance specification
     * @param program The program. Used for getting global statics.
     */
    public static void generateAsm(AsmProgram asm, AsmFragmentInstanceSpec fragmentInstanceSpec, Program program) {
       AsmEncodingHelper.ensureEncoding(asm, fragmentInstanceSpec);
       String initialSignature = fragmentInstanceSpec.getSignature();
       AsmFragmentInstance fragmentInstance = null;
       AsmFragmentTemplateSynthesizer.SearchLimitException limit = null;
       StringBuilder fragmentVariationsTried = new StringBuilder();
       while(fragmentInstance == null) {
          try {
             final AsmFragmentTemplateSynthesizer cpuSynthesizer = program.getAsmFragmentMasterSynthesizer().getSynthesizer(program.getTargetCpu());
             fragmentInstance = cpuSynthesizer.getFragmentInstance(fragmentInstanceSpec, program.getLog(),
                   asm.getCurrentChunk().getStatementIdx());
          } catch(AsmFragmentTemplateSynthesizer.UnknownFragmentException | AsmFragmentTemplateSynthesizer.SearchLimitException e) {
             // A later variation may still work. Keep an incomplete search distinct from a missing rule.
             if(e instanceof AsmFragmentTemplateSynthesizer.SearchLimitException exhausted)
                limit = exhausted;
             String signature = fragmentInstanceSpec.getSignature();
             fragmentVariationsTried.append(signature).append(" ");
             if(fragmentInstanceSpec.hasNextVariation()) {
                fragmentInstanceSpec.nextVariation();
                if(program.getLog().isVerboseFragmentLog()) {
                   program.getLog().append(e.getMessage() + ". Attempting another variation " + fragmentInstanceSpec.getSignature());
                }
             } else {
                if(limit != null) throw limit;
                throw new AsmFragmentTemplateSynthesizer.UnknownFragmentException("Fragment not found " + initialSignature + ". Attempted variations " + fragmentVariationsTried);
             }
          }
       }
       asm.getCurrentChunk().setFragment(fragmentInstance.getFragmentName());
       fragmentInstance.generate(asm);
    }

}
