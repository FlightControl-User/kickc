package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.model.TargetCpu;

/**
 * Goal-first ASM fragment generator facade.
 *
 * <p>Legacy semantic-access, sequence-builder, and direct ASM body helper paths
 * have been removed. Unsupported signatures must be reintroduced as exact
 * {@link dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal} construction
 * plus producer-table graph coverage.
 */
public class AsmFragmentTableGenerator {

    public static void resetThreadDiagnostics() {
        FragmentAStarSolver.resetThreadDiagnostics();
    }

    /**
     * Attempt to generate a fragment template for the given parsed signature.
     */
    public static AsmFragmentTemplate generate(AsmFragmentSignature signature, TargetCpu targetCpu) {
        if (signature == null || targetCpu == null) return null;
        resetThreadDiagnostics();

        if (signature instanceof AsmFragmentSignature.Assignment assignment) {
            return generateAssignment(assignment, targetCpu);
        }
        if (signature instanceof AsmFragmentSignature.ConditionalJump conditionalJump) {
            return AsmFragmentConditionalJumpGenerator.generate(conditionalJump, targetCpu);
        }
        return null;
    }

    private static AsmFragmentTemplate generateAssignment(AsmFragmentSignature.Assignment assignment, TargetCpu targetCpu) {
        if (assignment == null || assignment.getLValue() == null) return null;
        AsmFragmentAssignmentGenerator.AssignmentPlan route =
                assignment.getLValue().accept(new AsmFragmentAssignmentGenerator(assignment, targetCpu));
        return route == null ? null : route.emit();
    }

    static boolean isByteVar(String varName) {
        return varName != null && (varName.startsWith("vbu") || varName.startsWith("vbs") || varName.startsWith("vbo"));
    }

    static boolean isByteAssignLocation(AsmFragmentGeneratorLocation loc) {
        return switch (loc) {
            case REG_A, REG_X, REG_Y, REG_Z, ZEROPAGE, MEMORY -> true;
            default -> false;
        };
    }

    /**
     * Extract the binding slot from a signature variable name.
     * Registers have no binding; memory, zero-page, and constants use the final two characters.
     */
    static String extractBinding(String varName) {
        if (varName == null) return null;
        if (varName.endsWith("aa") || varName.endsWith("xx") || varName.endsWith("yy") || varName.endsWith("zz")) {
            return null;
        }
        return varName.length() >= 2 ? varName.substring(varName.length() - 2) : null;
    }

    static String formatBinding(String binding) {
        return binding == null ? "" : "{" + binding + "}";
    }
}
