package dk.camelot64.kickc.fragment.microop;

/**
 * Feature flag for the micro-op IR code-generation path.
 * <p>
 * The micro-op path is disabled by default.  Enable it via:
 * <ul>
 *   <li>JVM system property: {@code -Dkickc.microop=true}</li>
 *   <li>Environment variable: {@code KICKC_MICROOP=1}</li>
 * </ul>
 * The flag is read once at class-load time and is therefore stable within a single
 * JVM run.  Tests that need to toggle it should fork a fresh JVM (Surefire
 * {@code forkCount=1} is the project default).
 * <p>
 * During Stage M1 this flag does nothing (the micro-op classes exist but are not
 * yet wired into {@link dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator}).
 * The flag comes into effect during per-phase rework (see [FRAG-MICROOP-PHASE-REWORK]).
 * <p>
 * See [FRAG-MICROOP-MIGRATION] for the gradual rollout plan.
 */
public final class MicroOpFeatureFlag {

    /**
     * {@code true} when the micro-op IR path is active.
     * Evaluated once at class-load time.
     */
    private static final boolean ENABLED =
            Boolean.getBoolean("kickc.microop") ||
            "1".equals(System.getenv("KICKC_MICROOP"));

    /**
     * Debug switch for byte-assign graph solver trace capture.
     * Enable via -Dkickc.microop.explain=true or KICKC_MICROOP_EXPLAIN=1.
     */
    private static final boolean EXPLAIN_ENABLED =
            Boolean.getBoolean("kickc.microop.explain") ||
            "1".equals(System.getenv("KICKC_MICROOP_EXPLAIN"));

    /** Returns {@code true} if the micro-op IR code-generation path is enabled. */
    public static boolean isEnabled() {
        return ENABLED;
    }

    /**
     * Returns {@code true} if the byte-assign graph solver should record rejected
     * alternatives for explain-trace output.
     */
    public static boolean isExplainEnabled() {
        return EXPLAIN_ENABLED;
    }

    private MicroOpFeatureFlag() {}
}

