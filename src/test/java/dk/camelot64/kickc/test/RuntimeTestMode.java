package dk.camelot64.kickc.test;

import dk.camelot64.kickc.Compiler;

/**
 * Contract for a runtime test mode variant.
 * Formalises the hook points where each test suite can customise
 * compiler behaviour and runtime artifact naming.
 *
 * <p>Default values match the base behaviour of {@link TestRuntime}:
 * no compiler changes, no mode description, {@code "runtimenone"} artifact tag.
 *
 * <p>Concrete implementations:
 * {@link TestRuntimeNone}, {@link TestRuntimeNormal},
 * {@link TestRuntimeCoalesced}, {@link TestRuntimeUplifted},
 * {@link TestRuntimeCompared}.
 */
public interface RuntimeTestMode {

    /** Configure the compiler for this mode (e.g. disable uplift, enable coalesce). Default: no-op. */
    default void configureCompiler(Compiler compiler) {}

    /**
     * Human-readable description printed before each compilation.
     * Default: {@code null} (nothing printed).
     */
    default String compilerModeDescription() { return null; }

    /** File-name tag prefix used for runtime artifact extensions (state/png/meta/trace). */
    default String runtimeArtifactTag() { return "runtimenone"; }
}

