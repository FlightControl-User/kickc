package dk.camelot64.kickc.fragment.microop;

/**
 * Condition code for {@link MicroOp.Branch}.
 * Maps to a 6502 branch instruction or unconditional jump in the lowering tables.
 * See [FRAG-MICROOP-IR].
 */
public enum BranchCond {
    /** Z=1 — {@code beq} */
    EQ,
    /** Z=0 — {@code bne} */
    NEQ,
    /** C=0 — {@code bcc} (unsigned less-than) */
    LT_U,
    /** C=1 — {@code bcs} (unsigned greater-or-equal) */
    GE_U,
    /** N=1 after signed comparison — {@code bmi} */
    LT_S,
    /** N=0 after signed comparison — {@code bpl} */
    GE_S,
    /** V=1 — {@code bvs} */
    V_SET,
    /** V=0 — {@code bvc} */
    V_CLR,
    /** N=1 — {@code bmi} (negative flag set) */
    MINUS,
    /** N=0 — {@code bpl} (positive / clear) */
    PLUS,
    /** Unconditional jump. Local labels can use BRA on CPUs supporting it. */
    JUMP
}

