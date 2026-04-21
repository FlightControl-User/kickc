package dk.camelot64.kickc.fragment.microop;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The lines of assembly code produced by {@link CpuTarget#lowerAll(MicroOpSequence)}.
 * <p>
 * Each entry is a single KickC fragment template line.  Lines may contain KickC
 * binding placeholders such as <code>{m1}</code> or <code>{z1}+2</code>.
 * <p>
 * See [FRAG-MICROOP-SELECTOR].
 */
public final class AsmLines {

    private final List<String> lines;

    public AsmLines(List<String> lines) {
        this.lines = Collections.unmodifiableList(new ArrayList<>(lines));
    }

    /** Return an immutable ordered list of the emitted lines. */
    public List<String> getLines() {
        return lines;
    }

    /**
     * Join all lines with {@code \n} to produce a KickC fragment template body.
     * Empty / blank entries are silently dropped.
     */
    public String toAsmBody() {
        StringBuilder sb = new StringBuilder();
        for (String line : lines) {
            String trimmed = line.strip();
            if (!trimmed.isEmpty()) {
                if (sb.length() > 0) sb.append('\n');
                sb.append(trimmed);
            }
        }
        return sb.toString();
    }

    @Override
    public String toString() {
        return toAsmBody();
    }

    // -------------------------------------------------------------------------
    // Factory helpers
    // -------------------------------------------------------------------------

    /** Create from a varargs array of lines (each may be multi-line via embedded {@code \n}). */
    public static AsmLines of(String... rawLines) {
        Builder b = builder();
        for (String l : rawLines) b.add(l);
        return b.build();
    }

    /** Return an empty AsmLines instance. */
    public static AsmLines empty() {
        return new AsmLines(Collections.emptyList());
    }

    public static Builder builder() {
        return new Builder();
    }

    // -------------------------------------------------------------------------
    // Builder
    // -------------------------------------------------------------------------

    public static final class Builder {

        private final List<String> lines = new ArrayList<>();

        /**
         * Append a single ASM line.
         * Strings containing embedded {@code \n} are split and each part added separately.
         */
        public Builder add(String line) {
            if (line == null || line.isEmpty()) return this;
            // Support multi-line strings from legacy format helpers
            for (String part : line.split("\n", -1)) {
                String trimmed = part.strip();
                if (!trimmed.isEmpty()) lines.add(trimmed);
            }
            return this;
        }

        /** Append all lines from another {@link AsmLines} instance. */
        public Builder addAll(AsmLines other) {
            lines.addAll(other.lines);
            return this;
        }

        public AsmLines build() {
            return new AsmLines(lines);
        }
    }
}

