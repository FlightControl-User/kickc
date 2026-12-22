package dk.camelot64.kickc.fragment.microop;

/** Converts the selected micro-ops to fragment assembly without changing their effects or cost. */
public interface CpuTarget {

    String getId();

    /** Lower one instruction using the default scratch layout. */
    AsmLines lower(MicroOp op);

    /** Allocate consecutive scratch bytes ending at the top of zero page. */
    default AsmLines lowerAll(MicroOps sequence) {
        return lowerAll(sequence, ScratchLayout.fromSolution(sequence, 0xff));
    }

    /** Lower a sequence with the caller's scratch layout, local to this invocation. */
    AsmLines lowerAll(MicroOps sequence, ScratchLayout scratchLayout);
}
