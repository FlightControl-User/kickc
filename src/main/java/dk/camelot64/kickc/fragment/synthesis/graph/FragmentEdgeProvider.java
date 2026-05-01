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
 *   <li><b>ALU operations</b>: ADC/SBC/AND/ORA/EOR on A with every accessible binding.</li>
 *       For carry-sensitive ALU ops ({@code PLUS}/{@code MINUS}), the graph emits
 *       a canonical fused edge where any preamble/load work happens first and
 *       {@code clc}/{@code sec} appears immediately before the consuming
 *       {@code adc}/{@code sbc}.</li>
 * </ul>
 */
public final class FragmentEdgeProvider {

    private static final String BIND_BYTE_OFF    = "@byte-off:";
    private static final String BIND_IDX_CONST_X = "@idx-const-x:";
    private static final String BIND_IDX_CONST_Y = "@idx-const-y:";
    private static final String BIND_IDX_ZP_X    = "@idx-zp-x:";
    private static final String BIND_IDX_ZP_Y    = "@idx-zp-y:";
    private static final String BIND_DEREF_ZP    = "@deref-zp:";
    private static final String BIND_DEREF_MEM   = "@deref-mem:";
    private static final String BIND_DEREF_MEM_Y = "@deref-mem-y:";

    public static String bindByteOffset(String binding, int offset) { return BIND_BYTE_OFF + binding + ":" + offset; }
    public static String bindIdxConstX(String binding) { return BIND_IDX_CONST_X + binding; }
    public static String bindIdxConstY(String binding) { return BIND_IDX_CONST_Y + binding; }
    public static String bindIdxZpX(String binding)    { return BIND_IDX_ZP_X + binding; }
    public static String bindIdxZpY(String binding)    { return BIND_IDX_ZP_Y + binding; }
    public static String bindDerefZp(String binding)   { return BIND_DEREF_ZP + binding; }
    public static String bindDerefMem(String binding)  { return BIND_DEREF_MEM + binding; }
    public static String bindDerefMemY(String binding) { return BIND_DEREF_MEM_Y + binding; }

    /**
     * Returns all edges that can be taken from the given machine state, within the context provided
     * by the fragment goal (available bindings, resource set, CPU).
     */
    public List<FragmentEdge> outgoing(MachineState state, FragmentGoal goal) {
        Cpu65xx cpu = goal.cpu();
        ResourceSet resources = goal.resources();
        Map<String, Boolean> bindings = goal.bindings();
        boolean isMultiByteAssign = goal.kind() == FragmentGoal.Kind.MULTI_BYTE_ASSIGN;
        boolean allowAlu = goal.kind() == FragmentGoal.Kind.BYTE_ALU;

        // For MULTI_BYTE_ASSIGN, restrict stores to destination (goal) bindings only.
        // Without this restriction the solver explores an enormous number of dead-end
        // states produced by writing source-binding slots with wrong values.
        final java.util.Set<String> writableBindings =
                isMultiByteAssign
                        ? goal.goalState().memSlotKeys()
                        : null; // null = unrestricted

        final String activeGoalBinding;
        final ValueSlot activeGoalValue;
        if (isMultiByteAssign) {
            activeGoalBinding = firstUnsatisfiedGoalMemBinding(state, goal.goalState());
            activeGoalValue = activeGoalBinding == null ? null : goal.goalState().getMem(activeGoalBinding);
        } else {
            activeGoalBinding = null;
            activeGoalValue = null;
        }

        List<FragmentEdge> out = new ArrayList<>();

        // ----------------------------------------------------------------
        // 1. Register transfers (implied addressing)
        // ----------------------------------------------------------------
        if (!isMultiByteAssign) {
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
        }

        // ----------------------------------------------------------------
        // 1b. ASL accumulator (A = A + A, i.e. A << 1) — self-op for PLUS
        // ----------------------------------------------------------------
        if (allowAlu) {
            addAslAcc(cpu, out);
        }

        // ----------------------------------------------------------------
        // 2. Scratch transfers (X↔Y via $ff when no direct instruction)
        // ----------------------------------------------------------------
        if (!isMultiByteAssign && resources.contains(ResourceNode.X) && resources.contains(ResourceNode.Y)) {
            addScratchTransfer(ResourceNode.X, ResourceNode.Y, "stx", "ldy", cpu, out);
            addScratchTransfer(ResourceNode.Y, ResourceNode.X, "sty", "ldx", cpu, out);
        }

        // ----------------------------------------------------------------
        // 2b. A-register ALU against X/Y via $ff scratch (Phase 2 temp-byte idiom)
        // ----------------------------------------------------------------
        if (allowAlu) {
            if (resources.contains(ResourceNode.X)) {
                addAluScratchRegister(ResourceNode.X, "stx", cpu, out);
            }
            if (resources.contains(ResourceNode.Y)) {
                addAluScratchRegister(ResourceNode.Y, "sty", cpu, out);
            }
        }

        // ----------------------------------------------------------------
        // 3. Load and ALU edges for each binding
        // ----------------------------------------------------------------
        for (Map.Entry<String, Boolean> entry : bindings.entrySet()) {
            String binding = entry.getKey();
            boolean isZp   = entry.getValue();
            if (isMultiByteAssign && !isActiveMultiByteBinding(binding, activeGoalBinding, activeGoalValue)) {
                continue;
            }
            boolean isWritable = (writableBindings == null || writableBindings.contains(binding));
            ByteOffsetBinding byteOffsetBinding = decodeByteOffsetBinding(binding);
            if (byteOffsetBinding != null) {
                boolean goalRequiresZero = new ValueSlot.Binding("0").equals(
                        goal.goalState().getMem(binding));
                addByteOffsetEdges(byteOffsetBinding, isZp, resources, cpu,
                        isWritable, goalRequiresZero, isMultiByteAssign, out);
                continue;
            }
            EncodedBinding encoded = decodeBinding(binding);
            if (encoded != null) {
                if (allowAlu) {
                    addEncodedAluEdges(encoded, cpu, out);
                }
                continue;
            }
            boolean isConst = isConstantBinding(binding);

            if (isConst) {
                // Immediate loads into registers
                addLoadImm("lda", RegisterId.A, ResourceNode.A, binding, cpu, out);
                if (!isMultiByteAssign && resources.contains(ResourceNode.X))
                    addLoadImm("ldx", RegisterId.X, ResourceNode.X, binding, cpu, out);
                if (!isMultiByteAssign && resources.contains(ResourceNode.Y))
                    addLoadImm("ldy", RegisterId.Y, ResourceNode.Y, binding, cpu, out);
                if (!isMultiByteAssign && resources.contains(ResourceNode.Z))
                    addLoadImmRaw("ldz", ResourceNode.Z, binding, cpu, out);
                if (allowAlu) {
                    // ALU immediate
                    addAluImm("adc", AluOp.PLUS,  binding, cpu, out);
                    addAluImm("sbc", AluOp.MINUS, binding, cpu, out);
                    addAluImm("and", AluOp.AND,   binding, cpu, out);
                    addAluImm("ora", AluOp.OR,    binding, cpu, out);
                    addAluImm("eor", AluOp.XOR,   binding, cpu, out);
                }
            } else {
                // Memory loads into registers
                addLoadMem("lda", RegisterId.A, ResourceNode.A, binding, isZp, cpu, out);
                if (!isMultiByteAssign && resources.contains(ResourceNode.X))
                    addLoadMem("ldx", RegisterId.X, ResourceNode.X, binding, isZp, cpu, out);
                if (!isMultiByteAssign && resources.contains(ResourceNode.Y))
                    addLoadMem("ldy", RegisterId.Y, ResourceNode.Y, binding, isZp, cpu, out);
                if (!isMultiByteAssign && resources.contains(ResourceNode.Z))
                    addLoadMemRaw("ldz", ResourceNode.Z, binding, isZp, cpu, out);
                if (isWritable) {
                    // Stores from registers — only allowed to writable (destination) bindings
                    addStoreMem("sta", RegisterId.A, ResourceNode.A, binding, isZp, cpu, out);
                    if (!isMultiByteAssign && resources.contains(ResourceNode.X))
                        addStoreMem("stx", RegisterId.X, ResourceNode.X, binding, isZp, cpu, out);
                    if (!isMultiByteAssign && resources.contains(ResourceNode.Y))
                        addStoreMem("sty", RegisterId.Y, ResourceNode.Y, binding, isZp, cpu, out);
                    if (!isMultiByteAssign && resources.contains(ResourceNode.Z))
                        addStoreMemRaw("stz", ResourceNode.Z, binding, isZp, cpu, out);
                    // StoreZero (STZ / LDA #0 + STA) only when the goal explicitly requires
                    // zero at this binding — otherwise it pollutes bindings intended for
                    // real data (e.g. zero-page slots that must receive a copied byte).
                    if (new ValueSlot.Binding("0").equals(goal.goalState().getMem(binding))) {
                        addStoreZeroMem(binding, isZp, cpu, out);
                    }
                }
                if (allowAlu) {
                    // ALU memory
                    addAluMem("adc", AluOp.PLUS,  binding, isZp, cpu, out);
                    addAluMem("sbc", AluOp.MINUS, binding, isZp, cpu, out);
                    addAluMem("and", AluOp.AND,   binding, isZp, cpu, out);
                    addAluMem("ora", AluOp.OR,    binding, isZp, cpu, out);
                    addAluMem("eor", AluOp.XOR,   binding, isZp, cpu, out);
                }
            }
        }

        return out;
    }

    // ======================================================================
    // ASL accumulator (A << 1, used for A + A self-op)
    // ======================================================================

    private static void addAslAcc(Cpu65xx cpu, List<FragmentEdge> out) {
        CpuOpcode op = cpu.getOpcode("asl", CpuAddressingMode.NON, false);
        if (op == null) return;
        MicroOp microOp = new MicroOp.Asl(dk.camelot64.kickc.fragment.microop.Addr.acc());
        out.add(new FragmentEdge(
                s -> !(s.get(ResourceNode.A) instanceof ValueSlot.Unknown),
                s -> s.withRegister(ResourceNode.A,
                        new ValueSlot.Result(AluOp.PLUS, s.get(ResourceNode.A), s.get(ResourceNode.A)))
                       .withCarry(CarryState.UNKNOWN),
                List.of(microOp),
                op.getBytes(), op.getCycles(), op.getClobber()));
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
                s -> !(s.get(srcNode) instanceof ValueSlot.Unknown),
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
                s -> !(s.get(srcNode) instanceof ValueSlot.Unknown),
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
                s -> !(s.get(srcNode) instanceof ValueSlot.Unknown),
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
                s -> !(s.getMem(binding) instanceof ValueSlot.Unknown),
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
                s -> !(s.getMem(binding) instanceof ValueSlot.Unknown),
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
        MicroOp microOp = new MicroOp.LoadImm(reg, formatImmediate(binding));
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
        String asm = mnemonic + " " + formatImmediate(binding);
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
                s -> !(s.get(regNode) instanceof ValueSlot.Unknown),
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
                s -> !(s.get(regNode) instanceof ValueSlot.Unknown),
                s -> s.withMem(binding, s.get(regNode)),
                List.of(new MicroOp.RawAsm(asm)),
                op.getBytes(), op.getCycles(), op.getClobber()));
    }

    private static void addStoreZeroMem(
            String binding, boolean zp, Cpu65xx cpu, List<FragmentEdge> out) {
        CpuOpcode stz = cpu.getOpcode("stz", CpuAddressingMode.ABS, zp);
        Addr addr = zp ? Addr.zp(binding) : Addr.abs(binding);
        if (stz != null) {
            out.add(new FragmentEdge(
                    s -> true,
                    s -> s.withMem(binding, new ValueSlot.Binding("0")),
                    List.of(new MicroOp.StoreZero(addr)),
                    stz.getBytes(), stz.getCycles(), stz.getClobber()));
            return;
        }

        CpuOpcode ldaImm = cpu.getOpcode("lda", CpuAddressingMode.IMM, false);
        CpuOpcode sta = cpu.getOpcode("sta", CpuAddressingMode.ABS, zp);
        if (ldaImm == null || sta == null) return;
        CpuClobber clobber = new CpuClobber(ldaImm.getClobber(), sta.getClobber());
        out.add(new FragmentEdge(
                s -> true,
                s -> s.withRegister(ResourceNode.A, new ValueSlot.Binding("0"))
                        .withMem(binding, new ValueSlot.Binding("0")),
                List.of(new MicroOp.StoreZero(addr)),
                ldaImm.getBytes() + sta.getBytes(),
                ldaImm.getCycles() + sta.getCycles(),
                clobber));
    }

    private static void addByteOffsetEdges(
            ByteOffsetBinding binding,
            boolean isZp,
            ResourceSet resources,
            Cpu65xx cpu,
            boolean writable,
            boolean goalRequiresZero,
            boolean accumulatorOnly,
            List<FragmentEdge> out) {
        if (isConstantBinding(binding.base())) {
            addLoadImmOffset("lda", RegisterId.A, ResourceNode.A, binding.base(), binding.offset(), cpu, out);
            if (!accumulatorOnly && resources.contains(ResourceNode.X))
                addLoadImmOffset("ldx", RegisterId.X, ResourceNode.X, binding.base(), binding.offset(), cpu, out);
            if (!accumulatorOnly && resources.contains(ResourceNode.Y))
                addLoadImmOffset("ldy", RegisterId.Y, ResourceNode.Y, binding.base(), binding.offset(), cpu, out);
            if (!accumulatorOnly && resources.contains(ResourceNode.Z))
                addLoadImmOffsetRaw("ldz", ResourceNode.Z, binding.base(), binding.offset(), cpu, out);
            return;
        }

        addLoadMemOffset("lda", RegisterId.A, ResourceNode.A, binding.base(), binding.offset(), isZp, cpu, out);
        if (!accumulatorOnly && resources.contains(ResourceNode.X))
            addLoadMemOffset("ldx", RegisterId.X, ResourceNode.X, binding.base(), binding.offset(), isZp, cpu, out);
        if (!accumulatorOnly && resources.contains(ResourceNode.Y))
            addLoadMemOffset("ldy", RegisterId.Y, ResourceNode.Y, binding.base(), binding.offset(), isZp, cpu, out);
        if (!accumulatorOnly && resources.contains(ResourceNode.Z))
            addLoadMemOffsetRaw("ldz", ResourceNode.Z, binding.base(), binding.offset(), isZp, cpu, out);

        if (writable) {
            addStoreMemOffset("sta", RegisterId.A, ResourceNode.A, binding.base(), binding.offset(), isZp, cpu, out);
            if (!accumulatorOnly && resources.contains(ResourceNode.X))
                addStoreMemOffset("stx", RegisterId.X, ResourceNode.X, binding.base(), binding.offset(), isZp, cpu, out);
            if (!accumulatorOnly && resources.contains(ResourceNode.Y))
                addStoreMemOffset("sty", RegisterId.Y, ResourceNode.Y, binding.base(), binding.offset(), isZp, cpu, out);
            // StoreZero only when the goal explicitly requires zero at this byte slot.
            if (goalRequiresZero) {
                addStoreZeroMemOffset(binding.base(), binding.offset(), isZp, cpu, out);
            }
        }
    }

    private static void addLoadMemOffset(
            String mnemonic, RegisterId reg, ResourceNode regNode,
            String binding, int offset, boolean zp, Cpu65xx cpu, List<FragmentEdge> out) {
        CpuOpcode op = cpu.getOpcode(mnemonic, CpuAddressingMode.ABS, zp);
        if (op == null) return;
        String encodedBinding = bindByteOffset(binding, offset);
        Addr addr = zp ? Addr.zpOff(binding, offset) : Addr.absOff(binding, offset);
        out.add(new FragmentEdge(
                s -> !(s.getMem(encodedBinding) instanceof ValueSlot.Unknown),
                s -> s.withRegister(regNode, s.getMem(encodedBinding)),
                List.of(new MicroOp.Load(reg, addr)),
                op.getBytes(), op.getCycles(), op.getClobber()));
    }

    private static void addLoadMemOffsetRaw(
            String mnemonic, ResourceNode regNode,
            String binding, int offset, boolean zp, Cpu65xx cpu, List<FragmentEdge> out) {
        CpuOpcode op = cpu.getOpcode(mnemonic, CpuAddressingMode.ABS, zp);
        if (op == null) return;
        String encodedBinding = bindByteOffset(binding, offset);
        String asm = mnemonic + " {" + binding + "}" + (offset == 0 ? "" : "+" + offset);
        out.add(new FragmentEdge(
                s -> !(s.getMem(encodedBinding) instanceof ValueSlot.Unknown),
                s -> s.withRegister(regNode, s.getMem(encodedBinding)),
                List.of(new MicroOp.RawAsm(asm)),
                op.getBytes(), op.getCycles(), op.getClobber()));
    }

    private static void addLoadImmOffset(
            String mnemonic, RegisterId reg, ResourceNode regNode,
            String binding, int offset, Cpu65xx cpu, List<FragmentEdge> out) {
        CpuOpcode op = cpu.getOpcode(mnemonic, CpuAddressingMode.IMM, false);
        if (op == null) return;
        String encodedBinding = bindByteOffset(binding, offset);
        out.add(new FragmentEdge(
                s -> true,
                s -> s.withRegister(regNode, s.getMem(encodedBinding)),
                List.of(new MicroOp.LoadImm(reg, formatImmediateOffset(binding, offset))),
                op.getBytes(), op.getCycles(), op.getClobber()));
    }

    private static void addLoadImmOffsetRaw(
            String mnemonic, ResourceNode regNode,
            String binding, int offset, Cpu65xx cpu, List<FragmentEdge> out) {
        CpuOpcode op = cpu.getOpcode(mnemonic, CpuAddressingMode.IMM, false);
        if (op == null) return;
        String encodedBinding = bindByteOffset(binding, offset);
        String asm = mnemonic + " " + formatImmediateOffset(binding, offset);
        out.add(new FragmentEdge(
                s -> true,
                s -> s.withRegister(regNode, s.getMem(encodedBinding)),
                List.of(new MicroOp.RawAsm(asm)),
                op.getBytes(), op.getCycles(), op.getClobber()));
    }

    private static void addStoreMemOffset(
            String mnemonic, RegisterId reg, ResourceNode regNode,
            String binding, int offset, boolean zp, Cpu65xx cpu, List<FragmentEdge> out) {
        CpuOpcode op = cpu.getOpcode(mnemonic, CpuAddressingMode.ABS, zp);
        if (op == null) return;
        String encodedBinding = bindByteOffset(binding, offset);
        Addr addr = zp ? Addr.zpOff(binding, offset) : Addr.absOff(binding, offset);
        out.add(new FragmentEdge(
                s -> !(s.get(regNode) instanceof ValueSlot.Unknown),
                s -> s.withMem(encodedBinding, s.get(regNode)),
                List.of(new MicroOp.Store(reg, addr)),
                op.getBytes(), op.getCycles(), op.getClobber()));
    }

    private static void addStoreZeroMemOffset(
            String binding, int offset, boolean zp, Cpu65xx cpu, List<FragmentEdge> out) {
        String encodedBinding = bindByteOffset(binding, offset);
        CpuOpcode stz = cpu.getOpcode("stz", CpuAddressingMode.ABS, zp);
        Addr addr = zp ? Addr.zpOff(binding, offset) : Addr.absOff(binding, offset);
        if (stz != null) {
            out.add(new FragmentEdge(
                    s -> true,
                    s -> s.withMem(encodedBinding, new ValueSlot.Binding("0")),
                    List.of(new MicroOp.StoreZero(addr)),
                    stz.getBytes(), stz.getCycles(), stz.getClobber()));
            return;
        }

        CpuOpcode ldaImm = cpu.getOpcode("lda", CpuAddressingMode.IMM, false);
        CpuOpcode sta = cpu.getOpcode("sta", CpuAddressingMode.ABS, zp);
        if (ldaImm == null || sta == null) return;
        CpuClobber clobber = new CpuClobber(ldaImm.getClobber(), sta.getClobber());
        out.add(new FragmentEdge(
                s -> true,
                s -> s.withRegister(ResourceNode.A, new ValueSlot.Binding("0"))
                        .withMem(encodedBinding, new ValueSlot.Binding("0")),
                List.of(new MicroOp.StoreZero(addr)),
                ldaImm.getBytes() + sta.getBytes(),
                ldaImm.getCycles() + sta.getCycles(),
                clobber));
    }

    // ======================================================================
    // ALU operations against X/Y via $ff scratch byte
    // ======================================================================

    private static void addAluScratchRegister(
            ResourceNode srcNode, String storeMnemonic,
            Cpu65xx cpu, List<FragmentEdge> out) {
        CpuOpcode store = cpu.getOpcode(storeMnemonic, CpuAddressingMode.ZP, true);
        if (store == null) return;
        for (AluOp aluOp : AluOp.values()) {
            String aluMnemonic = aluMnemonic(aluOp);
            CpuOpcode alu = cpu.getOpcode(aluMnemonic, CpuAddressingMode.ZP, true);
            if (alu == null) continue;
            CarryState carrySetup = aluOp.requiredCarry();
            CpuOpcode carry = null;
            MicroOp carryOp = null;
            if (carrySetup == CarryState.CLEAR) {
                carry = cpu.getOpcode("clc", CpuAddressingMode.NON, false);
                if (carry == null) continue;
                carryOp = new MicroOp.Clc();
            } else if (carrySetup == CarryState.SET) {
                carry = cpu.getOpcode("sec", CpuAddressingMode.NON, false);
                if (carry == null) continue;
                carryOp = new MicroOp.Sec();
            }
            CpuClobber combined = new CpuClobber(store.getClobber(), carry != null ? carry.getClobber() : CpuClobber.CLOBBER_NONE);
            combined = new CpuClobber(combined, alu.getClobber());
            java.util.ArrayList<MicroOp> ops = new java.util.ArrayList<>();
            ops.add(new MicroOp.RawAsm(storeMnemonic + " $ff"));
            if (carryOp != null) ops.add(carryOp);
            ops.add(new MicroOp.RawAsm(aluMnemonic + " $ff"));
            int bytes = store.getBytes() + (carry != null ? carry.getBytes() : 0) + alu.getBytes();
            double cycles = store.getCycles() + (carry != null ? carry.getCycles() : 0) + alu.getCycles();
            out.add(new FragmentEdge(
                    s -> canApplyAlu(s, s.get(srcNode)),
                    s -> s.withRegister(ResourceNode.A,
                                    new ValueSlot.Result(aluOp, s.get(ResourceNode.A), s.get(srcNode)))
                           .withCarry(CarryState.UNKNOWN),
                    ops,
                    bytes,
                    cycles,
                    combined));
        }
    }

    // ======================================================================
    // ALU operations: ADC/SBC/AND/ORA/EOR from accumulator on a memory binding
    // ======================================================================

    private static void addAluMem(
            String mnemonic, AluOp aluOp,
            String binding, boolean zp, Cpu65xx cpu, List<FragmentEdge> out) {
        CpuOpcode alu = cpu.getOpcode(mnemonic, CpuAddressingMode.ABS, zp);
        if (alu == null) return;
        Addr addr = zp ? Addr.zp(binding) : Addr.abs(binding);
        MicroOp microOp = buildAluMicroOp(aluOp, addr);
        CarryState required = aluOp.requiredCarry();
        ArrayList<MicroOp> ops = new ArrayList<>();
        int bytes = 0;
        double cycles = 0;
        CpuClobber clobber = CpuClobber.CLOBBER_NONE;
        if (required == CarryState.CLEAR) {
            CpuOpcode clc = cpu.getOpcode("clc", CpuAddressingMode.NON, false);
            if (clc == null) return;
            ops.add(new MicroOp.Clc());
            bytes += clc.getBytes();
            cycles += clc.getCycles();
            clobber = new CpuClobber(clobber, clc.getClobber());
        } else if (required == CarryState.SET) {
            CpuOpcode sec = cpu.getOpcode("sec", CpuAddressingMode.NON, false);
            if (sec == null) return;
            ops.add(new MicroOp.Sec());
            bytes += sec.getBytes();
            cycles += sec.getCycles();
            clobber = new CpuClobber(clobber, sec.getClobber());
        }
        ops.add(microOp);
        bytes += alu.getBytes();
        cycles += alu.getCycles();
        clobber = new CpuClobber(clobber, alu.getClobber());
        out.add(new FragmentEdge(
                s -> canApplyAlu(s, s.getMem(binding)),
                s -> s.withRegister(ResourceNode.A,
                                    new ValueSlot.Result(aluOp, s.get(ResourceNode.A), s.getMem(binding)))
                       .withCarry(CarryState.UNKNOWN),
                ops,
                bytes, cycles, clobber));
    }

    private static void addEncodedAluEdges(EncodedBinding encoded, Cpu65xx cpu, List<FragmentEdge> out) {
        switch (encoded.kind()) {
            case IDX_CONST_X:
                addAluSpecial("adc", AluOp.PLUS, bindIdxConstX(encoded.binding()), encoded.binding(), AddrType.ABS_IDX_X,
                        List.of(), true, cpu, out);
                addAluSpecial("sbc", AluOp.MINUS, bindIdxConstX(encoded.binding()), encoded.binding(), AddrType.ABS_IDX_X,
                        List.of(), true, cpu, out);
                addAluSpecial("and", AluOp.AND, bindIdxConstX(encoded.binding()), encoded.binding(), AddrType.ABS_IDX_X,
                        List.of(), true, cpu, out);
                addAluSpecial("ora", AluOp.OR, bindIdxConstX(encoded.binding()), encoded.binding(), AddrType.ABS_IDX_X,
                        List.of(), true, cpu, out);
                addAluSpecial("eor", AluOp.XOR, bindIdxConstX(encoded.binding()), encoded.binding(), AddrType.ABS_IDX_X,
                        List.of(), true, cpu, out);
                break;
            case IDX_CONST_Y:
                addAluSpecial("adc", AluOp.PLUS, bindIdxConstY(encoded.binding()), encoded.binding(), AddrType.ABS_IDX_Y,
                        List.of(), true, cpu, out);
                addAluSpecial("sbc", AluOp.MINUS, bindIdxConstY(encoded.binding()), encoded.binding(), AddrType.ABS_IDX_Y,
                        List.of(), true, cpu, out);
                addAluSpecial("and", AluOp.AND, bindIdxConstY(encoded.binding()), encoded.binding(), AddrType.ABS_IDX_Y,
                        List.of(), true, cpu, out);
                addAluSpecial("ora", AluOp.OR, bindIdxConstY(encoded.binding()), encoded.binding(), AddrType.ABS_IDX_Y,
                        List.of(), true, cpu, out);
                addAluSpecial("eor", AluOp.XOR, bindIdxConstY(encoded.binding()), encoded.binding(), AddrType.ABS_IDX_Y,
                        List.of(), true, cpu, out);
                break;
            case IDX_ZP_Y:
                addAluSpecial("adc", AluOp.PLUS, bindIdxZpY(encoded.binding()), encoded.binding(), AddrType.ZP_IND_Y,
                        List.of(), true, cpu, out);
                addAluSpecial("sbc", AluOp.MINUS, bindIdxZpY(encoded.binding()), encoded.binding(), AddrType.ZP_IND_Y,
                        List.of(), true, cpu, out);
                addAluSpecial("and", AluOp.AND, bindIdxZpY(encoded.binding()), encoded.binding(), AddrType.ZP_IND_Y,
                        List.of(), true, cpu, out);
                addAluSpecial("ora", AluOp.OR, bindIdxZpY(encoded.binding()), encoded.binding(), AddrType.ZP_IND_Y,
                        List.of(), true, cpu, out);
                addAluSpecial("eor", AluOp.XOR, bindIdxZpY(encoded.binding()), encoded.binding(), AddrType.ZP_IND_Y,
                        List.of(), true, cpu, out);
                break;
            case IDX_ZP_X:
                addAluSpecial("adc", AluOp.PLUS, bindIdxZpX(encoded.binding()), encoded.binding(), AddrType.ZP_IND_Y,
                        List.of(new PreambleOp("stx", CpuAddressingMode.ZP, new MicroOp.RawAsm("stx $ff")),
                                new PreambleOp("ldy", CpuAddressingMode.ZP, new MicroOp.RawAsm("ldy $ff"))),
                        true, cpu, out);
                addAluSpecial("sbc", AluOp.MINUS, bindIdxZpX(encoded.binding()), encoded.binding(), AddrType.ZP_IND_Y,
                        List.of(new PreambleOp("stx", CpuAddressingMode.ZP, new MicroOp.RawAsm("stx $ff")),
                                new PreambleOp("ldy", CpuAddressingMode.ZP, new MicroOp.RawAsm("ldy $ff"))),
                        true, cpu, out);
                addAluSpecial("and", AluOp.AND, bindIdxZpX(encoded.binding()), encoded.binding(), AddrType.ZP_IND_Y,
                        List.of(new PreambleOp("stx", CpuAddressingMode.ZP, new MicroOp.RawAsm("stx $ff")),
                                new PreambleOp("ldy", CpuAddressingMode.ZP, new MicroOp.RawAsm("ldy $ff"))),
                        true, cpu, out);
                addAluSpecial("ora", AluOp.OR, bindIdxZpX(encoded.binding()), encoded.binding(), AddrType.ZP_IND_Y,
                        List.of(new PreambleOp("stx", CpuAddressingMode.ZP, new MicroOp.RawAsm("stx $ff")),
                                new PreambleOp("ldy", CpuAddressingMode.ZP, new MicroOp.RawAsm("ldy $ff"))),
                        true, cpu, out);
                addAluSpecial("eor", AluOp.XOR, bindIdxZpX(encoded.binding()), encoded.binding(), AddrType.ZP_IND_Y,
                        List.of(new PreambleOp("stx", CpuAddressingMode.ZP, new MicroOp.RawAsm("stx $ff")),
                                new PreambleOp("ldy", CpuAddressingMode.ZP, new MicroOp.RawAsm("ldy $ff"))),
                        true, cpu, out);
                break;
            case DEREF_ZP:
                addAluSpecial("adc", AluOp.PLUS, bindDerefZp(encoded.binding()), encoded.binding(), AddrType.ZP_IND_Y,
                        List.of(new PreambleOp("ldy", CpuAddressingMode.IMM, new MicroOp.LoadImm(RegisterId.Y, "#0"))),
                        true, cpu, out);
                addAluSpecial("sbc", AluOp.MINUS, bindDerefZp(encoded.binding()), encoded.binding(), AddrType.ZP_IND_Y,
                        List.of(new PreambleOp("ldy", CpuAddressingMode.IMM, new MicroOp.LoadImm(RegisterId.Y, "#0"))),
                        true, cpu, out);
                addAluSpecial("and", AluOp.AND, bindDerefZp(encoded.binding()), encoded.binding(), AddrType.ZP_IND_Y,
                        List.of(new PreambleOp("ldy", CpuAddressingMode.IMM, new MicroOp.LoadImm(RegisterId.Y, "#0"))),
                        true, cpu, out);
                addAluSpecial("ora", AluOp.OR, bindDerefZp(encoded.binding()), encoded.binding(), AddrType.ZP_IND_Y,
                        List.of(new PreambleOp("ldy", CpuAddressingMode.IMM, new MicroOp.LoadImm(RegisterId.Y, "#0"))),
                        true, cpu, out);
                addAluSpecial("eor", AluOp.XOR, bindDerefZp(encoded.binding()), encoded.binding(), AddrType.ZP_IND_Y,
                        List.of(new PreambleOp("ldy", CpuAddressingMode.IMM, new MicroOp.LoadImm(RegisterId.Y, "#0"))),
                        true, cpu, out);
                break;
            case DEREF_MEM:
                addAluSpecial("adc", AluOp.PLUS, bindDerefMem(encoded.binding()), encoded.binding(), AddrType.ZP_IND_Y_LIT_FE,
                        List.of(
                                new PreambleOp("ldy", CpuAddressingMode.ABS, new MicroOp.Load(RegisterId.Y, Addr.abs(encoded.binding()))),
                                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $fe")),
                                new PreambleOp("ldy", CpuAddressingMode.ABS, new MicroOp.Load(RegisterId.Y, Addr.absOff(encoded.binding(), 1))),
                                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $ff")),
                                new PreambleOp("ldy", CpuAddressingMode.IMM, new MicroOp.LoadImm(RegisterId.Y, "#0"))),
                        true, cpu, out);
                addAluSpecial("sbc", AluOp.MINUS, bindDerefMem(encoded.binding()), encoded.binding(), AddrType.ZP_IND_Y_LIT_FE,
                        List.of(
                                new PreambleOp("ldy", CpuAddressingMode.ABS, new MicroOp.Load(RegisterId.Y, Addr.abs(encoded.binding()))),
                                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $fe")),
                                new PreambleOp("ldy", CpuAddressingMode.ABS, new MicroOp.Load(RegisterId.Y, Addr.absOff(encoded.binding(), 1))),
                                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $ff")),
                                new PreambleOp("ldy", CpuAddressingMode.IMM, new MicroOp.LoadImm(RegisterId.Y, "#0"))),
                        true, cpu, out);
                addAluSpecial("and", AluOp.AND, bindDerefMem(encoded.binding()), encoded.binding(), AddrType.ZP_IND_Y_LIT_FE,
                        List.of(
                                new PreambleOp("ldy", CpuAddressingMode.ABS, new MicroOp.Load(RegisterId.Y, Addr.abs(encoded.binding()))),
                                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $fe")),
                                new PreambleOp("ldy", CpuAddressingMode.ABS, new MicroOp.Load(RegisterId.Y, Addr.absOff(encoded.binding(), 1))),
                                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $ff")),
                                new PreambleOp("ldy", CpuAddressingMode.IMM, new MicroOp.LoadImm(RegisterId.Y, "#0"))),
                        true, cpu, out);
                addAluSpecial("ora", AluOp.OR, bindDerefMem(encoded.binding()), encoded.binding(), AddrType.ZP_IND_Y_LIT_FE,
                        List.of(
                                new PreambleOp("ldy", CpuAddressingMode.ABS, new MicroOp.Load(RegisterId.Y, Addr.abs(encoded.binding()))),
                                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $fe")),
                                new PreambleOp("ldy", CpuAddressingMode.ABS, new MicroOp.Load(RegisterId.Y, Addr.absOff(encoded.binding(), 1))),
                                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $ff")),
                                new PreambleOp("ldy", CpuAddressingMode.IMM, new MicroOp.LoadImm(RegisterId.Y, "#0"))),
                        true, cpu, out);
                addAluSpecial("eor", AluOp.XOR, bindDerefMem(encoded.binding()), encoded.binding(), AddrType.ZP_IND_Y_LIT_FE,
                        List.of(
                                new PreambleOp("ldy", CpuAddressingMode.ABS, new MicroOp.Load(RegisterId.Y, Addr.abs(encoded.binding()))),
                                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $fe")),
                                new PreambleOp("ldy", CpuAddressingMode.ABS, new MicroOp.Load(RegisterId.Y, Addr.absOff(encoded.binding(), 1))),
                                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $ff")),
                                new PreambleOp("ldy", CpuAddressingMode.IMM, new MicroOp.LoadImm(RegisterId.Y, "#0"))),
                        true, cpu, out);
                break;
            case DEREF_MEM_Y:
                addAluSpecial("adc", AluOp.PLUS, bindDerefMemY(encoded.binding()), encoded.binding(), AddrType.ZP_IND_Y_LIT_FE,
                        List.of(
                                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $fd")),
                                new PreambleOp("ldy", CpuAddressingMode.ABS, new MicroOp.Load(RegisterId.Y, Addr.abs(encoded.binding()))),
                                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $fe")),
                                new PreambleOp("ldy", CpuAddressingMode.ABS, new MicroOp.Load(RegisterId.Y, Addr.absOff(encoded.binding(), 1))),
                                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $ff")),
                                new PreambleOp("ldy", CpuAddressingMode.ZP, new MicroOp.RawAsm("ldy $fd"))),
                        true, cpu, out);
                addAluSpecial("sbc", AluOp.MINUS, bindDerefMemY(encoded.binding()), encoded.binding(), AddrType.ZP_IND_Y_LIT_FE,
                        List.of(
                                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $fd")),
                                new PreambleOp("ldy", CpuAddressingMode.ABS, new MicroOp.Load(RegisterId.Y, Addr.abs(encoded.binding()))),
                                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $fe")),
                                new PreambleOp("ldy", CpuAddressingMode.ABS, new MicroOp.Load(RegisterId.Y, Addr.absOff(encoded.binding(), 1))),
                                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $ff")),
                                new PreambleOp("ldy", CpuAddressingMode.ZP, new MicroOp.RawAsm("ldy $fd"))),
                        true, cpu, out);
                addAluSpecial("and", AluOp.AND, bindDerefMemY(encoded.binding()), encoded.binding(), AddrType.ZP_IND_Y_LIT_FE,
                        List.of(
                                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $fd")),
                                new PreambleOp("ldy", CpuAddressingMode.ABS, new MicroOp.Load(RegisterId.Y, Addr.abs(encoded.binding()))),
                                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $fe")),
                                new PreambleOp("ldy", CpuAddressingMode.ABS, new MicroOp.Load(RegisterId.Y, Addr.absOff(encoded.binding(), 1))),
                                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $ff")),
                                new PreambleOp("ldy", CpuAddressingMode.ZP, new MicroOp.RawAsm("ldy $fd"))),
                        true, cpu, out);
                addAluSpecial("ora", AluOp.OR, bindDerefMemY(encoded.binding()), encoded.binding(), AddrType.ZP_IND_Y_LIT_FE,
                        List.of(
                                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $fd")),
                                new PreambleOp("ldy", CpuAddressingMode.ABS, new MicroOp.Load(RegisterId.Y, Addr.abs(encoded.binding()))),
                                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $fe")),
                                new PreambleOp("ldy", CpuAddressingMode.ABS, new MicroOp.Load(RegisterId.Y, Addr.absOff(encoded.binding(), 1))),
                                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $ff")),
                                new PreambleOp("ldy", CpuAddressingMode.ZP, new MicroOp.RawAsm("ldy $fd"))),
                        true, cpu, out);
                addAluSpecial("eor", AluOp.XOR, bindDerefMemY(encoded.binding()), encoded.binding(), AddrType.ZP_IND_Y_LIT_FE,
                        List.of(
                                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $fd")),
                                new PreambleOp("ldy", CpuAddressingMode.ABS, new MicroOp.Load(RegisterId.Y, Addr.abs(encoded.binding()))),
                                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $fe")),
                                new PreambleOp("ldy", CpuAddressingMode.ABS, new MicroOp.Load(RegisterId.Y, Addr.absOff(encoded.binding(), 1))),
                                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $ff")),
                                new PreambleOp("ldy", CpuAddressingMode.ZP, new MicroOp.RawAsm("ldy $fd"))),
                        true, cpu, out);
                break;
        }
    }

    private static void addAluSpecial(
            String mnemonic, AluOp aluOp,
            String encodedBinding, String binding, AddrType addrType,
            List<PreambleOp> preamble,
            boolean embedCarry,
            Cpu65xx cpu, List<FragmentEdge> out) {
        CpuOpcode alu = cpu.getOpcode(mnemonic, addrType.mode, false);
        if (alu == null) return;
        ArrayList<MicroOp> ops = new ArrayList<>();
        int bytes = 0;
        double cycles = 0;
        CpuClobber clobber = CpuClobber.CLOBBER_NONE;
        for (PreambleOp p : preamble) {
            CpuOpcode op = cpu.getOpcode(p.mnemonic(), p.mode(), false);
            if (op == null) return;
            ops.add(p.microOp());
            bytes += op.getBytes();
            cycles += op.getCycles();
            clobber = new CpuClobber(clobber, op.getClobber());
        }
        CarryState required = aluOp.requiredCarry();
        if (embedCarry && required == CarryState.CLEAR) {
            CpuOpcode clc = cpu.getOpcode("clc", CpuAddressingMode.NON, false);
            if (clc == null) return;
            ops.add(new MicroOp.Clc());
            bytes += clc.getBytes();
            cycles += clc.getCycles();
            clobber = new CpuClobber(clobber, clc.getClobber());
        } else if (embedCarry && required == CarryState.SET) {
            CpuOpcode sec = cpu.getOpcode("sec", CpuAddressingMode.NON, false);
            if (sec == null) return;
            ops.add(new MicroOp.Sec());
            bytes += sec.getBytes();
            cycles += sec.getCycles();
            clobber = new CpuClobber(clobber, sec.getClobber());
        }
        ops.add(buildAluMicroOp(aluOp, addrType.addr(binding)));
        bytes += alu.getBytes();
        cycles += alu.getCycles();
        clobber = new CpuClobber(clobber, alu.getClobber());
        out.add(new FragmentEdge(
                s -> canApplyAlu(s, s.getMem(encodedBinding))
                        && (required == null || (embedCarry ? true : s.carry() == required)),
                s -> s.withRegister(ResourceNode.A,
                                new ValueSlot.Result(aluOp, s.get(ResourceNode.A), s.getMem(encodedBinding)))
                        .withCarry(CarryState.UNKNOWN),
                ops,
                bytes,
                cycles,
                clobber));
    }

    private static void addAluImm(
            String mnemonic, AluOp aluOp,
            String binding, Cpu65xx cpu, List<FragmentEdge> out) {
        CpuOpcode alu = cpu.getOpcode(mnemonic, CpuAddressingMode.IMM, false);
        if (alu == null) return;
        Addr addr = Addr.imm(formatImmediate(binding));
        MicroOp microOp = buildAluMicroOp(aluOp, addr);
        CarryState required = aluOp.requiredCarry();
        ArrayList<MicroOp> ops = new ArrayList<>();
        int bytes = 0;
        double cycles = 0;
        CpuClobber clobber = CpuClobber.CLOBBER_NONE;
        if (required == CarryState.CLEAR) {
            CpuOpcode clc = cpu.getOpcode("clc", CpuAddressingMode.NON, false);
            if (clc == null) return;
            ops.add(new MicroOp.Clc());
            bytes += clc.getBytes();
            cycles += clc.getCycles();
            clobber = new CpuClobber(clobber, clc.getClobber());
        } else if (required == CarryState.SET) {
            CpuOpcode sec = cpu.getOpcode("sec", CpuAddressingMode.NON, false);
            if (sec == null) return;
            ops.add(new MicroOp.Sec());
            bytes += sec.getBytes();
            cycles += sec.getCycles();
            clobber = new CpuClobber(clobber, sec.getClobber());
        }
        ops.add(microOp);
        bytes += alu.getBytes();
        cycles += alu.getCycles();
        clobber = new CpuClobber(clobber, alu.getClobber());
        out.add(new FragmentEdge(
                s -> canApplyAlu(s, s.getMem(binding)),
                s -> s.withRegister(ResourceNode.A,
                                    new ValueSlot.Result(aluOp, s.get(ResourceNode.A), s.getMem(binding)))
                       .withCarry(CarryState.UNKNOWN),
                ops,
                bytes, cycles, clobber));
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

    private static boolean canApplyAlu(MachineState state, ValueSlot right) {
        ValueSlot left = state.get(ResourceNode.A);
        if (left instanceof ValueSlot.Unknown) return false;
        if (right instanceof ValueSlot.Unknown) return false;
        return !(left instanceof ValueSlot.Result);
    }

    private static String aluMnemonic(AluOp aluOp) {
        switch (aluOp) {
            case PLUS:  return "adc";
            case MINUS: return "sbc";
            case AND:   return "and";
            case OR:    return "ora";
            case XOR:   return "eor";
            default: throw new IllegalArgumentException("Unknown AluOp: " + aluOp);
        }
    }

    // ======================================================================
    // Helpers
    // ======================================================================

    private enum BindingKind {
        IDX_CONST_X,
        IDX_CONST_Y,
        IDX_ZP_X,
        IDX_ZP_Y,
        DEREF_ZP,
        DEREF_MEM,
        DEREF_MEM_Y
    }

    private record EncodedBinding(BindingKind kind, String binding) {}

    private record ByteOffsetBinding(String base, int offset) {}

    private record PreambleOp(String mnemonic, CpuAddressingMode mode, MicroOp microOp) {}

    private enum AddrType {
        ABS_IDX_X(CpuAddressingMode.ABX) {
            @Override
            Addr addr(String binding) { return new Addr.AbsIdxX(binding); }
        },
        ABS_IDX_Y(CpuAddressingMode.ABY) {
            @Override
            Addr addr(String binding) { return new Addr.AbsIdxY(binding); }
        },
        ZP_IND_Y(CpuAddressingMode.IZY) {
            @Override
            Addr addr(String binding) { return new Addr.ZpIndY(binding); }
        },
        ZP_IND_Y_LIT_FE(CpuAddressingMode.IZY) {
            @Override
            Addr addr(String binding) { return new Addr.ZpIndYLit("$fe"); }
        };

        private final CpuAddressingMode mode;

        AddrType(CpuAddressingMode mode) {
            this.mode = mode;
        }

        abstract Addr addr(String binding);
    }

    private static String firstUnsatisfiedGoalMemBinding(MachineState state, MachineState goalState) {
        for (String binding : goalState.memSlotKeys()) {
            if (!state.getMem(binding).matches(goalState.getMem(binding))) {
                return binding;
            }
        }
        return null;
    }

    private static boolean isActiveMultiByteBinding(String binding, String activeGoalBinding, ValueSlot activeGoalValue) {
        if (activeGoalBinding == null) return true;
        if (binding.equals(activeGoalBinding)) return true;
        if (activeGoalValue instanceof ValueSlot.Binding) {
            return binding.equals(((ValueSlot.Binding) activeGoalValue).name());
        }
        return false;
    }

    private static EncodedBinding decodeBinding(String binding) {
        if (binding.startsWith(BIND_IDX_CONST_X)) return new EncodedBinding(BindingKind.IDX_CONST_X, binding.substring(BIND_IDX_CONST_X.length()));
        if (binding.startsWith(BIND_IDX_CONST_Y)) return new EncodedBinding(BindingKind.IDX_CONST_Y, binding.substring(BIND_IDX_CONST_Y.length()));
        if (binding.startsWith(BIND_IDX_ZP_X)) return new EncodedBinding(BindingKind.IDX_ZP_X, binding.substring(BIND_IDX_ZP_X.length()));
        if (binding.startsWith(BIND_IDX_ZP_Y)) return new EncodedBinding(BindingKind.IDX_ZP_Y, binding.substring(BIND_IDX_ZP_Y.length()));
        if (binding.startsWith(BIND_DEREF_ZP)) return new EncodedBinding(BindingKind.DEREF_ZP, binding.substring(BIND_DEREF_ZP.length()));
        if (binding.startsWith(BIND_DEREF_MEM)) return new EncodedBinding(BindingKind.DEREF_MEM, binding.substring(BIND_DEREF_MEM.length()));
        if (binding.startsWith(BIND_DEREF_MEM_Y)) return new EncodedBinding(BindingKind.DEREF_MEM_Y, binding.substring(BIND_DEREF_MEM_Y.length()));
        return null;
    }

    private static ByteOffsetBinding decodeByteOffsetBinding(String binding) {
        if (!binding.startsWith(BIND_BYTE_OFF)) return null;
        int sep = binding.lastIndexOf(':');
        if (sep <= BIND_BYTE_OFF.length()) return null;
        String base = binding.substring(BIND_BYTE_OFF.length(), sep);
        int offset = Integer.parseInt(binding.substring(sep + 1));
        return new ByteOffsetBinding(base, offset);
    }

    /** Returns {@code true} if the binding represents a constant (immediate) value. */
    static boolean isConstantBinding(String binding) {
        if (binding == null || binding.isEmpty()) return false;
        char first = binding.charAt(0);
        return first == 'c' || Character.isDigit(first) || first == '-' || first == '+';
    }

    private static String formatImmediate(String binding) {
        if (binding != null && !binding.isEmpty() && binding.charAt(0) == 'c') {
            return "#{" + binding + "}";
        }
        return "#" + binding;
    }

    private static String formatImmediateOffset(String binding, int offset) {
        if (binding != null && !binding.isEmpty() && binding.charAt(0) == 'c') {
            return switch (offset) {
                case 0 -> "#<{" + binding + "}";
                case 1 -> "#>{" + binding + "}";
                case 2 -> "#<{" + binding + "}>>$10";
                case 3 -> "#>{" + binding + "}>>$10";
                default -> throw new IllegalArgumentException("Unsupported constant byte offset " + offset + " for binding " + binding);
            };
        }
        return offset == 0 ? formatImmediate(binding) : ("#" + binding + "+" + offset);
    }
}
