package dk.camelot64.kickc.fragment.synthesis;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Architectural guard for Stage 7.
 * <p>
 * The synthesis package must centralize final template construction in
 * {@link AsmFragmentSolutionLowerer}; the legacy {@code AsmFragmentSequencePlan}
 * boundary and its {@code toTemplate()} lowering path must stay deleted.
 */
public class TestNoTemplateLeaks {

    private static final Path SYNTHESIS_ROOT = Path.of("src", "main", "java", "dk", "camelot64", "kickc", "fragment", "synthesis");
    private static final String LOWERER_FILE = "AsmFragmentSolutionLowerer.java";

    @Test
    void noLegacySequencePlanOrDirectTemplateConstructionOutsideLowerer() throws IOException {
        assertTrue(Files.exists(SYNTHESIS_ROOT.resolve(LOWERER_FILE)), "Stage 7 requires AsmFragmentSolutionLowerer");

        List<Path> javaFiles;
        try (Stream<Path> paths = Files.walk(SYNTHESIS_ROOT)) {
            javaFiles = paths
                    .filter(path -> path.toString().endsWith(".java"))
                    .collect(Collectors.toList());
        }

        List<String> sequencePlanLeaks = javaFiles.stream()
                .filter(path -> !path.getFileName().toString().equals(LOWERER_FILE))
                .filter(path -> contains(path, "AsmFragmentSequencePlan") || contains(path, ".toTemplate("))
                .map(path -> SYNTHESIS_ROOT.relativize(path).toString())
                .sorted()
                .collect(Collectors.toList());
        assertEquals(List.of(), sequencePlanLeaks, "Legacy sequence-plan lowering must stay deleted");

        List<String> directConstructorLeaks = javaFiles.stream()
                .filter(path -> !path.getFileName().toString().equals(LOWERER_FILE))
                .filter(path -> contains(path, "new AsmFragmentTemplate("))
                .map(path -> SYNTHESIS_ROOT.relativize(path).toString())
                .sorted()
                .collect(Collectors.toList());
        assertEquals(List.of(), directConstructorLeaks,
                "AsmFragmentTemplate construction must be centralized in AsmFragmentSolutionLowerer");
    }

    private static boolean contains(Path path, String needle) {
        try {
            return Files.readString(path, StandardCharsets.UTF_8).contains(needle);
        } catch (IOException ex) {
            throw new RuntimeException("Unable to read " + path, ex);
        }
    }
}

