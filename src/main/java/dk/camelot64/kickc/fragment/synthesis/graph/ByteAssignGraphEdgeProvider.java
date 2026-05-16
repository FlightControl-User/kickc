package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;

import java.util.ArrayList;
import java.util.List;

/**
 * Enumerates graph edges using active CPU opcode tables.
 *
 * <p>All edges carry only typed {@link MicroOp}s — no {@link MicroOp.RawAsm}
 * is ever emitted into an edge payload (see {@code fragment.md} —
 * "no RawAsm in the graph").
 */
public final class ByteAssignGraphEdgeProvider {

    /** Shared scratch slot used by the X↔Y save/restore macro-edge. */
    private static final ScratchSlot SCRATCH_TEMP = new ScratchSlot(0, 1);

    public List<ByteAssignGraphEdge> outgoing(
            ResourceNode from,
            String sourceBinding,
            String targetBinding,
            ResourceSet resources,
            Cpu65xx cpu) {
        List<ByteAssignGraphEdge> out = new ArrayList<>();
        switch (from) {
            case M:
                addMemoryLoads(sourceBinding, resources, cpu, out);
                break;
            case C:
                addConstantLoads(sourceBinding, resources, cpu, out);
                break;
            case A:
                addAccumulatorOutgoing(targetBinding, resources, cpu, out);
                break;
            case X:
                addXOutgoing(targetBinding, resources, cpu, out);
                break;
            case Y:
                addYOutgoing(targetBinding, resources, cpu, out);
                break;
            case Z:
                addTransfer(ResourceNode.Z, ResourceNode.A, RegisterId.Z, RegisterId.A, cpu, out);
                break;
            case B:
                addTransfer(ResourceNode.B, ResourceNode.A, RegisterId.B, RegisterId.A, cpu, out);
                break;
            default:
                break;
        }
        return out;
    }

    private void addMemoryLoads(String binding, ResourceSet resources, Cpu65xx cpu, List<ByteAssignGraphEdge> out) {
        boolean zp = isZp(binding);
        addLoadToReg(ResourceNode.A, RegisterId.A, binding, zp, cpu, out);
        if (resources.contains(ResourceNode.X)) addLoadToReg(ResourceNode.X, RegisterId.X, binding, zp, cpu, out);
        if (resources.contains(ResourceNode.Y)) addLoadToReg(ResourceNode.Y, RegisterId.Y, binding, zp, cpu, out);
        if (resources.contains(ResourceNode.Z)) addLoadToReg(ResourceNode.Z, RegisterId.Z, binding, zp, cpu, out);
    }

    private void addConstantLoads(String binding, ResourceSet resources, Cpu65xx cpu, List<ByteAssignGraphEdge> out) {
        addLoadImmToReg(ResourceNode.A, RegisterId.A, binding, cpu, out);
        if (resources.contains(ResourceNode.X)) addLoadImmToReg(ResourceNode.X, RegisterId.X, binding, cpu, out);
        if (resources.contains(ResourceNode.Y)) addLoadImmToReg(ResourceNode.Y, RegisterId.Y, binding, cpu, out);
        if (resources.contains(ResourceNode.Z)) addLoadImmToReg(ResourceNode.Z, RegisterId.Z, binding, cpu, out);
    }

    private void addAccumulatorOutgoing(String targetBinding, ResourceSet resources, Cpu65xx cpu, List<ByteAssignGraphEdge> out) {
        if (resources.contains(ResourceNode.X)) addTransfer(ResourceNode.A, ResourceNode.X, RegisterId.A, RegisterId.X, cpu, out);
        if (resources.contains(ResourceNode.Y)) addTransfer(ResourceNode.A, ResourceNode.Y, RegisterId.A, RegisterId.Y, cpu, out);
        if (resources.contains(ResourceNode.Z)) addTransfer(ResourceNode.A, ResourceNode.Z, RegisterId.A, RegisterId.Z, cpu, out);
        if (resources.contains(ResourceNode.B)) addTransfer(ResourceNode.A, ResourceNode.B, RegisterId.A, RegisterId.B, cpu, out);
        addStore(ResourceNode.A, RegisterId.A, targetBinding, cpu, out);
    }

    private void addXOutgoing(String targetBinding, ResourceSet resources, Cpu65xx cpu, List<ByteAssignGraphEdge> out) {
        addTransfer(ResourceNode.X, ResourceNode.A, RegisterId.X, RegisterId.A, cpu, out);
        if (resources.contains(ResourceNode.Y)) addScratchTransfer(ResourceNode.X, ResourceNode.Y, cpu, out);
        addStore(ResourceNode.X, RegisterId.X, targetBinding, cpu, out);
    }

    private void addYOutgoing(String targetBinding, ResourceSet resources, Cpu65xx cpu, List<ByteAssignGraphEdge> out) {
        addTransfer(ResourceNode.Y, ResourceNode.A, RegisterId.Y, RegisterId.A, cpu, out);
        if (resources.contains(ResourceNode.X)) addScratchTransfer(ResourceNode.Y, ResourceNode.X, cpu, out);
        addStore(ResourceNode.Y, RegisterId.Y, targetBinding, cpu, out);
    }

    private void addLoadToReg(ResourceNode to, RegisterId reg, String binding, boolean zp, Cpu65xx cpu, List<ByteAssignGraphEdge> out) {
        MicroOp op = new MicroOp.Load(reg, zp ? Addr.zp(binding) : Addr.abs(binding));
        if (op.info(cpu) == null) return;
        out.add(single(ResourceNode.M, to, op, cpu));
    }

    private void addLoadImmToReg(ResourceNode to, RegisterId reg, String binding, Cpu65xx cpu, List<ByteAssignGraphEdge> out) {
        MicroOp op = new MicroOp.LoadImm(reg, "#{" + binding + "}");
        if (op.info(cpu) == null) return;
        out.add(single(ResourceNode.C, to, op, cpu));
    }

    private void addTransfer(ResourceNode from, ResourceNode to, RegisterId src, RegisterId dst, Cpu65xx cpu, List<ByteAssignGraphEdge> out) {
        MicroOp op = new MicroOp.Transfer(src, dst);
        if (op.info(cpu) == null) return;
        out.add(single(from, to, op, cpu));
    }

    private void addStore(ResourceNode from, RegisterId reg, String binding, Cpu65xx cpu, List<ByteAssignGraphEdge> out) {
        if (binding == null) return;
        boolean zp = isZp(binding);
        MicroOp op = new MicroOp.Store(reg, zp ? Addr.zp(binding) : Addr.abs(binding));
        if (op.info(cpu) == null) return;
        out.add(single(from, ResourceNode.M, op, cpu));
    }

    private void addScratchTransfer(ResourceNode from, ResourceNode to, Cpu65xx cpu, List<ByteAssignGraphEdge> out) {
        List<MicroOp> ops = scratchTransferOps(from, to);
        if (ops == null) return;
        // Probe addressing-mode support before committing the macro-edge.
        for (MicroOp op : ops) if (op.info(cpu) == null) return;
        out.add(new ByteAssignGraphEdge(from, to,
                MicroOps.builder(cpu).addAll(ops).build()));
    }

    /**
     * Canonical scratch-transfer micro-ops for register pairs without a direct transfer instruction.
     * Returns {@code null} for unsupported pairs.
     *
     * <p>Public for reuse from {@code AsmFragmentTableGenerator}.
     */
    public static List<MicroOp> scratchTransferOps(ResourceNode from, ResourceNode to) {
        if (from == ResourceNode.X && to == ResourceNode.Y) {
            return List.of(
                    new MicroOp.Store(RegisterId.X, new Addr.ZpScratch(SCRATCH_TEMP)),
                    new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(SCRATCH_TEMP)));
        }
        if (from == ResourceNode.Y && to == ResourceNode.X) {
            return List.of(
                    new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(SCRATCH_TEMP)),
                    new MicroOp.Load(RegisterId.X, new Addr.ZpScratch(SCRATCH_TEMP)));
        }
        return null;
    }

    private static ByteAssignGraphEdge single(ResourceNode from, ResourceNode to, MicroOp op, Cpu65xx cpu) {
        return new ByteAssignGraphEdge(from, to, MicroOps.of(cpu, op));
    }

    static boolean isZp(String binding) {
        return binding != null && !binding.isEmpty() && binding.charAt(0) == 'z';
    }
}

