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
    private static final Path CONDITIONAL_JUMP_GENERATOR = SYNTHESIS_ROOT.resolve("AsmFragmentConditionalJumpGenerator.java");
    private static final Path ASSIGNMENT_GENERATOR = SYNTHESIS_ROOT.resolve("AsmFragmentAssignmentGenerator.java");
    private static final Path MULTI_BYTE_ASSIGNMENT_GENERATOR = SYNTHESIS_ROOT.resolve("AsmFragmentMultiByteAssignmentGenerator.java");
    private static final Path TABLE_GENERATOR = SYNTHESIS_ROOT.resolve("AsmFragmentTableGenerator.java");
    private static final Path FRAGMENT_GOAL_BUILDER = SYNTHESIS_ROOT.resolve("FragmentGoalBuilder.java");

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
    void conditionalJumpGeneratorKeepsIndexedYWordShortcutAsEmitterNotLowerer() throws IOException {
        assertTrue(Files.exists(CONDITIONAL_JUMP_GENERATOR),
                "Stage 8c guard requires AsmFragmentConditionalJumpGenerator");

        String source = Files.readString(CONDITIONAL_JUMP_GENERATOR, StandardCharsets.UTF_8);

        assertFalse(source.contains("tryGenerateIndexedYWordCompareJump("),
                "Stage 8c must keep the deleted indexed-Y word compare template helper from returning");
        assertFalse(source.contains("isIndexedYWordCompareShortcut("),
                "Stage 8c must keep the indexed-Y word compare pre-check helper deleted");
        assertFalse(source.contains("appendUnsignedWordVsZeroCompareJump("),
                "Stage 8c must keep the unsigned word-vs-zero helper layer deleted");
        assertFalse(source.contains("appendUnsignedWordVsByteCompareJump("),
                "Stage 8c must keep the unsigned word-vs-byte helper layer deleted");
        assertFalse(source.contains("appendUnsignedWordVsWordCompareJump("),
                "Stage 8c must keep the unsigned word-vs-word helper layer deleted");
        assertFalse(source.contains("buildWordCompareRightOperand("),
                "Stage 8c must keep the word-compare operand record builder deleted");
        assertFalse(source.contains("appendByteVsWordCompareJump("),
                "Stage 8c must keep the byte-vs-word helper seam deleted");
        assertFalse(source.contains("appendIndexedYWordCompareShortcut("),
                "Stage 8c must keep the indexed-Y word compare helper seam deleted");
        assertFalse(source.contains("appendByteRightGreaterThanLeftLow("),
                "Stage 8c must keep the byte-right greater-than helper seam deleted");
        assertFalse(source.contains("appendCompareLeftLowAgainstByteRight("),
                "Stage 8c must keep the low-byte compare helper seam deleted");
        assertFalse(source.contains("appendLoadByteToAFromRight("),
                "Stage 8c must keep the right-byte load helper seam deleted");
        assertFalse(source.contains("appendWordDerefByteCompare("),
                "Stage 8c must keep the word-deref byte compare helper seam deleted");
        assertFalse(source.contains("appendUnsignedCompareOps("),
                "Stage 8c must keep the unsigned compare wrapper helper deleted");
        assertFalse(source.contains("appendUnsignedBranches("),
                "Stage 8c must keep the unsigned branch helper seam deleted");
        assertFalse(source.contains("private record CompareRightOperand("),
                "Stage 8c must keep the helper-specific compare operand record deleted");
        assertFalse(source.contains("compareOperandUsesY("),
                "Stage 8c must keep the Y-preservation precheck helper deleted");
        assertFalse(source.contains("appendDerefByteLoad("),
                "Stage 8c must keep the deref-byte load helper seam deleted");
        assertFalse(source.contains("matchNestedQIndexedPointerLoad("),
                "Stage 8c must keep nested q-indexed pointer value building centralized instead of reintroducing a local matcher");
        assertFalse(source.contains("private static ValueSlot qPointerWord("),
                "Stage 8c must keep q-pointer structural value building shared instead of duplicated in the conditional-jump generator");
        assertFalse(source.contains("generateByteCompareBodyViaOps("),
                "Stage 8c must keep the raw string-returning byte compare entrypoint deleted");
        assertFalse(source.contains("touchDirectCompareGraphPath("),
                "Stage 8c must keep the one-use direct-compare graph touch helper deleted");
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
    void indexedDerefAssignmentGeneratorKeepsPointerShapeBuildersCentralized() throws IOException {
        Path indexedDerefAssignmentGenerator = SYNTHESIS_ROOT.resolve("AsmFragmentIndexedDerefAssignmentGenerator.java");
        assertTrue(Files.exists(indexedDerefAssignmentGenerator), "Stage 8 reuse guard requires the merged indexed-deref generator");

        String source = Files.readString(indexedDerefAssignmentGenerator, StandardCharsets.UTF_8);

        assertFalse(source.contains("private static ValueSlot qPointerWord("),
                "Shared q-pointer structural value building must stay centralized after merging indexed-deref load/store generation");
        assertFalse(source.contains("memPointerWordValue("),
                "Shared memory-pointer structural value building must not be duplicated in AsmFragmentIndexedDerefAssignmentGenerator");
    }

    @Test
    void assignmentVisitorNoLongerReturnsTemplatesDirectly() throws IOException {
        assertTrue(Files.exists(ASSIGNMENT_GENERATOR), "Stage 8g guard requires AsmFragmentAssignmentGenerator");

        String source = Files.readString(ASSIGNMENT_GENERATOR, StandardCharsets.UTF_8);

        assertFalse(source.contains("BaseVisitor<AsmFragmentTemplate>"),
                "Stage 8g must keep AsmFragmentAssignmentGenerator from returning AsmFragmentTemplate directly as a visitor result type");
        assertFalse(source.contains("AssignmentRoute"),
                "Stage 8a must keep legacy assignment-route naming out of AsmFragmentAssignmentGenerator");
        assertTrue(source.contains("FragmentGoalBuilder"),
                "Stage 8a should build exact goals during assignment visitation via FragmentGoalBuilder");
    }

    @Test
    void fragmentGoalBuilderExistsForAstFirstGoalBuilding() {
        assertTrue(Files.exists(FRAGMENT_GOAL_BUILDER),
                "Stage 8a requires FragmentGoalBuilder for AST-first exact-goal construction");
    }

    @Test
    void multiByteAssignmentGeneratorNoLongerReturnsTemplatesDirectly() throws IOException {
        assertTrue(Files.exists(MULTI_BYTE_ASSIGNMENT_GENERATOR),
                "Stage 8b guard requires AsmFragmentMultiByteAssignmentGenerator");

        String source = Files.readString(MULTI_BYTE_ASSIGNMENT_GENERATOR, StandardCharsets.UTF_8);

        assertFalse(source.contains("AsmFragmentTemplate"),
                "Stage 8b must keep AsmFragmentMultiByteAssignmentGenerator from directly returning AsmFragmentTemplate");
    }

    private static boolean contains(Path path, String needle) {
        try {
            return Files.readString(path, StandardCharsets.UTF_8).contains(needle);
        } catch (IOException ex) {
            throw new RuntimeException("Unable to read " + path, ex);
        }
    }
}

