package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.CpuTargetRegistry;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentEdge;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceSetFactory;
import dk.camelot64.kickc.fragment.synthesis.graph.ValueSlot;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.operators.OperatorBinary;
import dk.camelot64.kickc.model.operators.OperatorUnary;
import dk.camelot64.kickc.model.operators.Operators;

import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator.*;

/**
 * Generates assignments whose LHS is an indexed or indirect dereference.
 */
final class AsmFragmentIndexedDerefAssignmentGenerator {

    private AsmFragmentIndexedDerefAssignmentGenerator() {
    }

    static AsmFragmentTemplate generate(
            AsmFragmentSignatureExpr lValue, AsmFragmentSignatureExpr rValue,
            String sigName, TargetCpu targetCpu) {

        {
            AsmFragmentTemplate graphTemplate = tryGenerateNestedQByteStoreViaGraph(lValue, rValue, sigName, targetCpu);
            if (graphTemplate != null) return graphTemplate;
        }

        {
            MicroOps plan = AsmFragmentIndexedDerefOps.tryBuildNestedQByteStorePlan(lValue, rValue);
            if (plan != null) return AsmFragmentSolutionLowerer.lower(sigName, plan, targetCpu);
        }

        {
            MicroOps plan = AsmFragmentIndexedDerefOps.tryBuildMixedNestedQByteStorePlan(lValue, rValue);
            if (plan != null) return AsmFragmentSolutionLowerer.lower(sigName, plan, targetCpu);
        }

        {
            AsmFragmentTemplate graphTemplate = tryGenerateNestedQDerefIdxByteStoreViaGraph(lValue, rValue, sigName, targetCpu);
            if (graphTemplate != null) return graphTemplate;
        }

        {
            MicroOps plan = AsmFragmentIndexedDerefOps.tryBuildNestedQDerefIdxByteStorePlan(lValue, rValue);
            if (plan != null) return AsmFragmentSolutionLowerer.lower(sigName, plan, targetCpu);
        }

        {
            AsmFragmentTemplate graphTemplate = tryGenerateNestedQDerefIdxWideStoreViaGraph(lValue, rValue, sigName, targetCpu);
            if (graphTemplate != null) return graphTemplate;
        }

        {
            MicroOps plan = AsmFragmentIndexedDerefOps.tryBuildNestedQDerefIdxWideStorePlan(lValue, rValue);
            if (plan != null) return AsmFragmentSolutionLowerer.lower(sigName, plan, targetCpu);
        }

        {
            MicroOps plan = AsmFragmentIndexedDerefOps.tryBuildNestedQDerefIdxByteRmwPlan(lValue, rValue);
            if (plan != null) return AsmFragmentSolutionLowerer.lower(sigName, plan, targetCpu);
        }

        {
            MicroOps plan = AsmFragmentIndexedDerefOps.tryBuildNestedIndexedPointerByteStorePlan(lValue, rValue);
            if (plan != null) return AsmFragmentSolutionLowerer.lower(sigName, plan, targetCpu);
        }

        {
            MicroOps plan = AsmFragmentIndexedDerefOps.tryBuildNestedIndexedPointerWideStorePlan(lValue, rValue);
            if (plan != null) return AsmFragmentSolutionLowerer.lower(sigName, plan, targetCpu);
        }

        {
            AsmFragmentTemplate graphTemplate = tryGenerateAtomicIndexedByteStoreViaGraph(lValue, rValue, sigName, targetCpu);
            if (graphTemplate != null) return graphTemplate;
        }

        // Item 1: cross-pointer mem-mem (DEREF_MEM_Y = DEREF_MEM_Y [op c]).
        // Slot policy is per-shape; assign-cross uses dst->$fc/src->$fe;
        // ALU-RMW uses dst->$fe/src->$fc.
        {
            AsmFragmentTemplate graphTemplate = tryGenerateCrossMemMemYViaGraph(lValue, rValue, sigName, targetCpu);
            if (graphTemplate != null) return graphTemplate;
        }

        {
            MicroOps plan = AsmFragmentIndexedDerefOps.tryBuildCrossMemMemYPlan(lValue, rValue);
            if (plan != null) return AsmFragmentSolutionLowerer.lower(sigName, plan, targetCpu);
        }

        // -------- Special: pbuc1_derefidx_(pbuz1_derefidx_vbuc2) = rhs ----
        // Destination outer index is itself a computed dereference.
        // resolveOperand cannot model DerefIdx-inside-DerefIdx for the index,
        // so we handle it here directly.
        if (lValue instanceof AsmFragmentSignatureExpr.DerefIdx) {
            AsmFragmentSignatureExpr.DerefIdx outerDi = (AsmFragmentSignatureExpr.DerefIdx) lValue;
            if (outerDi.getIndex() instanceof AsmFragmentSignatureExpr.DerefIdx) {
                AsmFragmentTemplate graphComputedIdxStore = tryGenerateComputedIdxStoreViaGraph(outerDi, rValue, sigName, targetCpu);
                if (graphComputedIdxStore != null) return graphComputedIdxStore;
                MicroOps plan = AsmFragmentIndexedDerefOps.tryBuildComputedIdxStorePlan(outerDi, rValue);
                if (plan != null) return AsmFragmentSolutionLowerer.lower(sigName, plan, targetCpu);
            }
        }

        AsmFragmentSemanticAccess dst = resolveSemanticAccess(lValue);
        if (dst == null || !AsmFragmentIndexedDerefOps.isIndexedDerefLocation(dst.location) || dst.binding == null) return null;

        // -------- Assign-store: RHS is a simple variable -------------------
        if (rValue instanceof AsmFragmentSignatureExpr.Variable) {
            String rhsName = ((AsmFragmentSignatureExpr.Variable) rValue).getName();
            AsmFragmentGeneratorLocation rLoc = AsmFragmentGeneratorLocation.fromSignatureVar(rhsName);
            if (rLoc == null || !isByteVar(rhsName)) return null;
            var cpuTarget = CpuTargetRegistry.of(targetCpu);
            boolean prepareMemPtrBeforeLoad = dst.location == AsmFragmentGeneratorLocation.DEREF_MEM_Y
                    && dst.preamble.isEmpty()
                    && rLoc != AsmFragmentGeneratorLocation.REG_A;
            String loadBody = "";
            if (rLoc != AsmFragmentGeneratorLocation.REG_A) {
                loadBody = generateByteAssignBodyViaGraph(
                        AsmFragmentGeneratorLocation.REG_A,
                        null,
                        rValue,
                        targetCpu,
                        cpuTarget);
                if (loadBody == null) {
                    String rBinding = extractBinding(rhsName);
                    var loadOps = AsmFragmentIndexedDerefOps.buildLoadToAOps(rLoc, rBinding);
                    if (loadOps == null) return null;
                    loadBody = cpuTarget.lowerAll(loadOps).toAsmBody();
                }
            }
            String preambleBody = "";
            String storeBody;
            if (prepareMemPtrBeforeLoad) {
                AsmFragmentIndexedDerefOps.AddrPrep storePrep = AsmFragmentIndexedDerefOps
                        .buildIndexedDerefPreambleAndAddr(dst.location, dst.binding);
                if (storePrep == null) return null;
                preambleBody = cpuTarget.lowerAll(storePrep.preamble()).toAsmBody();
                storeBody = cpuTarget.lowerAll(
                        dk.camelot64.kickc.fragment.microop.MicroOps.of(
                                new MicroOp.Store(RegisterId.A, storePrep.addr())))
                        .toAsmBody();
            } else {
                var storeOps = AsmFragmentIndexedDerefOps.isMemPtrConstIdx(dst)
                        ? AsmFragmentIndexedDerefOps.buildStoreFromAOps(dst)
                        : AsmFragmentIndexedDerefOps.buildStoreFromAOps(dst.location, dst.binding);
                if (storeOps == null) return null;
                if (!AsmFragmentIndexedDerefOps.isMemPtrConstIdx(dst) && !dst.preamble.isEmpty()) {
                    preambleBody = cpuTarget.lowerAll(dst.preamble).toAsmBody();
                }
                storeBody = cpuTarget.lowerAll(storeOps).toAsmBody();
            }
            StringBuilder body = new StringBuilder();
            if (preambleBody != null && !preambleBody.isEmpty()) {
                body.append(preambleBody);
            }
            if (loadBody != null && !loadBody.isEmpty()) {
                if (body.length() > 0) body.append("\n");
                body.append(loadBody);
            }
            if (storeBody != null && !storeBody.isEmpty()) {
                if (body.length() > 0) body.append("\n");
                body.append(storeBody);
            }
            return body.isEmpty() ? null : AsmFragmentSolutionLowerer.template(sigName, body.toString(), targetCpu);
        }

        // -------- Assign-cross-simple: RHS is another indexed/indirect dereference expression ---
        if (rValue instanceof AsmFragmentSignatureExpr.DerefIdx
                || rValue instanceof AsmFragmentSignatureExpr.DerefSimple) {
            return AsmFragmentIndexedDerefCopyGenerator.generate(dst, rValue, sigName, targetCpu);
        }

        // -------- In-place inc/dec --------
        if (rValue instanceof AsmFragmentSignatureExpr.Unary) {
            AsmFragmentSignatureExpr.Unary un = (AsmFragmentSignatureExpr.Unary) rValue;
            boolean isInc = un.getOperator() == Operators.INCREMENT;
            boolean isDec = un.getOperator() == Operators.DECREMENT;
            if ((isInc || isDec) && exprsEqual(un.getOperand(), lValue)) {
                return AsmFragmentSolutionLowerer.lower(sigName, AsmFragmentIndexedDerefOps.buildIndexedDerefInPlaceIncDecPlan(dst, isInc), targetCpu);
            }
            MicroOps plan = AsmFragmentIndexedDerefOps.buildIndexedDerefUnaryPlan(dst, un);
            if (plan != null) return AsmFragmentSolutionLowerer.lower(sigName, plan, targetCpu);
        }

        // -------- RMW: indexed/deref target = same indexed/deref location op RHS -----
        if (rValue instanceof AsmFragmentSignatureExpr.Binary) {
            AsmFragmentSignatureExpr.Binary bin = (AsmFragmentSignatureExpr.Binary) rValue;
            OperatorBinary op = bin.getOperator();
            AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(op);
            if (aluOp != null && exprsEqual(bin.getLeft(), lValue)) {
                // indexed/deref target = same indexed/deref location _plus_1 / _minus_1 -> in-place inc/dec
                if (bin.getRight() instanceof AsmFragmentSignatureExpr.Number) {
                    String n = ((AsmFragmentSignatureExpr.Number) bin.getRight()).getName();
                    if ("1".equals(n) && (aluOp == AsmFragmentGeneratorAluOp.PLUS
                            || aluOp == AsmFragmentGeneratorAluOp.MINUS)) {
                        return AsmFragmentSolutionLowerer.lower(
                                sigName,
                                AsmFragmentIndexedDerefOps.buildIndexedDerefInPlaceIncDecPlan(dst, aluOp == AsmFragmentGeneratorAluOp.PLUS),
                                targetCpu);
                    }
                }
                // General RMW
                return AsmFragmentSolutionLowerer.lower(sigName, AsmFragmentIndexedDerefOps.buildIndexedDerefRmwPlan(dst, aluOp, bin.getRight()), targetCpu);
            } else if (aluOp != null) {
                // Non-RMW: indexed/deref dst = left OP right (dst differs from left operand)
                // e.g. pbuc1_derefidx_vbuz1 = pbuz2_derefidx_vbuz1 band pbuz3_derefidx_vbuc2
                MicroOps plan = AsmFragmentIndexedDerefOps.buildIndexedDerefBinaryNonRmwPlan(
                        dst, aluOp, bin.getLeft(), bin.getRight());
                if (plan != null) return AsmFragmentSolutionLowerer.lower(sigName, plan, targetCpu);
            }
        }

        return null;
    }

    private static AsmFragmentTemplate tryGenerateComputedIdxStoreViaGraph(
            AsmFragmentSignatureExpr.DerefIdx outerDi,
            AsmFragmentSignatureExpr rhsExpr,
            String sigName,
            TargetCpu targetCpu) {
        if (!(outerDi.getPointer() instanceof AsmFragmentSignatureExpr.Variable outerPtrVar)) return null;
        String outerPtrName = outerPtrVar.getName();
        if (AsmFragmentGeneratorLocation.fromSignatureVar(outerPtrName) != AsmFragmentGeneratorLocation.CONSTANT) return null;

        String outerPtrBinding = extractBinding(outerPtrName);
        if (outerPtrBinding == null) return null;

        ZpYIndexedLoad dstIdxLoadY = matchZpYIndexedLoad(outerDi.getIndex());
        if (dstIdxLoadY != null && isRegisterA(rhsExpr)) {
            FragmentGoal prepGoal = FragmentGoal.byteAssignValuePair(
                    ResourceNode.A,
                    null,
                    new ValueSlot.Binding("aval"),
                    ResourceNode.Y,
                    null,
                    new ValueSlot.Binding("yval"),
                    ResourceSetFactory.from(targetCpu.getCpu65xx()),
                    targetCpu.getCpu65xx());
            String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, CpuTargetRegistry.of(targetCpu));
            if (prepBody != null) {
                MicroOp[] tailOps = new MicroOp[] {
                        new MicroOp.Push(RegisterId.A),
                        new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(dstIdxLoadY.pointerBinding)),
                        new MicroOp.Transfer(RegisterId.A, RegisterId.Y),
                        new MicroOp.Pull(RegisterId.A),
                        new MicroOp.Store(RegisterId.A, new Addr.AbsIdxY(outerPtrBinding))
                };
                recordChosenTailEdge(targetCpu, tailOps);
                String tailBody = CpuTargetRegistry.of(targetCpu)
                        .lowerAll(MicroOps.of(targetCpu.getCpu65xx(), tailOps))
                        .toAsmBody();
                String body = prepBody.isEmpty() ? tailBody : prepBody + "\n" + tailBody;
                return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
            }
        }

        ZpConstIndexedLoad dstIdxLoad = matchZpConstIndexedLoad(outerDi.getIndex());
        ZpConstIndexedLoad srcLoad = matchZpConstIndexedLoad(rhsExpr);
        if (dstIdxLoad != null && srcLoad != null) {
            FragmentGoal prepGoal = FragmentGoal.byteAssignValue(
                    ResourceNode.Y,
                    null,
                    new ValueSlot.Binding("yval"),
                    ResourceSetFactory.from(targetCpu.getCpu65xx()),
                    targetCpu.getCpu65xx());
            String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, CpuTargetRegistry.of(targetCpu));
            if (prepBody != null) {
                String tailBody = "ldy #{" + srcLoad.indexBinding + "}\n"
                        + "lda ({" + srcLoad.pointerBinding + "}),y\n"
                        + "tax\n"
                        + "ldy #{" + dstIdxLoad.indexBinding + "}\n"
                        + "lda ({" + dstIdxLoad.pointerBinding + "}),y\n"
                        + "tay\n"
                        + "txa\n"
                        + "sta {" + outerPtrBinding + "},y";
                String body = prepBody.isEmpty() ? tailBody : prepBody + "\n" + tailBody;
                return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
            }
        }

        // Strategy 1: compute X ← rhs, Y ← index, then emit "txa; sta {ptr},y".
        // Requires that neither the index expression nor the rhs uses Y (Y is reserved for
        // the computed index result), and that the index does not already use X.
        if (!usesRegister(outerDi.getIndex(), AsmFragmentGeneratorLocation.REG_X)
                && !usesRegister(outerDi.getIndex(), AsmFragmentGeneratorLocation.REG_Y)
                && !usesRegister(rhsExpr, AsmFragmentGeneratorLocation.REG_Y)) {
            FragmentGoal prepGoal = FragmentGoal.byteAssignExprPair(
                    ResourceNode.X,
                    null,
                    rhsExpr,
                    ResourceNode.Y,
                    null,
                    outerDi.getIndex(),
                    ResourceSetFactory.from(targetCpu.getCpu65xx()),
                    targetCpu.getCpu65xx());
            String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, CpuTargetRegistry.of(targetCpu));
            if (prepBody != null) {
                recordChosenTailEdge(targetCpu,
                        new MicroOp.Transfer(RegisterId.X, RegisterId.A),
                        new MicroOp.Store(RegisterId.A, new Addr.AbsIdxY(outerPtrBinding)));
                String body = prepBody.isEmpty()
                        ? "txa\nsta {" + outerPtrBinding + "},y"
                        : prepBody + "\ntxa\nsta {" + outerPtrBinding + "},y";
                return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
            }
        }

        // Strategy 2 (composite): compute A ← rhs, X ← index, then emit "sta {ptr},x".
        // Used when the index expression itself uses Y (e.g. pbuc2_derefidx_vbuyy) making
        // Strategy 1 unavailable.  Requires that neither expression uses X (X holds the index).
        if (!usesRegister(outerDi.getIndex(), AsmFragmentGeneratorLocation.REG_X)
                && !usesRegister(rhsExpr, AsmFragmentGeneratorLocation.REG_X)) {
            FragmentGoal prepGoal = FragmentGoal.byteAssignExprPair(
                    ResourceNode.A,
                    null,
                    rhsExpr,
                    ResourceNode.X,
                    null,
                    outerDi.getIndex(),
                    ResourceSetFactory.from(targetCpu.getCpu65xx()),
                    targetCpu.getCpu65xx());
            String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, CpuTargetRegistry.of(targetCpu));
            if (prepBody != null) {
                recordChosenTailEdge(targetCpu,
                        new MicroOp.Store(RegisterId.A, new Addr.AbsIdxX(outerPtrBinding)));
                String body = prepBody.isEmpty()
                        ? "sta {" + outerPtrBinding + "},x"
                        : prepBody + "\nsta {" + outerPtrBinding + "},x";
                return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
            }
        }

        return null;
    }

    private static AsmFragmentTemplate tryGenerateNestedQDerefIdxByteStoreViaGraph(
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        if (!(lValue instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx)) return null;
        if (!(derefIdx.getPointer() instanceof AsmFragmentSignatureExpr.DerefSimple ptrDeref)) return null;
        if (!(ptrDeref.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        if (!(derefIdx.getIndex() instanceof AsmFragmentSignatureExpr.Variable idxVar)) return null;

        String ptrName = ptrVar.getName();
        String idxName = idxVar.getName();
        AsmFragmentGeneratorLocation ptrLoc = AsmFragmentGeneratorLocation.fromSignatureVar(ptrName);
        AsmFragmentGeneratorLocation idxLoc = AsmFragmentGeneratorLocation.fromSignatureVar(idxName);
        if (!ptrName.startsWith("qb")) return null;
        if (ptrLoc != AsmFragmentGeneratorLocation.CONSTANT && ptrLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        if (idxLoc != AsmFragmentGeneratorLocation.REG_Y) return null;

        String ptrBinding = extractBinding(ptrName);
        if (ptrBinding == null) return null;

        ValueSlot base = new ValueSlot.Binding(ptrBinding);
        ValueSlot ptrWord = new ValueSlot.WordValue(
                new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0)),
                new ValueSlot.IndexedLoad(base, new ValueSlot.Const(1)));

        FragmentGoal goal = FragmentGoal.byteStoreIndirectIndexedViaScratch(
                LegacyScratchSlots.PTR_0,
                ptrWord,
                new ValueSlot.Binding("yval"),
                RegisterId.Y,
                rValue,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String body = AsmFragmentGraphDirectGoals.solveGoalToAsm(goal, CpuTargetRegistry.of(targetCpu));
        return body == null ? null : AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateNestedQDerefIdxWideStoreViaGraph(
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        if (!(lValue instanceof AsmFragmentSignatureExpr.DerefIdx dstDerefIdx)) return null;
        if (!(dstDerefIdx.getPointer() instanceof AsmFragmentSignatureExpr.Variable dstPtrVar)) return null;
        if (!(dstDerefIdx.getIndex() instanceof AsmFragmentSignatureExpr.Variable dstIdxVar)) return null;
        if (!(rValue instanceof AsmFragmentSignatureExpr.DerefIdx srcDerefIdx)) return null;
        if (!(srcDerefIdx.getPointer() instanceof AsmFragmentSignatureExpr.DerefSimple srcPtrDeref)) return null;
        if (!(srcPtrDeref.getPointer() instanceof AsmFragmentSignatureExpr.Variable srcPtrVar)) return null;
        if (!(srcDerefIdx.getIndex() instanceof AsmFragmentSignatureExpr.Variable srcIdxVar)) return null;

        String dstPtrName = dstPtrVar.getName();
        String dstIdxName = dstIdxVar.getName();
        String srcPtrName = srcPtrVar.getName();
        String srcIdxName = srcIdxVar.getName();

        if (AsmFragmentGeneratorLocation.fromSignatureVar(dstPtrName) != AsmFragmentGeneratorLocation.CONSTANT) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(dstIdxName) != AsmFragmentGeneratorLocation.REG_Y) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(srcIdxName) != AsmFragmentGeneratorLocation.REG_Y) return null;
        if (!dstPtrName.startsWith("pw")) return null;
        if (!srcPtrName.startsWith("qw")) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(srcPtrName) != AsmFragmentGeneratorLocation.CONSTANT) return null;

        String dstBinding = extractBinding(dstPtrName);
        String srcBinding = extractBinding(srcPtrName);
        if (dstBinding == null || srcBinding == null) return null;

        FragmentGoal prepGoal = FragmentGoal.byteAssignValue(
                ResourceNode.Y,
                null,
                new ValueSlot.Binding("yval"),
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, CpuTargetRegistry.of(targetCpu));
        if (prepBody == null) return null;

        MicroOps tailOps = MicroOps.builder()
                .add(new MicroOp.BuildZpPtrFromMem(srcBinding, RegisterId.A, LegacyScratchSlots.PTR_0))
                .add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)))
                .add(new MicroOp.Store(RegisterId.A, new Addr.AbsIdxY(dstBinding)))
                .add(new MicroOp.IncReg(RegisterId.Y))
                .add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)))
                .add(new MicroOp.Store(RegisterId.A, new Addr.AbsIdxY(dstBinding)))
                .build();
        recordChosenTailEdge(targetCpu, tailOps.getOps().toArray(new MicroOp[0]));
        String tailBody = CpuTargetRegistry.of(targetCpu)
                .lowerAll(tailOps, dk.camelot64.kickc.fragment.microop.ScratchLayout.fromSolution(
                        tailOps, AsmFragmentGraphDirectGoals.SOLVER_SCRATCH_TOP))
                .toAsmBody();
        String body = prepBody.isEmpty() ? tailBody : prepBody + "\n" + tailBody;
        return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateCrossMemMemYViaGraph(
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        String dstBinding = AsmFragmentIndexedDerefOps.matchMemDerefIdxY(lValue);
        if (dstBinding == null) return null;

        ValueSlot dstPointer = memPointerWordValue(dstBinding);
        ValueSlot yIndex = new ValueSlot.Binding("yval");
        ValueSlot storedValue;
        ScratchSlot storeScratchSlot;

        if (rValue instanceof AsmFragmentSignatureExpr.DerefIdx) {
            String srcBinding = AsmFragmentIndexedDerefOps.matchMemDerefIdxY(rValue);
            if (srcBinding == null || srcBinding.equals(dstBinding)) return null;
            storedValue = new ValueSlot.IndexedLoad(memPointerWordValue(srcBinding), yIndex);
            storeScratchSlot = LegacyScratchSlots.PTR_1;
        } else if (rValue instanceof AsmFragmentSignatureExpr.Binary bin) {
            AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(bin.getOperator());
            if (aluOp == null) return null;
            String srcBinding = AsmFragmentIndexedDerefOps.matchMemDerefIdxY(bin.getLeft());
            if (srcBinding == null || srcBinding.equals(dstBinding)) return null;
            if (!(bin.getRight() instanceof AsmFragmentSignatureExpr.Variable rhsVar)) return null;
            String rhsName = rhsVar.getName();
            if (AsmFragmentGeneratorLocation.fromSignatureVar(rhsName) != AsmFragmentGeneratorLocation.CONSTANT) return null;
            String cBinding = extractBinding(rhsName);
            if (cBinding == null) return null;
            dk.camelot64.kickc.fragment.synthesis.graph.AluOp graphAluOp = AsmFragmentGraphDirectGoals.toGraphAluOp(aluOp);
            if (graphAluOp == null) return null;
            storedValue = new ValueSlot.Result(
                    graphAluOp,
                    new ValueSlot.IndexedLoad(memPointerWordValue(srcBinding), yIndex),
                    new ValueSlot.Binding(cBinding));
            storeScratchSlot = LegacyScratchSlots.PTR_0;
        } else {
            return null;
        }

        FragmentGoal goal = FragmentGoal.byteStoreIndirectIndexedViaScratch(
                storeScratchSlot,
                dstPointer,
                yIndex,
                RegisterId.Y,
                storedValue,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String body = AsmFragmentGraphDirectGoals.solveGoalToAsm(goal, CpuTargetRegistry.of(targetCpu));
        return body == null ? null : AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateNestedQByteStoreViaGraph(
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        if (!(lValue instanceof AsmFragmentSignatureExpr.DerefSimple outer)) return null;
        if (!(outer.getPointer() instanceof AsmFragmentSignatureExpr.DerefSimple inner)) return null;
        if (!(inner.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        String ptrName = ptrVar.getName();
        if (!ptrName.startsWith("q")) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrName) != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        String ptrBinding = extractBinding(ptrName);
        if (ptrBinding == null) return null;

        ValueSlot base = new ValueSlot.Binding(ptrBinding);
        ValueSlot ptrWord = new ValueSlot.WordValue(
                new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0)),
                new ValueSlot.IndexedLoad(base, new ValueSlot.Const(1)));
        FragmentGoal goal = FragmentGoal.byteStoreIndirectIndexedViaScratch(
                LegacyScratchSlots.PTR_0,
                ptrWord,
                new ValueSlot.Const(0),
                RegisterId.Y,
                rValue,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String body = AsmFragmentGraphDirectGoals.solveGoalToAsm(goal, CpuTargetRegistry.of(targetCpu));
        if (isRegisterA(rValue)) return null;
        return body == null ? null : AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateAtomicIndexedByteStoreViaGraph(
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        if (!(lValue instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx)) return null;
        if (!(derefIdx.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        if (!(derefIdx.getIndex() instanceof AsmFragmentSignatureExpr.Variable idxVar)) return null;

        String ptrName = ptrVar.getName();
        String idxName = idxVar.getName();
        String ptrBinding = extractBinding(ptrName);
        if (ptrBinding == null) return null;

        AsmFragmentGeneratorLocation ptrLoc = AsmFragmentGeneratorLocation.fromSignatureVar(ptrName);
        AsmFragmentGeneratorLocation idxLoc = AsmFragmentGeneratorLocation.fromSignatureVar(idxName);
        if (ptrLoc == null || idxLoc == null) return null;

        return switch (ptrLoc) {
            case CONSTANT -> tryGenerateConstIndexedByteStoreViaGraph(ptrBinding, idxLoc, derefIdx.getIndex(), lValue, rValue, sigName, targetCpu);
            case ZEROPAGE -> idxLoc == AsmFragmentGeneratorLocation.REG_Y
                    ? tryGenerateDirectIndexedStoreTailViaGraph(
                    ResourceNode.Y,
                    FragmentGoal.valueSlotFromExpr(derefIdx.getIndex()),
                    sigName,
                    targetCpu,
                    rValue,
                    new MicroOp.Store(RegisterId.A, new Addr.ZpIndY(ptrBinding)))
                    : null;
            case MEMORY -> (idxLoc == AsmFragmentGeneratorLocation.REG_Y || idxLoc == AsmFragmentGeneratorLocation.CONSTANT)
                    ? tryGenerateCanonicalMemIndexedByteStoreViaGraph(ptrBinding, idxLoc, lValue, derefIdx.getIndex(), rValue, sigName, targetCpu)
                    : null;
            default -> null;
        };
    }

    private static AsmFragmentTemplate tryGenerateConstIndexedByteStoreViaGraph(
            String ptrBinding,
            AsmFragmentGeneratorLocation idxLoc,
            AsmFragmentSignatureExpr indexExpr,
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        if (idxLoc == AsmFragmentGeneratorLocation.REG_X && rValue instanceof AsmFragmentSignatureExpr.Unary unary) {
            boolean isInc = unary.getOperator() == Operators.INCREMENT;
            boolean isDec = unary.getOperator() == Operators.DECREMENT;
            if ((isInc || isDec) && exprsEqual(unary.getOperand(), lValue)) {
                return tryGenerateSingleRegisterTailViaGraph(
                        ResourceNode.X,
                        valueSlotForByteStoreExpr(indexExpr),
                        sigName,
                        targetCpu,
                        new MicroOp[]{isInc
                                ? new MicroOp.Inc(new Addr.AbsIdxX(ptrBinding))
                                : new MicroOp.Dec(new Addr.AbsIdxX(ptrBinding))});
            }
        }

        return switch (idxLoc) {
            case REG_X -> tryGenerateDirectIndexedStoreTailViaGraph(
                    ResourceNode.X,
                    valueSlotForByteStoreExpr(indexExpr),
                    sigName,
                    targetCpu,
                    rValue,
                    new MicroOp.Store(RegisterId.A, new Addr.AbsIdxX(ptrBinding)));
            case REG_Y -> tryGenerateDirectIndexedStoreTailViaGraph(
                    ResourceNode.Y,
                    valueSlotForByteStoreExpr(indexExpr),
                    sigName,
                    targetCpu,
                    rValue,
                    new MicroOp.Store(RegisterId.A, new Addr.AbsIdxY(ptrBinding)));
            case REG_A -> tryGenerateATailViaGraph(
                    valueSlotForByteStoreExpr(rValue),
                    sigName,
                    targetCpu,
                    new MicroOp.Transfer(RegisterId.A, RegisterId.X),
                    new MicroOp.Store(RegisterId.A, new Addr.AbsIdxX(ptrBinding)));
            default -> null;
        };
    }

    private static AsmFragmentTemplate tryGenerateCanonicalMemIndexedByteStoreViaGraph(
            String ptrBinding,
            AsmFragmentGeneratorLocation idxLoc,
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr indexExpr,
            AsmFragmentSignatureExpr valueExpr,
            String sigName,
            TargetCpu targetCpu) {
        if (idxLoc == AsmFragmentGeneratorLocation.REG_Y && isSimpleATargetStoreExpr(valueExpr)) {
            if (isRegisterA(valueExpr)) {
            return tryGenerateARawTailViaGraph(
                    valueSlotForByteStoreExpr(valueExpr),
                    sigName,
                    targetCpu,
                    "sty $fd\nldy {" + ptrBinding + "}\nsty $fe\nldy {" + ptrBinding + "}+1\nsty $ff\nldy $fd\nsta ($fe),y");
            }
            String loadBody = simpleLoadExprToAAsm(valueExpr, targetCpu);
            if (loadBody != null) {
                return tryGenerateSingleRegisterRawTailViaGraph(
                        ResourceNode.Y,
                        new ValueSlot.Binding("yval"),
                        sigName,
                        targetCpu,
                        "lda {" + ptrBinding + "}\nsta $fe\nlda {" + ptrBinding + "}+1\nsta $ff\n" + loadBody + "\nsta ($fe),y");
            }
        }
        if (idxLoc == AsmFragmentGeneratorLocation.CONSTANT && isSimpleATargetStoreExpr(valueExpr)) {
            ValueSlot indexValue = valueSlotForByteStoreExpr(indexExpr);
            if (!(indexValue instanceof ValueSlot.Binding idxBinding)) return null;
            return tryGenerateARawTailViaGraph(
                    valueSlotForByteStoreExpr(valueExpr),
                    sigName,
                    targetCpu,
                    "ldy {" + ptrBinding + "}\nsty $fe\nldy {" + ptrBinding + "}+1\nsty $ff\nldy #{" + idxBinding.name() + "}\nsta ($fe),y");
        }
        if (idxLoc == AsmFragmentGeneratorLocation.CONSTANT && AsmFragmentIndexedDerefOps.matchMemDerefIdxY(valueExpr) != null) {
            ValueSlot indexValue = valueSlotForByteStoreExpr(indexExpr);
            if (!(indexValue instanceof ValueSlot.Binding idxBinding)) return null;
            String srcBinding = AsmFragmentIndexedDerefOps.matchMemDerefIdxY(valueExpr);
            if (!ptrBinding.equals(srcBinding)) return tryGenerateScratchIndirectIndexedStoreViaGraph(ptrBinding, indexExpr, sigName, targetCpu, valueExpr);
            return tryGenerateSingleRegisterRawTailViaGraph(
                    ResourceNode.Y,
                    new ValueSlot.Binding("yval"),
                    sigName,
                    targetCpu,
                    "lda {" + ptrBinding + "}\nsta $fe\nlda {" + ptrBinding + "}+1\nsta $ff\nlda ($fe),y\nldy #{" + idxBinding.name() + "}\nsta ($fe),y");
        }
        if (idxLoc == AsmFragmentGeneratorLocation.REG_Y) {
            String rmwAsm = canonicalMemYRmwAsm(ptrBinding, lValue, valueExpr);
            if (rmwAsm != null) {
                return tryGenerateSingleRegisterRawTailViaGraph(
                        ResourceNode.Y,
                        new ValueSlot.Binding("yval"),
                        sigName,
                        targetCpu,
                        rmwAsm);
            }
            return null;
        }
        return tryGenerateScratchIndirectIndexedStoreViaGraph(ptrBinding, indexExpr, sigName, targetCpu, valueExpr);
    }

    private static AsmFragmentTemplate tryGenerateScratchIndirectIndexedStoreViaGraph(
            String ptrBinding,
            AsmFragmentSignatureExpr indexExpr,
            String sigName,
            TargetCpu targetCpu,
            AsmFragmentSignatureExpr valueExpr) {
        ValueSlot storedValue = valueSlotForByteStoreExpr(valueExpr);
        if (storedValue == null) return null;

        ValueSlot pointerValue = memPointerWordValue(ptrBinding);
        ValueSlot indexValue = valueSlotForByteStoreExpr(indexExpr);
        if (indexValue == null) return null;

        FragmentGoal goal = FragmentGoal.byteStoreIndirectIndexedViaScratch(
                LegacyScratchSlots.PTR_0,
                pointerValue,
                indexValue,
                RegisterId.Y,
                storedValue,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String body = AsmFragmentGraphDirectGoals.solveGoalToAsm(goal, CpuTargetRegistry.of(targetCpu));
        return body == null ? null : AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateDirectIndexedStoreTailViaGraph(
            ResourceNode indexNode,
            ValueSlot indexValue,
            String sigName,
            TargetCpu targetCpu,
            AsmFragmentSignatureExpr valueExpr,
            MicroOp... tailOps) {
        ValueSlot storedValue = valueSlotForByteStoreExpr(valueExpr);
        if (storedValue == null || indexValue == null) return null;
        return tryGeneratePreparedStoreTailViaGraph(storedValue, indexNode, indexValue, sigName, targetCpu, tailOps);
    }

    private static AsmFragmentTemplate tryGenerateATailViaGraph(
            ValueSlot storedValue,
            String sigName,
            TargetCpu targetCpu,
            MicroOp... tailOps) {
        if (storedValue == null) return null;
        FragmentGoal prepGoal = FragmentGoal.byteAssignValue(
                ResourceNode.A,
                null,
                storedValue,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, CpuTargetRegistry.of(targetCpu));
        if (prepBody == null) return null;
        recordChosenTailEdge(targetCpu, tailOps);
        String tailBody = CpuTargetRegistry.of(targetCpu)
                .lowerAll(MicroOps.of(targetCpu.getCpu65xx(), tailOps))
                .toAsmBody();
        String body = prepBody.isEmpty() ? tailBody : prepBody + "\n" + tailBody;
        return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateARawTailViaGraph(
            ValueSlot storedValue,
            String sigName,
            TargetCpu targetCpu,
            String tailAsm) {
        if (storedValue == null) return null;
        FragmentGoal prepGoal = FragmentGoal.byteAssignValue(
                ResourceNode.A,
                null,
                storedValue,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, CpuTargetRegistry.of(targetCpu));
        if (prepBody == null) return null;
        String body = prepBody.isEmpty() ? tailAsm : prepBody + "\n" + tailAsm;
        return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateSingleRegisterTailViaGraph(
            ResourceNode goalNode,
            ValueSlot goalValue,
            String sigName,
            TargetCpu targetCpu,
            MicroOp... tailOps) {
        if (goalValue == null) return null;
        FragmentGoal prepGoal = FragmentGoal.byteAssignValue(
                goalNode,
                null,
                goalValue,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, CpuTargetRegistry.of(targetCpu));
        if (prepBody == null) return null;
        recordChosenTailEdge(targetCpu, tailOps);
        String tailBody = CpuTargetRegistry.of(targetCpu)
                .lowerAll(MicroOps.of(targetCpu.getCpu65xx(), tailOps))
                .toAsmBody();
        String body = prepBody.isEmpty() ? tailBody : prepBody + "\n" + tailBody;
        return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateSingleRegisterRawTailViaGraph(
            ResourceNode goalNode,
            ValueSlot goalValue,
            String sigName,
            TargetCpu targetCpu,
            String tailAsm) {
        if (goalValue == null) return null;
        FragmentGoal prepGoal = FragmentGoal.byteAssignValue(
                goalNode,
                null,
                goalValue,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, CpuTargetRegistry.of(targetCpu));
        if (prepBody == null) return null;
        String body = prepBody.isEmpty() ? tailAsm : prepBody + "\n" + tailAsm;
        return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static AsmFragmentTemplate tryGeneratePreparedStoreTailViaGraph(
            ValueSlot storedValue,
            ResourceNode indexNode,
            ValueSlot indexValue,
            String sigName,
            TargetCpu targetCpu,
            MicroOp... tailOps) {
        FragmentGoal prepGoal = FragmentGoal.byteAssignValuePair(
                ResourceNode.A,
                null,
                storedValue,
                indexNode,
                null,
                indexValue,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, CpuTargetRegistry.of(targetCpu));
        if (prepBody == null) return null;

        recordChosenTailEdge(targetCpu, tailOps);
        String tailBody = CpuTargetRegistry.of(targetCpu)
                .lowerAll(MicroOps.of(targetCpu.getCpu65xx(), tailOps))
                .toAsmBody();
        String body = prepBody.isEmpty() ? tailBody : prepBody + "\n" + tailBody;
        return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static boolean isSimpleATargetStoreExpr(AsmFragmentSignatureExpr expr) {
        if (expr instanceof AsmFragmentSignatureExpr.Variable var) {
            AsmFragmentGeneratorLocation loc = AsmFragmentGeneratorLocation.fromSignatureVar(var.getName());
            return loc == AsmFragmentGeneratorLocation.REG_A
                    || loc == AsmFragmentGeneratorLocation.CONSTANT
                    || loc == AsmFragmentGeneratorLocation.MEMORY
                    || loc == AsmFragmentGeneratorLocation.ZEROPAGE;
        }
        if (expr instanceof AsmFragmentSignatureExpr.Unary unary) {
            return unary.getOperator() == Operators.CAST_BYTE
                    || unary.getOperator() == Operators.CAST_SBYTE
                    || unary.getOperator() == Operators.BYTE0
                    || unary.getOperator() == Operators.POS;
        }
        return false;
    }

    private static String simpleLoadExprToAAsm(AsmFragmentSignatureExpr expr, TargetCpu targetCpu) {
        AsmFragmentSemanticAccess access = resolveSemanticAccess(expr);
        if (access == null) return null;
        if (access.location != AsmFragmentGeneratorLocation.CONSTANT
                && access.location != AsmFragmentGeneratorLocation.MEMORY
                && access.location != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        MicroOps ops = AsmFragmentIndexedDerefOps.buildLoadToAOps(access);
        if (ops == null) return null;
        return CpuTargetRegistry.of(targetCpu).lowerAll(ops).toAsmBody();
    }

    private static String canonicalMemYRmwAsm(
            String ptrBinding,
            AsmFragmentSignatureExpr lValue,
            AsmFragmentSignatureExpr valueExpr) {
        if (valueExpr instanceof AsmFragmentSignatureExpr.Unary unary
                && exprsEqual(unary.getOperand(), lValue)
                && unary.getOperator() == Operators.DECREMENT) {
            return "lda {" + ptrBinding + "}\nsta $fe\nlda {" + ptrBinding + "}+1\nsta $ff\nlda ($fe),y\nsec\nsbc #1\nsta ($fe),y";
        }
        if (valueExpr instanceof AsmFragmentSignatureExpr.Unary unary
                && exprsEqual(unary.getOperand(), lValue)
                && unary.getOperator() == Operators.INCREMENT) {
            return "lda {" + ptrBinding + "}\nsta $fe\nlda {" + ptrBinding + "}+1\nsta $ff\nlda ($fe),y\nclc\nadc #1\nsta ($fe),y";
        }
        if (valueExpr instanceof AsmFragmentSignatureExpr.Binary bin
                && exprsEqual(bin.getLeft(), lValue)
                && bin.getRight() instanceof AsmFragmentSignatureExpr.Number number
                && "1".equals(number.getName())) {
            AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(bin.getOperator());
            if (aluOp == AsmFragmentGeneratorAluOp.PLUS) {
                return "lda {" + ptrBinding + "}\nsta $fe\nlda {" + ptrBinding + "}+1\nsta $ff\nlda ($fe),y\nclc\nadc #1\nsta ($fe),y";
            }
            if (aluOp == AsmFragmentGeneratorAluOp.MINUS) {
                return "lda {" + ptrBinding + "}\nsta $fe\nlda {" + ptrBinding + "}+1\nsta $ff\nlda ($fe),y\nsec\nsbc #1\nsta ($fe),y";
            }
        }
        return null;
    }

    private static ValueSlot valueSlotForByteStoreExpr(AsmFragmentSignatureExpr expr) {
        if (expr instanceof AsmFragmentSignatureExpr.Unary unary) {
            OperatorUnary operator = unary.getOperator();
            ValueSlot operand = valueSlotForByteStoreExpr(unary.getOperand());
            if (operand == null) return null;
            if (operator == Operators.POS || operator == Operators.BYTE0) return operand;
            if (operator == Operators.CAST_BYTE || operator == Operators.CAST_SBYTE) return new ValueSlot.ByteOf(operand, 0);
            if (operator == Operators.BYTE1) return new ValueSlot.ByteOf(operand, 1);
            if (operator == Operators.BYTE2) return new ValueSlot.ByteOf(operand, 2);
            if (operator == Operators.BYTE3) return new ValueSlot.ByteOf(operand, 3);
            if (operator == Operators.INCREMENT) return new ValueSlot.Result(
                    dk.camelot64.kickc.fragment.synthesis.graph.AluOp.PLUS,
                    operand,
                    new ValueSlot.Const(1));
            if (operator == Operators.DECREMENT) return new ValueSlot.Result(
                    dk.camelot64.kickc.fragment.synthesis.graph.AluOp.MINUS,
                    operand,
                    new ValueSlot.Const(1));
            if (operator == Operators.BOOL_NOT) return new ValueSlot.Result(
                    dk.camelot64.kickc.fragment.synthesis.graph.AluOp.XOR,
                    operand,
                    new ValueSlot.Const(0xff));
            if (operator == Operators.NEG) return new ValueSlot.Result(
                    dk.camelot64.kickc.fragment.synthesis.graph.AluOp.MINUS,
                    new ValueSlot.Const(0),
                    operand);
        }
        ValueSlot slot = FragmentGoal.valueSlotFromExpr(expr);
        return slot instanceof ValueSlot.Unknown ? null : slot;
    }

    private static ValueSlot memPointerWordValue(String binding) {
        ValueSlot base = new ValueSlot.Binding(binding);
        return new ValueSlot.WordValue(
                new ValueSlot.ByteOf(base, 0),
                new ValueSlot.ByteOf(base, 1));
    }

    private static boolean isRegisterA(AsmFragmentSignatureExpr expr) {
        return expr instanceof AsmFragmentSignatureExpr.Variable var
                && AsmFragmentGeneratorLocation.fromSignatureVar(var.getName()) == AsmFragmentGeneratorLocation.REG_A;
    }

    private static boolean usesRegister(AsmFragmentSignatureExpr expr, AsmFragmentGeneratorLocation registerLoc) {
        if (expr == null || registerLoc == null) return false;
        if (expr instanceof AsmFragmentSignatureExpr.Variable var) {
            return AsmFragmentGeneratorLocation.fromSignatureVar(var.getName()) == registerLoc;
        }
        if (expr instanceof AsmFragmentSignatureExpr.DerefSimple derefSimple) {
            return usesRegister(derefSimple.getPointer(), registerLoc);
        }
        if (expr instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx) {
            return usesRegister(derefIdx.getPointer(), registerLoc)
                    || usesRegister(derefIdx.getIndex(), registerLoc);
        }
        if (expr instanceof AsmFragmentSignatureExpr.Unary unary) {
            return usesRegister(unary.getOperand(), registerLoc);
        }
        if (expr instanceof AsmFragmentSignatureExpr.Binary binary) {
            return usesRegister(binary.getLeft(), registerLoc)
                    || usesRegister(binary.getRight(), registerLoc);
        }
        return false;
    }

    private record ZpConstIndexedLoad(String pointerBinding, String indexBinding) {
    }

    private record ZpYIndexedLoad(String pointerBinding) {
    }

    private static ZpConstIndexedLoad matchZpConstIndexedLoad(AsmFragmentSignatureExpr expr) {
        if (!(expr instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx)) return null;
        if (!(derefIdx.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        if (!(derefIdx.getIndex() instanceof AsmFragmentSignatureExpr.Variable idxVar)) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrVar.getName()) != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(idxVar.getName()) != AsmFragmentGeneratorLocation.CONSTANT) return null;
        String ptrBinding = extractBinding(ptrVar.getName());
        String idxBinding = extractBinding(idxVar.getName());
        if (ptrBinding == null || idxBinding == null) return null;
        return new ZpConstIndexedLoad(ptrBinding, idxBinding);
    }

    private static ZpYIndexedLoad matchZpYIndexedLoad(AsmFragmentSignatureExpr expr) {
        if (!(expr instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx)) return null;
        if (!(derefIdx.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        if (!(derefIdx.getIndex() instanceof AsmFragmentSignatureExpr.Variable idxVar)) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrVar.getName()) != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(idxVar.getName()) != AsmFragmentGeneratorLocation.REG_Y) return null;
        String ptrBinding = extractBinding(ptrVar.getName());
        if (ptrBinding == null) return null;
        return new ZpYIndexedLoad(ptrBinding);
    }

    private static void recordChosenTailEdge(TargetCpu targetCpu, MicroOp... ops) {
        for (MicroOp op : ops) {
            if (op.info(targetCpu.getCpu65xx()) == null) return;
        }
        MicroOps microOps = MicroOps.of(targetCpu.getCpu65xx(), ops);
        FragmentAStarSolver.recordChosenDiagnosticEdge(new FragmentEdge(
                state -> true,
                state -> state,
                microOps));
    }
}
