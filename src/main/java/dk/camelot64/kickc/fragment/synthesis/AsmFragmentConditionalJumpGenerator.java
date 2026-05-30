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

        AsmFragmentTemplate goalFirstByteCompare = tryGenerateGoalFirstByteCompareJump(
                condJump, leftExpr, rightExpr, cmpBranch, targetCpu);
        if (goalFirstByteCompare != null) return goalFirstByteCompare;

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

        AsmFragmentTemplate derefWordCompare = tryGenerateWordDerefCompareJumpViaOps(
                condJump, leftExpr, rightExpr, cmpBranch, targetCpu);
        if (derefWordCompare != null) return derefWordCompare;


        // Left must be a simple variable (the test register/memory)
        if (!(leftExpr instanceof AsmFragmentSignatureExpr.Variable leftVar)) return null;
        String leftName = leftVar.getName();

        // Determine if signed
        boolean isSigned = leftName.startsWith("vbs");
        boolean isUnsigned = leftName.startsWith("vbu");

        // Phase 5e: Multi-byte comparison - intercept before byte path
        if (AsmFragmentGeneratorMultiByteType.isAnyMultiByteVar(leftName)) {
            AsmFragmentTemplate unsignedWordCompare = tryGenerateUnsignedDirectWordCompareJumpViaOps(
                    condJump, leftName, cmpBranch, rightExpr, targetCpu);
            if (unsignedWordCompare != null) return unsignedWordCompare;
            return generateMultiByteCompareJump(condJump, leftName, cmpBranch, rightExpr, targetCpu);
        }

        if (!isSigned && !isUnsigned) return null;

        // Right operand must also be byte-size; multi-byte right (e.g. vwum1) is Phase 5 scope,
        // EXCEPT for byte-vs-word LT/GE patterns which are handled here.
        if (rightExpr instanceof AsmFragmentSignatureExpr.Variable rightVar) {
            String rightName = rightVar.getName();
            if (AsmFragmentGeneratorMultiByteType.isAnyMultiByteVar(rightName)) {
                // Try byte-left vs word-right comparison (LT / GE only, unsigned)
                if (!isSigned) {
                    AsmFragmentGeneratorLocation leftLoc2 = AsmFragmentGeneratorLocation.fromSignatureVar(leftName);
                    AsmFragmentGeneratorLocation rightLoc2 = AsmFragmentGeneratorLocation.fromSignatureVar(rightName);
                    String rightBinding2 = extractBinding(rightName);
                    if (leftLoc2 != null && rightLoc2 != null && rightBinding2 != null) {
                        MicroOps.Builder b = MicroOps.builder();
                        if (rightLoc2 == AsmFragmentGeneratorLocation.MEMORY) {
                            switch (cmpBranch) {
                                case LT -> {
                                    if (leftLoc2 == AsmFragmentGeneratorLocation.REG_A) {
                                        b.add(new MicroOp.Load(RegisterId.X, Addr.absOff(rightBinding2, 1)));
                                        b.add(new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
                                        b.add(new MicroOp.Cmp(RegisterId.A, Addr.abs(rightBinding2)));
                                        b.add(new MicroOp.Branch(BranchCond.LT_U, "{la1}"));
                                        return AsmFragmentSolutionLowerer.lower(condJump.getName(), b.build(), targetCpu);
                                    }
                                    if (leftLoc2 == AsmFragmentGeneratorLocation.MEMORY || leftLoc2 == AsmFragmentGeneratorLocation.ZEROPAGE) {
                                        String leftBinding2 = extractBinding(leftName);
                                        Addr leftAddr = leftLoc2 == AsmFragmentGeneratorLocation.MEMORY ? Addr.abs(leftBinding2) : Addr.zp(leftBinding2);
                                        b.add(new MicroOp.Load(RegisterId.A, Addr.absOff(rightBinding2, 1)));
                                        b.add(new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
                                        b.add(new MicroOp.Load(RegisterId.A, leftAddr));
                                        b.add(new MicroOp.Cmp(RegisterId.A, Addr.abs(rightBinding2)));
                                        b.add(new MicroOp.Branch(BranchCond.LT_U, "{la1}"));
                                        return AsmFragmentSolutionLowerer.lower(condJump.getName(), b.build(), targetCpu);
                                    }
                                }
                                case GE -> {
                                    if (leftLoc2 == AsmFragmentGeneratorLocation.REG_A) {
                                        b.add(new MicroOp.Cmp(RegisterId.A, Addr.abs(rightBinding2)));
                                        b.add(new MicroOp.Branch(BranchCond.LT_U, "!+"));
                                        b.add(new MicroOp.Load(RegisterId.A, Addr.absOff(rightBinding2, 1)));
                                        b.add(new MicroOp.Branch(BranchCond.EQ, "{la1}"));
                                        b.add(new MicroOp.Label("!:"));
                                        return AsmFragmentSolutionLowerer.lower(condJump.getName(), b.build(), targetCpu);
                                    }
                                }
                                default -> {
                                }
                            }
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

        ResourceNode directCompareGoalNode = switch (leftLoc) {
            case REG_A -> ResourceNode.A;
            case REG_X -> ResourceNode.X;
            case REG_Y -> ResourceNode.Y;
            case REG_Z -> ResourceNode.Z;
            default -> null;
        };
        if (directCompareGoalNode != null) {
            FragmentGoal prepGoal = FragmentGoal.byteAssignValue(
                    directCompareGoalNode,
                    null,
                    FragmentGoal.valueSlotFromExpr(leftExpr),
                    ResourceSetFactory.from(targetCpu.getCpu65xx()),
                    targetCpu.getCpu65xx());
            AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, targetCpu);
        } else if (leftLoc == AsmFragmentGeneratorLocation.MEMORY || leftLoc == AsmFragmentGeneratorLocation.ZEROPAGE) {
            AsmFragmentSemanticAccess rightOperand = resolveSemanticAccess(rightExpr);
            boolean isZero = AsmFragmentSequencePatterns.isZeroImmediate(rightOperand);
            if (isZero
                    && (!isSigned || cmpBranch == AsmFragmentGeneratorCompareBranch.LT)
                    && rightOperand.location != AsmFragmentGeneratorLocation.DEREF_MEM_Y) {
                generateByteAssignBodyViaGraph(
                        AsmFragmentGeneratorLocation.REG_A,
                        null,
                        leftExpr,
                        targetCpu,
                        CpuTargetRegistry.of(targetCpu));
            }
        }

        // Stage M2 Phase 3: micro-op path.
        // The only CPU-specific delta in this phase is that wdc65c02 emits "bra {la1}"
        // for the unconditional-jump case (GE 0 is always true).
        // See [FRAG-MICROOP-PHASE-REWORK] Phase 3 and [FRAG-MICROOP-CPU-OPTIMS-P3].
        return generateByteCompareJump(
                condJump.getName(),
                isSigned,
                leftName,
                cmpBranch,
                rightExpr,
                targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateGoalFirstByteCompareJump(
            AsmFragmentSignature.ConditionalJump condJump,
            AsmFragmentSignatureExpr leftExpr,
            AsmFragmentSignatureExpr rightExpr,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            TargetCpu targetCpu) {
        if (!(leftExpr instanceof AsmFragmentSignatureExpr.Variable leftVar)) return null;
        String leftName = leftVar.getName();
        if (leftName == null || (!leftName.startsWith("vbu") && !leftName.startsWith("vbs"))) return null;
        AsmFragmentGeneratorLocation leftLoc = AsmFragmentGeneratorLocation.fromSignatureVar(leftName);
        if (leftLoc == null) return null;
        return generateByteCompareJump(condJump.getName(), leftName.startsWith("vbs"), leftName, cmpBranch, rightExpr, targetCpu);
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
        String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, targetCpu);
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
            prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, targetCpu);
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
            prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, targetCpu);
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

        return AsmFragmentSolutionLowerer.lower(condJump.getName(), tail.build(), targetCpu);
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

        ValueSlot goalValue = new IndexedDerefGoalBuilder().nestedQIndexedPointerLoad(valueExpr);
        if (goalValue == null) return null;

        FragmentGoal goal = FragmentGoal.byteAssignValue(
                ResourceNode.A,
                null,
                goalValue,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String prepBody = new FragmentSolveCoordinator(targetCpu).solveToAsmBody(goal);
        if (prepBody == null) return null;

        BranchCond branchCond = cmpBranch == AsmFragmentGeneratorCompareBranch.EQ ? BranchCond.EQ : BranchCond.NEQ;
        return AsmFragmentSolutionLowerer.lower(
                condJump.getName(),
                prepBody,
                MicroOps.of(targetCpu.getCpu65xx(), new MicroOp.Branch(branchCond, "{la1}")),
                targetCpu);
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
        Integer valueWidth = AsmFragmentGeneratorMultiByteType.getByteWidthForAnyName(valueName);
        if (valueWidth == null || valueWidth <= 1) return null;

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
        String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, targetCpu);
        if (prepBody == null) return null;

        MicroOps.Builder tail = MicroOps.builder(targetCpu.getCpu65xx());
        for (int byteIndex = 1; byteIndex < valueWidth; byteIndex++) {
            Addr addr = valueLoc == AsmFragmentGeneratorLocation.ZEROPAGE
                    ? Addr.zpOff(binding, byteIndex)
                    : Addr.absOff(binding, byteIndex);
            tail.add(new MicroOp.Ora(addr));
        }
        tail.add(new MicroOp.Branch(
                cmpBranch == AsmFragmentGeneratorCompareBranch.EQ ? BranchCond.EQ : BranchCond.NEQ,
                "{la1}"));

        return AsmFragmentSolutionLowerer.lower(condJump.getName(), prepBody, tail.build(), targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateWordDerefCompareJumpViaOps(
            AsmFragmentSignature.ConditionalJump condJump,
            AsmFragmentSignatureExpr leftExpr,
            AsmFragmentSignatureExpr rightExpr,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            TargetCpu targetCpu) {

        if (!(leftExpr instanceof AsmFragmentSignatureExpr.DerefSimple leftDeref)) return null;
        Integer leftWidth = derefValueWidth(leftDeref);
        if (leftWidth == null || leftWidth != 2) return null;

        AsmFragmentSemanticAccess leftAccess = resolveSemanticAccess(leftExpr);
        if (!(leftAccess instanceof AsmFragmentDerefAccess leftDerefAccess)) return null;
        if (leftDerefAccess.pointerLocation != AsmFragmentGeneratorLocation.ZEROPAGE
                && leftDerefAccess.pointerLocation != AsmFragmentGeneratorLocation.MEMORY) return null;

        AsmFragmentSemanticAccess rightAccess = resolveSemanticAccess(rightExpr);
        boolean rightIsZero = isZeroExpr(rightExpr) || (rightAccess != null && rightAccess.isZeroImmediate());
        Integer rightWidth = rightIsZero ? 1 : compareOperandWidth(rightExpr);
        if (!rightIsZero) {
            if (rightWidth == null || rightWidth > 2) return null;
            if (rightAccess == null) return null;
        }

        MicroOps.Builder b = MicroOps.builder();
        if ((cmpBranch == AsmFragmentGeneratorCompareBranch.EQ || cmpBranch == AsmFragmentGeneratorCompareBranch.NEQ)
                && rightWidth != null
                && rightWidth == 2
                && rightAccess != null
                && rightAccess.location == AsmFragmentGeneratorLocation.IDX_ZP_Y
                && (leftDerefAccess.pointerLocation == AsmFragmentGeneratorLocation.ZEROPAGE
                || leftDerefAccess.pointerLocation == AsmFragmentGeneratorLocation.MEMORY)) {
            String leftBinding = leftDerefAccess.binding;
            String rightBinding = rightAccess.binding;
            if (leftBinding == null || rightBinding == null) return null;

            b.add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
            b.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(rightBinding)));
            b.add(new MicroOp.LoadImm(RegisterId.Y, "#0"));
            b.add(new MicroOp.Cmp(RegisterId.A, new Addr.ZpIndY(leftBinding)));
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.NEQ) {
                b.add(new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
                b.add(new MicroOp.IncReg(RegisterId.Y));
                b.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(leftBinding)));
                b.add(new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                b.add(new MicroOp.IncReg(RegisterId.Y));
                b.add(new MicroOp.Cmp(RegisterId.A, new Addr.ZpIndY(rightBinding)));
                b.add(new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
            } else {
                b.add(new MicroOp.Branch(BranchCond.NEQ, "!+"));
                b.add(new MicroOp.IncReg(RegisterId.Y));
                b.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(leftBinding)));
                b.add(new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                b.add(new MicroOp.IncReg(RegisterId.Y));
                b.add(new MicroOp.Cmp(RegisterId.A, new Addr.ZpIndY(rightBinding)));
                b.add(new MicroOp.Branch(BranchCond.EQ, "{la1}"));
                b.add(new MicroOp.Label("!:"));
            }
            return AsmFragmentSolutionLowerer.lower(condJump.getName(), b.build(), targetCpu);
        }

        boolean preserveRightY = rightAccess != null && switch (rightAccess.location) {
            case IDX_CONST_Y, IDX_ZP_Y, IDX_ZP_X, DEREF_ZP, DEREF_MEM, DEREF_MEM_Y -> true;
            default -> false;
        };
        switch (cmpBranch) {
            case EQ -> {
                if (rightIsZero) {
                    AsmFragmentIndexedDerefOps.AddrPrep pa = AsmFragmentIndexedDerefOps.buildIndexedDerefPreambleAndAddr(leftDerefAccess.location, leftDerefAccess.binding);
                    if (pa == null) return null;
                    b.addAll(pa.preamble());
                    b.add(new MicroOp.Load(RegisterId.A, pa.addr()));
                    b.add(new MicroOp.IncReg(RegisterId.Y));
                    b.add(new MicroOp.Ora(pa.addr()));
                    b.add(new MicroOp.Branch(BranchCond.EQ, "{la1}"));
                    break;
                }
                if (preserveRightY) b.add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                AsmFragmentIndexedDerefOps.AddrPrep eqLoPrep = AsmFragmentIndexedDerefOps.buildIndexedDerefPreambleAndAddr(leftDerefAccess.pointerLocation, leftDerefAccess.binding);
                if (eqLoPrep == null) return null;
                b.addAll(eqLoPrep.preamble());
                b.add(new MicroOp.Load(RegisterId.A, eqLoPrep.addr()));
                if (preserveRightY) b.add(new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                MicroOps eqLoCmp = AsmFragmentIndexedDerefOps.buildCmpAOpsWithByteOffset(rightAccess, 0);
                if (eqLoCmp == null) return null;
                b.addAll(eqLoCmp);
                b.add(new MicroOp.Branch(BranchCond.NEQ, "!+"));
                if (preserveRightY) b.add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                AsmFragmentIndexedDerefOps.AddrPrep eqHiPrep = AsmFragmentIndexedDerefOps.buildIndexedDerefPreambleAndAddr(leftDerefAccess.pointerLocation, leftDerefAccess.binding);
                if (eqHiPrep == null) return null;
                b.addAll(eqHiPrep.preamble());
                b.add(new MicroOp.IncReg(RegisterId.Y));
                b.add(new MicroOp.Load(RegisterId.A, eqHiPrep.addr()));
                if (preserveRightY) b.add(new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                MicroOps eqHiCmp = AsmFragmentIndexedDerefOps.buildCmpAOpsWithByteOffset(rightAccess, 1);
                if (eqHiCmp == null) return null;
                b.addAll(eqHiCmp);
                b.add(new MicroOp.Branch(BranchCond.EQ, "{la1}"));
                b.add(new MicroOp.Label("!:"));
            }
            case NEQ -> {
                if (rightIsZero) {
                    AsmFragmentIndexedDerefOps.AddrPrep pa = AsmFragmentIndexedDerefOps.buildIndexedDerefPreambleAndAddr(leftDerefAccess.location, leftDerefAccess.binding);
                    if (pa == null) return null;
                    b.addAll(pa.preamble());
                    b.add(new MicroOp.Load(RegisterId.A, pa.addr()));
                    b.add(new MicroOp.IncReg(RegisterId.Y));
                    b.add(new MicroOp.Ora(pa.addr()));
                    b.add(new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
                    break;
                }
                if (preserveRightY) b.add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                AsmFragmentIndexedDerefOps.AddrPrep neqLoPrep = AsmFragmentIndexedDerefOps.buildIndexedDerefPreambleAndAddr(leftDerefAccess.pointerLocation, leftDerefAccess.binding);
                if (neqLoPrep == null) return null;
                b.addAll(neqLoPrep.preamble());
                b.add(new MicroOp.Load(RegisterId.A, neqLoPrep.addr()));
                if (preserveRightY) b.add(new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                MicroOps neqLoCmp = AsmFragmentIndexedDerefOps.buildCmpAOpsWithByteOffset(rightAccess, 0);
                if (neqLoCmp == null) return null;
                b.addAll(neqLoCmp);
                b.add(new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
                if (preserveRightY) b.add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                AsmFragmentIndexedDerefOps.AddrPrep neqHiPrep = AsmFragmentIndexedDerefOps.buildIndexedDerefPreambleAndAddr(leftDerefAccess.pointerLocation, leftDerefAccess.binding);
                if (neqHiPrep == null) return null;
                b.addAll(neqHiPrep.preamble());
                b.add(new MicroOp.IncReg(RegisterId.Y));
                b.add(new MicroOp.Load(RegisterId.A, neqHiPrep.addr()));
                if (preserveRightY) b.add(new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                MicroOps neqHiCmp = AsmFragmentIndexedDerefOps.buildCmpAOpsWithByteOffset(rightAccess, 1);
                if (neqHiCmp == null) return null;
                b.addAll(neqHiCmp);
                b.add(new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
            }
            case LT -> {
                if (rightIsZero) return null;
                if (preserveRightY) b.add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                AsmFragmentIndexedDerefOps.AddrPrep ltHiPrep = AsmFragmentIndexedDerefOps.buildIndexedDerefPreambleAndAddr(leftDerefAccess.pointerLocation, leftDerefAccess.binding);
                if (ltHiPrep == null) return null;
                b.addAll(ltHiPrep.preamble());
                b.add(new MicroOp.IncReg(RegisterId.Y));
                b.add(new MicroOp.Load(RegisterId.A, ltHiPrep.addr()));
                if (preserveRightY) b.add(new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                MicroOps ltHiCmp = AsmFragmentIndexedDerefOps.buildCmpAOpsWithByteOffset(rightAccess, 1);
                if (ltHiCmp == null) return null;
                b.addAll(ltHiCmp);
                b.add(new MicroOp.Branch(BranchCond.LT_U, "{la1}"));
                b.add(new MicroOp.Branch(BranchCond.NEQ, "!+"));
                if (preserveRightY) b.add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                AsmFragmentIndexedDerefOps.AddrPrep ltLoPrep = AsmFragmentIndexedDerefOps.buildIndexedDerefPreambleAndAddr(leftDerefAccess.pointerLocation, leftDerefAccess.binding);
                if (ltLoPrep == null) return null;
                b.addAll(ltLoPrep.preamble());
                b.add(new MicroOp.Load(RegisterId.A, ltLoPrep.addr()));
                if (preserveRightY) b.add(new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                MicroOps ltLoCmp = AsmFragmentIndexedDerefOps.buildCmpAOpsWithByteOffset(rightAccess, 0);
                if (ltLoCmp == null) return null;
                b.addAll(ltLoCmp);
                b.add(new MicroOp.Branch(BranchCond.LT_U, "{la1}"));
                b.add(new MicroOp.Label("!:"));
            }
            case GE -> {
                if (rightIsZero) return null;
                if (preserveRightY) b.add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                AsmFragmentIndexedDerefOps.AddrPrep geHiPrep = AsmFragmentIndexedDerefOps.buildIndexedDerefPreambleAndAddr(leftDerefAccess.pointerLocation, leftDerefAccess.binding);
                if (geHiPrep == null) return null;
                b.addAll(geHiPrep.preamble());
                b.add(new MicroOp.IncReg(RegisterId.Y));
                b.add(new MicroOp.Load(RegisterId.A, geHiPrep.addr()));
                if (preserveRightY) b.add(new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                MicroOps geHiCmp = AsmFragmentIndexedDerefOps.buildCmpAOpsWithByteOffset(rightAccess, 1);
                if (geHiCmp == null) return null;
                b.addAll(geHiCmp);
                b.add(new MicroOp.Branch(BranchCond.LT_U, "!+"));
                b.add(new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
                if (preserveRightY) b.add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                AsmFragmentIndexedDerefOps.AddrPrep geLoPrep = AsmFragmentIndexedDerefOps.buildIndexedDerefPreambleAndAddr(leftDerefAccess.pointerLocation, leftDerefAccess.binding);
                if (geLoPrep == null) return null;
                b.addAll(geLoPrep.preamble());
                b.add(new MicroOp.Load(RegisterId.A, geLoPrep.addr()));
                if (preserveRightY) b.add(new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                MicroOps geLoCmp = AsmFragmentIndexedDerefOps.buildCmpAOpsWithByteOffset(rightAccess, 0);
                if (geLoCmp == null) return null;
                b.addAll(geLoCmp);
                b.add(new MicroOp.Branch(BranchCond.GE_U, "{la1}"));
                b.add(new MicroOp.Label("!:"));
            }
            case GT -> {
                if (rightIsZero) return null;
                if (preserveRightY) b.add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                AsmFragmentIndexedDerefOps.AddrPrep gtHiPrep = AsmFragmentIndexedDerefOps.buildIndexedDerefPreambleAndAddr(leftDerefAccess.pointerLocation, leftDerefAccess.binding);
                if (gtHiPrep == null) return null;
                b.addAll(gtHiPrep.preamble());
                b.add(new MicroOp.IncReg(RegisterId.Y));
                b.add(new MicroOp.Load(RegisterId.A, gtHiPrep.addr()));
                if (preserveRightY) b.add(new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                MicroOps gtHiCmp = AsmFragmentIndexedDerefOps.buildCmpAOpsWithByteOffset(rightAccess, 1);
                if (gtHiCmp == null) return null;
                b.addAll(gtHiCmp);
                b.add(new MicroOp.Branch(BranchCond.LT_U, "!+"));
                b.add(new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
                if (preserveRightY) b.add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                AsmFragmentIndexedDerefOps.AddrPrep gtLoPrep = AsmFragmentIndexedDerefOps.buildIndexedDerefPreambleAndAddr(leftDerefAccess.pointerLocation, leftDerefAccess.binding);
                if (gtLoPrep == null) return null;
                b.addAll(gtLoPrep.preamble());
                b.add(new MicroOp.Load(RegisterId.A, gtLoPrep.addr()));
                if (preserveRightY) b.add(new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                MicroOps gtLoCmp = AsmFragmentIndexedDerefOps.buildCmpAOpsWithByteOffset(rightAccess, 0);
                if (gtLoCmp == null) return null;
                b.addAll(gtLoCmp);
                b.add(new MicroOp.Branch(BranchCond.LT_U, "!+"));
                b.add(new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
                b.add(new MicroOp.Label("!:"));
            }
            case LE -> {
                if (rightIsZero) return null;
                if (preserveRightY) b.add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                AsmFragmentIndexedDerefOps.AddrPrep leHiPrep = AsmFragmentIndexedDerefOps.buildIndexedDerefPreambleAndAddr(leftDerefAccess.pointerLocation, leftDerefAccess.binding);
                if (leHiPrep == null) return null;
                b.addAll(leHiPrep.preamble());
                b.add(new MicroOp.IncReg(RegisterId.Y));
                b.add(new MicroOp.Load(RegisterId.A, leHiPrep.addr()));
                if (preserveRightY) b.add(new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                MicroOps leHiCmp = AsmFragmentIndexedDerefOps.buildCmpAOpsWithByteOffset(rightAccess, 1);
                if (leHiCmp == null) return null;
                b.addAll(leHiCmp);
                b.add(new MicroOp.Branch(BranchCond.LT_U, "{la1}"));
                b.add(new MicroOp.Branch(BranchCond.NEQ, "!+"));
                if (preserveRightY) b.add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                AsmFragmentIndexedDerefOps.AddrPrep leLoPrep = AsmFragmentIndexedDerefOps.buildIndexedDerefPreambleAndAddr(leftDerefAccess.pointerLocation, leftDerefAccess.binding);
                if (leLoPrep == null) return null;
                b.addAll(leLoPrep.preamble());
                b.add(new MicroOp.Load(RegisterId.A, leLoPrep.addr()));
                if (preserveRightY) b.add(new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                MicroOps leLoCmp = AsmFragmentIndexedDerefOps.buildCmpAOpsWithByteOffset(rightAccess, 0);
                if (leLoCmp == null) return null;
                b.addAll(leLoCmp);
                b.add(new MicroOp.Branch(BranchCond.LT_U, "{la1}"));
                b.add(new MicroOp.Branch(BranchCond.EQ, "{la1}"));
                b.add(new MicroOp.Label("!:"));
            }
            default -> {
                return null;
            }
        }

        return AsmFragmentSolutionLowerer.lower(condJump.getName(), b.build(), targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateUnsignedDirectWordCompareJumpViaOps(
            AsmFragmentSignature.ConditionalJump condJump,
            String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr,
            TargetCpu targetCpu) {
        AsmFragmentGeneratorMultiByteType leftType = AsmFragmentGeneratorMultiByteType.fromVarName(leftName);
        if (leftType == null || leftType.isSigned()) return null;
        Integer leftWidth = AsmFragmentGeneratorMultiByteType.getByteWidthForAnyName(leftName);
        if (leftWidth == null || leftWidth != 2) return null;

        AsmFragmentGeneratorLocation leftLoc = AsmFragmentGeneratorLocation.fromSignatureVar(leftName);
        if (leftLoc != AsmFragmentGeneratorLocation.MEMORY && leftLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        String leftBinding = extractBinding(leftName);
        if (leftBinding == null) return null;

        Addr lowAddr = switch (leftLoc) {
            case MEMORY -> Addr.absOff(leftBinding, 0);
            case ZEROPAGE -> Addr.zpOff(leftBinding, 0);
            default -> null;
        };
        Addr highAddr = switch (leftLoc) {
            case MEMORY -> Addr.absOff(leftBinding, 1);
            case ZEROPAGE -> Addr.zpOff(leftBinding, 1);
            default -> null;
        };
        if (lowAddr == null || highAddr == null) return null;

        AsmFragmentSemanticAccess rightAccess = resolveSemanticAccess(rightExpr);
        if (isZeroExpr(rightExpr) || (rightAccess != null && rightAccess.isZeroImmediate())) {
            MicroOps.Builder b = MicroOps.builder();
            switch (cmpBranch) {
                case EQ -> {
                    b.add(new MicroOp.Load(RegisterId.A, lowAddr));
                    b.add(new MicroOp.Ora(highAddr));
                    b.add(new MicroOp.Branch(BranchCond.EQ, "{la1}"));
                }
                case NEQ -> {
                    b.add(new MicroOp.Load(RegisterId.A, lowAddr));
                    b.add(new MicroOp.Ora(highAddr));
                    b.add(new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
                }
                case GT -> {
                    b.add(new MicroOp.Load(RegisterId.A, highAddr));
                    b.add(new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
                    b.add(new MicroOp.Load(RegisterId.A, lowAddr));
                    b.add(new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
                    b.add(new MicroOp.Label("!:"));
                }
                case LE -> {
                    b.add(new MicroOp.Load(RegisterId.A, lowAddr));
                    b.add(new MicroOp.Branch(BranchCond.NEQ, "!+"));
                    b.add(new MicroOp.Load(RegisterId.A, highAddr));
                    b.add(new MicroOp.Branch(BranchCond.EQ, "{la1}"));
                    b.add(new MicroOp.Label("!:"));
                }
                default -> {
                    return null;
                }
            }
            return AsmFragmentSolutionLowerer.lower(condJump.getName(), b.build(), targetCpu);
        }

        Integer rightWidth = compareOperandWidth(rightExpr);
        if (rightWidth == null) return null;

        if (rightWidth == 1) {
            if (rightExpr instanceof AsmFragmentSignatureExpr.Variable rightVar && rightVar.getName().startsWith("vbs")) return null;
            if (rightAccess == null) return null;
            MicroOps.Builder b = MicroOps.builder();
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ
                    && rightAccess.location == AsmFragmentGeneratorLocation.REG_A
                    && rightAccess.preamble.isEmpty()) {
                b.add(new MicroOp.Cmp(RegisterId.A, lowAddr));
                b.add(new MicroOp.Branch(BranchCond.NEQ, "!+"));
                b.add(new MicroOp.Load(RegisterId.A, highAddr));
                b.add(new MicroOp.Branch(BranchCond.NEQ, "!+"));
                b.add(new MicroOp.Branch(BranchCond.JUMP, "{la1}"));
                b.add(new MicroOp.Label("!:"));
                return AsmFragmentSolutionLowerer.lower(condJump.getName(), b.build(), targetCpu);
            }

            if (cmpBranch == AsmFragmentGeneratorCompareBranch.GT
                    && rightAccess.location == AsmFragmentGeneratorLocation.REG_A
                    && rightAccess.preamble.isEmpty()) {
                b.add(new MicroOp.Load(RegisterId.Y, highAddr));
                b.add(new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
                b.add(new MicroOp.Cmp(RegisterId.A, lowAddr));
                b.add(new MicroOp.Branch(BranchCond.LT_U, "{la1}"));
                return AsmFragmentSolutionLowerer.lower(condJump.getName(), b.build(), targetCpu);
            }

            switch (cmpBranch) {
                case EQ -> {
                    b.add(new MicroOp.Load(RegisterId.A, highAddr));
                    b.add(new MicroOp.Branch(BranchCond.NEQ, "!+"));
                    if (rightAccess.location == AsmFragmentGeneratorLocation.REG_A && rightAccess.preamble.isEmpty()) return null;
                    if (rightAccess.location == AsmFragmentGeneratorLocation.REG_X) {
                        b.add(new MicroOp.Store(RegisterId.X, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                        b.add(new MicroOp.Load(RegisterId.A, lowAddr));
                        b.add(new MicroOp.Cmp(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                    } else if (rightAccess.location == AsmFragmentGeneratorLocation.REG_Y) {
                        b.add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                        b.add(new MicroOp.Load(RegisterId.A, lowAddr));
                        b.add(new MicroOp.Cmp(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                    } else {
                        Addr rightAddr = buildCmpAddr(rightAccess);
                        if (rightAddr == null) return null;
                        b.add(new MicroOp.Load(RegisterId.A, lowAddr));
                        b.add(new MicroOp.Cmp(RegisterId.A, rightAddr));
                    }
                    b.add(new MicroOp.Branch(BranchCond.EQ, "{la1}"));
                    b.add(new MicroOp.Label("!:"));
                }
                case NEQ -> {
                    b.add(new MicroOp.Load(RegisterId.A, highAddr));
                    b.add(new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
                    if (rightAccess.location == AsmFragmentGeneratorLocation.REG_A && rightAccess.preamble.isEmpty()) return null;
                    if (rightAccess.location == AsmFragmentGeneratorLocation.REG_X) {
                        b.add(new MicroOp.Store(RegisterId.X, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                        b.add(new MicroOp.Load(RegisterId.A, lowAddr));
                        b.add(new MicroOp.Cmp(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                    } else if (rightAccess.location == AsmFragmentGeneratorLocation.REG_Y) {
                        b.add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                        b.add(new MicroOp.Load(RegisterId.A, lowAddr));
                        b.add(new MicroOp.Cmp(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                    } else {
                        Addr rightAddr = buildCmpAddr(rightAccess);
                        if (rightAddr == null) return null;
                        b.add(new MicroOp.Load(RegisterId.A, lowAddr));
                        b.add(new MicroOp.Cmp(RegisterId.A, rightAddr));
                    }
                    b.add(new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
                }
                case LT -> {
                    b.add(new MicroOp.Load(RegisterId.A, highAddr));
                    b.add(new MicroOp.Branch(BranchCond.NEQ, "!+"));
                    if (rightAccess.location == AsmFragmentGeneratorLocation.REG_A && rightAccess.preamble.isEmpty()) return null;
                    if (rightAccess.location == AsmFragmentGeneratorLocation.REG_X) {
                        b.add(new MicroOp.Store(RegisterId.X, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                        b.add(new MicroOp.Load(RegisterId.A, lowAddr));
                        b.add(new MicroOp.Cmp(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                    } else if (rightAccess.location == AsmFragmentGeneratorLocation.REG_Y) {
                        b.add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                        b.add(new MicroOp.Load(RegisterId.A, lowAddr));
                        b.add(new MicroOp.Cmp(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                    } else {
                        Addr rightAddr = buildCmpAddr(rightAccess);
                        if (rightAddr == null) return null;
                        b.add(new MicroOp.Load(RegisterId.A, lowAddr));
                        b.add(new MicroOp.Cmp(RegisterId.A, rightAddr));
                    }
                    b.add(new MicroOp.Branch(BranchCond.LT_U, "{la1}"));
                    b.add(new MicroOp.Label("!:"));
                }
                case GE -> {
                    b.add(new MicroOp.Load(RegisterId.A, highAddr));
                    b.add(new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
                    if (rightAccess.location == AsmFragmentGeneratorLocation.REG_A && rightAccess.preamble.isEmpty()) return null;
                    if (rightAccess.location == AsmFragmentGeneratorLocation.REG_X) {
                        b.add(new MicroOp.Store(RegisterId.X, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                        b.add(new MicroOp.Load(RegisterId.A, lowAddr));
                        b.add(new MicroOp.Cmp(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                    } else if (rightAccess.location == AsmFragmentGeneratorLocation.REG_Y) {
                        b.add(new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                        b.add(new MicroOp.Load(RegisterId.A, lowAddr));
                        b.add(new MicroOp.Cmp(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
                    } else {
                        Addr rightAddr = buildCmpAddr(rightAccess);
                        if (rightAddr == null) return null;
                        b.add(new MicroOp.Load(RegisterId.A, lowAddr));
                        b.add(new MicroOp.Cmp(RegisterId.A, rightAddr));
                    }
                    b.add(new MicroOp.Branch(BranchCond.GE_U, "{la1}"));
                    b.add(new MicroOp.Label("!:"));
                }
                case GT -> {
                    b.add(new MicroOp.Load(RegisterId.A, highAddr));
                    b.add(new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
                    if (rightAccess.location == AsmFragmentGeneratorLocation.REG_A && rightAccess.preamble.isEmpty()) {
                        b.add(new MicroOp.Cmp(RegisterId.A, lowAddr));
                        b.add(new MicroOp.Branch(BranchCond.LT_U, "{la1}"));
                    } else if (rightAccess.location == AsmFragmentGeneratorLocation.REG_X) {
                        b.add(new MicroOp.Cmp(RegisterId.X, lowAddr));
                        b.add(new MicroOp.Branch(BranchCond.LT_U, "{la1}"));
                    } else if (rightAccess.location == AsmFragmentGeneratorLocation.REG_Y) {
                        b.add(new MicroOp.Cmp(RegisterId.Y, lowAddr));
                        b.add(new MicroOp.Branch(BranchCond.LT_U, "{la1}"));
                    } else {
                        MicroOps loadOps = AsmFragmentIndexedDerefOps.buildLoadToAOpsWithByteOffset(rightAccess, 0);
                        if (loadOps == null) return null;
                        b.addAll(loadOps);
                        b.add(new MicroOp.Cmp(RegisterId.A, lowAddr));
                        b.add(new MicroOp.Branch(BranchCond.LT_U, "{la1}"));
                    }
                }
                default -> {
                    return null;
                }
            }
            return AsmFragmentSolutionLowerer.lower(condJump.getName(), b.build(), targetCpu);
        }

        if (rightWidth == 2 && rightAccess != null) {
            MicroOps.Builder b = MicroOps.builder();
            switch (cmpBranch) {
                case EQ -> {
                    b.add(new MicroOp.Load(RegisterId.A, lowAddr));
                    MicroOps eqWordLoCmp = AsmFragmentIndexedDerefOps.buildCmpAOpsWithByteOffset(rightAccess, 0);
                    if (eqWordLoCmp == null) return null;
                    b.addAll(eqWordLoCmp);
                    b.add(new MicroOp.Branch(BranchCond.NEQ, "!+"));
                    b.add(new MicroOp.Load(RegisterId.A, highAddr));
                    MicroOps eqWordHiCmp = AsmFragmentIndexedDerefOps.buildCmpAOpsWithByteOffset(rightAccess, 1);
                    if (eqWordHiCmp == null) return null;
                    b.addAll(eqWordHiCmp);
                    b.add(new MicroOp.Branch(BranchCond.EQ, "{la1}"));
                    b.add(new MicroOp.Label("!:"));
                }
                case NEQ -> {
                    b.add(new MicroOp.Load(RegisterId.A, highAddr));
                    MicroOps neqWordHiCmp = AsmFragmentIndexedDerefOps.buildCmpAOpsWithByteOffset(rightAccess, 1);
                    if (neqWordHiCmp == null) return null;
                    b.addAll(neqWordHiCmp);
                    b.add(new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
                    b.add(new MicroOp.Load(RegisterId.A, lowAddr));
                    MicroOps neqWordLoCmp = AsmFragmentIndexedDerefOps.buildCmpAOpsWithByteOffset(rightAccess, 0);
                    if (neqWordLoCmp == null) return null;
                    b.addAll(neqWordLoCmp);
                    b.add(new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
                }
                case LT -> {
                    b.add(new MicroOp.Load(RegisterId.A, highAddr));
                    MicroOps ltWordHiCmp = AsmFragmentIndexedDerefOps.buildCmpAOpsWithByteOffset(rightAccess, 1);
                    if (ltWordHiCmp == null) return null;
                    b.addAll(ltWordHiCmp);
                    b.add(new MicroOp.Branch(BranchCond.LT_U, "{la1}"));
                    b.add(new MicroOp.Branch(BranchCond.NEQ, "!+"));
                    b.add(new MicroOp.Load(RegisterId.A, lowAddr));
                    MicroOps ltWordLoCmp = AsmFragmentIndexedDerefOps.buildCmpAOpsWithByteOffset(rightAccess, 0);
                    if (ltWordLoCmp == null) return null;
                    b.addAll(ltWordLoCmp);
                    b.add(new MicroOp.Branch(BranchCond.LT_U, "{la1}"));
                    b.add(new MicroOp.Label("!:"));
                }
                case GE -> {
                    b.add(new MicroOp.Load(RegisterId.A, highAddr));
                    MicroOps geWordHiCmp = AsmFragmentIndexedDerefOps.buildCmpAOpsWithByteOffset(rightAccess, 1);
                    if (geWordHiCmp == null) return null;
                    b.addAll(geWordHiCmp);
                    b.add(new MicroOp.Branch(BranchCond.LT_U, "!+"));
                    b.add(new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
                    b.add(new MicroOp.Load(RegisterId.A, lowAddr));
                    MicroOps geWordLoCmp = AsmFragmentIndexedDerefOps.buildCmpAOpsWithByteOffset(rightAccess, 0);
                    if (geWordLoCmp == null) return null;
                    b.addAll(geWordLoCmp);
                    b.add(new MicroOp.Branch(BranchCond.GE_U, "{la1}"));
                    b.add(new MicroOp.Label("!:"));
                }
                case GT -> {
                    MicroOps hiLoadOps = AsmFragmentIndexedDerefOps.buildLoadToAOpsWithByteOffset(rightAccess, 1);
                    if (hiLoadOps == null) return null;
                    b.addAll(hiLoadOps);
                    b.add(new MicroOp.Cmp(RegisterId.A, highAddr));
                    b.add(new MicroOp.Branch(BranchCond.LT_U, "{la1}"));
                    b.add(new MicroOp.Branch(BranchCond.NEQ, "!+"));
                    MicroOps loLoadOps = AsmFragmentIndexedDerefOps.buildLoadToAOpsWithByteOffset(rightAccess, 0);
                    if (loLoadOps == null) return null;
                    b.addAll(loLoadOps);
                    b.add(new MicroOp.Cmp(RegisterId.A, lowAddr));
                    b.add(new MicroOp.Branch(BranchCond.LT_U, "{la1}"));
                    b.add(new MicroOp.Label("!:"));
                }
                case LE -> {
                    b.add(new MicroOp.Load(RegisterId.A, highAddr));
                    MicroOps leWordHiCmp = AsmFragmentIndexedDerefOps.buildCmpAOpsWithByteOffset(rightAccess, 1);
                    if (leWordHiCmp == null) return null;
                    b.addAll(leWordHiCmp);
                    b.add(new MicroOp.Branch(BranchCond.NEQ, "!+"));
                    b.add(new MicroOp.Load(RegisterId.A, lowAddr));
                    MicroOps leWordLoCmp = AsmFragmentIndexedDerefOps.buildCmpAOpsWithByteOffset(rightAccess, 0);
                    if (leWordLoCmp == null) return null;
                    b.addAll(leWordLoCmp);
                    b.add(new MicroOp.Label("!:"));
                    b.add(new MicroOp.Branch(BranchCond.LT_U, "{la1}"));
                    b.add(new MicroOp.Branch(BranchCond.EQ, "{la1}"));
                }
                default -> {
                    return null;
                }
            }
            return AsmFragmentSolutionLowerer.lower(condJump.getName(), b.build(), targetCpu);
        }

        return null;
    }

    private static Integer compareOperandWidth(AsmFragmentSignatureExpr expr) {
        if (expr instanceof AsmFragmentSignatureExpr.Number number) {
            return Math.abs(number.getNumber().getInteger().intValue()) > 255 ? 2 : 1;
        }
        if (expr instanceof AsmFragmentSignatureExpr.Variable var) {
            if (AsmFragmentTableGenerator.isByteVar(var.getName())) return 1;
            return AsmFragmentGeneratorMultiByteType.getByteWidthForAnyName(var.getName());
        }
        if (expr instanceof AsmFragmentSignatureExpr.DerefSimple deref) {
            return derefValueWidth(deref);
        }
        if (expr instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx
                && derefIdx.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar) {
            return pointerPointeeWidth(ptrVar.getName());
        }
        return null;
    }

    private static Integer derefValueWidth(AsmFragmentSignatureExpr.DerefSimple deref) {
        if (!(deref.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        return pointerPointeeWidth(ptrVar.getName());
    }

    private static Integer pointerPointeeWidth(String pointerName) {
        if (pointerName == null || pointerName.length() < 3) return null;
        String tail = pointerName.substring(1);
        if (tail.startsWith("vo")) return 2;
        if (tail.startsWith("bu") || tail.startsWith("bs")) return 1;
        if (tail.startsWith("wu") || tail.startsWith("ws")) return 2;
        if (tail.startsWith("tu") || tail.startsWith("ts")) return 3;
        if (tail.startsWith("du") || tail.startsWith("ds")) return 4;
        return null;
    }


    static AsmFragmentTemplate generateByteCompareJump(
            String sigName,
            boolean isSigned,
            String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr,
            TargetCpu targetCpu) {
        if (rightExpr == null) return null;
        AsmFragmentGeneratorLocation leftLoc = AsmFragmentGeneratorLocation.fromSignatureVar(leftName);
        FragmentGoal goal = new JumpGoalBuilder(targetCpu)
                .buildByteCompareJumpGoal(isSigned, new AsmFragmentSignatureExpr.Variable(leftName, null), cmpBranch, rightExpr);
        AsmFragmentTemplate solved = goal == null ? null : new FragmentSolveCoordinator(targetCpu).solveToTemplate(sigName, goal);
        if (solved != null) return solved;
        return generateByteCompareJumpDirect(sigName, isSigned, leftLoc, leftName, cmpBranch, rightExpr, targetCpu);
    }

    static AsmFragmentTemplate generateByteCompareJump(
            String sigName,
            boolean isSigned,
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr,
            TargetCpu targetCpu) {
        if (rightExpr == null) return null;
        FragmentGoal goal = new JumpGoalBuilder(targetCpu)
                .buildByteCompareJumpGoal(isSigned, new AsmFragmentSignatureExpr.Variable(leftName, null), cmpBranch, rightExpr);
        AsmFragmentTemplate solved = goal == null ? null : new FragmentSolveCoordinator(targetCpu).solveToTemplate(sigName, goal);
        if (solved != null) return solved;
        return generateByteCompareJumpDirect(sigName, isSigned, leftLoc, leftName, cmpBranch, rightExpr, targetCpu);
    }

    private static AsmFragmentTemplate generateByteCompareJumpDirect(
            String sigName,
            boolean isSigned,
            AsmFragmentGeneratorLocation leftLoc,
            String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr,
            TargetCpu targetCpu) {

        if (leftLoc == null) return null;
        AsmFragmentSemanticAccess rightAccess = resolveSemanticAccess(rightExpr);
        if (rightAccess == null) return null;

        String body = switch (leftLoc) {
            case REG_A -> generateByteCompareBodyFromA(isSigned, cmpBranch, rightAccess, targetCpu);
            case REG_X, REG_Y -> generateByteCompareBodyFromIndex(leftLoc, isSigned, cmpBranch, rightAccess, targetCpu);
            case MEMORY, ZEROPAGE -> generateByteCompareBodyFromMemory(leftName, isSigned, cmpBranch, rightAccess, targetCpu);
            default -> null;
        };
        return body == null ? null : AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static String generateByteCompareBodyFromA(
            boolean isSigned,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSemanticAccess rightAccess,
            TargetCpu targetCpu) {

        String rightOperand = rightAccess.formatAsmOperand();
        if (rightAccess.location == AsmFragmentGeneratorLocation.REG_X || rightAccess.location == AsmFragmentGeneratorLocation.REG_Y) {
            String store = rightAccess.location == AsmFragmentGeneratorLocation.REG_X ? "stx $ff" : "sty $ff";
            return store + "\ncmp $ff" + branchTail(cmpBranch, false);
        }
        if (isSigned) {
            if (isZeroOperand(rightAccess)) {
                return switch (cmpBranch) {
                    case EQ -> "cmp #0\nbeq {la1}";
                    case NEQ -> "cmp #0\nbne {la1}";
                    case LT -> "cmp #0\nbmi {la1}";
                    case GE -> "cmp #0\nbpl {la1}";
                    case GT -> "cmp #0\nbeq !+\nbpl {la1}\n!:";
                    case LE -> "cmp #1\nbmi {la1}";
                };
            }
            if (rightOperand != null && (rightAccess.location == AsmFragmentGeneratorLocation.CONSTANT
                    || rightAccess.location == AsmFragmentGeneratorLocation.MEMORY
                    || rightAccess.location == AsmFragmentGeneratorLocation.ZEROPAGE)) {
                return switch (cmpBranch) {
                    case EQ -> "cmp " + rightOperand + "\nbeq {la1}";
                    case NEQ -> "cmp " + rightOperand + "\nbne {la1}";
                    case LT -> "sec\nsbc " + rightOperand + "\nbvc !+\neor #$80\n!:\nbmi {la1}";
                    case GE -> "sec\nsbc " + rightOperand + "\nbvc !+\neor #$80\n!:\nbpl {la1}";
                    case GT -> "sec\nsbc " + rightOperand + "\nbeq !e+\nbvc !+\neor #$80\n!:\nbpl {la1}\n!e:";
                    case LE -> "sec\nsbc " + rightOperand + "\nbeq {la1}\nbvc !+\neor #$80\n!:\nbmi {la1}";
                };
            }
        }

        MicroOps cmpOps = AsmFragmentIndexedDerefOps.buildCmpAOpsWithByteOffset(rightAccess, 0);
        if (cmpOps == null) return null;
        String cmpBody = CpuTargetRegistry.of(targetCpu).lowerAll(cmpOps).toAsmBody();
        if (cmpBody == null) return null;
        return cmpBody + branchTail(cmpBranch, isSigned);
    }

    private static String generateByteCompareBodyFromIndex(
            AsmFragmentGeneratorLocation leftLoc,
            boolean isSigned,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSemanticAccess rightAccess,
            TargetCpu targetCpu) {

        String leftTransfer = leftLoc == AsmFragmentGeneratorLocation.REG_X ? "txa" : "tya";
        if (rightAccess.location == AsmFragmentGeneratorLocation.REG_X || rightAccess.location == AsmFragmentGeneratorLocation.REG_Y) {
            String store = rightAccess.location == AsmFragmentGeneratorLocation.REG_X ? "stx $ff" : "sty $ff";
            String cmp = leftLoc == AsmFragmentGeneratorLocation.REG_X ? "cpx $ff" : "cpy $ff";
            return store + "\n" + cmp + branchTail(cmpBranch, isSigned);
        }

        if (rightAccess.location == AsmFragmentGeneratorLocation.CONSTANT
                || rightAccess.location == AsmFragmentGeneratorLocation.MEMORY
                || rightAccess.location == AsmFragmentGeneratorLocation.ZEROPAGE
                || rightAccess.location == AsmFragmentGeneratorLocation.IDX_CONST_X
                || rightAccess.location == AsmFragmentGeneratorLocation.IDX_CONST_Y
                || rightAccess.location == AsmFragmentGeneratorLocation.IDX_ZP_X
                || rightAccess.location == AsmFragmentGeneratorLocation.IDX_ZP_Y
                || rightAccess.location == AsmFragmentGeneratorLocation.IDX_ZP_Z
                || rightAccess.location == AsmFragmentGeneratorLocation.DEREF_ZP
                || rightAccess.location == AsmFragmentGeneratorLocation.DEREF_MEM
                || rightAccess.location == AsmFragmentGeneratorLocation.DEREF_MEM_Y) {
            MicroOps cmpOps = AsmFragmentIndexedDerefOps.buildCmpAOpsWithByteOffset(rightAccess, 0);
            if (cmpOps == null) return null;
            String cmpBody = CpuTargetRegistry.of(targetCpu).lowerAll(cmpOps).toAsmBody();
            if (cmpBody == null) return null;
            return leftTransfer + "\n" + cmpBody + branchTail(cmpBranch, isSigned);
        }

        if (rightAccess.location == AsmFragmentGeneratorLocation.REG_A) {
            return (leftLoc == AsmFragmentGeneratorLocation.REG_X ? "sta $ff\ncpx $ff" : "sta $ff\ncpy $ff") + branchTail(cmpBranch, isSigned);
        }
        return null;
    }

    private static String generateByteCompareBodyFromMemory(
            String leftName,
            boolean isSigned,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSemanticAccess rightAccess,
            TargetCpu targetCpu) {

        String leftBinding = extractBinding(leftName);
        if (leftBinding == null) return null;
        String loadLeft = "lda {" + leftBinding + "}";

        if (isZeroOperand(rightAccess)) {
            return switch (cmpBranch) {
                case EQ -> loadLeft + "\nbeq {la1}";
                case NEQ -> loadLeft + "\nbne {la1}";
                case GT -> loadLeft + "\nbne {la1}";
                case LT -> loadLeft + "\nbmi {la1}";
                case GE -> loadLeft + "\nbpl {la1}";
                case LE -> loadLeft + "\nbeq {la1}";
            };
        }

        MicroOps cmpOps = AsmFragmentIndexedDerefOps.buildLoadToAOps(rightAccess);
        if (cmpOps == null) return null;
        String rightBody = CpuTargetRegistry.of(targetCpu).lowerAll(cmpOps).toAsmBody();
        if (rightBody == null) return null;
        if (cmpBranch != AsmFragmentGeneratorCompareBranch.EQ && cmpBranch != AsmFragmentGeneratorCompareBranch.NEQ) return null;
        return rightBody + "\ncmp {" + leftBinding + "}" + (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ ? "\nbeq {la1}" : "\nbne {la1}");
    }

    private static boolean isZeroOperand(AsmFragmentSemanticAccess access) {
        return access != null && access.isZeroImmediate();
    }

    private static String branchTail(AsmFragmentGeneratorCompareBranch cmpBranch, boolean signed) {
        return switch (cmpBranch) {
            case EQ -> "\nbeq {la1}";
            case NEQ -> "\nbne {la1}";
            case LT -> signed ? "\nbmi {la1}" : "\nbcc {la1}";
            case GE -> signed ? "\nbpl {la1}" : "\nbcs {la1}";
            case GT -> signed ? "\nbeq !+\nbpl {la1}\n!:" : "\nbeq !+\nbcs {la1}\n!:";
            case LE -> signed ? "\nbeq {la1}\nbmi {la1}" : "\nbcc {la1}\nbeq {la1}";
        };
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


    private static boolean isZeroExpr(AsmFragmentSignatureExpr expr) {
        return expr instanceof AsmFragmentSignatureExpr.Number number && "0".equals(number.getName());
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

