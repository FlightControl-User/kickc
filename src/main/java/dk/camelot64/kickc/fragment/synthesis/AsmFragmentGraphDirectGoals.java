package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.microop.CpuTarget;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentSolution;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode;
import dk.camelot64.kickc.model.values.ConstantInteger;

import java.util.Objects;

/**
 * Shared canonical direct-goal helpers for graph-backed byte generators.
 */
final class AsmFragmentGraphDirectGoals {

    private AsmFragmentGraphDirectGoals() {
    }

    record DirectByteOperand(ResourceNode node, String binding) {
    }

    /** Top ZP address for scratch slots allocated by the A* solver (canonical: $ff). */
    static final int SOLVER_SCRATCH_TOP = 0xff;

    /** Canonical first 2-byte scratch-pointer slot allocated by {@link dk.camelot64.kickc.fragment.microop.ScratchAllocator}. */
    static final ScratchSlot SOLVER_SCRATCH_PTR_0 = new ScratchSlot(2, 2);

    /** Canonical second 2-byte scratch-pointer slot allocated by {@link dk.camelot64.kickc.fragment.microop.ScratchAllocator}. */
    static final ScratchSlot SOLVER_SCRATCH_PTR_1 = new ScratchSlot(3, 2);

    static FragmentSolution solveGoal(FragmentGoal goal) {
        Objects.requireNonNull(goal, "FragmentGoal required for edge search (no fallback)");
        return FragmentAStarSolver.solveGoal(goal);
    }

    static dk.camelot64.kickc.fragment.AsmFragmentTemplate solveGoalToTemplate(
            String signature,
            FragmentGoal goal,
            dk.camelot64.kickc.model.TargetCpu targetCpu) {
        Objects.requireNonNull(goal, "FragmentGoal required for edge search (no fallback)");
        FragmentSolution solution = solveGoal(goal);
        if (solution == null) return null;
        return AsmFragmentSolutionLowerer.lower(signature, solution, targetCpu, SOLVER_SCRATCH_TOP);
    }

    static String solveGoalToAsm(FragmentGoal goal, CpuTarget cpuTarget) {
        Objects.requireNonNull(goal, "FragmentGoal required for edge search (no fallback)");
        FragmentSolution solution = solveGoal(goal);
        if (solution == null) return null;
        return AsmFragmentSolutionLowerer.lowerBody(solution, cpuTarget, SOLVER_SCRATCH_TOP);
    }

    static String solveGoalToAsm(FragmentGoal goal, dk.camelot64.kickc.model.TargetCpu targetCpu) {
        Objects.requireNonNull(goal, "FragmentGoal required for edge search (no fallback)");
        FragmentSolution solution = solveGoal(goal);
        if (solution == null) return null;
        return AsmFragmentSolutionLowerer.lowerBody(solution, targetCpu, SOLVER_SCRATCH_TOP);
    }

    static dk.camelot64.kickc.fragment.synthesis.graph.AluOp toGraphAluOp(
            AsmFragmentGeneratorAluOp aluOp) {
        return switch (aluOp) {
            case PLUS -> dk.camelot64.kickc.fragment.synthesis.graph.AluOp.PLUS;
            case MINUS -> dk.camelot64.kickc.fragment.synthesis.graph.AluOp.MINUS;
            case BAND -> dk.camelot64.kickc.fragment.synthesis.graph.AluOp.AND;
            case BOR -> dk.camelot64.kickc.fragment.synthesis.graph.AluOp.OR;
            case BXOR -> dk.camelot64.kickc.fragment.synthesis.graph.AluOp.XOR;
            default -> null;
        };
    }

    static DirectByteOperand directByteOperand(
            AsmFragmentGeneratorLocation loc,
            String binding) {
        if (loc == null) return null;
        return switch (loc) {
            case REG_A -> new DirectByteOperand(ResourceNode.A, null);
            case REG_X -> new DirectByteOperand(ResourceNode.X, null);
            case REG_Y -> new DirectByteOperand(ResourceNode.Y, null);
            case REG_Z -> new DirectByteOperand(ResourceNode.Z, null);
            case MEMORY, ZEROPAGE ->
                    binding == null ? null : new DirectByteOperand(ResourceNode.M, binding);
            case CONSTANT ->
                    binding == null ? null : new DirectByteOperand(ResourceNode.C, binding);
            // Stage 4: indexed/deref forms are synthesized from structural expressions,
            // not from legacy encoded string bindings.
            case IDX_CONST_X, IDX_CONST_Y, IDX_ZP_X, IDX_ZP_Y, DEREF_ZP, DEREF_MEM, DEREF_MEM_Y -> null;
            default -> null;
        };
    }

    static ResourceNode toByteAssignTargetNode(AsmFragmentGeneratorLocation loc) {
        if (loc == null) return null;
        return switch (loc) {
            case REG_A -> ResourceNode.A;
            case REG_X -> ResourceNode.X;
            case REG_Y -> ResourceNode.Y;
            case REG_Z -> ResourceNode.Z;
            case ZEROPAGE, MEMORY -> ResourceNode.M;
            default -> null;
        };
    }

    static AsmFragmentSignatureExpr exprFromLocation(
            AsmFragmentGeneratorLocation loc,
            String binding,
            String immediateValue) {
        if (loc == null) return null;
        if (loc == AsmFragmentGeneratorLocation.CONSTANT && immediateValue != null) {
            try {
                return new AsmFragmentSignatureExpr.Number(new ConstantInteger(Long.parseLong(immediateValue)));
            } catch (NumberFormatException ex) {
                return null;
            }
        }
        AsmFragmentSignatureExpr base = variableExprForLocation(loc, binding);
        if (base != null) return base;
        AsmFragmentSignatureExpr regX = variableExprForLocation(AsmFragmentGeneratorLocation.REG_X, null);
        AsmFragmentSignatureExpr regY = variableExprForLocation(AsmFragmentGeneratorLocation.REG_Y, null);
        AsmFragmentSignatureExpr ptr;
        return switch (loc) {
            case IDX_CONST_X -> {
                ptr = variableExprForLocation(AsmFragmentGeneratorLocation.CONSTANT, binding);
                yield ptr == null ? null : new AsmFragmentSignatureExpr.DerefIdx(ptr, regX);
            }
            case IDX_CONST_Y -> {
                ptr = variableExprForLocation(AsmFragmentGeneratorLocation.CONSTANT, binding);
                yield ptr == null ? null : new AsmFragmentSignatureExpr.DerefIdx(ptr, regY);
            }
            case IDX_ZP_X -> {
                ptr = variableExprForLocation(AsmFragmentGeneratorLocation.ZEROPAGE, binding);
                yield ptr == null ? null : new AsmFragmentSignatureExpr.DerefIdx(ptr, regX);
            }
            case IDX_ZP_Y -> {
                ptr = variableExprForLocation(AsmFragmentGeneratorLocation.ZEROPAGE, binding);
                yield ptr == null ? null : new AsmFragmentSignatureExpr.DerefIdx(ptr, regY);
            }
            case DEREF_ZP -> {
                ptr = variableExprForLocation(AsmFragmentGeneratorLocation.ZEROPAGE, binding);
                yield ptr == null ? null : new AsmFragmentSignatureExpr.DerefSimple(ptr);
            }
            case DEREF_MEM -> {
                ptr = variableExprForLocation(AsmFragmentGeneratorLocation.MEMORY, binding);
                yield ptr == null ? null : new AsmFragmentSignatureExpr.DerefSimple(ptr);
            }
            case DEREF_MEM_Y -> {
                ptr = variableExprForLocation(AsmFragmentGeneratorLocation.MEMORY, binding);
                yield ptr == null ? null : new AsmFragmentSignatureExpr.DerefIdx(ptr, regY);
            }
            default -> null;
        };
    }


    private static AsmFragmentSignatureExpr variableExprForLocation(
            AsmFragmentGeneratorLocation loc,
            String binding) {
        return switch (loc) {
            case REG_A -> new AsmFragmentSignatureExpr.Variable("vbuaa", null);
            case REG_X -> new AsmFragmentSignatureExpr.Variable("vbuxx", null);
            case REG_Y -> new AsmFragmentSignatureExpr.Variable("vbuyy", null);
            case REG_Z -> new AsmFragmentSignatureExpr.Variable("vbuzz", null);
            case MEMORY -> binding == null ? null : new AsmFragmentSignatureExpr.Variable("vbum" + binding.substring(1), null);
            case ZEROPAGE -> binding == null ? null : new AsmFragmentSignatureExpr.Variable("vbuz" + binding.substring(1), null);
            case CONSTANT -> binding == null ? null : new AsmFragmentSignatureExpr.Variable("vbuc" + binding.substring(1), null);
            default -> null;
        };
    }
}


