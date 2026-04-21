package dk.camelot64.kickc.test;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * AOT multi-source runtime batch suite: compile each alphabet fixture variant
 * once per optimization mode, run once per mode.
 *
 * <p>The {@code alphabet} fixture is compiled across four deployment variants
 * (mem-stackcall, mem-varcall, zp-stackcall, zp-varcall) × four optimization modes
 * (none, normal, coalesced, uplifted), producing <b>16 compilations</b> in total:
 *
 * <ul>
 *   <li><b>mem-stackcall</b> — {@code var_model(mem)} + {@code __stackcall}</li>
 *   <li><b>mem-varcall</b>   — {@code var_model(mem)} + {@code __varcall}</li>
 *   <li><b>zp-stackcall</b>  — {@code var_model(zp)}  + {@code __stackcall}</li>
 *   <li><b>zp-varcall</b>    — {@code var_model(zp)}  + {@code __varcall}</li>
 * </ul>
 *
 * <p>For each variant, the inherited {@link TestRuntimeAll} batch loop drives the
 * four optimization modes in order:
 * <ol>
 *   <li><b>none</b>      — uplift disabled, coalesce disabled</li>
 *   <li><b>normal</b>    — uplift disabled, normal coalesce behaviour</li>
 *   <li><b>coalesced</b> — uplift disabled, zero-page coalesce enabled</li>
 *   <li><b>uplifted</b>  — uplift enabled,  zero-page coalesce enabled</li>
 * </ol>
 *
 * <p>Target platform: {@code rt.tgt} (MOS 6502 CPU, C64 runtime emulator, no BASIC upstart).
 *
 * <p>In addition to the four AOT alphabet tests, this suite inherits the full standard
 * {@link TestRuntime} battery from the parent chain; those cases run through the same
 * four-mode loop via the single-source fall-through path in {@link TestAotLinker}.
 */
public class TestAotRuntimeAllOnce extends TestAotLinker {

    /** Root folder for the alphabet AOT fixture, relative to the project root. */
    private static final String ALPHABET_FOLDER = "src/test/kc/aotlinker/alphabet";

    @BeforeAll
    public static void setUp() {
        setUpSuite("testaotlinkerallonce", "TestAotRuntimeAllOnce");
    }

    @AfterAll
    public static void tearDown() {
        tearDownSuite();
    }

    /**
     * One runtime execution per compiled mode — analogous to {@link TestRuntimeAllOnce}.
     * The parent default is already 1; this override makes the intent explicit.
     */
    @Override
    protected int runtimeRunsPerMode() {
        return 1;
    }

    // ── AOT alphabet variant tests ─────────────────────────────────────────────
    // Each @Test is executed once per optimization mode by the TestRuntimeAll
    // batch loop.  4 variants × 4 modes = 16 total AOT compilations.

    /** Compile and run alphabet under mem-stackcall in all four optimization modes. */
    @Test
    public void testAlphabetMemStackcall() throws Exception {
        compileAndRuntimeMakefile(ALPHABET_FOLDER + "/mem-stackcall/alphabet-library.m");
    }

    /** Compile and run alphabet under mem-varcall in all four optimization modes. */
    @Test
    public void testAlphabetMemVarcall() throws Exception {
        compileAndRuntimeMakefile(ALPHABET_FOLDER + "/mem-varcall/alphabet-library.m");
    }

    /** Compile and run alphabet under zp-stackcall in all four optimization modes. */
    @Test
    public void testAlphabetZpStackcall() throws Exception {
        compileAndRuntimeMakefile(ALPHABET_FOLDER + "/zp-stackcall/alphabet-library.m");
    }

    /** Compile and run alphabet under zp-varcall in all four optimization modes. */
    @Test
    public void testAlphabetZpVarcall() throws Exception {
        compileAndRuntimeMakefile(ALPHABET_FOLDER + "/zp-varcall/alphabet-library.m");
    }
}

