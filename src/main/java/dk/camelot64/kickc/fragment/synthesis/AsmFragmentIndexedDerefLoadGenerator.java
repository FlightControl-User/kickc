package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.MicroOpSequence;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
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

        AsmFragmentSequencePlan nestedQLoad = AsmFragmentIndexedDerefOps.tryBuildNestedQByteLoadPlan(lValue, rValue);
        if (nestedQLoad != null) return nestedQLoad.toTemplate(sigName, targetCpu);

        String dstName = lValue.getName();
        if (!isByteVar(dstName)) return null;
        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        if (dstLoc == null) return null;

        var cpuTarget = dk.camelot64.kickc.fragment.microop.CpuTargetRegistry.of(targetCpu);
        String graphBody = generateByteAssignBodyViaGraph(dstLoc, extractBinding(dstName), rValue, targetCpu, cpuTarget);
        if (graphBody != null) return new AsmFragmentTemplate(sigName, graphBody, targetCpu);

        AsmFragmentSemanticAccess src = resolveSemanticAccess(rValue);
        if (src == null) return null;
        if (!AsmFragmentIndexedDerefOps.isIndexedDerefLocation(src.location)
                && !src.isMemoryLike()) return null;

        graphBody = generateByteAssignBodyViaGraph(dstLoc, extractBinding(dstName), src, targetCpu, cpuTarget);
        if (graphBody != null) return new AsmFragmentTemplate(sigName, graphBody, targetCpu);

        MicroOpSequence seq;
        if (AsmFragmentIndexedDerefOps.isIndexedDerefLocation(src.location) && !src.preamble.isEmpty()) {
            MicroOpSequence loadOps = AsmFragmentIndexedDerefOps.buildLoadToAOps(src);
            if (loadOps == null) return null;
            MicroOpSequence.Builder pb = MicroOpSequence.builder();
            pb.addAll(loadOps);
            if (dstLoc == AsmFragmentGeneratorLocation.REG_X) pb.add(new dk.camelot64.kickc.fragment.microop.MicroOp.Transfer(dk.camelot64.kickc.fragment.microop.RegisterId.A, dk.camelot64.kickc.fragment.microop.RegisterId.X));
            else if (dstLoc == AsmFragmentGeneratorLocation.REG_Y) pb.add(new dk.camelot64.kickc.fragment.microop.MicroOp.Transfer(dk.camelot64.kickc.fragment.microop.RegisterId.A, dk.camelot64.kickc.fragment.microop.RegisterId.Y));
            seq = pb.build();
        } else {
            seq = buildByteAssignSequence(dstLoc, extractBinding(dstName), src.location, src.binding);
            if (seq == null) return null;
        }

        return AsmFragmentSequencePlan.of(seq).toTemplate(sigName, targetCpu);
    }
}

