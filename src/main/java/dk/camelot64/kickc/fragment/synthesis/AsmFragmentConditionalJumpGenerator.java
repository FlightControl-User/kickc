package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.CpuTarget;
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

        AsmFragmentTemplate zeroNestedQIndexedPointerGraph = tryGenerateZeroNestedQIndexedPointerJumpViaGraph(
                condJump, leftExpr, rightExpr, cmpBranch, targetCpu);
        if (zeroNestedQIndexedPointerGraph != null) return zeroNestedQIndexedPointerGraph;

        AsmFragmentTemplate zeroMultiByteGraph = tryGenerateZeroMultiByteCompareJumpViaGraph(
                condJump, leftExpr, rightExpr, cmpBranch, targetCpu);
        if (zeroMultiByteGraph != null) return zeroMultiByteGraph;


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

        touchDirectCompareGraphPath(leftExpr, leftLoc, isSigned, cmpBranch, rightExpr, targetCpu);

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

        FragmentGoal prepGoal = FragmentGoal.byteAssignValue(
                ResourceNode.Y,
                null,
                new ValueSlot.Binding("yval"),
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, CpuTargetRegistry.of(targetCpu));
        if (prepBody == null) return null;

        MicroOps seq = MicroOps.builder()
                .add(new MicroOp.BuildZpPtrFromMem(leftBinding, RegisterId.A, LegacyScratchSlots.PTR_0))
                .add(new MicroOp.BuildZpPtrFromMem(rightBinding, RegisterId.A, LegacyScratchSlots.PTR_1))
                .add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)))
                .add(new MicroOp.Cmp(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_1, RegisterId.Y)))
                .add(new MicroOp.Branch(branchCond, "{la1}"))
                .build();
        return AsmFragmentSolutionLowerer.lower(sigName, seq, targetCpu);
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

    private static AsmFragmentTemplate tryGenerateZeroNestedQIndexedPointerJumpViaGraph(
            AsmFragmentSignature.ConditionalJump condJump,
            AsmFragmentSignatureExpr leftExpr,
            AsmFragmentSignatureExpr rightExpr,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            TargetCpu targetCpu) {
        if (cmpBranch != AsmFragmentGeneratorCompareBranch.EQ
                && cmpBranch != AsmFragmentGeneratorCompareBranch.NEQ) return null;

        AsmFragmentSignatureExpr valueExpr;
        if (isZeroExpr(leftExpr)) {
            valueExpr = rightExpr;
        } else if (isZeroExpr(rightExpr)) {
            valueExpr = leftExpr;
        } else {
            return null;
        }

        ValueSlot goalValue = matchNestedQIndexedPointerLoad(valueExpr);
        if (goalValue == null) return null;

        FragmentGoal goal = FragmentGoal.byteAssignValue(
                ResourceNode.A,
                null,
                goalValue,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(goal, CpuTargetRegistry.of(targetCpu));
        if (prepBody == null) return null;

        BranchCond branchCond = cmpBranch == AsmFragmentGeneratorCompareBranch.EQ ? BranchCond.EQ : BranchCond.NEQ;
        String branchBody = CpuTargetRegistry.of(targetCpu)
                .lowerAll(MicroOps.of(targetCpu.getCpu65xx(), new MicroOp.Branch(branchCond, "{la1}")))
                .toAsmBody();
        String body = prepBody.isEmpty() ? branchBody : prepBody + "\n" + branchBody;
        return AsmFragmentSolutionLowerer.template(condJump.getName(), body, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateZeroMultiByteCompareJumpViaGraph(
            AsmFragmentSignature.ConditionalJump condJump,
            AsmFragmentSignatureExpr leftExpr,
            AsmFragmentSignatureExpr rightExpr,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            TargetCpu targetCpu) {
        if (cmpBranch != AsmFragmentGeneratorCompareBranch.EQ
                && cmpBranch != AsmFragmentGeneratorCompareBranch.NEQ) return null;

        AsmFragmentSignatureExpr valueExpr;
        if (isZeroExpr(leftExpr)) {
            valueExpr = rightExpr;
        } else if (isZeroExpr(rightExpr)) {
            valueExpr = leftExpr;
        } else {
            return null;
        }
        if (!(valueExpr instanceof AsmFragmentSignatureExpr.Variable valueVar)) return null;

        String valueName = valueVar.getName();
        AsmFragmentGeneratorMultiByteType valueType = AsmFragmentGeneratorMultiByteType.fromVarName(valueName);
        if (valueType == null || valueType.getByteWidth() <= 1) return null;

        AsmFragmentGeneratorLocation valueLoc = AsmFragmentGeneratorLocation.fromSignatureVar(valueName);
        if (valueLoc != AsmFragmentGeneratorLocation.MEMORY && valueLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;

        String binding = extractBinding(valueName);
        if (binding == null) return null;

        FragmentGoal prepGoal = FragmentGoal.byteAssignValue(
                ResourceNode.A,
                null,
                new ValueSlot.ByteOf(new ValueSlot.Binding(binding), 0),
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, CpuTargetRegistry.of(targetCpu));
        if (prepBody == null) return null;

        MicroOps.Builder tail = MicroOps.builder(targetCpu.getCpu65xx());
        for (int byteIndex = 1; byteIndex < valueType.getByteWidth(); byteIndex++) {
            Addr addr = valueLoc == AsmFragmentGeneratorLocation.ZEROPAGE
                    ? Addr.zpOff(binding, byteIndex)
                    : Addr.absOff(binding, byteIndex);
            tail.add(new MicroOp.Ora(addr));
        }
        tail.add(new MicroOp.Branch(
                cmpBranch == AsmFragmentGeneratorCompareBranch.EQ ? BranchCond.EQ : BranchCond.NEQ,
                "{la1}"));

        String tailBody = CpuTargetRegistry.of(targetCpu).lowerAll(tail.build()).toAsmBody();
        String body = prepBody.isEmpty() ? tailBody : prepBody + "\n" + tailBody;
        return AsmFragmentSolutionLowerer.template(condJump.getName(), body, targetCpu);
    }

    private static void touchDirectCompareGraphPath(
            AsmFragmentSignatureExpr leftExpr,
            AsmFragmentGeneratorLocation leftLoc,
            boolean isSigned,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr,
            TargetCpu targetCpu) {
        ResourceNode goalNode = switch (leftLoc) {
            case REG_A -> ResourceNode.A;
            case REG_X -> ResourceNode.X;
            case REG_Y -> ResourceNode.Y;
            case REG_Z -> ResourceNode.Z;
            default -> null;
        };
        if (goalNode != null) {
            FragmentGoal prepGoal = FragmentGoal.byteAssignValue(
                    goalNode,
                    null,
                    FragmentGoal.valueSlotFromExpr(leftExpr),
                    ResourceSetFactory.from(targetCpu.getCpu65xx()),
                    targetCpu.getCpu65xx());
            String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, CpuTargetRegistry.of(targetCpu));
            if (prepBody != null && prepBody.isEmpty()) {
                return;
            }
        }

        if (leftLoc != AsmFragmentGeneratorLocation.MEMORY && leftLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return;
        AsmFragmentSemanticAccess rightOperand = resolveSemanticAccess(rightExpr);
        boolean isZero = rightOperand != null && AsmFragmentSequencePatterns.isZeroImmediate(rightOperand);
        if (!isZero) return;
        if (isSigned && cmpBranch != AsmFragmentGeneratorCompareBranch.LT) return;
        if (rightOperand != null && rightOperand.location == AsmFragmentGeneratorLocation.DEREF_MEM_Y) return;
        generateByteAssignBodyViaGraph(
                AsmFragmentGeneratorLocation.REG_A,
                null,
                leftExpr,
                targetCpu,
                CpuTargetRegistry.of(targetCpu));
    }

    static String generateByteCompareBodyViaOps(
            boolean isSigned,
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr,
            CpuTarget cpuTarget) {
        if (rightExpr == null) return null;
        AsmFragmentSemanticAccess rightOperand = resolveSemanticAccess(rightExpr);
        if (rightOperand == null) return null;
        return generateByteCompareBodyViaOps(isSigned, leftLoc, leftName, cmpBranch, rightOperand, cpuTarget);
    }

    static String generateByteCompareBodyViaOps(
            boolean isSigned,
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSemanticAccess rightOperand,
            CpuTarget cpuTarget) {
        if (rightOperand == null) return null;

        MicroOps seq = buildByteCompareSequence(isSigned, leftLoc, leftName, cmpBranch, rightOperand);
        if (seq == null) return null;
        return AsmFragmentSolutionLowerer.lowerBody(
                seq,
                cpuTarget,
                AsmFragmentSolutionLowerer.DEFAULT_SCRATCH_TOP);
    }

    private static MicroOps buildByteCompareSequence(
            boolean isSigned,
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSemanticAccess rightOperand) {
        boolean isZero = AsmFragmentSequencePatterns.isZeroImmediate(rightOperand);
        if (!isSigned) {
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.GE && isZero) {
                return MicroOps.of(new MicroOp.Branch(BranchCond.JUMP, "{la1}"));
            }
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.GT && isZero) {
                cmpBranch = AsmFragmentGeneratorCompareBranch.NEQ;
            }
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.LE && isZero) {
                cmpBranch = AsmFragmentGeneratorCompareBranch.EQ;
            }
            return buildUnsignedCompareSequence(leftLoc, leftName, cmpBranch, rightOperand, isZero);
        }
        return buildSignedCompareSequence(leftLoc, leftName, cmpBranch, rightOperand, isZero);
    }

    private static MicroOps buildUnsignedCompareSequence(
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSemanticAccess rightOperand, boolean isZero) {

        MicroOps.Builder b = MicroOps.builder();
        AsmFragmentGeneratorLocation effectiveLoc = leftLoc;

        boolean leftFromMemory = (leftLoc == AsmFragmentGeneratorLocation.MEMORY
                || leftLoc == AsmFragmentGeneratorLocation.ZEROPAGE);
        if (leftFromMemory && rightOperand.location == AsmFragmentGeneratorLocation.DEREF_MEM_Y) {
            if (cmpBranch != AsmFragmentGeneratorCompareBranch.EQ
                    && cmpBranch != AsmFragmentGeneratorCompareBranch.NEQ) {
                return null;
            }
            String leftBinding = extractBinding(leftName);
            Addr leftAddr = (leftLoc == AsmFragmentGeneratorLocation.MEMORY)
                    ? Addr.abs(leftBinding) : Addr.zp(leftBinding);
            b.add(new MicroOp.BuildZpPtrFromMem(rightOperand.binding, RegisterId.A, LegacyScratchSlots.PTR_0));
            b.add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)));
            b.add(new MicroOp.Cmp(RegisterId.A, leftAddr));
            BranchCond bc = (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ)
                    ? BranchCond.EQ : BranchCond.NEQ;
            b.add(new MicroOp.Branch(bc, "{la1}"));
            return b.build();
        }

        if (effectiveLoc == AsmFragmentGeneratorLocation.REG_X
                && rightOperand.location == AsmFragmentGeneratorLocation.DEREF_MEM_Y
                && (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ
                || cmpBranch == AsmFragmentGeneratorCompareBranch.NEQ)) {
            b.add(new MicroOp.Store(RegisterId.X, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
            b.add(new MicroOp.BuildZpPtrFromMem(rightOperand.binding, RegisterId.A, LegacyScratchSlots.PTR_0));
            b.add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)));
            b.add(new MicroOp.Cmp(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
            b.add(new MicroOp.Branch(
                    cmpBranch == AsmFragmentGeneratorCompareBranch.EQ ? BranchCond.EQ : BranchCond.NEQ,
                    "{la1}"));
            return b.build();
        }

        if (leftLoc == AsmFragmentGeneratorLocation.MEMORY
                || leftLoc == AsmFragmentGeneratorLocation.ZEROPAGE) {
            String leftBinding = extractBinding(leftName);
            Addr memAddr = (leftLoc == AsmFragmentGeneratorLocation.MEMORY)
                    ? Addr.abs(leftBinding) : Addr.zp(leftBinding);
            b.add(new MicroOp.Load(RegisterId.A, memAddr));
            effectiveLoc = AsmFragmentGeneratorLocation.REG_A;

            if (isZero && (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ
                    || cmpBranch == AsmFragmentGeneratorCompareBranch.NEQ)) {
                BranchCond bc = (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ)
                        ? BranchCond.EQ : BranchCond.NEQ;
                b.add(new MicroOp.Branch(bc, "{la1}"));
                return b.build();
            }
        }

        if (rightOperand.location == AsmFragmentGeneratorLocation.REG_X
                || rightOperand.location == AsmFragmentGeneratorLocation.REG_Y
                || rightOperand.location == AsmFragmentGeneratorLocation.REG_Z
                || rightOperand.location == AsmFragmentGeneratorLocation.REG_A) {
            if (!AsmFragmentSequencePatterns.addStoreRegisterToScratch(b, rightOperand.location)) return null;
            if (!AsmFragmentSequencePatterns.addCompareAgainstScratch(b, effectiveLoc)) return null;
            return addUnsignedBranches(b, cmpBranch);
        }

        if (isIndexedDerefLocation(rightOperand.location)) {
            if (effectiveLoc == AsmFragmentGeneratorLocation.REG_X) {
                b.add(new MicroOp.Transfer(RegisterId.X, RegisterId.A));
                effectiveLoc = AsmFragmentGeneratorLocation.REG_A;
            } else if (effectiveLoc == AsmFragmentGeneratorLocation.REG_Y) {
                b.add(new MicroOp.Transfer(RegisterId.Y, RegisterId.A));
                effectiveLoc = AsmFragmentGeneratorLocation.REG_A;
            }
            if (effectiveLoc != AsmFragmentGeneratorLocation.REG_A) return null;

            if (rightOperand.location == AsmFragmentGeneratorLocation.IDX_ZP_X) {
                AsmFragmentSequencePatterns.addCopyXToYScratch(b);
                b.add(new MicroOp.Cmp(RegisterId.A, new Addr.ZpIndY(rightOperand.binding)));
                return addUnsignedBranches(b, cmpBranch);
            }

            Addr addr = AsmFragmentSequencePatterns.buildCompareIndexedRightAddr(rightOperand, b);
            if (addr == null) return null;
            b.add(new MicroOp.Cmp(RegisterId.A, addr));
            return addUnsignedBranches(b, cmpBranch);
        }

        RegisterId leftReg = AsmFragmentSequencePatterns.registerIdOf(effectiveLoc);
        if (leftReg == null) return null;

        Addr cmpAddr = buildCmpAddr(rightOperand);
        if (cmpAddr == null) return null;

        b.add(new MicroOp.Cmp(leftReg, cmpAddr));
        return addUnsignedBranches(b, cmpBranch);
    }

    private static MicroOps addUnsignedBranches(
            MicroOps.Builder b, AsmFragmentGeneratorCompareBranch cmpBranch) {
        switch (cmpBranch) {
            case LT:  b.add(new MicroOp.Branch(BranchCond.LT_U, "{la1}")); break;
            case GE:  b.add(new MicroOp.Branch(BranchCond.GE_U, "{la1}")); break;
            case EQ:  b.add(new MicroOp.Branch(BranchCond.EQ,   "{la1}")); break;
            case NEQ: b.add(new MicroOp.Branch(BranchCond.NEQ,  "{la1}")); break;
            case GT:
                b.add(new MicroOp.Branch(BranchCond.EQ,   "!+"));
                b.add(new MicroOp.Branch(BranchCond.GE_U, "{la1}"));
                b.add(new MicroOp.Label("!:"));
                break;
            case LE:
                b.add(new MicroOp.Branch(BranchCond.LT_U, "{la1}"));
                b.add(new MicroOp.Branch(BranchCond.EQ,   "{la1}"));
                break;
            default: return null;
        }
        return b.build();
    }

    private static MicroOps buildSignedCompareSequence(
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSemanticAccess rightOperand, boolean isZero) {

        if (leftLoc == AsmFragmentGeneratorLocation.MEMORY
                || leftLoc == AsmFragmentGeneratorLocation.ZEROPAGE) {
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.LT && isZero) {
                String binding = extractBinding(leftName);
                Addr memAddr = leftLoc == AsmFragmentGeneratorLocation.ZEROPAGE ? Addr.zp(binding) : Addr.abs(binding);
                return MicroOps.builder()
                        .add(new MicroOp.Load(RegisterId.A, memAddr))
                        .add(new MicroOp.Branch(BranchCond.MINUS, "{la1}"))
                        .build();
            }
            return null;
        }

        if (leftLoc == AsmFragmentGeneratorLocation.REG_X
                || leftLoc == AsmFragmentGeneratorLocation.REG_Y
                || leftLoc == AsmFragmentGeneratorLocation.REG_Z) {
            if (!isZero) return null;
            RegisterId reg = switch (leftLoc) {
                case REG_X -> RegisterId.X;
                case REG_Y -> RegisterId.Y;
                case REG_Z -> RegisterId.Z;
                default -> null;
            };
            if (reg == null) return null;
            return buildSignedRegZeroSequence(reg, cmpBranch);
        }

        if (leftLoc == AsmFragmentGeneratorLocation.REG_A) {
            if (isZero) {
                return buildSignedAZeroSequence(cmpBranch);
            }
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ
                    || cmpBranch == AsmFragmentGeneratorCompareBranch.NEQ) {
                MicroOps.Builder sb = MicroOps.builder();
                Addr addr = AsmFragmentSequencePatterns.buildCompareIndexedRightAddr(rightOperand, sb);
                if (addr == null) addr = buildCmpAddr(rightOperand);
                if (addr == null) return null;
                BranchCond bc = (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ)
                        ? BranchCond.EQ : BranchCond.NEQ;
                return sb.add(new MicroOp.Cmp(RegisterId.A, addr))
                        .add(new MicroOp.Branch(bc, "{la1}"))
                        .build();
            }
            return buildSignedANonZeroSequence(cmpBranch, rightOperand);
        }

        return null;
    }

    private static MicroOps buildSignedRegZeroSequence(
            RegisterId reg, AsmFragmentGeneratorCompareBranch cmpBranch) {
        if (cmpBranch == AsmFragmentGeneratorCompareBranch.LE) {
            return MicroOps.builder()
                    .add(new MicroOp.Cmp(reg, Addr.imm("#1")))
                    .add(new MicroOp.Branch(BranchCond.MINUS, "{la1}"))
                    .build();
        }
        MicroOps.Builder b = MicroOps.builder();
        b.add(new MicroOp.Cmp(reg, Addr.imm("#0")));
        switch (cmpBranch) {
            case EQ:  b.add(new MicroOp.Branch(BranchCond.EQ,    "{la1}")); break;
            case NEQ: b.add(new MicroOp.Branch(BranchCond.NEQ,   "{la1}")); break;
            case LT:  b.add(new MicroOp.Branch(BranchCond.MINUS, "{la1}")); break;
            case GE:  b.add(new MicroOp.Branch(BranchCond.PLUS,  "{la1}")); break;
            default:  return null;
        }
        return b.build();
    }

    private static MicroOps buildSignedAZeroSequence(
            AsmFragmentGeneratorCompareBranch cmpBranch) {
        if (cmpBranch == AsmFragmentGeneratorCompareBranch.LE) {
            return MicroOps.builder()
                    .add(new MicroOp.Cmp(RegisterId.A, Addr.imm("#1")))
                    .add(new MicroOp.Branch(BranchCond.MINUS, "{la1}"))
                    .build();
        }
        MicroOps.Builder b = MicroOps.builder();
        b.add(new MicroOp.Cmp(RegisterId.A, Addr.imm("#0")));
        switch (cmpBranch) {
            case EQ:  b.add(new MicroOp.Branch(BranchCond.EQ,    "{la1}")); break;
            case NEQ: b.add(new MicroOp.Branch(BranchCond.NEQ,   "{la1}")); break;
            case LT:  b.add(new MicroOp.Branch(BranchCond.MINUS, "{la1}")); break;
            case GE:  b.add(new MicroOp.Branch(BranchCond.PLUS,  "{la1}")); break;
            case GT:
                b.add(new MicroOp.Branch(BranchCond.EQ,   "!+"));
                b.add(new MicroOp.Branch(BranchCond.PLUS, "{la1}"));
                b.add(new MicroOp.Label("!:"));
                break;
            default: return null;
        }
        return b.build();
    }

    private static MicroOps buildSignedANonZeroSequence(
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSemanticAccess rightOperand) {
        String signedBranch = cmpBranch.getSignedNonZeroBranch();
        if (signedBranch == null) return null;

        MicroOps.Builder b = MicroOps.builder();
        Addr sbcAddr = AsmFragmentSequencePatterns.buildCompareIndexedRightAddr(rightOperand, b);
        if (sbcAddr == null) sbcAddr = buildCmpAddr(rightOperand);
        if (sbcAddr == null) return null;

        b.add(new MicroOp.Sec());
        b.add(new MicroOp.Sbc(sbcAddr));

        if (cmpBranch.signedNeedsEqualityCheck()) {
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.GT) {
                b.add(new MicroOp.Branch(BranchCond.EQ,    "!e+"));
                b.add(new MicroOp.Branch(BranchCond.V_CLR, "!+"));
                b.add(new MicroOp.Eor(Addr.imm("#$80")));
                b.add(new MicroOp.Label("!:"));
                b.add(new MicroOp.Branch(BranchCond.PLUS, "{la1}"));
                b.add(new MicroOp.Label("!e:"));
            } else {
                b.add(new MicroOp.Branch(BranchCond.EQ,    "{la1}"));
                b.add(new MicroOp.Branch(BranchCond.V_CLR, "!+"));
                b.add(new MicroOp.Eor(Addr.imm("#$80")));
                b.add(new MicroOp.Label("!:"));
                b.add(new MicroOp.Branch(BranchCond.MINUS, "{la1}"));
            }
        } else {
            b.add(new MicroOp.Branch(BranchCond.V_CLR, "!+"));
            b.add(new MicroOp.Eor(Addr.imm("#$80")));
            b.add(new MicroOp.Label("!:"));
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.LT)
                b.add(new MicroOp.Branch(BranchCond.MINUS, "{la1}"));
            else if (cmpBranch == AsmFragmentGeneratorCompareBranch.GE)
                b.add(new MicroOp.Branch(BranchCond.PLUS, "{la1}"));
            else return null;
        }
        return b.build();
    }

    private static Addr buildCmpAddr(AsmFragmentSemanticAccess rightOperand) {
        if (rightOperand.immediateValue != null) {
            return Addr.imm("#" + rightOperand.immediateValue);
        }
        return switch (rightOperand.location) {
            case CONSTANT -> Addr.imm("#{" + rightOperand.binding + "}");
            case MEMORY -> Addr.abs(rightOperand.binding);
            case ZEROPAGE -> Addr.zp(rightOperand.binding);
            default -> null;
        };
    }

    static String generateByteVsWordCompare(
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            String rightBinding, AsmFragmentGeneratorLocation rightLoc) {
        // Only support MEMORY right operand (16-bit value in absolute memory)
        if (rightLoc != AsmFragmentGeneratorLocation.MEMORY) return null;
        switch (cmpBranch) {
            case LT: {
                // byte < word: if word.hi != 0, word > 255 -> always true; else cmp byte vs word.lo
                if (leftLoc == AsmFragmentGeneratorLocation.REG_A) {
                    // ldx {m}+1; bne {la1}; cmp {m}; bcc {la1}
                    return "ldx {" + rightBinding + "}+1\nbne {la1}\ncmp {" + rightBinding + "}\nbcc {la1}";
                }
                if (leftLoc == AsmFragmentGeneratorLocation.MEMORY || leftLoc == AsmFragmentGeneratorLocation.ZEROPAGE) {
                    String leftBinding = extractBinding(leftName);
                    // lda {right}+1; bne {la1}; lda {left}; cmp {right}; bcc {la1}
                    return "lda {" + rightBinding + "}+1\nbne {la1}\nlda {" + leftBinding + "}\ncmp {" + rightBinding + "}\nbcc {la1}";
                }
                return null;
            }
            case GE: {
                // byte >= word: word.hi must be 0 AND byte >= word.lo
                if (leftLoc == AsmFragmentGeneratorLocation.REG_A) {
                    // cmp {m}; bcc !+; lda {m}+1; beq {la1}; !:
                    return "cmp {" + rightBinding + "}\nbcc !+\nlda {" + rightBinding + "}+1\nbeq {la1}\n!:";
                }
                return null;
            }
            default:
                return null;
        }
    }

    private static boolean isZeroExpr(AsmFragmentSignatureExpr expr) {
        return expr instanceof AsmFragmentSignatureExpr.Number number && "0".equals(number.getName());
    }

    private static ValueSlot matchNestedQIndexedPointerLoad(AsmFragmentSignatureExpr expr) {
        if (!(expr instanceof AsmFragmentSignatureExpr.DerefIdx outer)) return null;
        if (!(outer.getPointer() instanceof AsmFragmentSignatureExpr.DerefIdx innerPtr)) return null;
        if (!(innerPtr.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        if (!(innerPtr.getIndex() instanceof AsmFragmentSignatureExpr.Variable innerIdxVar)) return null;
        if (!(outer.getIndex() instanceof AsmFragmentSignatureExpr.Variable outerIdxVar)) return null;

        String ptrName = ptrVar.getName();
        String innerIdxName = innerIdxVar.getName();
        String outerIdxName = outerIdxVar.getName();
        if (!ptrName.startsWith("qb")) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrName) != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(innerIdxName) != AsmFragmentGeneratorLocation.REG_Y) return null;

        AsmFragmentGeneratorLocation outerIdxLoc = AsmFragmentGeneratorLocation.fromSignatureVar(outerIdxName);
        if (outerIdxLoc != AsmFragmentGeneratorLocation.MEMORY && outerIdxLoc != AsmFragmentGeneratorLocation.REG_X) return null;

        String ptrBinding = extractBinding(ptrName);
        String outerIdxBinding = extractBinding(outerIdxName);
        if (ptrBinding == null || (outerIdxLoc == AsmFragmentGeneratorLocation.MEMORY && outerIdxBinding == null)) return null;

        ValueSlot ptrWord = new ValueSlot.WordValue(
                new ValueSlot.IndexedLoad(qPointerWord(ptrBinding), new ValueSlot.Binding("yval")),
                new ValueSlot.IndexedLoad(
                        qPointerWord(ptrBinding),
                        new ValueSlot.Result(
                                dk.camelot64.kickc.fragment.synthesis.graph.AluOp.PLUS,
                                new ValueSlot.Binding("yval"),
                                new ValueSlot.Const(1))));
        ValueSlot outerIdxValue = outerIdxLoc == AsmFragmentGeneratorLocation.REG_X
                ? new ValueSlot.Binding("xval")
                : new ValueSlot.Binding(outerIdxBinding);
        return new ValueSlot.IndexedLoad(ptrWord, outerIdxValue);
    }

    private static ValueSlot qPointerWord(String binding) {
        ValueSlot base = new ValueSlot.Binding(binding);
        return new ValueSlot.WordValue(
                new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0)),
                new ValueSlot.IndexedLoad(base, new ValueSlot.Const(1)));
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

