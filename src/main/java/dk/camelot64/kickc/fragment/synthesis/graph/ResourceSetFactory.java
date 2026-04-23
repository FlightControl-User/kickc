package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.cpufamily6502.CpuAddressingMode;

import java.util.EnumSet;

/**
 * Builds a resource set from the active CPU capability tables.
 */
public final class ResourceSetFactory {

    private ResourceSetFactory() {
    }

    public static ResourceSet from(Cpu65xx cpu) {
        EnumSet<ResourceNode> values = EnumSet.of(
                ResourceNode.A,
                ResourceNode.X,
                ResourceNode.Y,
                ResourceNode.M,
                ResourceNode.C);

        if (cpu.hasRegisterZ()) {
            values.add(ResourceNode.Z);
        }

        if (hasAltAccumulatorB(cpu)) {
            values.add(ResourceNode.B);
        }

        return ResourceSet.copyOf(values);
    }

    private static boolean hasAltAccumulatorB(Cpu65xx cpu) {
        return cpu.getOpcode("tab", CpuAddressingMode.NON, false) != null
                && cpu.getOpcode("tba", CpuAddressingMode.NON, false) != null;
    }
}

