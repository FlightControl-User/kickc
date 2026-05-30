package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.model.TargetCpu;

import java.util.Objects;
import java.util.function.Supplier;

import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator.*;

/**
 * Assignment generator dispatching on the LHS expression shape.
 * <p>
 * This is the visitor-backed replacement for the top-level LHS instanceof
 * chain used by {@link AsmFragmentTableGenerator} for assignment signatures.
 * RHS/phase ordering is intentionally kept identical to the previous method.
 */
final class AsmFragmentAssignmentGenerator extends AsmFragmentSignatureExpr.BaseVisitor<AsmFragmentAssignmentGenerator.AssignmentPlan> {

    interface AssignmentPlan {
        AsmFragmentTemplate emit();

        static AssignmentPlan deferred(Supplier<AsmFragmentTemplate> templateSupplier) {
            return new DeferredAssignmentPlan(templateSupplier);
        }

        static AssignmentPlan goal(
                String signature,
                FragmentGoal goal,
                FragmentSolveCoordinator solveCoordinator,
                Supplier<AsmFragmentTemplate> fallbackSupplier) {
            return new GoalAssignmentPlan(signature, goal, solveCoordinator, fallbackSupplier);
        }
    }

    private record DeferredAssignmentPlan(Supplier<AsmFragmentTemplate> templateSupplier) implements AssignmentPlan {
        @Override
        public AsmFragmentTemplate emit() {
            return templateSupplier.get();
        }
    }

    private record GoalAssignmentPlan(
            String signature,
            FragmentGoal goal,
            FragmentSolveCoordinator solveCoordinator,
            Supplier<AsmFragmentTemplate> fallbackSupplier) implements AssignmentPlan {
        @Override
        public AsmFragmentTemplate emit() {
            AsmFragmentTemplate fallback = fallbackSupplier == null ? null : fallbackSupplier.get();
            AsmFragmentTemplate solved = solveCoordinator.solveToTemplate(signature, goal);
            if (solved == null) return fallback;
            if (fallback == null) return solved;
            return Objects.equals(solved.getBody(), fallback.getBody()) ? solved : fallback;
        }
    }

    private final AsmFragmentSignature.Assignment assignment;
    private final AsmFragmentSignatureExpr rValue;
    private final String sigName;
    private final TargetCpu targetCpu;
    private final FragmentGoalBuilder goalBuilder;
    private final FragmentSolveCoordinator solveCoordinator;

    AsmFragmentAssignmentGenerator(AsmFragmentSignature.Assignment assignment, TargetCpu targetCpu) {
        this.assignment = assignment;
        this.rValue = assignment.getRValue();
        this.sigName = assignment.getName();
        this.targetCpu = targetCpu;
        this.goalBuilder = new FragmentGoalBuilder(targetCpu);
        this.solveCoordinator = new FragmentSolveCoordinator(targetCpu);
    }

    @Override
    public AssignmentPlan visitDerefSimple(AsmFragmentSignatureExpr.DerefSimple lValue) {
        FragmentGoal goal = goalBuilder.buildIndexedDerefStoreGoal(lValue, rValue);
        if (goal != null) {
            return AssignmentPlan.goal(sigName, goal, solveCoordinator, null);
        }
        return AssignmentPlan.deferred(() -> generateDerefLhsAssignment(lValue));
    }

    @Override
    public AssignmentPlan visitDerefIdx(AsmFragmentSignatureExpr.DerefIdx lValue) {
        FragmentGoal goal = goalBuilder.buildIndexedDerefStoreGoal(lValue, rValue);
        if (goal != null) {
            return AssignmentPlan.goal(sigName, goal, solveCoordinator, null);
        }
        return AssignmentPlan.deferred(() -> generateDerefLhsAssignment(lValue));
    }

    private AsmFragmentTemplate generateDerefLhsAssignment(AsmFragmentSignatureExpr lValue) {
        AssignmentPlan wideDerefStore = AsmFragmentMultiByteAssignmentGenerator.generateWideDerefStore(
                lValue, rValue, sigName, targetCpu);
        if (wideDerefStore != null) return wideDerefStore.emit();

        AsmFragmentSemanticAccess dstResolved = resolveSemanticAccess(lValue);
        if (dstResolved != null && dstResolved.isMemoryLike()) {
            return generateAssignmentToMemoryDst(dstResolved, rValue, sigName, targetCpu);
        }
        return AsmFragmentIndexedDerefAssignmentGenerator.generate(lValue, rValue, sigName, targetCpu);
    }

    @Override
    public AssignmentPlan visitVariable(AsmFragmentSignatureExpr.Variable lValue) {
        return rValue.accept(new RhsAssignmentVisitor(lValue));
    }

    /** Visitor for RHS dispatch when LHS is a variable. */
    private final class RhsAssignmentVisitor extends AsmFragmentSignatureExpr.BaseVisitor<AssignmentPlan> {
        private final AsmFragmentSignatureExpr.Variable lValue;

        private RhsAssignmentVisitor(AsmFragmentSignatureExpr.Variable lValue) {
            this.lValue = lValue;
        }

        @Override
        public AssignmentPlan visitBinary(AsmFragmentSignatureExpr.Binary binaryExpr) {
            if (AsmFragmentGeneratorMultiByteType.isAnyMultiByteVar(lValue.getName())) {
                FragmentGoal wideGoal = goalBuilder.buildWideAssignmentGoal(assignment);
                if (wideGoal != null) {
                    return AssignmentPlan.goal(
                            sigName,
                            wideGoal,
                            solveCoordinator,
                            null);
                }
                return AsmFragmentMultiByteAssignmentGenerator.generateBinary(
                        lValue, binaryExpr, sigName, targetCpu);
            }

            FragmentGoal compareBoolGoal = goalBuilder.buildCompareBoolAssignmentGoal(lValue, binaryExpr);
            if (compareBoolGoal != null) {
                return AssignmentPlan.goal(
                        sigName,
                        compareBoolGoal,
                        solveCoordinator,
                        null);
            }

            FragmentGoal shiftGoal = goalBuilder.buildByteShiftGoal(lValue, binaryExpr);
            if (shiftGoal != null) {
                return AssignmentPlan.goal(
                        sigName,
                        shiftGoal,
                        solveCoordinator,
                        null);
            }

            FragmentGoal goal = goalBuilder.buildByteAluGoal(lValue, binaryExpr);
            if (goal != null) {
                return AssignmentPlan.goal(
                        sigName,
                        goal,
                        solveCoordinator,
                        () -> AsmFragmentByteAssignmentGenerator.generateBinary(lValue, binaryExpr, sigName, targetCpu));
            }

            return AssignmentPlan.deferred(
                    () -> AsmFragmentByteAssignmentGenerator.generateBinary(lValue, binaryExpr, sigName, targetCpu));
        }

        @Override
        public AssignmentPlan visitUnary(AsmFragmentSignatureExpr.Unary unaryExpr) {
            if (AsmFragmentGeneratorMultiByteType.isAnyMultiByteVar(lValue.getName())) {
                FragmentGoal wideGoal = goalBuilder.buildWideAssignmentGoal(assignment);
                if (wideGoal != null) {
                    return AssignmentPlan.goal(
                            sigName,
                            wideGoal,
                            solveCoordinator,
                            null);
                }
                return AssignmentPlan.deferred(() -> {
                    AssignmentPlan multiByteRoute = AsmFragmentMultiByteAssignmentGenerator.generateUnary(
                            lValue, unaryExpr, sigName, targetCpu);
                    return multiByteRoute == null ? null : multiByteRoute.emit();
                });
            }

            FragmentGoal goal = goalBuilder.buildByteUnaryGoal(lValue, unaryExpr);
            if (goal != null) {
                return AssignmentPlan.goal(
                        sigName,
                        goal,
                        solveCoordinator,
                        null);
            }

            return AssignmentPlan.deferred(
                    () -> AsmFragmentByteAssignmentGenerator.generateUnary(lValue, unaryExpr, sigName, targetCpu));
        }

        @Override
        public AssignmentPlan visitDerefSimple(AsmFragmentSignatureExpr.DerefSimple rDeref) {
            FragmentGoal goal = goalBuilder.buildIndexedDerefLoadGoal(lValue, rDeref);
            if (goal != null) {
                return AssignmentPlan.goal(sigName, goal, solveCoordinator, null);
            }
            return AssignmentPlan.deferred(() -> {
                AssignmentPlan wideLoad = AsmFragmentMultiByteAssignmentGenerator.generateWideIndexedDerefLoad(
                        lValue, rDeref, sigName, targetCpu);
                if (wideLoad != null) return wideLoad.emit();
                return AsmFragmentIndexedDerefAssignmentGenerator.generateLoad(lValue, rDeref, sigName, targetCpu);
            });
        }

        @Override
        public AssignmentPlan visitDerefIdx(AsmFragmentSignatureExpr.DerefIdx rDeref) {
            FragmentGoal goal = goalBuilder.buildIndexedDerefLoadGoal(lValue, rDeref);
            if (goal != null) {
                return AssignmentPlan.goal(sigName, goal, solveCoordinator, null);
            }
            return AssignmentPlan.deferred(() -> {
                AssignmentPlan wideLoad = AsmFragmentMultiByteAssignmentGenerator.generateWideIndexedDerefLoad(
                        lValue, rDeref, sigName, targetCpu);
                if (wideLoad != null) return wideLoad.emit();
                return AsmFragmentIndexedDerefAssignmentGenerator.generateLoad(lValue, rDeref, sigName, targetCpu);
            });
        }

        @Override
        public AssignmentPlan visitVariable(AsmFragmentSignatureExpr.Variable src) {
            FragmentGoal wideGoal = goalBuilder.buildWideAssignmentGoal(assignment);
            if (wideGoal != null) {
                return AssignmentPlan.goal(
                        sigName,
                        wideGoal,
                        solveCoordinator,
                        null);
            }

            FragmentGoal goal = goalBuilder.buildByteAssignGoal(lValue, src);
            if (goal != null) {
                return AssignmentPlan.goal(
                        sigName,
                        goal,
                        solveCoordinator,
                        null);
            }

            AssignmentPlan multiBytePlan = AsmFragmentMultiByteAssignmentGenerator.generateSimple(
                    assignment, lValue, src, targetCpu);
            if (multiBytePlan != null) return multiBytePlan;

            return AssignmentPlan.deferred(() -> {
                if (!isByteVar(lValue.getName())) return null;

                return AsmFragmentByteAssignmentGenerator.generateSimple(lValue, src, sigName, targetCpu);
            });
        }
    }
}
