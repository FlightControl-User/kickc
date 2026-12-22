package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.synthesis.graph.CallingConventionRules;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAddresses;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.ConsumerRequirement;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGraphPolicy;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode;
import dk.camelot64.kickc.model.TargetCpu;

import java.util.Set;

/** Scalar and wide values use graph search. Stack and calling conventions
 * have fixed external effects and use dedicated typed rule tables. */
public class AsmFragmentTableGenerator {

    public static void resetThreadDiagnostics() {
        FragmentAStarSolver.resetThreadDiagnostics();
    }

    /**
     * Attempt to generate a fragment template for the given parsed signature.
     */
    public static AsmFragmentTemplate generate(AsmFragmentSignature signature, TargetCpu targetCpu) {
        return generate(signature, targetCpu, FragmentIndexRanges.forSignature(signature));
    }

    /** The resulting template is valid only for bindings satisfying the supplied facts. */
    static AsmFragmentTemplate generate(AsmFragmentSignature signature, TargetCpu targetCpu, FragmentAddresses addresses) {
        return generate(signature, targetCpu, addresses, null);
    }

    static AsmFragmentTemplate generate(AsmFragmentSignature signature, TargetCpu targetCpu, FragmentAddresses addresses,
                                        ConsumerRequirement consumer) {
        if (signature == null || targetCpu == null) return null;
        resetThreadDiagnostics();

        if (signature instanceof AsmFragmentSignature.Assignment assignment) {
            if (assignment.getLValue() == null || assignment.getRValue() == null) return null;
            AsmFragmentTemplate stack = StackRules.generate(assignment, targetCpu);
            return stack == null ? generateAssignment(assignment, targetCpu, addresses, Set.of(), consumer) : stack;
        }
        if (signature instanceof AsmFragmentSignature.ExprSideEffect)
            return StackRules.generate(signature, targetCpu);
        if (signature instanceof AsmFragmentSignature.ConditionalJump conditionalJump) {
            return AsmFragmentConditionalJumpGenerator.generate(conditionalJump, targetCpu);
        }
        return CallingConventionRules.generate(signature, targetCpu);
    }

    static AsmFragmentTemplate generateAssignment(AsmFragmentSignature.Assignment assignment, TargetCpu targetCpu,
                                                   FragmentAddresses addresses, Set<ResourceNode> preserve) {
        return generateAssignment(assignment, targetCpu, addresses, preserve, null);
    }

    static AsmFragmentTemplate generateAssignment(AsmFragmentSignature.Assignment assignment, TargetCpu targetCpu,
                                                   FragmentAddresses addresses, Set<ResourceNode> preserve, ConsumerRequirement consumer) {
        FragmentGoal goal = assignment.getLValue().accept(new AsmFragmentAssignmentGenerator(assignment, targetCpu));
        if (goal == null) return null;
        goal = goal.withAddresses(addresses).withConsumer(consumer);
        if (preserve.isEmpty())
            return AsmFragmentSolutionLowerer.solveToTemplate(assignment.getName(), goal, targetCpu);
        var policy = FragmentGraphPolicy.withProtected(preserve.toArray(ResourceNode[]::new));
        var solution = FragmentAStarSolver.solveGoal(goal, policy);
        return solution == null ? null : AsmFragmentSolutionLowerer.lower(assignment.getName(), solution, targetCpu);
    }

    static boolean isByteVar(String varName) {
        return varName != null && (varName.startsWith("vbu") || varName.startsWith("vbs") || varName.startsWith("vbo"));
    }

    /**
     * Extract the binding slot from a signature variable name.
     * Registers have no binding; memory, zero-page, and constants use the final two characters.
     */
    static String extractBinding(String varName) {
        if (varName == null || varName.length() < 2) return null;
        AsmFragmentGeneratorLocation location = AsmFragmentGeneratorLocation.fromSignatureVar(varName);
        return location != null && location.isRegister() ? null : varName.substring(varName.length() - 2);
    }
}
