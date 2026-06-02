package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.model.TargetCpu;

/**
 * Assignment generator dispatching on the LHS expression shape.
 */
final class AsmFragmentAssignmentGenerator extends AsmFragmentSignatureExpr.BaseVisitor<AsmFragmentAssignmentGenerator.AssignmentPlan> {

    interface AssignmentPlan {
        AsmFragmentTemplate emit();

        static AssignmentPlan goal(
                String signature,
                FragmentGoal goal,
                TargetCpu targetCpu) {
            return new GoalAssignmentPlan(signature, goal, targetCpu);
        }
    }

    private record GoalAssignmentPlan(
            String signature,
            FragmentGoal goal,
            TargetCpu targetCpu) implements AssignmentPlan {
        @Override
        public AsmFragmentTemplate emit() {
            return AsmFragmentSolutionLowerer.solveToTemplate(signature, goal, targetCpu);
        }
    }

    private final AsmFragmentSignature.Assignment assignment;
    private final AsmFragmentSignatureExpr rValue;
    private final String sigName;
    private final TargetCpu targetCpu;
    private final FragmentGoalBuilder goalBuilder;

    AsmFragmentAssignmentGenerator(AsmFragmentSignature.Assignment assignment, TargetCpu targetCpu) {
        this.assignment = assignment;
        this.rValue = assignment.getRValue();
        this.sigName = assignment.getName();
        this.targetCpu = targetCpu;
        this.goalBuilder = new FragmentGoalBuilder(targetCpu);
    }

    @Override
    public AssignmentPlan visitDerefSimple(AsmFragmentSignatureExpr.DerefSimple lValue) {
        return indexedMemoryStorePlan(lValue);
    }

    @Override
    public AssignmentPlan visitDerefIdx(AsmFragmentSignatureExpr.DerefIdx lValue) {
        return indexedMemoryStorePlan(lValue);
    }

    @Override
    public AssignmentPlan visitVariable(AsmFragmentSignatureExpr.Variable lValue) {
        return rValue.accept(new RhsAssignmentVisitor(lValue));
    }

    private AssignmentPlan indexedMemoryStorePlan(AsmFragmentSignatureExpr lValue) {
        if (rValue instanceof AsmFragmentSignatureExpr.Memcpy memcpyExpr) {
            FragmentGoal memcpyGoal = goalBuilder.buildMemcpyGoal(lValue, memcpyExpr);
            if (memcpyGoal != null) return AssignmentPlan.goal(sigName, memcpyGoal, targetCpu);
            return null;
        }

        FragmentGoal goal = goalBuilder.buildWideIndexedDerefRmwGoal(lValue, rValue);
        if (goal != null) return AssignmentPlan.goal(sigName, goal, targetCpu);

        goal = goalBuilder.buildWideIndexedDerefStoreGoal(lValue, rValue);
        if (goal != null) return AssignmentPlan.goal(sigName, goal, targetCpu);

        goal = goalBuilder.buildIndexedDerefRmwGoal(lValue, rValue);
        if (goal != null) return AssignmentPlan.goal(sigName, goal, targetCpu);

        goal = goalBuilder.buildIndexedDerefStoreGoal(lValue, rValue);
        if (goal != null) return AssignmentPlan.goal(sigName, goal, targetCpu);

        // Future dispatch hooks belong here, still returning graph-backed goals only:
        // - memcpy/memset side-effect assignments
        return null;
    }

    /** Visitor for RHS dispatch when LHS is a variable. */
    private final class RhsAssignmentVisitor extends AsmFragmentSignatureExpr.BaseVisitor<AssignmentPlan> {
        private final AsmFragmentSignatureExpr.Variable lValue;

        private RhsAssignmentVisitor(AsmFragmentSignatureExpr.Variable lValue) {
            this.lValue = lValue;
        }

        @Override
        public AssignmentPlan visitNumber(AsmFragmentSignatureExpr.Number numberExpr) {
            FragmentGoal goal = goalBuilder.buildByteLiteralAssignGoal(lValue, numberExpr);
            if (goal != null) return AssignmentPlan.goal(sigName, goal, targetCpu);
            return null;
        }

        @Override
        public AssignmentPlan visitBinary(AsmFragmentSignatureExpr.Binary binaryExpr) {
            if (AsmFragmentGeneratorMultiByteType.isAnyMultiByteVar(lValue.getName())) {
                FragmentGoal wideGoal = goalBuilder.buildWideAssignmentGoal(assignment);
                if (wideGoal != null) return AssignmentPlan.goal(sigName, wideGoal, targetCpu);

                wideGoal = goalBuilder.buildWideBinaryAssignmentGoal(lValue, binaryExpr);
                if (wideGoal != null) return AssignmentPlan.goal(sigName, wideGoal, targetCpu);

                wideGoal = goalBuilder.buildWideBinaryIncDecGoal(lValue, binaryExpr);
                if (wideGoal != null) return AssignmentPlan.goal(sigName, wideGoal, targetCpu);

                wideGoal = goalBuilder.buildWideShiftGoal(lValue, binaryExpr);
                if (wideGoal != null) return AssignmentPlan.goal(sigName, wideGoal, targetCpu);

                wideGoal = goalBuilder.buildWideAluGoal(lValue, binaryExpr);
                if (wideGoal != null) return AssignmentPlan.goal(sigName, wideGoal, targetCpu);

                return null;
            }

            FragmentGoal compareBoolGoal = goalBuilder.buildCompareBoolAssignmentGoal(lValue, binaryExpr);
            if (compareBoolGoal != null) return AssignmentPlan.goal(sigName, compareBoolGoal, targetCpu);

            FragmentGoal shiftGoal = goalBuilder.buildByteShiftGoal(lValue, binaryExpr);
            if (shiftGoal != null) return AssignmentPlan.goal(sigName, shiftGoal, targetCpu);

            FragmentGoal goal = goalBuilder.buildByteAluGoal(lValue, binaryExpr);
            if (goal != null) return AssignmentPlan.goal(sigName, goal, targetCpu);

            return null;
        }

        @Override
        public AssignmentPlan visitUnary(AsmFragmentSignatureExpr.Unary unaryExpr) {
            if (AsmFragmentGeneratorMultiByteType.isAnyMultiByteVar(lValue.getName())) {
                FragmentGoal wideGoal = goalBuilder.buildWideAssignmentGoal(assignment);
                if (wideGoal != null) return AssignmentPlan.goal(sigName, wideGoal, targetCpu);

                wideGoal = goalBuilder.buildWideUnaryIncDecGoal(lValue, unaryExpr);
                if (wideGoal != null) return AssignmentPlan.goal(sigName, wideGoal, targetCpu);

                return null;
            }

            FragmentGoal goal = goalBuilder.buildByteUnaryGoal(lValue, unaryExpr);
            if (goal != null) return AssignmentPlan.goal(sigName, goal, targetCpu);

            return null;
        }

        @Override
        public AssignmentPlan visitDerefSimple(AsmFragmentSignatureExpr.DerefSimple rDeref) {
            FragmentGoal goal = goalBuilder.buildIndexedDerefLoadGoal(lValue, rDeref);
            if (goal != null) return AssignmentPlan.goal(sigName, goal, targetCpu);
            return null;
        }

        @Override
        public AssignmentPlan visitDerefIdx(AsmFragmentSignatureExpr.DerefIdx rDeref) {
            FragmentGoal goal = goalBuilder.buildIndexedDerefLoadGoal(lValue, rDeref);
            if (goal != null) return AssignmentPlan.goal(sigName, goal, targetCpu);
            return null;
        }

        @Override
        public AssignmentPlan visitVariable(AsmFragmentSignatureExpr.Variable src) {
            FragmentGoal wideGoal = goalBuilder.buildWideAssignmentGoal(assignment);
            if (wideGoal != null) return AssignmentPlan.goal(sigName, wideGoal, targetCpu);

            FragmentGoal goal = goalBuilder.buildByteAssignGoal(lValue, src);
            if (goal != null) return AssignmentPlan.goal(sigName, goal, targetCpu);


            return null;
        }

        @Override
        public AssignmentPlan visitMakelong4(AsmFragmentSignatureExpr.Makelong4 expr) {
            FragmentGoal goal = goalBuilder.buildWideMakelong4Goal(lValue, expr);
            if (goal != null) return AssignmentPlan.goal(sigName, goal, targetCpu);
            return null;
        }

        @Override
        public AssignmentPlan visitMemcpy(AsmFragmentSignatureExpr.Memcpy expr) {
            FragmentGoal goal = goalBuilder.buildMemcpyGoal(lValue, expr);
            if (goal != null) return AssignmentPlan.goal(sigName, goal, targetCpu);
            return null;
        }

        @Override
        public AssignmentPlan visitMemset(AsmFragmentSignatureExpr.Memset expr) {
            return null;
        }

        @Override
        public AssignmentPlan visitStackIdx(AsmFragmentSignatureExpr.StackIdx expr) {
            return null;
        }

        @Override
        public AssignmentPlan visitStackPull(AsmFragmentSignatureExpr.StackPull expr) {
            return null;
        }

        @Override
        public AssignmentPlan visitStackPullPadding(AsmFragmentSignatureExpr.StackPullPadding expr) {
            return null;
        }

        @Override
        public AssignmentPlan visitStackPush(AsmFragmentSignatureExpr.StackPush expr) {
            return null;
        }

        @Override
        public AssignmentPlan visitStackPushPadding(AsmFragmentSignatureExpr.StackPushPadding expr) {
            return null;
        }
    }
}
