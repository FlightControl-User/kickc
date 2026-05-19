package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.CpuTargetRegistry;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchLayout;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentEdge;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceSetFactory;
import dk.camelot64.kickc.fragment.synthesis.graph.ValueSlot;
import dk.camelot64.kickc.model.TargetCpu;

import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator.*;

/**
 * Generates simple-variable assignments whose RHS is an indexed or indirect dereference.
 */
final class AsmFragmentIndexedDerefLoadGenerator {

    private AsmFragmentIndexedDerefLoadGenerator() {
    }

    static AsmFragmentTemplate generate(
            AsmFragmentSignatureExpr.Variable lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {

        AsmFragmentTemplate nestedQLoadGraph = tryGenerateNestedQByteLoadViaGraph(lValue, rValue, sigName, targetCpu);
        if (nestedQLoadGraph != null) return nestedQLoadGraph;

        AsmFragmentTemplate nestedQDerefIdxLoadGraph = tryGenerateNestedQDerefIdxByteLoadViaGraph(lValue, rValue, sigName, targetCpu);
        if (nestedQDerefIdxLoadGraph != null) return nestedQDerefIdxLoadGraph;

        AsmFragmentTemplate nestedQIndexedPtrLoadGraph = tryGenerateNestedQIndexedPointerByteLoadViaGraph(lValue, rValue, sigName, targetCpu);
        if (nestedQIndexedPtrLoadGraph != null) return nestedQIndexedPtrLoadGraph;

        MicroOps nestedQLoad = AsmFragmentIndexedDerefOps.tryBuildNestedQByteLoadPlan(lValue, rValue);
        if (nestedQLoad != null) return AsmFragmentSolutionLowerer.lower(sigName, nestedQLoad, targetCpu);

        String dstName = lValue.getName();
        if (!isByteVar(dstName)) return null;
        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        if (dstLoc == null) return null;

        var cpuTarget = dk.camelot64.kickc.fragment.microop.CpuTargetRegistry.of(targetCpu);
        String graphBody = generateByteAssignBodyViaGraph(dstLoc, extractBinding(dstName), rValue, targetCpu, cpuTarget);
        if (graphBody != null) return AsmFragmentSolutionLowerer.template(sigName, graphBody, targetCpu);

        AsmFragmentSemanticAccess src = resolveSemanticAccess(rValue);
        if (src == null) return null;
        if (!AsmFragmentIndexedDerefOps.isIndexedDerefLocation(src.location)
                && !src.isMemoryLike()) return null;

        graphBody = generateByteAssignBodyViaGraph(dstLoc, extractBinding(dstName), src, targetCpu, cpuTarget);
        if (graphBody != null) return AsmFragmentSolutionLowerer.template(sigName, graphBody, targetCpu);

        MicroOps seq;
        if (AsmFragmentIndexedDerefOps.isIndexedDerefLocation(src.location) && !src.preamble.isEmpty()) {
            MicroOps loadOps = AsmFragmentIndexedDerefOps.buildLoadToAOps(src);
            if (loadOps == null) return null;
            MicroOps.Builder pb = MicroOps.builder();
            pb.addAll(loadOps);
            if (dstLoc == AsmFragmentGeneratorLocation.REG_X) pb.add(new dk.camelot64.kickc.fragment.microop.MicroOp.Transfer(dk.camelot64.kickc.fragment.microop.RegisterId.A, dk.camelot64.kickc.fragment.microop.RegisterId.X));
            else if (dstLoc == AsmFragmentGeneratorLocation.REG_Y) pb.add(new dk.camelot64.kickc.fragment.microop.MicroOp.Transfer(dk.camelot64.kickc.fragment.microop.RegisterId.A, dk.camelot64.kickc.fragment.microop.RegisterId.Y));
            seq = pb.build();
        } else {
            seq = buildByteAssignSequence(dstLoc, extractBinding(dstName), src.location, src.binding);
            if (seq == null) return null;
        }

        return AsmFragmentSolutionLowerer.lower(sigName, seq, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateNestedQByteLoadViaGraph(
            AsmFragmentSignatureExpr.Variable lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        if (AsmFragmentGeneratorLocation.fromSignatureVar(lValue.getName()) != AsmFragmentGeneratorLocation.REG_A) return null;
        if (!(rValue instanceof AsmFragmentSignatureExpr.DerefSimple outer)) return null;
        if (!(outer.getPointer() instanceof AsmFragmentSignatureExpr.DerefSimple inner)) return null;
        if (!(inner.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        String ptrName = ptrVar.getName();
        if (!ptrName.startsWith("q")) return null;
        AsmFragmentGeneratorLocation ptrLoc = AsmFragmentGeneratorLocation.fromSignatureVar(ptrName);
        if (ptrLoc != AsmFragmentGeneratorLocation.ZEROPAGE && ptrLoc != AsmFragmentGeneratorLocation.CONSTANT) return null;
        String ptrBinding = extractBinding(ptrName);
        if (ptrBinding == null) return null;

        ValueSlot base = new ValueSlot.Binding(ptrBinding);
        ValueSlot ptrWord = new ValueSlot.WordValue(
                new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0)),
                new ValueSlot.IndexedLoad(base, new ValueSlot.Const(1)));
        ValueSlot goalValue = new ValueSlot.IndexedLoad(ptrWord, new ValueSlot.Const(0));
        FragmentGoal goal = FragmentGoal.byteAssignValue(
                ResourceNode.A,
                null,
                goalValue,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String body = AsmFragmentGraphDirectGoals.solveGoalToAsm(goal, CpuTargetRegistry.of(targetCpu));
        return body == null ? null : AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateNestedQDerefIdxByteLoadViaGraph(
            AsmFragmentSignatureExpr.Variable lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        if (AsmFragmentGeneratorLocation.fromSignatureVar(lValue.getName()) != AsmFragmentGeneratorLocation.REG_A) return null;
        if (!(rValue instanceof AsmFragmentSignatureExpr.DerefIdx outer)) return null;
        if (!(outer.getPointer() instanceof AsmFragmentSignatureExpr.DerefSimple inner)) return null;
        if (!(inner.getPointer() instanceof AsmFragmentSignatureExpr.Variable ptrVar)) return null;
        if (!(outer.getIndex() instanceof AsmFragmentSignatureExpr.Variable idxVar)) return null;
        String ptrName = ptrVar.getName();
        String idxName = idxVar.getName();
        if (!ptrName.startsWith("qb")) return null;
        AsmFragmentGeneratorLocation ptrLoc = AsmFragmentGeneratorLocation.fromSignatureVar(ptrName);
        AsmFragmentGeneratorLocation idxLoc = AsmFragmentGeneratorLocation.fromSignatureVar(idxName);
        if (ptrLoc != AsmFragmentGeneratorLocation.CONSTANT && ptrLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        if (idxLoc != AsmFragmentGeneratorLocation.REG_Y) return null;
        String ptrBinding = extractBinding(ptrName);
        if (ptrBinding == null) return null;

        ValueSlot base = new ValueSlot.Binding(ptrBinding);
        ValueSlot ptrWord = new ValueSlot.WordValue(
                new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0)),
                new ValueSlot.IndexedLoad(base, new ValueSlot.Const(1)));
        ValueSlot goalValue = new ValueSlot.IndexedLoad(ptrWord, new ValueSlot.Binding("yval"));
        FragmentGoal goal = FragmentGoal.byteAssignValue(
                ResourceNode.A,
                null,
                goalValue,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String body = AsmFragmentGraphDirectGoals.solveGoalToAsm(goal, CpuTargetRegistry.of(targetCpu));
        return body == null ? null : AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateNestedQIndexedPointerByteLoadViaGraph(
            AsmFragmentSignatureExpr.Variable lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        if (AsmFragmentGeneratorLocation.fromSignatureVar(lValue.getName()) != AsmFragmentGeneratorLocation.REG_A) return null;
        if (!(rValue instanceof AsmFragmentSignatureExpr.DerefIdx outer)) return null;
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

        String prepBody;
        if (outerIdxLoc == AsmFragmentGeneratorLocation.REG_X) {
            FragmentGoal prepGoal = FragmentGoal.byteAssignValuePair(
                    ResourceNode.X,
                    null,
                    new ValueSlot.Binding("xval"),
                    ResourceNode.Y,
                    null,
                    new ValueSlot.Binding("yval"),
                    ResourceSetFactory.from(targetCpu.getCpu65xx()),
                    targetCpu.getCpu65xx());
            prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, CpuTargetRegistry.of(targetCpu));
        } else {
            FragmentGoal prepGoal = FragmentGoal.byteAssignValue(
                    ResourceNode.Y,
                    null,
                    new ValueSlot.Binding("yval"),
                    ResourceSetFactory.from(targetCpu.getCpu65xx()),
                    targetCpu.getCpu65xx());
            prepBody = AsmFragmentGraphDirectGoals.solveGoalToAsm(prepGoal, CpuTargetRegistry.of(targetCpu));
        }
        if (prepBody == null || !prepBody.isEmpty()) return null;

        MicroOps.Builder tail = MicroOps.builder(targetCpu.getCpu65xx());
        if (outerIdxLoc == AsmFragmentGeneratorLocation.REG_X) {
            tail.add(new MicroOp.Store(RegisterId.X, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
        }
        tail.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(ptrBinding)))
                .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.PTR_0)))
                .add(new MicroOp.IncReg(RegisterId.Y))
                .add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(ptrBinding)))
                .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchOff(LegacyScratchSlots.PTR_0, 1)));
        if (outerIdxLoc == AsmFragmentGeneratorLocation.REG_X) {
            tail.add(new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
        } else {
            tail.add(new MicroOp.Load(RegisterId.Y, new Addr.Abs(outerIdxBinding)));
        }
        tail.add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)));
        MicroOps tailOps = tail.build();
        recordChosenTailEdge(targetCpu, tailOps.getOps().toArray(new MicroOp[0]));
        String tailBody = CpuTargetRegistry.of(targetCpu)
                .lowerAll(tailOps, ScratchLayout.fromSolution(tailOps, AsmFragmentGraphDirectGoals.SOLVER_SCRATCH_TOP))
                .toAsmBody();
        return AsmFragmentSolutionLowerer.template(sigName, tailBody, targetCpu);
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

