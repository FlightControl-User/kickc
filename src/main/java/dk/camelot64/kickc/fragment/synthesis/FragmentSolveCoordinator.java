package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.CpuTarget;
import dk.camelot64.kickc.fragment.microop.CpuTargetRegistry;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentSolution;
import dk.camelot64.kickc.model.TargetCpu;

/**
 * Instance-based coordinator for solving fragment goals through A* and lowering the solved path.
 * <p>
 * This is the intended replacement direction for static graph-direct helper bags.
 */
final class FragmentSolveCoordinator {

    private final TargetCpu targetCpu;
    private final CpuTarget cpuTarget;
    private final int scratchTop;

    FragmentSolveCoordinator(TargetCpu targetCpu) {
        this(targetCpu, AsmFragmentGraphDirectGoals.SOLVER_SCRATCH_TOP);
    }

    FragmentSolveCoordinator(TargetCpu targetCpu, int scratchTop) {
        this.targetCpu = targetCpu;
        this.cpuTarget = CpuTargetRegistry.of(targetCpu);
        this.scratchTop = scratchTop;
    }

    FragmentSolution solve(FragmentGoal goal) {
        return FragmentAStarSolver.solveGoal(goal);
    }

    AsmFragmentTemplate solveToTemplate(String signature, FragmentGoal goal) {
        FragmentSolution solution = solve(goal);
        return solution == null ? null : AsmFragmentSolutionLowerer.lower(signature, solution, targetCpu, scratchTop);
    }

    String solveToAsmBody(FragmentGoal goal) {
        FragmentSolution solution = solve(goal);
        return solution == null ? null : AsmFragmentSolutionLowerer.lowerBody(solution, cpuTarget, scratchTop);
    }
}

