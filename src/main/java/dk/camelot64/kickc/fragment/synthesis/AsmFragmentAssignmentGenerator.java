package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.model.TargetCpu;

import java.util.List;

/** Select a goal from the destination and source expression shapes. */
final class AsmFragmentAssignmentGenerator extends AsmFragmentSignatureExpr.BaseVisitor<FragmentGoal> {
    @FunctionalInterface
    private interface BinaryGoal {
        FragmentGoal build(FragmentGoalBuilder goals, AsmFragmentSignatureExpr.Variable dst,
                           AsmFragmentSignatureExpr.Binary expr);
    }

    private static final List<BinaryGoal> BYTE = List.of(FragmentGoalBuilder::buildCompareBoolAssignmentGoal,
            FragmentGoalBuilder::buildByteShiftGoal, FragmentGoalBuilder::buildByteAluGoal);
    private static final List<BinaryGoal> WIDE = List.of(FragmentGoalBuilder::buildWideBinaryAssignmentGoal,
            FragmentGoalBuilder::buildWideBinaryIncDecGoal, FragmentGoalBuilder::buildWideShiftGoal,
            FragmentGoalBuilder::buildWideAluGoal);

    private final AsmFragmentSignature.Assignment assignment;
    private final FragmentGoalBuilder goals;

    AsmFragmentAssignmentGenerator(AsmFragmentSignature.Assignment assignment, TargetCpu targetCpu) {
        this.assignment = assignment;
        this.goals = new FragmentGoalBuilder(targetCpu);
    }

    @Override
    public FragmentGoal visitDerefSimple(AsmFragmentSignatureExpr.DerefSimple dst) {
        return indexedStore(dst);
    }

    @Override
    public FragmentGoal visitDerefIdx(AsmFragmentSignatureExpr.DerefIdx dst) {
        return indexedStore(dst);
    }

    @Override
    public FragmentGoal visitVariable(AsmFragmentSignatureExpr.Variable dst) {
        return assignment.getRValue().accept(new RhsAssignmentVisitor(dst));
    }

    private FragmentGoal indexedStore(AsmFragmentSignatureExpr dst) {
        AsmFragmentSignatureExpr src = AsmFragmentSignatureExpr.unwrapPar(assignment.getRValue());
        if (src instanceof AsmFragmentSignatureExpr.Memcpy copy) return goals.buildMemcpyGoal(dst, copy);
        if (src instanceof AsmFragmentSignatureExpr.Memset fill) return goals.buildMemsetGoal(dst, fill);
        return goals.buildIndexedDerefStoreGoal(dst, src);
    }

    private final class RhsAssignmentVisitor extends AsmFragmentSignatureExpr.BaseVisitor<FragmentGoal> {
        private final AsmFragmentSignatureExpr.Variable dst;

        private RhsAssignmentVisitor(AsmFragmentSignatureExpr.Variable dst) {
            this.dst = dst;
        }

        @Override
        public FragmentGoal visitNumber(AsmFragmentSignatureExpr.Number number) {
            return goals.buildByteAssignGoal(dst, number);
        }

        @Override
        public FragmentGoal visitBinary(AsmFragmentSignatureExpr.Binary expr) {
            var builders = AsmFragmentGeneratorMultiByteType.isAnyMultiByteVar(dst.getName()) ? WIDE : BYTE;
            for (BinaryGoal builder : builders) {
                FragmentGoal goal = builder.build(goals, dst, expr);
                if (goal != null) return goal;
            }
            return null;
        }

        @Override
        public FragmentGoal visitUnary(AsmFragmentSignatureExpr.Unary expr) {
            if (!AsmFragmentGeneratorMultiByteType.isAnyMultiByteVar(dst.getName()))
                return goals.buildByteUnaryGoal(dst, expr);
            FragmentGoal goal = goals.buildWideAssignmentGoal(assignment);
            return goal != null ? goal : goals.buildWideUnaryIncDecGoal(dst, expr);
        }

        @Override
        public FragmentGoal visitDerefSimple(AsmFragmentSignatureExpr.DerefSimple src) {
            return goals.buildIndexedDerefLoadGoal(dst, src);
        }

        @Override
        public FragmentGoal visitDerefIdx(AsmFragmentSignatureExpr.DerefIdx src) {
            return goals.buildIndexedDerefLoadGoal(dst, src);
        }

        @Override
        public FragmentGoal visitVariable(AsmFragmentSignatureExpr.Variable src) {
            FragmentGoal goal = goals.buildWideAssignmentGoal(assignment);
            return goal != null ? goal : goals.buildByteAssignGoal(dst, src);
        }

        @Override
        public FragmentGoal visitMakelong4(AsmFragmentSignatureExpr.Makelong4 expr) {
            return goals.buildWideMakelong4Goal(dst, expr);
        }
    }
}
