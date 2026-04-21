package dk.camelot64.kickc.fragment.microop;

/**
 * Code-quality score for a lowered {@link AsmLines}.
 * <p>
 * Lower is better. Tie-break order: bytes first, then cycles, then lexicographic
 * ASM string to guarantee determinism across JVM runs and rule-iteration orders.
 * <p>
 * See [FRAG-MICROOP-SELECTOR] cost model.
 */
public record CostScore(int bytes, int cycles) implements Comparable<CostScore> {

    /** A sentinel "worst" score used as an initial value when searching for the minimum. */
    public static final CostScore WORST = new CostScore(Integer.MAX_VALUE, Integer.MAX_VALUE);

    @Override
    public int compareTo(CostScore other) {
        int cmp = Integer.compare(this.bytes, other.bytes);
        if (cmp != 0) return cmp;
        return Integer.compare(this.cycles, other.cycles);
    }

    @Override
    public String toString() {
        return bytes + "B/" + cycles + "c";
    }
}

