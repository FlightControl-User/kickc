package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.model.TargetCpu;

import static dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator.*;

/**
 * Generates byte copies between indirect/indexed locations.
 */
final class AsmFragmentIndexedDerefCopyGenerator {

    private AsmFragmentIndexedDerefCopyGenerator() {
    }

    static AsmFragmentTemplate generate(
            AsmFragmentSemanticAccess dst,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {

        if (!(rValue instanceof AsmFragmentSignatureExpr.DerefIdx)
                && !(rValue instanceof AsmFragmentSignatureExpr.DerefSimple)) return null;

        AsmFragmentSemanticAccess src = resolveSemanticAccess(rValue);
        if (src == null) return null;
        if (!isCopySourceLocation(src.location)) return null;

        MicroOps loadOps = AsmFragmentIndexedDerefOps.buildLoadToAOps(src.location, src.binding);
        if (loadOps == null) return null;
        MicroOps storeOps = AsmFragmentIndexedDerefOps.buildStoreFromAOps(dst.location, dst.binding);
        if (storeOps == null) return null;

        java.util.List<MicroOp> out = new java.util.ArrayList<>();
        if (preambleTransfersAToY(dst.preamble)) {
            // Destination index is the incoming A register. Preserve it while
            // loading the source into A, then restore it to Y before storing.
            out.add(new MicroOp.Store(RegisterId.A, new dk.camelot64.kickc.fragment.microop.Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
            out.addAll(src.preamble.getOps());
            out.addAll(loadOps.getOps());
            out.add(new MicroOp.Store(RegisterId.A, new dk.camelot64.kickc.fragment.microop.Addr.ZpScratch(LegacyScratchSlots.TMP_0)));
            out.add(new MicroOp.Load(RegisterId.Y, new dk.camelot64.kickc.fragment.microop.Addr.ZpScratch(LegacyScratchSlots.TMP_1)));
            out.add(new MicroOp.Load(RegisterId.A, new dk.camelot64.kickc.fragment.microop.Addr.ZpScratch(LegacyScratchSlots.TMP_0)));
            out.addAll(storeOps.getOps());
        } else {
            out.addAll(src.preamble.getOps());
            out.addAll(loadOps.getOps());
            if (AsmFragmentIndexedDerefOps.isMemPtrConstIdx(dst)
                    && src instanceof AsmFragmentDerefAccess srcDeref
                    && srcDeref.location == AsmFragmentGeneratorLocation.DEREF_MEM_Y
                    && java.util.Objects.equals(src.binding, dst.binding)) {
                String idxBinding = ((AsmFragmentDerefAccess) dst).indexBinding;
                out.add(new MicroOp.LoadImm(RegisterId.Y, "#{" + idxBinding + "}"));
                out.add(new MicroOp.Store(RegisterId.A, new dk.camelot64.kickc.fragment.microop.Addr.ZpScratchIndIdx(LegacyScratchSlots.PTR_0, RegisterId.Y)));
            } else if (AsmFragmentIndexedDerefOps.isMemPtrConstIdx(dst)) {
                MicroOps optimizedStore = AsmFragmentIndexedDerefOps.buildStoreFromAOps(dst);
                if (optimizedStore == null) return null;
                out.addAll(optimizedStore.getOps());
            } else {
                out.addAll(dst.preamble.getOps());
                out.addAll(storeOps.getOps());
            }
        }
        return AsmFragmentSequencePlan.of(MicroOps.builder().addAll(out).build()).toTemplate(sigName, targetCpu);
    }

    private static boolean isCopySourceLocation(AsmFragmentGeneratorLocation location) {
        return AsmFragmentIndexedDerefOps.isIndexedDerefLocation(location)
                || location == AsmFragmentGeneratorLocation.MEMORY
                || location == AsmFragmentGeneratorLocation.ZEROPAGE;
    }

    private static boolean preambleTransfersAToY(MicroOps preamble) {
        for (MicroOp op : preamble.getOps()) {
            if (op instanceof MicroOp.Transfer transfer
                    && transfer.src() == RegisterId.A
                    && transfer.dst() == RegisterId.Y) return true;
        }
        return false;
    }
}

