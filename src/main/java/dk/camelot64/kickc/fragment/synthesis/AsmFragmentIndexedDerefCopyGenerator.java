package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.MicroOp;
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
            ResolvedOperand dst,
            AsmFragmentSignatureExpr rValue,
            String sigName,
            TargetCpu targetCpu) {

        if (!(rValue instanceof AsmFragmentSignatureExpr.DerefIdx)
                && !(rValue instanceof AsmFragmentSignatureExpr.DerefSimple)) return null;

        ResolvedOperand src = resolveOperand(rValue);
        if (src == null) return null;
        if (!isCopySourceLocation(src.location)) return null;

        java.util.List<MicroOp> loadOps = AsmFragmentIndexedDerefOps.buildLoadToAOps(src.location, src.binding);
        if (loadOps == null) return null;
        java.util.List<MicroOp> storeOps = AsmFragmentIndexedDerefOps.buildStoreFromAOps(dst.location, dst.binding);
        if (storeOps == null) return null;

        java.util.List<MicroOp> out = new java.util.ArrayList<>();
        if (preambleTransfersAToY(dst.preamble)) {
            // Destination index is the incoming A register. Preserve it while
            // loading the source into A, then restore it to Y before storing.
            out.add(new MicroOp.RawAsm("sta $fd"));
            out.addAll(src.preamble);
            out.addAll(loadOps);
            out.add(new MicroOp.RawAsm("sta $fe"));
            out.add(new MicroOp.RawAsm("ldy $fd"));
            out.add(new MicroOp.RawAsm("lda $fe"));
            out.addAll(storeOps);
        } else {
            out.addAll(src.preamble);
            out.addAll(loadOps);
            out.addAll(dst.preamble);
            out.addAll(storeOps);
        }
        return AsmFragmentIndexedDerefOps.emitIndexedDeref(out, sigName, targetCpu);
    }

    private static boolean isCopySourceLocation(AsmFragmentGeneratorLocation location) {
        return AsmFragmentIndexedDerefOps.isIndexedDerefLocation(location)
                || location == AsmFragmentGeneratorLocation.MEMORY
                || location == AsmFragmentGeneratorLocation.ZEROPAGE;
    }

    private static boolean preambleTransfersAToY(java.util.List<MicroOp> preamble) {
        for (MicroOp op : preamble) {
            if (op instanceof MicroOp.Transfer transfer
                    && transfer.src() == RegisterId.A
                    && transfer.dst() == RegisterId.Y) return true;
        }
        return false;
    }
}

