package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.CpuTargetRegistry;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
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
        AsmFragmentTemplate nestedQDerefIdxLoadGraph = tryGenerateNestedQDerefIdxByteLoadViaGraph(lValue, rValue, sigName, targetCpu);
        if (nestedQDerefIdxLoadGraph != null) return nestedQDerefIdxLoadGraph;

        AsmFragmentTemplate nestedQIndexedPtrLoadGraph = tryGenerateNestedQIndexedPointerByteLoadViaGraph(lValue, rValue, sigName, targetCpu);
        if (nestedQIndexedPtrLoadGraph != null) return nestedQIndexedPtrLoadGraph;

        AsmFragmentTemplate nestedLoadGraph = tryGenerateNestedPointerByteLoadViaGraph(lValue, rValue, sigName, targetCpu);
        if (nestedLoadGraph != null) return nestedLoadGraph;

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
        return graphBody == null ? null : AsmFragmentSolutionLowerer.template(sigName, graphBody, targetCpu);
    }

    private static AsmFragmentTemplate tryGenerateNestedPointerByteLoadViaGraph(
            AsmFragmentSignatureExpr.Variable lValue,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {
        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(lValue.getName());
        if (dstLoc == null || !isByteVar(lValue.getName())) return null;
        AsmFragmentSignatureExpr pointerExpr;
        ValueSlot indexValue;
        if (rValue instanceof AsmFragmentSignatureExpr.DerefSimple derefSimple) {
            pointerExpr = derefSimple.getPointer();
            indexValue = new ValueSlot.Const(0);
        } else if (rValue instanceof AsmFragmentSignatureExpr.DerefIdx derefIdx) {
            pointerExpr = derefIdx.getPointer();
            indexValue = AsmFragmentIndexedGoalExprs.byteValueSlot(derefIdx.getIndex());
        } else {
            return null;
        }
        if (pointerExpr instanceof AsmFragmentSignatureExpr.Variable) return null;
        ValueSlot pointerValue = AsmFragmentIndexedGoalExprs.pointerWordValue(pointerExpr);
        if (pointerValue == null || indexValue == null) return null;
        ValueSlot goalValue = new ValueSlot.IndexedLoad(pointerValue, indexValue);
        ResourceNode targetNode = switch (dstLoc) {
            case REG_A -> ResourceNode.A;
            case REG_X -> ResourceNode.X;
            case REG_Y -> ResourceNode.Y;
            case MEMORY, ZEROPAGE -> ResourceNode.M;
            default -> null;
        };
        if (targetNode == null) return null;
        FragmentGoal goal = FragmentGoal.byteAssignValue(
                targetNode,
                (dstLoc == AsmFragmentGeneratorLocation.MEMORY || dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE)
                        ? extractBinding(lValue.getName())
                        : null,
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

        ValueSlot ptrWord = qPointerWord(ptrBinding);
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
        ValueSlot goalValue = new ValueSlot.IndexedLoad(ptrWord, outerIdxValue);
        FragmentGoal goal = FragmentGoal.byteAssignValue(
                ResourceNode.A,
                null,
                goalValue,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        String body = AsmFragmentGraphDirectGoals.solveGoalToAsm(goal, CpuTargetRegistry.of(targetCpu));
        return body == null ? null : AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
    }

    private static ValueSlot qPointerWord(String binding) {
        ValueSlot base = new ValueSlot.Binding(binding);
        return new ValueSlot.WordValue(
                new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0)),
                new ValueSlot.IndexedLoad(base, new ValueSlot.Const(1)));
    }
}

