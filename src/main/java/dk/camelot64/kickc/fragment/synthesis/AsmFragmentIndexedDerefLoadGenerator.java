package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.CpuTargetRegistry;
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

        String dstName = lValue.getName();
        if (!isByteVar(dstName)) return null;
        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        if (dstLoc == null) return null;

        ResolvedOperand src = resolveOperand(rValue);
        if (src == null) return null;
        if (!AsmFragmentIndexedDerefOps.isIndexedDerefLocation(src.location)
                && src.location != AsmFragmentGeneratorLocation.MEMORY
                && src.location != AsmFragmentGeneratorLocation.ZEROPAGE) return null;

        MicroOpSequence seq = buildByteAssignSequence(dstLoc, extractBinding(dstName),
                src.location, src.binding);
        if (seq == null) return null;

        // Prepend preamble (e.g. TAY, LDY for indexed patterns).
        if (!src.preamble.isEmpty()) {
            MicroOpSequence.Builder pb = MicroOpSequence.builder();
            pb.addAll(src.preamble);
            pb.addAll(seq);
            seq = pb.build();
        }

        String body = CpuTargetRegistry.of(targetCpu).lowerAll(seq).toAsmBody();
        if (body == null) return null;
        return new AsmFragmentTemplate(sigName, body, targetCpu);
    }
}

