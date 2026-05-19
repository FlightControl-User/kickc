package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.CpuTargetRegistry;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceSetFactory;
import dk.camelot64.kickc.fragment.synthesis.graph.ValueSlot;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.operators.OperatorBinary;

import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator.*;

/**
 * Generates table-driven conditional-jump fragments.
 * <p>
 * This extracts the top-level conditional-jump coordinator from
 * {@link AsmFragmentTableGenerator}; lower-level byte/multi-byte compare builders
 * remain shared in the table generator for now.
 */
final class AsmFragmentConditionalJumpGenerator {

    private AsmFragmentConditionalJumpGenerator() {
    }

    static AsmFragmentTemplate generate(AsmFragmentSignature.ConditionalJump condJump, TargetCpu targetCpu) {
        AsmFragmentSignatureExpr condExpr = condJump.getCondition();

        // Condition must be a binary expression (left OP right)
        if (!(condExpr instanceof AsmFragmentSignatureExpr.Binary binary)) return null;
        OperatorBinary operator = binary.getOperator();
        AsmFragmentGeneratorCompareBranch cmpBranch = AsmFragmentGeneratorCompareBranch.fromOperator(operator);
        if (cmpBranch == null) return null;

        AsmFragmentSignatureExpr leftExpr = binary.getLeft();
        AsmFragmentSignatureExpr rightExpr = binary.getRight();

        // Item 4: cross-pointer mem-mem conditional jump (DEREF_MEM_Y vs DEREF_MEM_Y).
        // Left is a DerefIdx (not a Variable), so this must run before the Variable check.
        AsmFragmentTemplate crossMemMemGraph = tryGenerateCrossMemMemYCondJumpViaGraph(
                leftExpr, rightExpr, cmpBranch, condJump.getName(), targetCpu);
        if (crossMemMemGraph != null) return crossMemMemGraph;

        MicroOps crossMemMem = AsmFragmentIndexedDerefOps.tryBuildCrossMemMemYCondJumpPlan(
                leftExpr, rightExpr, cmpBranch);
        if (crossMemMem != null) return AsmFragmentSolutionLowerer.lower(condJump.getName(), crossMemMem, targetCpu);

        // Left must be a simple variable (the test register/memory)
        if (!(leftExpr instanceof AsmFragmentSignatureExpr.Variable leftVar)) return null;
        String leftName = leftVar.getName();

        // Determine if signed
        boolean isSigned = leftName.startsWith("vbs");
        boolean isUnsigned = leftName.startsWith("vbu");

        // Phase 5e: Multi-byte comparison - intercept before byte path
        if (AsmFragmentGeneratorMultiByteType.isMultiByteVar(leftName)) {
            return generateMultiByteCompareJump(condJump, leftName, cmpBranch, rightExpr, targetCpu);
        }

        if (!isSigned && !isUnsigned) return null;

        // Right operand must also be byte-size; multi-byte right (e.g. vwum1) is Phase 5 scope,
        // EXCEPT for byte-vs-word LT/GE patterns which are handled here.
        if (rightExpr instanceof AsmFragmentSignatureExpr.Variable rightVar) {
            String rightName = rightVar.getName();
            if (AsmFragmentGeneratorMultiByteType.isMultiByteVar(rightName)) {
                // Try byte-left vs word-right comparison (LT / GE only, unsigned)
                if (!isSigned) {
                    AsmFragmentGeneratorLocation leftLoc2 = AsmFragmentGeneratorLocation.fromSignatureVar(leftName);
                    AsmFragmentGeneratorLocation rightLoc2 = AsmFragmentGeneratorLocation.fromSignatureVar(rightName);
                    String rightBinding2 = extractBinding(rightName);
                    if (leftLoc2 != null && rightLoc2 != null && rightBinding2 != null) {
                        String byteVsWordBody = generateByteVsWordCompare(leftLoc2, leftName, cmpBranch, rightBinding2, rightLoc2);
                        if (byteVsWordBody != null) {
                            return AsmFragmentSolutionLowerer.template(condJump.getName(), byteVsWordBody, targetCpu);
                        }
                    }
                }
                return null;
            }
        }

        AsmFragmentGeneratorLocation leftLoc = AsmFragmentGeneratorLocation.fromSignatureVar(leftName);
        if (leftLoc == null) return null;

        AsmFragmentTemplate nestedConstIndexedCompare = tryGenerateNestedConstIndexedCompareJumpViaGraph(
                condJump,
                leftLoc,
                cmpBranch,
                rightExpr,
                targetCpu);
        if (nestedConstIndexedCompare != null) return nestedConstIndexedCompare;

        AsmFragmentTemplate graphTemplate = tryGenerateRegisterLeftByteCompareViaGraph(
                condJump,
                leftExpr,
                leftLoc,
                leftName,
                isSigned,
                cmpBranch,
                rightExpr,
                targetCpu);
        if (graphTemplate != null) return graphTemplate;

        graphTemplate = tryGenerateMemoryLeftByteCompareViaGraph(
                condJump,
                leftExpr,
                leftLoc,
                isSigned,
                cmpBranch,
                rightExpr,
                targetCpu);
        if (graphTemplate != null) return graphTemplate;

        // Stage M2 Phase 3: micro-op path.
        // The only CPU-specific delta in this phase is that wdc65c02 emits "bra {la1}"
        // for the unconditional-jump case (GE 0 is always true).
        // See [FRAG-MICROOP-PHASE-REWORK] Phase 3 and [FRAG-MICROOP-CPU-OPTIMS-P3].
        String body = generateByteCompareBodyViaOps(isSigned, leftLoc, leftName,
                cmpBranch, rightExpr, CpuTargetRegistry.of(targetCpu));
        if (body == null) return null;

        return AsmFragmentSolutionLowerer.template(condJump.getName(), body, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateCrossMemMemYCondJumpViaGraph(
            AsmFragmentSignatureExpr leftExpr,
            AsmFragmentSignatureExpr rightExpr,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            String sigName,
            TargetCpu targetCpu) {
        String leftBinding = AsmFragmentIndexedDerefOps.matchMemDerefIdxY(leftExpr);
        if (leftBinding == null) return null;
        String rightBinding = AsmFragmentIndexedDerefOps.matchMemDerefIdxY(rightExpr);
        if (rightBinding == null || rightBinding.equals(leftBinding)) return null;

        BranchCond branchCond = switch (cmpBranch) {
            case EQ -> BranchCond.EQ;
            case NEQ -> BranchCond.NEQ;
            default -> null;
        };
        if (branchCond == null) return null;
        String branchAsm = switch (branchCond) {
            case EQ -> "beq";
            case NEQ -> "bne";
            default -> throw new IllegalStateException("Unexpected branch condition " + branchCond);
        };

        FragmentGoal prepGoal = FragmentGoal.byteAssignValue(
                ResourceNode.Y,
                null,
                new ValueSlot.Binding("yval"),
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, CpuTargetRegistry.of(targetCpu));
        if (prepBody == null) return null;

        String tailBody = "lda {" + leftBinding + "}\nsta $fc\nlda {" + leftBinding + "}+1\nsta $fd\n"
                + "lda {" + rightBinding + "}\nsta $fe\nlda {" + rightBinding + "}+1\nsta $ff\n"
                + "lda ($fc),y\ncmp ($fe),y\n" + branchAsm + " {la1}";
        String body = prepBody.isEmpty() ? tailBody : prepBody + "\n" + tailBody;
        return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateRegisterLeftByteCompareViaGraph(
            AsmFragmentSignature.ConditionalJump condJump,
            AsmFragmentSignatureExpr leftExpr,
            AsmFragmentGeneratorLocation leftLoc,
            String leftName,
            boolean isSigned,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr,
            TargetCpu targetCpu) {
        ResourceNode goalNode = switch (leftLoc) {
            case REG_A -> ResourceNode.A;
            case REG_X -> ResourceNode.X;
            case REG_Y -> ResourceNode.Y;
            default -> null;
        };
        if (goalNode == null) return null;

        FragmentGoal prepGoal = FragmentGoal.byteAssignValue(
                goalNode,
                null,
                FragmentGoal.valueSlotFromExpr(leftExpr),
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, CpuTargetRegistry.of(targetCpu));
        if (prepBody == null) return null;
        // For simple register-left compares the existing compare body is already optimal and
        // byte-exact. Only accept the graph route when the register state is satisfied without
        // emitting extra setup, letting A* still account for the solved precondition.
        if (!prepBody.isEmpty()) return null;

        String tailBody = generateByteCompareBodyViaOps(
                isSigned,
                leftLoc,
                leftName,
                cmpBranch,
                rightExpr,
                CpuTargetRegistry.of(targetCpu));
        if (tailBody == null) return null;
        return AsmFragmentSolutionLowerer.template(condJump.getName(), tailBody, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateMemoryLeftByteCompareViaGraph(
            AsmFragmentSignature.ConditionalJump condJump,
            AsmFragmentSignatureExpr leftExpr,
            AsmFragmentGeneratorLocation leftLoc,
            boolean isSigned,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr,
            TargetCpu targetCpu) {
        if (leftLoc != AsmFragmentGeneratorLocation.MEMORY && leftLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;

        String prepBody = generateByteAssignBodyViaGraph(
                AsmFragmentGeneratorLocation.REG_A,
                null,
                leftExpr,
                targetCpu,
                CpuTargetRegistry.of(targetCpu));
        if (prepBody == null || prepBody.isEmpty()) return null;

        AsmFragmentSemanticAccess rightOperand = resolveSemanticAccess(rightExpr);
        boolean isZero = rightOperand != null && AsmFragmentSequencePatterns.isZeroImmediate(rightOperand);
        if (rightOperand != null && rightOperand.location == AsmFragmentGeneratorLocation.DEREF_MEM_Y) return null;

        String tailBody;
        if (isSigned) {
            if (cmpBranch != AsmFragmentGeneratorCompareBranch.LT || !isZero) return null;
            tailBody = "bmi {la1}";
        } else if (isZero) {
            tailBody = switch (cmpBranch) {
                case EQ -> "beq {la1}";
                case NEQ, GT -> "bne {la1}";
                default -> null;
            };
            if (tailBody == null) return null;
        } else {
            tailBody = generateByteCompareBodyViaOps(
                    false,
                    AsmFragmentGeneratorLocation.REG_A,
                    "vbuaa",
                    cmpBranch,
                    rightExpr,
                    CpuTargetRegistry.of(targetCpu));
            if (tailBody == null) return null;
        }

        return AsmFragmentSolutionLowerer.template(condJump.getName(), prepBody + "\n" + tailBody, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateNestedConstIndexedCompareJumpViaGraph(
            AsmFragmentSignature.ConditionalJump condJump,
            AsmFragmentGeneratorLocation leftLoc,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr,
            TargetCpu targetCpu) {
        if (leftLoc != AsmFragmentGeneratorLocation.REG_A) return null;
        if (cmpBranch != AsmFragmentGeneratorCompareBranch.GE && cmpBranch != AsmFragmentGeneratorCompareBranch.LT) return null;

        NestedConstIndexedLoad rightLoad = matchNestedConstIndexedLoad(rightExpr);
        if (rightLoad == null) return null;

        String prepBody;
        if (rightLoad.innerIndexLoc == AsmFragmentGeneratorLocation.REG_X) {
            FragmentGoal prepGoal = FragmentGoal.byteAssignValuePair(
                    ResourceNode.A,
                    null,
                    new ValueSlot.Binding("aval"),
                    ResourceNode.X,
                    null,
                    new ValueSlot.Binding("xval"),
                    ResourceSetFactory.from(targetCpu.getCpu65xx()),
                    targetCpu.getCpu65xx());
            prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, CpuTargetRegistry.of(targetCpu));
        } else {
            FragmentGoal prepGoal = FragmentGoal.byteAssignValuePair(
                    ResourceNode.A,
                    null,
                    new ValueSlot.Binding("aval"),
                    ResourceNode.Y,
                    null,
                    new ValueSlot.Binding("yval"),
                    ResourceSetFactory.from(targetCpu.getCpu65xx()),
                    targetCpu.getCpu65xx());
            prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, CpuTargetRegistry.of(targetCpu));
        }
        if (prepBody == null || !prepBody.isEmpty()) return null;

        BranchCond branchCond = cmpBranch == AsmFragmentGeneratorCompareBranch.GE ? BranchCond.GE_U : BranchCond.LT_U;
        MicroOps.Builder tail = MicroOps.builder(targetCpu.getCpu65xx());
        if (rightLoad.innerIndexLoc == AsmFragmentGeneratorLocation.REG_X) {
            tail.add(new MicroOp.Load(RegisterId.Y, new Addr.AbsIdxX(rightLoad.innerBinding)))
                    .add(new MicroOp.Cmp(RegisterId.A, new Addr.AbsIdxY(rightLoad.outerBinding)));
        } else {
            tail.add(new MicroOp.Load(RegisterId.X, new Addr.AbsIdxY(rightLoad.innerBinding)))
                    .add(new MicroOp.Cmp(RegisterId.A, new Addr.AbsIdxX(rightLoad.outerBinding)));
        }
        tail.add(new MicroOp.Branch(branchCond, "{la1}"));

        String tailBody = CpuTargetRegistry.of(targetCpu).lowerAll(tail.build()).toAsmBody();
        return AsmFragmentSolutionLowerer.template(condJump.getName(), tailBody, targetCpu);
    }

    private static NestedConstIndexedLoad matchNestedConstIndexedLoad(AsmFragmentSignatureExpr expr) {
        if (!(expr instanceof AsmFragmentSignatureExpr.DerefIdx outer)) return null;
        if (!(outer.getPointer() instanceof AsmFragmentSignatureExpr.Variable outerPtrVar)) return null;
        if (!(outer.getIndex() instanceof AsmFragmentSignatureExpr.DerefIdx inner)) return null;
        if (!(inner.getPointer() instanceof AsmFragmentSignatureExpr.Variable innerPtrVar)) return null;
        if (!(inner.getIndex() instanceof AsmFragmentSignatureExpr.Variable innerIdxVar)) return null;

        if (AsmFragmentGeneratorLocation.fromSignatureVar(outerPtrVar.getName()) != AsmFragmentGeneratorLocation.CONSTANT) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(innerPtrVar.getName()) != AsmFragmentGeneratorLocation.CONSTANT) return null;

        AsmFragmentGeneratorLocation innerIndexLoc = AsmFragmentGeneratorLocation.fromSignatureVar(innerIdxVar.getName());
        if (innerIndexLoc != AsmFragmentGeneratorLocation.REG_X && innerIndexLoc != AsmFragmentGeneratorLocation.REG_Y) return null;

        String outerBinding = extractBinding(outerPtrVar.getName());
        String innerBinding = extractBinding(innerPtrVar.getName());
        if (outerBinding == null || innerBinding == null) return null;

        return new NestedConstIndexedLoad(outerBinding, innerBinding, innerIndexLoc);
    }

    private record NestedConstIndexedLoad(
            String outerBinding,
            String innerBinding,
            AsmFragmentGeneratorLocation innerIndexLoc) {
    }
}

