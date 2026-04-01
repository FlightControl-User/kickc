package dk.camelot64.kickc.test;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import java.util.List;

/**
 * AOT linker runtime fixture for multi-source input.
 *
 * <p>Disabled for now because runtime behavior is still under active AOT migration.
 * The class exists to keep the compile-time wiring and fixture paths validated in source.
 */
@Disabled("AOT runtime fixture is expected to fail until linker migration phases land.")
public class TestAotLinkerRuntimeFixture extends TestAotLinker {

    private static final List<String> VARIANTS = List.of(
            "mem-stackcall",
            "mem-varcall",
            "zp-stackcall",
            "zp-varcall"
    );

    private void runAllVariants(String caseFolder, String makeBaseName) throws Exception {
        for (String variant : VARIANTS) {
            String makePath = "src/test/kc/aotlinker/" + caseFolder + "/" + variant + "/" + makeBaseName + ".m";
            compileAndRuntimeMakefile(makePath);
        }
    }

    @Test
    public void testAotFixtureExportTwoFunctions() throws Exception {
        runAllVariants("test1-export-2-functions", "test1-export-2-functions");
    }

    @Test
    public void testAotFixtureInternalFunction() throws Exception {
        runAllVariants("test2-internal-function", "test2-internal-function");
    }

    @Test
    public void testAotFixtureDifferentTypes() throws Exception {
        runAllVariants("test3-different-types", "test3-different-types");
    }

    @Test
    public void testAotFixtureSnake() throws Exception {
        runAllVariants("snake", "snake-library");
    }
}



