package dk.camelot64.kickc.fragment.microop;

/**
 * Identifies a CPU register visible to the fragment generator.
 * Intentionally limited to the three registers used by the MOS 6502 CPU family.
 * See [FRAG-MICROOP-IR].
 */
public enum RegisterId {
    /** Accumulator */
    A,
    /** X index register */
    X,
    /** Y index register */
    Y
}

