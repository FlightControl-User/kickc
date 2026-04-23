package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.CpuClobber;
import java.util.EnumSet;

/**
 * Policy gate for graph edges.
 */
public final class ByteAssignGraphPolicy {

    private static final ByteAssignGraphPolicy DEFAULT = new ByteAssignGraphPolicy();

    private final EnumSet<ResourceNode> protectedRegisters;

    public static ByteAssignGraphPolicy defaultPolicy() {
        return DEFAULT;
    }

    /**
     * Create a policy that protects specific registers from being clobbered.
     * Edges that clobber a protected register will be rejected by allow().
     */
    public static ByteAssignGraphPolicy withProtected(ResourceNode... protectedRegs) {
        ByteAssignGraphPolicy p = new ByteAssignGraphPolicy();
        for (ResourceNode reg : protectedRegs) {
            p.protectedRegisters.add(reg);
        }
        return p;
    }

    private ByteAssignGraphPolicy() {
        this.protectedRegisters = EnumSet.noneOf(ResourceNode.class);
    }

    public boolean allow(ByteAssignGraphEdge edge) {
        CpuClobber clobber = edge.clobber();

        // Reject if edge clobbers a protected register
        if (protectedRegisters.contains(ResourceNode.A) && clobber.isRegisterA()) return false;
        if (protectedRegisters.contains(ResourceNode.X) && clobber.isRegisterX()) return false;
        if (protectedRegisters.contains(ResourceNode.Y) && clobber.isRegisterY()) return false;
        if (protectedRegisters.contains(ResourceNode.Z) && clobber.isRegisterZ()) return false;

        return true;
    }
}


