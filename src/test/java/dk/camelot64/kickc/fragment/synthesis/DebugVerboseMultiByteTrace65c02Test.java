package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.microop.CpuTargetWdc65c02;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import org.junit.jupiter.api.Test;

import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentGeneratorLocation.MEMORY;

class DebugVerboseMultiByteTrace65c02Test {

    @Test
    void trace_word_to_dword_mem_to_mem_wdc65c02() {
        System.err.println("==== TRACE CASE: word->dword MEMORY<-MEMORY wdc65c02 ====");
        FragmentAStarSolver.verboseOut = System.err;
        try {
            String asm = AsmFragmentMultiByteAssignmentGenerator.generateMultiByteAssignBodyViaOps(
                    MEMORY, "m1", 4,
                    MEMORY, "m2", 2,
                    CpuTargetWdc65c02.INSTANCE);
            System.err.println("==== RESULT ASM ====");
            System.err.println(asm);
            System.err.println("==== END TRACE ====");
        } finally {
            FragmentAStarSolver.verboseOut = null;
        }
    }
}

