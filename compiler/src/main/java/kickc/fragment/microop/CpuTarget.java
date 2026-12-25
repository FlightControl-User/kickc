package kickc.fragment.microop;

/** Converts the selected micro-ops to fragment assembly without changing their effects or cost. */
public interface CpuTarget {

    String getId();

    /** Lower one instruction with symbolic scratch operands. */
    AsmLines lower(MicroOp op);

    /** Keep scratch operands symbolic until the instance has a placement. */
    default AsmLines lowerAll(MicroOps sequence) {
        return lowerAll(sequence, ScratchLayout.symbolic(sequence));
    }

    /** Lower a sequence with the caller's scratch layout, local to this invocation. */
    AsmLines lowerAll(MicroOps sequence, ScratchLayout scratchLayout);
}
