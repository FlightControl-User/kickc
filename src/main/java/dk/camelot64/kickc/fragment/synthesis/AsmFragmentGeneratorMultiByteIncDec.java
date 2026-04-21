package dk.camelot64.kickc.fragment.synthesis;

/**
 * Enum modelling multi-byte increment/decrement strategies for the fragment generator.
 * Each entry holds format-string templates for the structural ASM pattern.
 * <p>
 * See [FRAG-MULTIBYTE-TABLES] Table F in fragment.md.
 * <p>
 * Key insight: Multi-byte inc/dec uses the Z flag (set by inc/dec), NOT the carry flag.
 * This is fundamentally different from the ALU carry chain.
 */
public enum AsmFragmentGeneratorMultiByteIncDec {

    /**
     * Multi-byte increment pattern.
     * <p>
     * Structure (for 3 bytes):
     * <pre>
     * inc {m1}      ← byte 0
     * bne !e+
     * inc {m1}+1    ← byte 1
     * bne !e+
     * inc {m1}+2    ← byte 2 (highest)
     * !e:
     * </pre>
     * All early exits converge on a single end label.
     * Template: {@code %s} = full mem ref (e.g. "{m1}", "{m1}+1")
     */
    INCREMENT("inc %s", "bne !e+", "!e:"),

    /**
     * Multi-byte decrement pattern.
     * <p>
     * Structure (for 3 bytes):
     * <pre>
     * lda {m1}      ← check byte 0 (lo)
     * bne !a+       ← if non-zero, skip to dec sequence starting at byte 0
     * lda {m1}+1    ← check byte 1 (mid)
     * bne !b+       ← if non-zero, skip to dec sequence starting at byte 1
     * dec {m1}+2    ← dec byte 2 (hi) — always done when all lower bytes are zero
     * !b:
     * dec {m1}+1    ← dec byte 1
     * !a:
     * dec {m1}      ← dec byte 0 — always done
     * </pre>
     * Uses sequential label chars ('a', 'b', ...) — one per intermediate byte.
     * Template: {@code %s} = full mem ref (e.g. "{m1}", "{m1}+1")
     */
    DECREMENT("dec %s", "lda %s", "bne !%c+", "!%c:");

    // --- Fields ---

    /** Action template for the operation (inc or dec). %s = mem ref with offset. */
    private final String actionTemplate;

    // INCREMENT-specific fields
    /** Skip template for increment (bne to end label). */
    private final String incSkipTemplate;
    /** End label template for increment. */
    private final String incEndLabelTemplate;

    // DECREMENT-specific fields (stored in the same constructor slots, reinterpreted)
    /** Check template for decrement (lda before bne). %s = mem ref with offset. */
    private final String decCheckTemplate;
    /** Skip template for decrement (bne with char label). %c = label char. */
    private final String decSkipTemplate;
    /** Label template for decrement. %c = label char. */
    private final String decLabelTemplate;

    // Constructor for INCREMENT
    AsmFragmentGeneratorMultiByteIncDec(String actionTemplate, String incSkipTemplate, String incEndLabelTemplate) {
        this.actionTemplate = actionTemplate;
        this.incSkipTemplate = incSkipTemplate;
        this.incEndLabelTemplate = incEndLabelTemplate;
        this.decCheckTemplate = null;
        this.decSkipTemplate = null;
        this.decLabelTemplate = null;
    }

    // Constructor for DECREMENT
    AsmFragmentGeneratorMultiByteIncDec(String actionTemplate, String decCheckTemplate, String decSkipTemplate, String decLabelTemplate) {
        this.actionTemplate = actionTemplate;
        this.incSkipTemplate = null;
        this.incEndLabelTemplate = null;
        this.decCheckTemplate = decCheckTemplate;
        this.decSkipTemplate = decSkipTemplate;
        this.decLabelTemplate = decLabelTemplate;
    }

    public String getActionTemplate() { return actionTemplate; }

    /**
     * Generate the complete inc/dec sequence for a multi-byte value.
     *
     * @param binding   The memory binding slot (e.g. "m1", "z1")
     * @param byteWidth The number of bytes (2, 3, or 4)
     * @return The complete ASM sequence with newlines
     */
    public String generateSequence(String binding, int byteWidth) {
        if (this == INCREMENT) {
            return generateIncrementSequence(binding, byteWidth);
        } else {
            return generateDecrementSequence(binding, byteWidth);
        }
    }

    /**
     * INCREMENT: inc {lo}; bne !e+; inc {mid}; bne !e+; ... inc {hi}; !e:
     */
    private String generateIncrementSequence(String binding, int byteWidth) {
        StringBuilder sb = new StringBuilder();

        // Bytes 0 through N-2: inc + bne !e+
        for (int i = 0; i < byteWidth - 1; i++) {
            if (i > 0) sb.append("\n");
            sb.append(String.format(actionTemplate, memRef(binding, i)));
            sb.append("\n").append(incSkipTemplate);
        }

        // Byte N-1 (highest): inc only, then end label
        sb.append("\n").append(String.format(actionTemplate, memRef(binding, byteWidth - 1)));
        sb.append("\n").append(incEndLabelTemplate);

        return sb.toString();
    }

    /**
     * DECREMENT: check phase lo→hi, then dec phase hi→lo with reverse labels.
     */
    private String generateDecrementSequence(String binding, int byteWidth) {
        StringBuilder sb = new StringBuilder();

        // Number of intermediate labels needed: byteWidth - 1
        // Label chars: 'a', 'b', 'c', ...

        // Check phase: bytes 0 through N-2 (lo → mid)
        for (int i = 0; i < byteWidth - 1; i++) {
            if (i > 0) sb.append("\n");
            char labelChar = (char) ('a' + i);
            sb.append(String.format(decCheckTemplate, memRef(binding, i)));
            sb.append("\n").append(String.format(decSkipTemplate, labelChar));
        }

        // Dec highest byte (always reached when all lower bytes are zero)
        sb.append("\n").append(String.format(actionTemplate, memRef(binding, byteWidth - 1)));

        // Dec phase with labels: bytes N-2 down to 0 (hi-1 → lo)
        for (int i = byteWidth - 2; i >= 0; i--) {
            char labelChar = (char) ('a' + i);
            sb.append("\n").append(String.format(decLabelTemplate, labelChar));
            sb.append("\n").append(String.format(actionTemplate, memRef(binding, i)));
        }

        return sb.toString();
    }

    /**
     * Format a memory reference with byte offset.
     * Returns "{binding}" for offset 0, "{binding}+N" for offset N > 0.
     * Braces are included so templates use plain {@code %s} without extra wrapping.
     */
    private static String memRef(String binding, int offset) {
        if (offset == 0) {
            return "{" + binding + "}";
        } else {
            return "{" + binding + "}+" + offset;
        }
    }

    /**
     * Select the appropriate strategy from the operator.
     *
     * @param isIncrement true for increment, false for decrement
     * @return The matching strategy
     */
    public static AsmFragmentGeneratorMultiByteIncDec fromIsIncrement(boolean isIncrement) {
        return isIncrement ? INCREMENT : DECREMENT;
    }
}



