package dk.camelot64.kickc.test;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Fast guard that validates AOT fixture sources exist in the expected location.
 */
public class TestAotLinkerSources {

    private record AotCase(String folder, String consumerSource, String librarySource, String generatedHeader, String makeBaseName) {
    }

    private static final List<AotCase> CASES = List.of(
            new AotCase("test1-export-2-functions", "test1-export-2-functions.c", "calc-lib.c", "calc-lib.i", "test1-export-2-functions"),
            new AotCase("test2-internal-function", "test2-internal-function.c", "calc-lib.c", "calc-lib.i", "test2-internal-function"),
            new AotCase("test3-different-types", "test3-different-types.c", "calc-lib.c", "calc-lib.i", "test3-different-types"),
            new AotCase("snake", "snake-library.c", "plot-lib.c", "plot-lib.i", "snake-library")
    );

    private static final List<String> VARIANTS = List.of(
            "mem-stackcall",
            "mem-varcall",
            "zp-stackcall",
            "zp-varcall"
    );

    @Test
    public void testAotFixtureSourcesExist() {
        for (AotCase aotCase : CASES) {
            Path caseRoot = Path.of("src/test/kc/aotlinker", aotCase.folder());
            assertTrue(Files.exists(caseRoot), "Missing AOT fixture folder: " + caseRoot.toAbsolutePath());

            Path consumerSource = caseRoot.resolve(aotCase.consumerSource());
            assertTrue(Files.exists(consumerSource), "Missing consumer source: " + consumerSource.toAbsolutePath());
            assertTrue(Files.exists(caseRoot.resolve(aotCase.librarySource())), "Missing library source: " + caseRoot.resolve(aotCase.librarySource()).toAbsolutePath());
            assertTrue(Files.exists(caseRoot.resolve(aotCase.generatedHeader())), "Missing generated header fixture: " + caseRoot.resolve(aotCase.generatedHeader()).toAbsolutePath());
            assertTrue(Files.exists(caseRoot.resolve("deploy_model.h")), "Missing deploy model header: " + caseRoot.resolve("deploy_model.h").toAbsolutePath());

            for (String variant : VARIANTS) {
                Path makeFile = caseRoot.resolve(variant).resolve(aotCase.makeBaseName() + ".m");
                assertTrue(Files.exists(makeFile), "Missing deployment variant makefile: " + makeFile.toAbsolutePath());
            }
        }
    }
}



