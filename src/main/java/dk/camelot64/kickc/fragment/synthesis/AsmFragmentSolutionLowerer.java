package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.CpuTarget;
import dk.camelot64.kickc.fragment.microop.CpuTargetRegistry;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.ScratchLayout;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentSolution;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.parser.KickCParser;

import java.util.Objects;

/**
 * Central lowering coordinator for fragment synthesis.
 * <p>
 * Stage 7 rule: this is the only class in the synthesis pipeline that is allowed to
 * construct {@link AsmFragmentTemplate} instances. Generators and helper classes may
 * produce {@link FragmentSolution}, {@link MicroOps}, or plain ASM bodies, but final
 * template construction must be centralized here.
 */
public final class AsmFragmentSolutionLowerer {

    /** Canonical top-of-ZP address used by solver-generated scratch layouts. */
    public static final int DEFAULT_SCRATCH_TOP = 0xff;

    private AsmFragmentSolutionLowerer() {
    }

    public static AsmFragmentTemplate lower(String signature, FragmentSolution solution, TargetCpu targetCpu) {
        return lower(signature, solution, targetCpu, DEFAULT_SCRATCH_TOP);
    }

    public static AsmFragmentTemplate lower(String signature, FragmentSolution solution, TargetCpu targetCpu, int scratchTop) {
        return template(signature, lowerBody(solution, targetCpu, scratchTop), targetCpu);
    }

    public static FragmentSolution solve(FragmentGoal goal) {
        Objects.requireNonNull(goal, "FragmentGoal required for edge search (no fallback)");
        return FragmentAStarSolver.solveGoal(goal);
    }

    public static AsmFragmentTemplate solveToTemplate(String signature, FragmentGoal goal, TargetCpu targetCpu) {
        Objects.requireNonNull(goal, "FragmentGoal required for edge search (no fallback)");
        return solveToTemplate(signature, goal, targetCpu, DEFAULT_SCRATCH_TOP);
    }

    public static AsmFragmentTemplate solveToTemplate(String signature, FragmentGoal goal, TargetCpu targetCpu, int scratchTop) {
        Objects.requireNonNull(goal, "FragmentGoal required for edge search (no fallback)");
        FragmentSolution solution = solve(goal);
        return solution == null ? null : lower(signature, solution, targetCpu, scratchTop);
    }

    /**
     * Compatibility shim for call sites still expecting direct goal-to-ASM lowering.
     */
    public static String solveToAsmBody(FragmentGoal goal, TargetCpu targetCpu) {
        Objects.requireNonNull(goal, "FragmentGoal required for edge search (no fallback)");
        return solveToAsmBody(goal, targetCpu, DEFAULT_SCRATCH_TOP);
    }

    /**
     * Compatibility shim for call sites still expecting direct goal-to-ASM lowering.
     */
    public static String solveToAsmBody(FragmentGoal goal, TargetCpu targetCpu, int scratchTop) {
        Objects.requireNonNull(goal, "FragmentGoal required for edge search (no fallback)");
        FragmentSolution solution = solve(goal);
        return solution == null ? null : lowerBody(solution, targetCpu, scratchTop);
    }

    /**
     * Compatibility shim for call sites still expecting direct goal-to-ASM lowering.
     */
    public static String solveToAsmBody(FragmentGoal goal, CpuTarget cpuTarget, int scratchTop) {
        Objects.requireNonNull(goal, "FragmentGoal required for edge search (no fallback)");
        FragmentSolution solution = solve(goal);
        return solution == null ? null : lowerBody(solution, cpuTarget, scratchTop);
    }


    public static AsmFragmentTemplate lower(String signature, MicroOps sequence, TargetCpu targetCpu) {
        return lower(signature, sequence, targetCpu, DEFAULT_SCRATCH_TOP);
    }

    public static AsmFragmentTemplate lower(String signature, MicroOps sequence, TargetCpu targetCpu, int scratchTop) {
        return template(signature, lowerBody(sequence, targetCpu, scratchTop), targetCpu);
    }

    public static AsmFragmentTemplate lower(String signature, String prefixBody, MicroOps sequence, TargetCpu targetCpu) {
        return lower(signature, prefixBody, sequence, targetCpu, DEFAULT_SCRATCH_TOP);
    }

    public static AsmFragmentTemplate lower(String signature, String prefixBody, MicroOps sequence, TargetCpu targetCpu, int scratchTop) {
        return template(signature, lowerBody(prefixBody, sequence, targetCpu, scratchTop), targetCpu);
    }

    public static AsmFragmentTemplate template(String signature, String body, TargetCpu targetCpu) {
        return new AsmFragmentTemplate(signature, body, targetCpu);
    }

    /**
     * Wraps a parsed inline-ASM body into a template. This is the single allowed
     * construction site for inline-ASM templates produced by code generation.
     */
    public static AsmFragmentTemplate inlineAsm(KickCParser.AsmLinesContext bodyLines, TargetCpu targetCpu) {
        return new AsmFragmentTemplate(bodyLines, targetCpu);
    }

    public static String lowerBody(FragmentSolution solution, TargetCpu targetCpu, int scratchTop) {
        return lowerBody(solution.sequence(), targetCpu, scratchTop);
    }

    public static String lowerBody(String prefixBody, MicroOps sequence, TargetCpu targetCpu, int scratchTop) {
        return joinBodies(prefixBody, lowerBody(sequence, targetCpu, scratchTop));
    }

    public static String lowerBody(MicroOps sequence, TargetCpu targetCpu, int scratchTop) {
        return lowerBody(sequence, CpuTargetRegistry.of(targetCpu), scratchTop);
    }

    public static String lowerBody(FragmentSolution solution, CpuTarget cpuTarget, int scratchTop) {
        return lowerBody(solution.sequence(), cpuTarget, scratchTop);
    }

    public static String lowerBody(String prefixBody, MicroOps sequence, CpuTarget cpuTarget, int scratchTop) {
        return joinBodies(prefixBody, lowerBody(sequence, cpuTarget, scratchTop));
    }

    public static String lowerBody(MicroOps sequence, CpuTarget cpuTarget, int scratchTop) {
        ScratchLayout layout = ScratchLayout.fromSolution(sequence, scratchTop);
        return cpuTarget.lowerAll(sequence, layout).toAsmBody();
    }

    private static String joinBodies(String prefixBody, String tailBody) {
        if (prefixBody == null || prefixBody.isEmpty()) return tailBody;
        if (tailBody == null || tailBody.isEmpty()) return prefixBody;
        return prefixBody + "\n" + tailBody;
    }
}


