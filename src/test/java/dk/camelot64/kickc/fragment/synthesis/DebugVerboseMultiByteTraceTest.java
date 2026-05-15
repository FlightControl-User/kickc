package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.microop.CpuTargetMos6502;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentGeneratorLocation.MEMORY;

class DebugVerboseMultiByteTraceTest {

    @Test
    void trace_word_to_dword_mem_to_mem_mos6502() {
        System.err.println("==== TRACE CASE: word->dword MEMORY<-MEMORY mos6502 ====");
        FragmentAStarSolver.verboseOut = System.err;
        try {
            String asm = AsmFragmentMultiByteAssignmentGenerator.generateMultiByteAssignBodyViaOps(
                    MEMORY, "m1", 4,
                    MEMORY, "m2", 2,
                    CpuTargetMos6502.INSTANCE);
            System.err.println("==== RESULT ASM ====");
            System.err.println(asm);
            System.err.println("==== END TRACE ====");
        } finally {
            FragmentAStarSolver.verboseOut = null;
        }
    }
}

