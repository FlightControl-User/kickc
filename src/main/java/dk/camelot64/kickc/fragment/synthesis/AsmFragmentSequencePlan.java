package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.CpuTargetRegistry;
import dk.camelot64.kickc.fragment.microop.MicroOpSequence;
import dk.camelot64.kickc.fragment.microop.ScratchLayout;
import dk.camelot64.kickc.model.TargetCpu;

/**
 * Lowerable micro-op plan for a synthesized fragment.
 * <p>
 * This is the coordinator/generator boundary type: Ops builders return plans,
 * and non-Ops generators lower them to {@link AsmFragmentTemplate}.
 */
record AsmFragmentSequencePlan(MicroOpSequence sequence, Integer scratchBaseAddr) {

    static AsmFragmentSequencePlan of(MicroOpSequence sequence) {
        return new AsmFragmentSequencePlan(sequence, null);
    }

    static AsmFragmentSequencePlan withScratch(MicroOpSequence sequence, int scratchBaseAddr) {
        return new AsmFragmentSequencePlan(sequence, scratchBaseAddr);
    }

    String lowerBody(TargetCpu targetCpu) {
        var cpuTarget = CpuTargetRegistry.of(targetCpu);
        if (scratchBaseAddr == null) {
            return cpuTarget.lowerAll(sequence).toAsmBody();
        }
        ScratchLayout layout = ScratchLayout.fromSequence(sequence, scratchBaseAddr);
        return cpuTarget.lowerAll(sequence, layout).toAsmBody();
    }

    AsmFragmentTemplate toTemplate(String signature, TargetCpu targetCpu) {
        return new AsmFragmentTemplate(signature, lowerBody(targetCpu), targetCpu);
    }
}

