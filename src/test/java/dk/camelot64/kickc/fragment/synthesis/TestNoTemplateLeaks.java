package dk.camelot64.kickc.fragment.synthesis;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
    private static final Path BYTE_ASSIGNMENT_GENERATOR = SYNTHESIS_ROOT.resolve("AsmFragmentByteAssignmentGenerator.java");
    private static final Path ASSIGNMENT_GENERATOR = SYNTHESIS_ROOT.resolve("AsmFragmentAssignmentGenerator.java");
    private static final Path TABLE_GENERATOR = SYNTHESIS_ROOT.resolve("AsmFragmentTableGenerator.java");

    @Test
    void noLegacySequencePlanOrDirectTemplateConstructionOutsideLowerer() throws IOException {
        assertTrue(Files.exists(SYNTHESIS_ROOT.resolve(LOWERER_FILE)), "Stage 7 requires AsmFragmentSolutionLowerer");

        List<Path> javaFiles;
        try (Stream<Path> paths = Files.walk(SYNTHESIS_ROOT)) {
            javaFiles = paths
                    .filter(path -> path.toString().endsWith(".java"))
                    .toList();
        }

        List<String> sequencePlanLeaks = javaFiles.stream()
                .filter(path -> !path.getFileName().toString().equals(LOWERER_FILE))
                .filter(path -> contains(path, "AsmFragmentSequencePlan") || contains(path, ".toTemplate("))
                .map(path -> SYNTHESIS_ROOT.relativize(path).toString())
                .sorted()
                .toList();
        assertEquals(List.of(), sequencePlanLeaks, "Legacy sequence-plan lowering must stay deleted");

        List<String> directConstructorLeaks = javaFiles.stream()
                .filter(path -> !path.getFileName().toString().equals(LOWERER_FILE))
                .filter(path -> contains(path, "new AsmFragmentTemplate("))
                .map(path -> SYNTHESIS_ROOT.relativize(path).toString())
                .sorted()
                .toList();
        assertEquals(List.of(), directConstructorLeaks,
                "AsmFragmentTemplate construction must be centralized in AsmFragmentSolutionLowerer");
    }

    @Test
    void byteAssignmentGeneratorKeepsHybridHelpersDeleted() throws IOException {
        assertTrue(Files.exists(BYTE_ASSIGNMENT_GENERATOR), "Stage 8a guard requires AsmFragmentByteAssignmentGenerator");

        String source = Files.readString(BYTE_ASSIGNMENT_GENERATOR, StandardCharsets.UTF_8);

        assertFalse(source.contains("toHybridTemplate("),
                "Stage 8a must keep the legacy hybrid template escape hatch deleted");
        assertFalse(source.contains("private static MicroOps "),
                "Stage 8a must not reintroduce MicroOps-returning helper methods in AsmFragmentByteAssignmentGenerator");
    }

    @Test
    void tableGeneratorKeepsByteCompareHelpersDeleted() throws IOException {
        assertTrue(Files.exists(TABLE_GENERATOR), "Stage 8 compare guard requires AsmFragmentTableGenerator");

        String source = Files.readString(TABLE_GENERATOR, StandardCharsets.UTF_8);

        assertFalse(source.contains("generateByteCompareBodyViaOps("),
                "Stage 8 compare cleanup must keep byte-compare lowering out of AsmFragmentTableGenerator");
        assertFalse(source.contains("buildByteCompareSequence("),
                "Stage 8 compare cleanup must keep the byte-compare sequence helper deleted from AsmFragmentTableGenerator");
        assertFalse(source.contains("buildUnsignedCompareSequence("),
                "Stage 8 compare cleanup must keep unsigned compare helper fossils deleted from AsmFragmentTableGenerator");
        assertFalse(source.contains("buildSignedCompareSequence("),
                "Stage 8 compare cleanup must keep signed compare helper fossils deleted from AsmFragmentTableGenerator");
        assertFalse(source.contains("generateByteVsWordCompare("),
                "Stage 8 compare cleanup must keep byte-vs-word compare lowering out of AsmFragmentTableGenerator");
    }

    @Test
    void tableGeneratorKeepsByteAssignOpsHelpersDeleted() throws IOException {
        assertTrue(Files.exists(TABLE_GENERATOR), "Stage 8e guard requires AsmFragmentTableGenerator");

        String source = Files.readString(TABLE_GENERATOR, StandardCharsets.UTF_8);

        assertFalse(source.contains("generateByteAssignBodyViaOps("),
                "Stage 8e must keep byte-assign ops wrappers deleted from AsmFragmentTableGenerator");
        assertFalse(source.contains("buildByteAssignSequence("),
                "Stage 8e must keep byte-assign sequence helpers deleted from AsmFragmentTableGenerator");
        assertFalse(source.contains("scratchTransferSequence("),
                "Stage 8e must keep scratch-transfer sequence helpers deleted from AsmFragmentTableGenerator");
    }

    @Test
    void assignmentVisitorNoLongerReturnsTemplatesDirectly() throws IOException {
        assertTrue(Files.exists(ASSIGNMENT_GENERATOR), "Stage 8g guard requires AsmFragmentAssignmentGenerator");

        String source = Files.readString(ASSIGNMENT_GENERATOR, StandardCharsets.UTF_8);

        assertFalse(source.contains("BaseVisitor<AsmFragmentTemplate>"),
                "Stage 8g must keep AsmFragmentAssignmentGenerator from returning AsmFragmentTemplate directly as a visitor result type");
    }

    private static boolean contains(Path path, String needle) {
        try {
            return Files.readString(path, StandardCharsets.UTF_8).contains(needle);
        } catch (IOException ex) {
            throw new RuntimeException("Unable to read " + path, ex);
        }
    }
}

