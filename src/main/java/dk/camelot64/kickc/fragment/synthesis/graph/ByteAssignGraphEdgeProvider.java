package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.cpufamily6502.CpuAddressingMode;
import dk.camelot64.cpufamily6502.CpuClobber;
import dk.camelot64.cpufamily6502.CpuOpcode;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.RegisterId;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Enumerates graph edges using active CPU opcode tables.
 */
public final class ByteAssignGraphEdgeProvider {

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
                addImpliedRaw(ResourceNode.Z, ResourceNode.A, "tza", cpu, out);
                break;
            case B:
                addImpliedRaw(ResourceNode.B, ResourceNode.A, "tba", cpu, out);
                break;
            default:
                break;
        }
        return out;
    }

    private void addMemoryLoads(String binding, ResourceSet resources, Cpu65xx cpu, List<ByteAssignGraphEdge> out) {
        boolean zp = isZp(binding);
        addLoadToReg(ResourceNode.A, "lda", RegisterId.A, binding, zp, cpu, out);
        if (resources.contains(ResourceNode.X)) addLoadToReg(ResourceNode.X, "ldx", RegisterId.X, binding, zp, cpu, out);
        if (resources.contains(ResourceNode.Y)) addLoadToReg(ResourceNode.Y, "ldy", RegisterId.Y, binding, zp, cpu, out);
        if (resources.contains(ResourceNode.Z)) addLoadRaw(ResourceNode.Z, "ldz", binding, zp, cpu, out);
    }

    private void addConstantLoads(String binding, ResourceSet resources, Cpu65xx cpu, List<ByteAssignGraphEdge> out) {
        addLoadImmToReg(ResourceNode.A, "lda", RegisterId.A, binding, cpu, out);
        if (resources.contains(ResourceNode.X)) addLoadImmToReg(ResourceNode.X, "ldx", RegisterId.X, binding, cpu, out);
        if (resources.contains(ResourceNode.Y)) addLoadImmToReg(ResourceNode.Y, "ldy", RegisterId.Y, binding, cpu, out);
        if (resources.contains(ResourceNode.Z)) addLoadImmRaw(ResourceNode.Z, "ldz", binding, cpu, out);
    }

    private void addAccumulatorOutgoing(String targetBinding, ResourceSet resources, Cpu65xx cpu, List<ByteAssignGraphEdge> out) {
        if (resources.contains(ResourceNode.X)) addTransfer(ResourceNode.A, ResourceNode.X, "tax", RegisterId.A, RegisterId.X, cpu, out);
        if (resources.contains(ResourceNode.Y)) addTransfer(ResourceNode.A, ResourceNode.Y, "tay", RegisterId.A, RegisterId.Y, cpu, out);
        if (resources.contains(ResourceNode.Z)) addImpliedRaw(ResourceNode.A, ResourceNode.Z, "taz", cpu, out);
        if (resources.contains(ResourceNode.B)) addImpliedRaw(ResourceNode.A, ResourceNode.B, "tab", cpu, out);
        addStore(ResourceNode.A, "sta", RegisterId.A, targetBinding, cpu, out);
    }

    private void addXOutgoing(String targetBinding, ResourceSet resources, Cpu65xx cpu, List<ByteAssignGraphEdge> out) {
        addTransfer(ResourceNode.X, ResourceNode.A, "txa", RegisterId.X, RegisterId.A, cpu, out);
        if (resources.contains(ResourceNode.Y)) addScratchTransfer(ResourceNode.X, ResourceNode.Y, "stx", "ldy", cpu, out);
        addStore(ResourceNode.X, "stx", RegisterId.X, targetBinding, cpu, out);
    }

    private void addYOutgoing(String targetBinding, ResourceSet resources, Cpu65xx cpu, List<ByteAssignGraphEdge> out) {
        addTransfer(ResourceNode.Y, ResourceNode.A, "tya", RegisterId.Y, RegisterId.A, cpu, out);
        if (resources.contains(ResourceNode.X)) addScratchTransfer(ResourceNode.Y, ResourceNode.X, "sty", "ldx", cpu, out);
        addStore(ResourceNode.Y, "sty", RegisterId.Y, targetBinding, cpu, out);
    }

    private void addLoadToReg(ResourceNode to, String mnemonic, RegisterId reg, String binding, boolean zp, Cpu65xx cpu, List<ByteAssignGraphEdge> out) {
        CpuOpcode op = cpu.getOpcode(mnemonic, CpuAddressingMode.ABS, zp);
        if (op == null) return;
        out.add(single(ResourceNode.M, to,
                new MicroOp.Load(reg, zp ? Addr.zp(binding) : Addr.abs(binding)), op));
    }

    private void addLoadRaw(ResourceNode to, String mnemonic, String binding, boolean zp, Cpu65xx cpu, List<ByteAssignGraphEdge> out) {
        CpuOpcode op = cpu.getOpcode(mnemonic, CpuAddressingMode.ABS, zp);
        if (op == null) return;
        out.add(single(ResourceNode.M, to, new MicroOp.RawAsm(mnemonic + " {" + binding + "}"), op));
    }

    private void addLoadImmToReg(ResourceNode to, String mnemonic, RegisterId reg, String binding, Cpu65xx cpu, List<ByteAssignGraphEdge> out) {
        CpuOpcode op = cpu.getOpcode(mnemonic, CpuAddressingMode.IMM, false);
        if (op == null) return;
        out.add(single(ResourceNode.C, to, new MicroOp.LoadImm(reg, "#{" + binding + "}"), op));
    }

    private void addLoadImmRaw(ResourceNode to, String mnemonic, String binding, Cpu65xx cpu, List<ByteAssignGraphEdge> out) {
        CpuOpcode op = cpu.getOpcode(mnemonic, CpuAddressingMode.IMM, false);
        if (op == null) return;
        out.add(single(ResourceNode.C, to, new MicroOp.RawAsm(mnemonic + " #{" + binding + "}"), op));
    }

    private void addTransfer(ResourceNode from, ResourceNode to, String mnemonic, RegisterId src, RegisterId dst, Cpu65xx cpu, List<ByteAssignGraphEdge> out) {
        CpuOpcode op = cpu.getOpcode(mnemonic, CpuAddressingMode.NON, false);
        if (op == null) return;
        out.add(single(from, to, new MicroOp.Transfer(src, dst), op));
    }

    private void addImpliedRaw(ResourceNode from, ResourceNode to, String mnemonic, Cpu65xx cpu, List<ByteAssignGraphEdge> out) {
        CpuOpcode op = cpu.getOpcode(mnemonic, CpuAddressingMode.NON, false);
        if (op == null) return;
        out.add(single(from, to, new MicroOp.RawAsm(mnemonic), op));
    }

    private void addStore(ResourceNode from, String mnemonic, RegisterId reg, String binding, Cpu65xx cpu, List<ByteAssignGraphEdge> out) {
        if (binding == null) return;
        boolean zp = isZp(binding);
        CpuOpcode op = cpu.getOpcode(mnemonic, CpuAddressingMode.ABS, zp);
        if (op == null) return;
        out.add(single(from, ResourceNode.M,
                new MicroOp.Store(reg, zp ? Addr.zp(binding) : Addr.abs(binding)), op));
    }

    private void addScratchTransfer(ResourceNode from, ResourceNode to, String storeMnemonic, String loadMnemonic, Cpu65xx cpu, List<ByteAssignGraphEdge> out) {
        CpuOpcode store = cpu.getOpcode(storeMnemonic, CpuAddressingMode.ZP, true);
        CpuOpcode load = cpu.getOpcode(loadMnemonic, CpuAddressingMode.ZP, true);
        if (store == null || load == null) return;
        out.add(new ByteAssignGraphEdge(
                from,
                to,
                scratchTransferOps(from, to),
                store.getBytes() + load.getBytes(),
                store.getCycles() + load.getCycles(),
                new CpuClobber(store.getClobber(), load.getClobber())));
    }

    /**
     * Canonical scratch-transfer micro-ops for register pairs without a direct transfer instruction.
     * Returns null for unsupported pairs.
     */
    public static List<MicroOp> scratchTransferOps(ResourceNode from, ResourceNode to) {
        if (from == ResourceNode.X && to == ResourceNode.Y) {
            return List.of(new MicroOp.RawAsm("stx $ff"), new MicroOp.RawAsm("ldy $ff"));
        }
        if (from == ResourceNode.Y && to == ResourceNode.X) {
            return List.of(new MicroOp.RawAsm("sty $ff"), new MicroOp.RawAsm("ldx $ff"));
        }
        return null;
    }

    private static ByteAssignGraphEdge single(ResourceNode from, ResourceNode to, MicroOp op, CpuOpcode opcode) {
        return new ByteAssignGraphEdge(from, to, Collections.singletonList(op), opcode.getBytes(), opcode.getCycles(), opcode.getClobber());
    }

    static boolean isZp(String binding) {
        return binding != null && !binding.isEmpty() && binding.charAt(0) == 'z';
    }
}


