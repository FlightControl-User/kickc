package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.CpuClobber;
import java.util.EnumSet;

/**
 * Policy gate for the {@link FragmentAStarSolver}: rejects edges that violate constraints such as
 * clobbering a register that must be preserved.
 */
public final class FragmentGraphPolicy {

    /** Lexicographic objectives. Cycles are the CPU metadata estimates of the emitted instructions. */
    public enum Objective {
        SIZE, SPEED;

        public int compare(int bytes, double cycles, int otherBytes, double otherCycles) {
            int bySize = Integer.compare(bytes, otherBytes);
            int bySpeed = Double.compare(cycles, otherCycles);
            return this == SIZE ? (bySize != 0 ? bySize : bySpeed) : (bySpeed != 0 ? bySpeed : bySize);
        }
    }

    // A generation cache can outlive a solve. Keep the process default stable for its lifetime.
    private static final String CONFIGURED = System.getProperty("kickc.fragment.cost", "size").trim();
    private static final FragmentGraphPolicy SIZE = new FragmentGraphPolicy(CpuClobber.CLOBBER_NONE,
            EnumSet.noneOf(ResourceNode.class), Objective.SIZE);
    private static final FragmentGraphPolicy SPEED = SIZE.optimizing(Objective.SPEED);
    private final Objective objective;

    public Objective objective() {
        return objective;
    }

    /** Return an independent policy with the same register and flag constraints. */
    public FragmentGraphPolicy optimizing(Objective objective) {
        return new FragmentGraphPolicy(protectedEffects, protectedRegisters.clone(), objective);
    }

    private final EnumSet<ResourceNode> protectedRegisters;
    private final CpuClobber protectedEffects;

    public static FragmentGraphPolicy defaultPolicy() {
        if (CONFIGURED.isEmpty() || CONFIGURED.equalsIgnoreCase("size")) return SIZE;
        if (CONFIGURED.equalsIgnoreCase("speed")) return SPEED;
        throw new IllegalArgumentException("Expected kickc.fragment.cost=size or speed, got " + CONFIGURED);
    }

    /**
     * Creates a policy that marks specific registers as protected.
     * Any edge that clobbers a protected register will be rejected by {@link #allow}.
     */
    public static FragmentGraphPolicy withProtected(ResourceNode... regs) {
        FragmentGraphPolicy p = new FragmentGraphPolicy();
        for (ResourceNode r : regs) p.protectedRegisters.add(r);
        return p;
    }

    /** Protect individual flags and special registers using the CPU instruction masks. */
    public static FragmentGraphPolicy preserving(CpuClobber effects) {
        return new FragmentGraphPolicy(java.util.Objects.requireNonNull(effects));
    }

    private FragmentGraphPolicy() {
        this(CpuClobber.CLOBBER_NONE);
    }

    private FragmentGraphPolicy(CpuClobber protectedEffects) {
        this(protectedEffects, EnumSet.noneOf(ResourceNode.class), defaultPolicy().objective);
    }

    private FragmentGraphPolicy(CpuClobber effects, EnumSet<ResourceNode> registers, Objective objective) {
        this.protectedEffects = effects;
        this.protectedRegisters = registers;
        this.objective = java.util.Objects.requireNonNull(objective);
    }

    /** Returns {@code true} if the edge is allowed under this policy. */
    public boolean allow(FragmentEdge edge) {
        CpuClobber c = edge.clobber();
        if (protectedRegisters.contains(ResourceNode.A) && c.isRegisterA()) return false;
        if (protectedRegisters.contains(ResourceNode.X) && c.isRegisterX()) return false;
        if (protectedRegisters.contains(ResourceNode.Y) && c.isRegisterY()) return false;
        if (protectedRegisters.contains(ResourceNode.Z) && c.isRegisterZ()) return false;
        if (protectedRegisters.contains(ResourceNode.B) && c.isRegisterBP()) return false;
        return protectedEffects == CpuClobber.CLOBBER_NONE || !c.intersects(protectedEffects);
    }
}
