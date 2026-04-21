package dk.camelot64.kickc.fragment.synthesis;

/**
 * Enum modelling multi-byte shift strategies for the fragment generator.
 * Each entry holds format-string templates for the first byte, chain bytes,
 * loop direction, and optional pre-sequence (for signed right-shift).
 * <p>
 * See [FRAG-MULTIBYTE-TABLES] Table E in fragment.md.
 * <p>
 * Template placeholders:
 * - {@code %s} = memory reference produced by {@code memRef(binding, offset)}
 */
public enum AsmFragmentGeneratorMultiByteShift {

    /**
     * Left shift (unsigned): asl lo, rol mid, rol hi — loop lo→hi.
     */
    LEFT_UNSIGNED("asl %s", "rol %s", false, null),

    /**
     * Right shift (unsigned): lsr hi, ror mid, ror lo — loop hi→lo.
     */
    RIGHT_UNSIGNED("lsr %s", "ror %s", true, null),

    /**
     * Right shift (signed/arithmetic): preserves sign bit.
     * Pre-sequence loads high byte and sets carry from sign via {@code cmp #$80}.
     * Then ror through all bytes hi→lo.
     */
    RIGHT_SIGNED("ror %s", "ror %s", true, "lda %s\ncmp #$80\n");

    /** Format template for the first byte instruction. {@code %s} = mem ref. */
    private final String firstByteTemplate;

    /** Format template for chained byte instructions (2nd through Nth). {@code %s} = mem ref. */
    private final String chainByteTemplate;

    /** True if shift proceeds from high byte to low byte (right shifts). */
    private final boolean highToLow;

    /** Optional pre-sequence emitted once before the first byte (signed right-shift setup). {@code %s} = high byte mem ref. */
    private final String preSequenceTemplate;

    AsmFragmentGeneratorMultiByteShift(
            String firstByteTemplate, String chainByteTemplate,
            boolean highToLow, String preSequenceTemplate) {
        this.firstByteTemplate = firstByteTemplate;
        this.chainByteTemplate = chainByteTemplate;
        this.highToLow = highToLow;
        this.preSequenceTemplate = preSequenceTemplate;
    }

    public String getFirstByteTemplate() { return firstByteTemplate; }
    public String getChainByteTemplate() { return chainByteTemplate; }
    public boolean isHighToLow() { return highToLow; }
    public String getPreSequenceTemplate() { return preSequenceTemplate; }

    /**
     * Check if this shift has a pre-sequence (e.g. signed right-shift needs lda+cmp#$80).
     *
     * @return true if preSequenceTemplate is non-null
     */
    public boolean hasPreSequence() { return preSequenceTemplate != null; }

    /**
     * Select the appropriate shift strategy from parameters.
     *
     * @param isLeft   true for left shift, false for right shift
     * @param isSigned true for signed (arithmetic) right-shift — ignored for left shifts
     * @return The matching shift strategy
     */
    public static AsmFragmentGeneratorMultiByteShift fromShiftParams(boolean isLeft, boolean isSigned) {
        if (isLeft) {
            return LEFT_UNSIGNED; // Left shifts are identical for signed and unsigned
        } else {
            return isSigned ? RIGHT_SIGNED : RIGHT_UNSIGNED;
        }
    }

    /**
     * Generate the complete shift sequence for a multi-byte value.
     *
     * @param binding   The memory binding slot (e.g. "m1", "z1")
     * @param byteWidth The number of bytes (2, 3, or 4)
     * @return The complete ASM sequence with newlines
     */
    public String generateShiftSequence(String binding, int byteWidth) {
        StringBuilder sb = new StringBuilder();

        if (highToLow) {
            // Right shift: hi → lo
            int hiOffset = byteWidth - 1;

            // Pre-sequence (signed right-shift only)
            if (hasPreSequence()) {
                sb.append(String.format(preSequenceTemplate, memRef(binding, hiOffset)));
            }

            // First byte (high)
            sb.append(String.format(firstByteTemplate, memRef(binding, hiOffset)));

            // Chain bytes (hi-1 down to lo)
            for (int i = hiOffset - 1; i >= 0; i--) {
                sb.append("\n").append(String.format(chainByteTemplate, memRef(binding, i)));
            }
        } else {
            // Left shift: lo → hi
            // First byte (low)
            sb.append(String.format(firstByteTemplate, memRef(binding, 0)));

            // Chain bytes (1 up to hi)
            for (int i = 1; i < byteWidth; i++) {
                sb.append("\n").append(String.format(chainByteTemplate, memRef(binding, i)));
            }
        }

        return sb.toString();
    }

    /**
     * Format a memory reference with byte offset.
     * Returns "{binding}" for offset 0, "{binding}+N" for offset N > 0.
     */
    private static String memRef(String binding, int offset) {
        if (offset == 0) {
            return "{" + binding + "}";
        } else {
            return "{" + binding + "}+" + offset;
        }
    }
}

