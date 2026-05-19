package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.CpuTargetRegistry;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.ScratchLayout;
import dk.camelot64.kickc.model.TargetCpu;

/**
 * Lowerable micro-op plan for a synthesized fragment.
 * <p>
 * This is the coordinator/generator boundary type: Ops builders return plans,
 * and non-Ops generators lower them to {@link AsmFragmentTemplate}.
 */
record AsmFragmentSequencePlan(MicroOps sequence, Integer scratchBaseAddr) {

    static AsmFragmentSequencePlan of(MicroOps sequence) {
        return new AsmFragmentSequencePlan(sequence, null);
    }

    static AsmFragmentSequencePlan withScratch(MicroOps sequence, int scratchBaseAddr) {
        return new AsmFragmentSequencePlan(sequence, scratchBaseAddr);
    }

    String lowerBody(TargetCpu targetCpu) {
        var cpuTarget = CpuTargetRegistry.of(targetCpu);
        int scratchTop = scratchBaseAddr == null
                ? AsmFragmentGraphDirectGoals.SOLVER_SCRATCH_TOP
                : scratchBaseAddr;
        ScratchLayout layout = ScratchLayout.fromSolution(sequence, scratchTop);
        return cpuTarget.lowerAll(sequence, layout).toAsmBody();
    }

    AsmFragmentTemplate toTemplate(String signature, TargetCpu targetCpu) {
        return new AsmFragmentTemplate(signature, lowerBody(targetCpu), targetCpu);
    }
}

