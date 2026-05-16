package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.microop.CpuTarget;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.ScratchLayout;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentSolution;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode;
import dk.camelot64.kickc.model.values.ConstantInteger;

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

    static String solveGoalToAsm(FragmentGoal goal, CpuTarget cpuTarget) {
        FragmentSolution solution = new FragmentAStarSolver().solve(goal);
        if (solution == null) return null;
        MicroOps seq = solution.sequence();
        ScratchLayout layout = ScratchLayout.fromSequenceTopAddr(seq, SOLVER_SCRATCH_TOP);
        return cpuTarget.lowerAll(seq, layout).toAsmBody();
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
            case MEMORY -> binding == null ? null : new AsmFragmentSignatureExpr.Variable("vbum" + binding.substring(1), null);
            case ZEROPAGE -> binding == null ? null : new AsmFragmentSignatureExpr.Variable("vbuz" + binding.substring(1), null);
            case CONSTANT -> binding == null ? null : new AsmFragmentSignatureExpr.Variable("vbuc" + binding.substring(1), null);
            default -> null;
        };
    }
}


