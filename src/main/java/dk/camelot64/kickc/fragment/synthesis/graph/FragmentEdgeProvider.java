package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.cpufamily6502.CpuAddressingMode;
import dk.camelot64.cpufamily6502.CpuClobber;
import dk.camelot64.cpufamily6502.CpuOpcode;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.RegisterId;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Enumerates all {@link FragmentEdge}s that might be taken from a given {@link MachineState}.
 *
 * <p>Edges are derived from the active CPU opcode tables and cover:
 * <ul>
 *   <li><b>Register transfers</b>: TAX, TAY, TXA, TYA, and CPU-specific (TAZ, TZA, TAB, TBA).</li>
 *   <li><b>Scratch transfers</b>: X↔Y via zero-page scratch byte {@code $ff}
 *       (used when a direct transfer instruction does not exist).</li>
 *   <li><b>Loads</b>: LDA/LDX/LDY from each named memory binding (ABS/ZP) or
 *       immediate constant (IMM).</li>
 *   <li><b>Stores</b>: STA/STX/STY to each non-constant memory binding.</li>
 *   <li><b>Carry setup</b>: CLC (→ {@link CarryState#CLEAR}), SEC (→ {@link CarryState#SET}).</li>
 *   <li><b>ALU operations</b>: ADC/SBC/AND/ORA/EOR on A with every accessible binding.</li>
 * </ul>
 */
public final class FragmentEdgeProvider {

    /**
     * Returns all edges that can be taken from the given machine state, within the context provided
     * by the fragment goal (available bindings, resource set, CPU).
     */
    public List<FragmentEdge> outgoing(MachineState state, FragmentGoal goal) {
        Cpu65xx cpu = goal.cpu();
        ResourceSet resources = goal.resources();
        Map<String, Boolean> bindings = goal.bindings();

        List<FragmentEdge> out = new ArrayList<>();

        // ----------------------------------------------------------------
        // 1. Register transfers (implied addressing)
        // ----------------------------------------------------------------
        addTransfer("txa", RegisterId.X, ResourceNode.X, RegisterId.A, ResourceNode.A, cpu, out);
        addTransfer("tya", RegisterId.Y, ResourceNode.Y, RegisterId.A, ResourceNode.A, cpu, out);
        addTransfer("tax", RegisterId.A, ResourceNode.A, RegisterId.X, ResourceNode.X, cpu, out);
        addTransfer("tay", RegisterId.A, ResourceNode.A, RegisterId.Y, ResourceNode.Y, cpu, out);
        if (resources.contains(ResourceNode.Z)) {
            addTransferRaw("taz", ResourceNode.A, ResourceNode.Z, cpu, out);
            addTransferRaw("tza", ResourceNode.Z, ResourceNode.A, cpu, out);
        }
        if (resources.contains(ResourceNode.B)) {
            addTransferRaw("tab", ResourceNode.A, ResourceNode.B, cpu, out);
            addTransferRaw("tba", ResourceNode.B, ResourceNode.A, cpu, out);
        }

        // ----------------------------------------------------------------
        // 2. Scratch transfers (X↔Y via $ff when no direct instruction)
        // ----------------------------------------------------------------
        if (resources.contains(ResourceNode.X) && resources.contains(ResourceNode.Y)) {
            addScratchTransfer(ResourceNode.X, ResourceNode.Y, "stx", "ldy", cpu, out);
            addScratchTransfer(ResourceNode.Y, ResourceNode.X, "sty", "ldx", cpu, out);
        }

        // ----------------------------------------------------------------
        // 3. Load and ALU edges for each binding
        // ----------------------------------------------------------------
        for (Map.Entry<String, Boolean> entry : bindings.entrySet()) {
            String binding = entry.getKey();
            boolean isZp   = entry.getValue();
            boolean isConst = isConstantBinding(binding);

            if (isConst) {
                // Immediate loads into registers
                addLoadImm("lda", RegisterId.A, ResourceNode.A, binding, cpu, out);
                if (resources.contains(ResourceNode.X))
                    addLoadImm("ldx", RegisterId.X, ResourceNode.X, binding, cpu, out);
                if (resources.contains(ResourceNode.Y))
                    addLoadImm("ldy", RegisterId.Y, ResourceNode.Y, binding, cpu, out);
                if (resources.contains(ResourceNode.Z))
                    addLoadImmRaw("ldz", ResourceNode.Z, binding, cpu, out);
                // ALU immediate
                addAluImm("adc", AluOp.PLUS,  binding, cpu, out);
                addAluImm("sbc", AluOp.MINUS, binding, cpu, out);
                addAluImm("and", AluOp.AND,   binding, cpu, out);
                addAluImm("ora", AluOp.OR,    binding, cpu, out);
                addAluImm("eor", AluOp.XOR,   binding, cpu, out);
            } else {
                // Memory loads into registers
                addLoadMem("lda", RegisterId.A, ResourceNode.A, binding, isZp, cpu, out);
                if (resources.contains(ResourceNode.X))
                    addLoadMem("ldx", RegisterId.X, ResourceNode.X, binding, isZp, cpu, out);
                if (resources.contains(ResourceNode.Y))
                    addLoadMem("ldy", RegisterId.Y, ResourceNode.Y, binding, isZp, cpu, out);
                if (resources.contains(ResourceNode.Z))
                    addLoadMemRaw("ldz", ResourceNode.Z, binding, isZp, cpu, out);
                // Stores from registers
                addStoreMem("sta", RegisterId.A, ResourceNode.A, binding, isZp, cpu, out);
                if (resources.contains(ResourceNode.X))
                    addStoreMem("stx", RegisterId.X, ResourceNode.X, binding, isZp, cpu, out);
                if (resources.contains(ResourceNode.Y))
                    addStoreMem("sty", RegisterId.Y, ResourceNode.Y, binding, isZp, cpu, out);
                if (resources.contains(ResourceNode.Z))
                    addStoreMemRaw("stz", ResourceNode.Z, binding, isZp, cpu, out);
                // ALU memory
                addAluMem("adc", AluOp.PLUS,  binding, isZp, cpu, out);
                addAluMem("sbc", AluOp.MINUS, binding, isZp, cpu, out);
                addAluMem("and", AluOp.AND,   binding, isZp, cpu, out);
                addAluMem("ora", AluOp.OR,    binding, isZp, cpu, out);
                addAluMem("eor", AluOp.XOR,   binding, isZp, cpu, out);
            }
        }

        // ----------------------------------------------------------------
        // 4. Carry setup
        // ----------------------------------------------------------------
        addCarrySetup("clc", CarryState.CLEAR, cpu, out);
        addCarrySetup("sec", CarryState.SET,   cpu, out);

        return out;
    }

    // ======================================================================
    // Register transfers
    // ======================================================================

    private static void addTransfer(
            String mnemonic, RegisterId srcReg, ResourceNode srcNode,
            RegisterId dstReg, ResourceNode dstNode,
            Cpu65xx cpu, List<FragmentEdge> out) {
        CpuOpcode op = cpu.getOpcode(mnemonic, CpuAddressingMode.NON, false);
        if (op == null) return;
        MicroOp microOp = new MicroOp.Transfer(srcReg, dstReg);
        out.add(new FragmentEdge(
                s -> true,
                s -> s.withRegister(dstNode, s.get(srcNode)),
                List.of(microOp),
                op.getBytes(), op.getCycles(), op.getClobber()));
    }

    private static void addTransferRaw(
            String mnemonic, ResourceNode srcNode, ResourceNode dstNode,
            Cpu65xx cpu, List<FragmentEdge> out) {
        CpuOpcode op = cpu.getOpcode(mnemonic, CpuAddressingMode.NON, false);
        if (op == null) return;
        MicroOp microOp = new MicroOp.RawAsm(mnemonic);
        out.add(new FragmentEdge(
                s -> true,
                s -> s.withRegister(dstNode, s.get(srcNode)),
                List.of(microOp),
                op.getBytes(), op.getCycles(), op.getClobber()));
    }

    // ======================================================================
    // Scratch transfers (X↔Y via $ff)
    // ======================================================================

    private static void addScratchTransfer(
            ResourceNode srcNode, ResourceNode dstNode,
            String storeMnemonic, String loadMnemonic,
            Cpu65xx cpu, List<FragmentEdge> out) {
        CpuOpcode store = cpu.getOpcode(storeMnemonic, CpuAddressingMode.ZP, true);
        CpuOpcode load  = cpu.getOpcode(loadMnemonic,  CpuAddressingMode.ZP, true);
        if (store == null || load == null) return;
        String storeAsm = storeMnemonic + " $ff";
        String loadAsm  = loadMnemonic  + " $ff";
        CpuClobber combined = new CpuClobber(store.getClobber(), load.getClobber());
        out.add(new FragmentEdge(
                s -> true,
                s -> s.withRegister(dstNode, s.get(srcNode)),
                List.of(new MicroOp.RawAsm(storeAsm), new MicroOp.RawAsm(loadAsm)),
                store.getBytes() + load.getBytes(),
                store.getCycles() + load.getCycles(),
                combined));
    }

    // ======================================================================
    // Load from memory (ABS/ZP)
    // ======================================================================

    private static void addLoadMem(
            String mnemonic, RegisterId reg, ResourceNode regNode,
            String binding, boolean zp, Cpu65xx cpu, List<FragmentEdge> out) {
        CpuOpcode op = cpu.getOpcode(mnemonic, CpuAddressingMode.ABS, zp);
        if (op == null) return;
        Addr addr = zp ? Addr.zp(binding) : Addr.abs(binding);
        MicroOp microOp = new MicroOp.Load(reg, addr);
        out.add(new FragmentEdge(
                s -> true,
                s -> s.withRegister(regNode, s.getMem(binding)),
                List.of(microOp),
                op.getBytes(), op.getCycles(), op.getClobber()));
    }

    private static void addLoadMemRaw(
            String mnemonic, ResourceNode regNode,
            String binding, boolean zp, Cpu65xx cpu, List<FragmentEdge> out) {
        CpuOpcode op = cpu.getOpcode(mnemonic, CpuAddressingMode.ABS, zp);
        if (op == null) return;
        String asm = mnemonic + " {" + binding + "}";
        out.add(new FragmentEdge(
                s -> true,
                s -> s.withRegister(regNode, s.getMem(binding)),
                List.of(new MicroOp.RawAsm(asm)),
                op.getBytes(), op.getCycles(), op.getClobber()));
    }

    // ======================================================================
    // Load immediate (constant bindings)
    // ======================================================================

    private static void addLoadImm(
            String mnemonic, RegisterId reg, ResourceNode regNode,
            String binding, Cpu65xx cpu, List<FragmentEdge> out) {
        CpuOpcode op = cpu.getOpcode(mnemonic, CpuAddressingMode.IMM, false);
        if (op == null) return;
        MicroOp microOp = new MicroOp.LoadImm(reg, "#{" + binding + "}");
        out.add(new FragmentEdge(
                s -> true,
                s -> s.withRegister(regNode, s.getMem(binding)),
                List.of(microOp),
                op.getBytes(), op.getCycles(), op.getClobber()));
    }

    private static void addLoadImmRaw(
            String mnemonic, ResourceNode regNode,
            String binding, Cpu65xx cpu, List<FragmentEdge> out) {
        CpuOpcode op = cpu.getOpcode(mnemonic, CpuAddressingMode.IMM, false);
        if (op == null) return;
        String asm = mnemonic + " #{" + binding + "}";
        out.add(new FragmentEdge(
                s -> true,
                s -> s.withRegister(regNode, s.getMem(binding)),
                List.of(new MicroOp.RawAsm(asm)),
                op.getBytes(), op.getCycles(), op.getClobber()));
    }

    // ======================================================================
    // Store to memory
    // ======================================================================

    private static void addStoreMem(
            String mnemonic, RegisterId reg, ResourceNode regNode,
            String binding, boolean zp, Cpu65xx cpu, List<FragmentEdge> out) {
        CpuOpcode op = cpu.getOpcode(mnemonic, CpuAddressingMode.ABS, zp);
        if (op == null) return;
        Addr addr = zp ? Addr.zp(binding) : Addr.abs(binding);
        MicroOp microOp = new MicroOp.Store(reg, addr);
        out.add(new FragmentEdge(
                s -> true,
                s -> s.withMem(binding, s.get(regNode)),
                List.of(microOp),
                op.getBytes(), op.getCycles(), op.getClobber()));
    }

    private static void addStoreMemRaw(
            String mnemonic, ResourceNode regNode,
            String binding, boolean zp, Cpu65xx cpu, List<FragmentEdge> out) {
        CpuOpcode op = cpu.getOpcode(mnemonic, CpuAddressingMode.ABS, zp);
        if (op == null) return;
        String asm = mnemonic + " {" + binding + "}";
        out.add(new FragmentEdge(
                s -> true,
                s -> s.withMem(binding, s.get(regNode)),
                List.of(new MicroOp.RawAsm(asm)),
                op.getBytes(), op.getCycles(), op.getClobber()));
    }

    // ======================================================================
    // Carry setup: CLC / SEC
    // ======================================================================

    private static void addCarrySetup(String mnemonic, CarryState newCarry, Cpu65xx cpu, List<FragmentEdge> out) {
        CpuOpcode op = cpu.getOpcode(mnemonic, CpuAddressingMode.NON, false);
        if (op == null) return;
        MicroOp microOp = newCarry == CarryState.CLEAR ? new MicroOp.Clc() : new MicroOp.Sec();
        out.add(new FragmentEdge(
                s -> s.carry() != newCarry,   // avoid redundant carry-setup
                s -> s.withCarry(newCarry),
                List.of(microOp),
                op.getBytes(), op.getCycles(), op.getClobber()));
    }

    // ======================================================================
    // ALU operations: ADC/SBC/AND/ORA/EOR from accumulator on a memory binding
    // ======================================================================

    private static void addAluMem(
            String mnemonic, AluOp aluOp,
            String binding, boolean zp, Cpu65xx cpu, List<FragmentEdge> out) {
        CpuOpcode op = cpu.getOpcode(mnemonic, CpuAddressingMode.ABS, zp);
        if (op == null) return;
        Addr addr = zp ? Addr.zp(binding) : Addr.abs(binding);
        MicroOp microOp = buildAluMicroOp(aluOp, addr);
        CarryState required = aluOp.requiredCarry();
        out.add(new FragmentEdge(
                s -> required == null || s.carry() == required,
                s -> s.withRegister(ResourceNode.A,
                                    new ValueSlot.Result(aluOp, s.get(ResourceNode.A), s.getMem(binding)))
                       .withCarry(CarryState.UNKNOWN),
                List.of(microOp),
                op.getBytes(), op.getCycles(), op.getClobber()));
    }

    private static void addAluImm(
            String mnemonic, AluOp aluOp,
            String binding, Cpu65xx cpu, List<FragmentEdge> out) {
        CpuOpcode op = cpu.getOpcode(mnemonic, CpuAddressingMode.IMM, false);
        if (op == null) return;
        Addr addr = Addr.imm("#{" + binding + "}");
        MicroOp microOp = buildAluMicroOp(aluOp, addr);
        CarryState required = aluOp.requiredCarry();
        out.add(new FragmentEdge(
                s -> required == null || s.carry() == required,
                s -> s.withRegister(ResourceNode.A,
                                    new ValueSlot.Result(aluOp, s.get(ResourceNode.A), s.getMem(binding)))
                       .withCarry(CarryState.UNKNOWN),
                List.of(microOp),
                op.getBytes(), op.getCycles(), op.getClobber()));
    }

    private static MicroOp buildAluMicroOp(AluOp aluOp, Addr addr) {
        switch (aluOp) {
            case PLUS:  return new MicroOp.Adc(addr);
            case MINUS: return new MicroOp.Sbc(addr);
            case AND:   return new MicroOp.And(addr);
            case OR:    return new MicroOp.Ora(addr);
            case XOR:   return new MicroOp.Eor(addr);
            default: throw new IllegalArgumentException("Unknown AluOp: " + aluOp);
        }
    }

    // ======================================================================
    // Helpers
    // ======================================================================

    /** Returns {@code true} if the binding represents a constant (immediate) value. */
    static boolean isConstantBinding(String binding) {
        return binding != null && !binding.isEmpty() && binding.charAt(0) == 'c';
    }
}
