package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.CpuClobber;
import java.util.EnumSet;

/**
 * Policy gate for the {@link FragmentAStarSolver}: rejects edges that violate constraints such as
 * clobbering a register that must be preserved.
 */
public final class FragmentGraphPolicy {

    private static final FragmentGraphPolicy DEFAULT = new FragmentGraphPolicy();

    private final EnumSet<ResourceNode> protectedRegisters;

    public static FragmentGraphPolicy defaultPolicy() {
        return DEFAULT;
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

    private FragmentGraphPolicy() {
        this.protectedRegisters = EnumSet.noneOf(ResourceNode.class);
    }

    /** Returns {@code true} if the edge is allowed under this policy. */
    public boolean allow(FragmentEdge edge) {
        CpuClobber c = edge.clobber();
        if (protectedRegisters.contains(ResourceNode.A) && c.isRegisterA()) return false;
        if (protectedRegisters.contains(ResourceNode.X) && c.isRegisterX()) return false;
        if (protectedRegisters.contains(ResourceNode.Y) && c.isRegisterY()) return false;
        if (protectedRegisters.contains(ResourceNode.Z) && c.isRegisterZ()) return false;
        return true;
    }
}
