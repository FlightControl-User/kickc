package dk.camelot64.kickc.fragment.microop;

/**
 * Identifies a CPU register visible to the fragment generator.
 * Covers the MOS 6502 base registers plus the extended registers present on
 * the MEGA65 / CSG 4510 (Z accumulator, B base-page register).
 * See [FRAG-MICROOP-IR].
 */
public enum RegisterId {
    /** Accumulator */
    A,
    /** X index register */
    X,
    /** Y index register */
    Y,
    /** Z accumulator (MEGA65 / CSG 4510 only) */
    Z,
    /** B base-page register (MEGA65 / CSG 4510 only) */
    B
}

