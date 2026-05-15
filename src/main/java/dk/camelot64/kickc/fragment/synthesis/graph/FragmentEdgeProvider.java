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

        // Pre-compute goal analysis once — used throughout to prune irrelevant edges.
        GoalAnalysis analysis = new GoalAnalysis(goal);

        // Restrict stores to goal-destination bindings only, for all goal kinds:
        //  • MULTI_BYTE_ASSIGN: goal state mem slots are the byte-offset destinations.
        //  • All others:        goal state mem slots are the actual assignment destinations.
        // This prevents the solver from polluting source bindings with wrong values, which
        // would otherwise cause exponential state-space explosion for multi-binding goals.
        final java.util.Set<String> writableBindings =
                isMultiByteAssign
                        ? goal.goalState().memSlotKeys()
                        : analysis.writableMemBindings;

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
        //
        // Directional filter: "register ← A" transfers (TAX, TAY, TAZ, TAB) are only
        // emitted when the destination register is either a goal destination OR when the
        // goal needs indexed loads (X/Y may then be needed as index registers at runtime).
        //
        // "A ← register" transfers (TXA, TYA, TZA, TBA) are always emitted because A is
        // the accumulator and almost always appears on the path to any goal.
        //
        // Without this filter, TAX from a state where A holds a binding value creates
        // X = binding, which then enables scratch-ALU edges (stx $ff + sbc $ff) that
        // produce Result(op, aval, aval) — a value that can never satisfy goals whose
        // right operand is a named binding.  For the derefMem/derefMemY tests this cut
        // the search from ~4 000 ms to < 5 ms.
        // ----------------------------------------------------------------
        if (!isMultiByteAssign) {
            addTransfer("txa", RegisterId.X, ResourceNode.X, RegisterId.A, ResourceNode.A, cpu, out);
            addTransfer("tya", RegisterId.Y, ResourceNode.Y, RegisterId.A, ResourceNode.A, cpu, out);
            // TAX (A→X): only when X is a goal destination or a computed index is needed
            if (analysis.goalDestRegisters.contains(ResourceNode.X) || analysis.needsComputedIndex)
                addTransfer("tax", RegisterId.A, ResourceNode.A, RegisterId.X, ResourceNode.X, cpu, out);
            // TAY (A→Y): only when Y is a goal destination or a computed index is needed
            if (analysis.goalDestRegisters.contains(ResourceNode.Y) || analysis.needsComputedIndex)
                addTransfer("tay", RegisterId.A, ResourceNode.A, RegisterId.Y, ResourceNode.Y, cpu, out);
            if (resources.contains(ResourceNode.Z)) {
                addTransferRaw("tza", ResourceNode.Z, ResourceNode.A, cpu, out);
                // TAZ (A→Z): only when Z is a goal destination
                if (analysis.goalDestRegisters.contains(ResourceNode.Z))
                    addTransferRaw("taz", ResourceNode.A, ResourceNode.Z, cpu, out);
            }
            if (resources.contains(ResourceNode.B)) {
                addTransferRaw("tba", ResourceNode.B, ResourceNode.A, cpu, out);
                // TAB (A→B): only when B is a goal destination
                if (analysis.goalDestRegisters.contains(ResourceNode.B))
                    addTransferRaw("tab", ResourceNode.A, ResourceNode.B, cpu, out);
            }
        }

        // ----------------------------------------------------------------
        // 1b. ASL accumulator (A = A + A, i.e. A << 1) — self-op for PLUS
        // ----------------------------------------------------------------
        if (allowAlu) {
            addAslAcc(cpu, out);
        }

        // ----------------------------------------------------------------
        // 1c. Shift / rotate on accumulator — only when the goal actually
        //     contains Shifted nodes (early-exit gate based on goal analysis).
        //     The per-edge precondition inside addShiftAcc further constrains
        //     to states where the specific operand+op is needed.
        // ----------------------------------------------------------------
        if (!isMultiByteAssign && analysis.needsShifts) {
            MachineState goalState = goal.goalState();
            addShiftAcc(ShiftOp.ASL, cpu, goalState, out);
            addShiftAcc(ShiftOp.LSR, cpu, goalState, out);
            addShiftAcc(ShiftOp.ROL, cpu, goalState, out);
            addShiftAcc(ShiftOp.ROR, cpu, goalState, out);
        }

        // ----------------------------------------------------------------
        // 2. Scratch transfers (X↔Y via $ff when no direct instruction)
        //
        // Apply the same directional filter as for TAX/TAY: only emit the scratch
        // transfer if the destination register is a goal destination or may be used
        // as an index register for an IndexedLoad goal.
        // ----------------------------------------------------------------
        if (!isMultiByteAssign && resources.contains(ResourceNode.X) && resources.contains(ResourceNode.Y)) {
            // X→Y scratch (stx $ff + ldy $ff): only when Y is needed
            if (analysis.goalDestRegisters.contains(ResourceNode.Y) || analysis.needsComputedIndex)
                addScratchTransfer(ResourceNode.X, ResourceNode.Y, "stx", "ldy", cpu, out);
            // Y→X scratch (sty $ff + ldx $ff): only when X is needed
            if (analysis.goalDestRegisters.contains(ResourceNode.X) || analysis.needsComputedIndex)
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
            boolean isWritable = writableBindings.contains(binding);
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
                if (!isMultiByteAssign)
                    addEncodedLoadEdges(encoded, resources, cpu, out);
                if (allowAlu)
                    addEncodedAluEdges(encoded, resources, cpu, out);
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
                // Indexed load: lda {c1},x and lda {c1},y — only when the goal tree contains
                // IndexedLoad nodes (early-exit gate from goal analysis).
                if (!isMultiByteAssign && analysis.needsIndexedLoads) {
                    addIndexedLoadEdges(binding, true, false, resources, cpu, goal.goalState(), out);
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
                    // Stores from registers — only allowed to writable (destination) bindings.
                    // The writableBindings set restricts this to goal-destination bindings for
                    // ALL goal kinds (not just MULTI_BYTE_ASSIGN) — preventing the solver from
                    // overwriting source bindings with computed values.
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
                // Shift / rotate on memory binding — only when the goal needs Shifted values.
                // The inner per-edge precondition further checks which specific (op, operand)
                // pairs are relevant, but the outer gate avoids even building those edges for
                // goals (e.g. pure BYTE_ALU) that can never need a memory shift.
                if (!isMultiByteAssign && analysis.needsShifts) {
                    addShiftMem(ShiftOp.ASL, binding, isZp, cpu, goal.goalState(), out);
                    addShiftMem(ShiftOp.LSR, binding, isZp, cpu, goal.goalState(), out);
                    addShiftMem(ShiftOp.ROL, binding, isZp, cpu, goal.goalState(), out);
                    addShiftMem(ShiftOp.ROR, binding, isZp, cpu, goal.goalState(), out);
                }
                // Indexed load: lda {m},x / lda {m},y / lda ({z}),y — only when the goal
                // tree contains IndexedLoad nodes (early-exit gate from goal analysis).
                // The inner per-edge precondition checks containsSubterm to prevent infinite
                // nesting, but the outer gate avoids generating any of these edges at all
                // for goals that have no indexed-load structure in their value tree.
                if (!isMultiByteAssign && analysis.needsIndexedLoads) {
                    addIndexedLoadEdges(binding, false, isZp, resources, cpu, goal.goalState(), out);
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

    private static void addEncodedLoadEdges(
            EncodedBinding encoded,
            ResourceSet resources,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        if (!hasResources(resources, encoded.spec().requiredResources())) return;
        java.util.List<PreambleOp> preamble = encoded.spec().preambleFactory().apply(encoded.binding());
        for (LoadClassSpec loadSpec : encoded.spec().loads()) {
            if (loadSpec.requiredResource() != null && !resources.contains(loadSpec.requiredResource())) continue;
            addPreambledLoadEdge(loadSpec, encoded, preamble, cpu, out);
        }
    }

    private static void addEncodedAluEdges(
            EncodedBinding encoded,
            ResourceSet resources,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        if (!hasResources(resources, encoded.spec().requiredResources())) return;
        java.util.List<PreambleOp> preamble = encoded.spec().preambleFactory().apply(encoded.binding());
        for (AluClassSpec aluSpec : ALU_CLASS_SPECS) {
            addPreambledAluEdge(aluSpec, encoded, preamble, cpu, out);
        }
    }

    private static void addPreambledLoadEdge(
            LoadClassSpec loadSpec,
            EncodedBinding encoded,
            java.util.List<PreambleOp> preamble,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        CpuOpcode load = cpu.getOpcode(loadSpec.mnemonic(), encoded.spec().addrType().mode, false);
        if (load == null) return;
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
        ops.add(new MicroOp.Load(loadSpec.reg(), encoded.spec().addrType().addr(encoded.binding())));
        bytes += load.getBytes();
        cycles += load.getCycles();
        clobber = new CpuClobber(clobber, load.getClobber());
        out.add(new FragmentEdge(
                s -> !(s.getMem(encoded.encodedBinding()) instanceof ValueSlot.Unknown),
                s -> s.withRegister(loadSpec.destNode(), s.getMem(encoded.encodedBinding())),
                ops,
                bytes,
                cycles,
                clobber));
    }

    private static void addPreambledAluEdge(
            AluClassSpec aluSpec,
            EncodedBinding encoded,
            java.util.List<PreambleOp> preamble,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        CpuOpcode alu = cpu.getOpcode(aluSpec.mnemonic(), encoded.spec().addrType().mode, false);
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
        CarryState required = aluSpec.aluOp().requiredCarry();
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
        ops.add(buildAluMicroOp(aluSpec.aluOp(), encoded.spec().addrType().addr(encoded.binding())));
        bytes += alu.getBytes();
        cycles += alu.getCycles();
        clobber = new CpuClobber(clobber, alu.getClobber());
        out.add(new FragmentEdge(
                s -> canApplyAlu(s, s.getMem(encoded.encodedBinding())),
                s -> s.withRegister(ResourceNode.A,
                                new ValueSlot.Result(aluSpec.aluOp(), s.get(ResourceNode.A), s.getMem(encoded.encodedBinding())))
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

    private record EncodedBinding(EncodedBindingSpec spec, String binding) {
        String encodedBinding() {
            return spec.prefix() + binding;
        }
    }

    private record ByteOffsetBinding(String base, int offset) {}

    private record PreambleOp(String mnemonic, CpuAddressingMode mode, MicroOp microOp) {}

    private record LoadClassSpec(
            String mnemonic,
            RegisterId reg,
            ResourceNode destNode,
            ResourceNode requiredResource) {}

    private record AluClassSpec(String mnemonic, AluOp aluOp) {}

    private record EncodedBindingSpec(
            String prefix,
            AddrType addrType,
            java.util.function.Function<String, java.util.List<PreambleOp>> preambleFactory,
            java.util.Set<ResourceNode> requiredResources,
            java.util.List<LoadClassSpec> loads) {}

    private static final java.util.List<AluClassSpec> ALU_CLASS_SPECS = java.util.List.of(
            new AluClassSpec("adc", AluOp.PLUS),
            new AluClassSpec("sbc", AluOp.MINUS),
            new AluClassSpec("and", AluOp.AND),
            new AluClassSpec("ora", AluOp.OR),
            new AluClassSpec("eor", AluOp.XOR));

    private static final java.util.List<EncodedBindingSpec> ENCODED_BINDING_SPECS = java.util.List.of(
            new EncodedBindingSpec(
                    BIND_IDX_CONST_X,
                    AddrType.ABS_IDX_X,
                    FragmentEdgeProvider::noPreamble,
                    java.util.Set.of(),
                    java.util.List.of(
                            new LoadClassSpec("lda", RegisterId.A, ResourceNode.A, null),
                            new LoadClassSpec("ldy", RegisterId.Y, ResourceNode.Y, ResourceNode.Y))),
            new EncodedBindingSpec(
                    BIND_IDX_CONST_Y,
                    AddrType.ABS_IDX_Y,
                    FragmentEdgeProvider::noPreamble,
                    java.util.Set.of(),
                    java.util.List.of(
                            new LoadClassSpec("lda", RegisterId.A, ResourceNode.A, null),
                            new LoadClassSpec("ldx", RegisterId.X, ResourceNode.X, ResourceNode.X))),
            new EncodedBindingSpec(
                    BIND_IDX_ZP_Y,
                    AddrType.ZP_IND_Y,
                    FragmentEdgeProvider::noPreamble,
                    java.util.Set.of(),
                    java.util.List.of(new LoadClassSpec("lda", RegisterId.A, ResourceNode.A, null))),
            new EncodedBindingSpec(
                    BIND_IDX_ZP_X,
                    AddrType.ZP_IND_Y,
                    FragmentEdgeProvider::idxZpXPreamble,
                    java.util.Set.of(ResourceNode.X, ResourceNode.Y),
                    java.util.List.of(new LoadClassSpec("lda", RegisterId.A, ResourceNode.A, null))),
            new EncodedBindingSpec(
                    BIND_DEREF_ZP,
                    AddrType.ZP_IND_Y,
                    FragmentEdgeProvider::derefZpPreamble,
                    java.util.Set.of(ResourceNode.Y),
                    java.util.List.of(new LoadClassSpec("lda", RegisterId.A, ResourceNode.A, null))),
            new EncodedBindingSpec(
                    BIND_DEREF_MEM,
                    AddrType.ZP_IND_Y_LIT_FE,
                    FragmentEdgeProvider::derefMemPreamble,
                    java.util.Set.of(ResourceNode.Y),
                    java.util.List.of(new LoadClassSpec("lda", RegisterId.A, ResourceNode.A, null))),
            new EncodedBindingSpec(
                    BIND_DEREF_MEM_Y,
                    AddrType.ZP_IND_Y_LIT_FE,
                    FragmentEdgeProvider::derefMemYPreamble,
                    java.util.Set.of(ResourceNode.Y),
                    java.util.List.of(new LoadClassSpec("lda", RegisterId.A, ResourceNode.A, null))));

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
        for (EncodedBindingSpec spec : ENCODED_BINDING_SPECS) {
            if (binding.startsWith(spec.prefix())) {
                return new EncodedBinding(spec, binding.substring(spec.prefix().length()));
            }
        }
        return null;
    }

    private static boolean hasResources(ResourceSet resources, java.util.Set<ResourceNode> requiredResources) {
        for (ResourceNode requiredResource : requiredResources) {
            if (!resources.contains(requiredResource)) return false;
        }
        return true;
    }

    private static java.util.List<PreambleOp> noPreamble(String binding) {
        return java.util.List.of();
    }

    private static java.util.List<PreambleOp> idxZpXPreamble(String binding) {
        return java.util.List.of(
                new PreambleOp("stx", CpuAddressingMode.ZP, new MicroOp.RawAsm("stx $ff")),
                new PreambleOp("ldy", CpuAddressingMode.ZP, new MicroOp.RawAsm("ldy $ff")));
    }

    private static java.util.List<PreambleOp> derefZpPreamble(String binding) {
        return java.util.List.of(
                new PreambleOp("ldy", CpuAddressingMode.IMM, new MicroOp.LoadImm(RegisterId.Y, "#0")));
    }

    private static java.util.List<PreambleOp> derefMemPreamble(String binding) {
        return java.util.List.of(
                new PreambleOp("ldy", CpuAddressingMode.ABS, new MicroOp.Load(RegisterId.Y, Addr.abs(binding))),
                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $fe")),
                new PreambleOp("ldy", CpuAddressingMode.ABS, new MicroOp.Load(RegisterId.Y, Addr.absOff(binding, 1))),
                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $ff")),
                new PreambleOp("ldy", CpuAddressingMode.IMM, new MicroOp.LoadImm(RegisterId.Y, "#0")));
    }

    private static java.util.List<PreambleOp> derefMemYPreamble(String binding) {
        return java.util.List.of(
                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $fd")),
                new PreambleOp("ldy", CpuAddressingMode.ABS, new MicroOp.Load(RegisterId.Y, Addr.abs(binding))),
                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $fe")),
                new PreambleOp("ldy", CpuAddressingMode.ABS, new MicroOp.Load(RegisterId.Y, Addr.absOff(binding, 1))),
                new PreambleOp("sty", CpuAddressingMode.ZP, new MicroOp.RawAsm("sty $ff")),
                new PreambleOp("ldy", CpuAddressingMode.ZP, new MicroOp.RawAsm("ldy $fd")));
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

    // ======================================================================
    // Shift / rotate edges
    // ======================================================================

    /**
     * Accumulator shift/rotate edge.
     *
     * <p>The state transition accumulates the shift count inside {@link ValueSlot.Shifted}:
     * if A already holds {@code Shifted(op, k, v)}, the next application of the same op
     * yields {@code Shifted(op, k+1, v)}.  This lets A* reach e.g. {@code Shifted(ROL, 6, v)}
     * by taking 6 successive {@code rol} edges without any hand-written compound pattern.
     */
    private static void addShiftAcc(ShiftOp shiftOp, Cpu65xx cpu, MachineState goalState,
                                       List<FragmentEdge> out) {
        CpuOpcode op = cpu.getOpcode(shiftOp.instruction(), CpuAddressingMode.NON, false);
        if (op == null) return;
        MicroOp microOp = shiftMicroOp(shiftOp, dk.camelot64.kickc.fragment.microop.Addr.acc());
        out.add(new FragmentEdge(
                s -> {
                    ValueSlot aVal = s.get(ResourceNode.A);
                    if (aVal instanceof ValueSlot.Unknown) return false;
                    // Relevance filter: only shift if the goal needs Shifted(op, k, operand)
                    // for operand = base of the current accumulator value.
                    ValueSlot operand = (aVal instanceof ValueSlot.Shifted sh && sh.op() == shiftOp)
                            ? sh.operand() : aVal;
                    return goalState.containsMatchingShifted(shiftOp, operand);
                },
                s -> {
                    ValueSlot aVal = s.get(ResourceNode.A);
                    ValueSlot newVal;
                    if (aVal instanceof ValueSlot.Shifted) {
                        ValueSlot.Shifted sh = (ValueSlot.Shifted) aVal;
                        if (sh.op() == shiftOp) {
                            newVal = new ValueSlot.Shifted(shiftOp, sh.count() + 1, sh.operand());
                        } else {
                            newVal = new ValueSlot.Shifted(shiftOp, 1, aVal);
                        }
                    } else {
                        newVal = new ValueSlot.Shifted(shiftOp, 1, aVal);
                    }
                    return s.withRegister(ResourceNode.A, newVal).withCarry(CarryState.UNKNOWN);
                },
                List.of(microOp),
                op.getBytes(), op.getCycles(), op.getClobber()));
    }

    /**
     * Memory shift/rotate edge — shifts the value at {@code binding} in-place.
     *
     * <p>Analogous to {@link #addShiftAcc}: accumulates count in {@link ValueSlot.Shifted}.
     */
    private static void addShiftMem(ShiftOp shiftOp, String binding, boolean zp,
                                    Cpu65xx cpu, MachineState goalState, List<FragmentEdge> out) {
        CpuOpcode op = cpu.getOpcode(shiftOp.instruction(), CpuAddressingMode.ABS, zp);
        if (op == null) return;
        dk.camelot64.kickc.fragment.microop.Addr addr =
                zp ? dk.camelot64.kickc.fragment.microop.Addr.zp(binding)
                   : dk.camelot64.kickc.fragment.microop.Addr.abs(binding);
        MicroOp microOp = shiftMicroOp(shiftOp, addr);
        out.add(new FragmentEdge(
                s -> {
                    ValueSlot memVal = s.getMem(binding);
                    if (memVal instanceof ValueSlot.Unknown) return false;
                    ValueSlot operand = (memVal instanceof ValueSlot.Shifted sh && sh.op() == shiftOp)
                            ? sh.operand() : memVal;
                    return goalState.containsMatchingShifted(shiftOp, operand);
                },
                s -> {
                    ValueSlot memVal = s.getMem(binding);
                    ValueSlot newVal;
                    if (memVal instanceof ValueSlot.Shifted) {
                        ValueSlot.Shifted sh = (ValueSlot.Shifted) memVal;
                        if (sh.op() == shiftOp) {
                            newVal = new ValueSlot.Shifted(shiftOp, sh.count() + 1, sh.operand());
                        } else {
                            newVal = new ValueSlot.Shifted(shiftOp, 1, memVal);
                        }
                    } else {
                        newVal = new ValueSlot.Shifted(shiftOp, 1, memVal);
                    }
                    return s.withMem(binding, newVal).withCarry(CarryState.UNKNOWN);
                },
                List.of(microOp),
                op.getBytes(), op.getCycles(), op.getClobber()));
    }

    /** Builds the correct {@link MicroOp} for a shift/rotate on the given {@link dk.camelot64.kickc.fragment.microop.Addr}. */
    private static MicroOp shiftMicroOp(ShiftOp shiftOp, dk.camelot64.kickc.fragment.microop.Addr addr) {
        switch (shiftOp) {
            case ASL: return new MicroOp.Asl(addr);
            case LSR: return new MicroOp.Lsr(addr);
            case ROL: return new MicroOp.Rol(addr);
            case ROR: return new MicroOp.Ror(addr);
            default: throw new IllegalArgumentException("Unknown ShiftOp: " + shiftOp);
        }
    }

    // ======================================================================
    // Primitive indexed-load edges — produce ValueSlot.IndexedLoad goal values
    // ======================================================================

    /**
     * Adds primitive indexed-load edges for one binding.  These edges produce
     * {@link ValueSlot.IndexedLoad} values rather than opaque {@link ValueSlot.Binding} names,
     * so the A* solver can compose nested deref patterns automatically.
     *
     * <ul>
     *   <li>{@code lda {b},x} — absolute indexed by X (ABS,X)</li>
     *   <li>{@code lda {b},y} — absolute indexed by Y (ABS,Y)</li>
     *   <li>{@code lda ({b}),y} — ZP indirect post-indexed by Y (only when {@code isZp=true})</li>
     * </ul>
     *
     * <p>A relevance filter (checked inside each edge precondition at runtime) ensures that
     * an edge only fires when the resulting {@code IndexedLoad(base, idx)} is actually needed
     * somewhere in {@code goalState} — preventing infinite nesting in the A* state space.
     *
     * @param binding   the binding name (may be a constant like {@code "c1"} or memory like {@code "m1"/"z1"})
     * @param isConst   {@code true} when the binding is a constant address (always known)
     * @param isZp      {@code true} when the binding is a zero-page binding
     * @param goalState the goal {@link MachineState} used for the relevance filter
     */
    private static void addIndexedLoadEdges(String binding, boolean isConst, boolean isZp,
                                            ResourceSet resources, Cpu65xx cpu,
                                            MachineState goalState,
                                            List<FragmentEdge> out) {

        // ---- lda {binding},x (ABS,X) ----
        if (resources.contains(ResourceNode.X)) {
            CpuOpcode opAbsX = cpu.getOpcode("lda", CpuAddressingMode.ABX, false);
            if (opAbsX != null) {
                Addr addrX = new Addr.AbsIdxX(binding);
                out.add(new FragmentEdge(
                        s -> {
                            if (s.get(ResourceNode.X) instanceof ValueSlot.Unknown) return false;
                            if (!isConst && s.getMem(binding) instanceof ValueSlot.Unknown) return false;
                            ValueSlot base = isConst ? new ValueSlot.Binding(binding) : s.getMem(binding);
                            return goalState.containsSubterm(
                                    new ValueSlot.IndexedLoad(base, s.get(ResourceNode.X)));
                        },
                        s -> {
                            ValueSlot base = isConst ? new ValueSlot.Binding(binding) : s.getMem(binding);
                            return s.withRegister(ResourceNode.A,
                                    new ValueSlot.IndexedLoad(base, s.get(ResourceNode.X)));
                        },
                        List.of(new MicroOp.Load(RegisterId.A, addrX)),
                        opAbsX.getBytes(), opAbsX.getCycles(), opAbsX.getClobber()));
            }
        }

        // ---- lda {binding},y (ABS,Y) ----
        {
            CpuOpcode opAbsY = cpu.getOpcode("lda", CpuAddressingMode.ABY, false);
            if (opAbsY != null) {
                Addr addrY = new Addr.AbsIdxY(binding);
                out.add(new FragmentEdge(
                        s -> {
                            if (s.get(ResourceNode.Y) instanceof ValueSlot.Unknown) return false;
                            if (!isConst && s.getMem(binding) instanceof ValueSlot.Unknown) return false;
                            ValueSlot base = isConst ? new ValueSlot.Binding(binding) : s.getMem(binding);
                            return goalState.containsSubterm(
                                    new ValueSlot.IndexedLoad(base, s.get(ResourceNode.Y)));
                        },
                        s -> {
                            ValueSlot base = isConst ? new ValueSlot.Binding(binding) : s.getMem(binding);
                            return s.withRegister(ResourceNode.A,
                                    new ValueSlot.IndexedLoad(base, s.get(ResourceNode.Y)));
                        },
                        List.of(new MicroOp.Load(RegisterId.A, addrY)),
                        opAbsY.getBytes(), opAbsY.getCycles(), opAbsY.getClobber()));
            }
        }

        // ---- lda ({binding}),y (IZY — ZP indirect post-indexed by Y, only for ZP bindings) ----
        if (isZp && !isConst) {
            CpuOpcode opIZY = cpu.getOpcode("lda", CpuAddressingMode.IZY, false);
            if (opIZY != null) {
                Addr addrIZY = new Addr.ZpIndY(binding);
                out.add(new FragmentEdge(
                        s -> {
                            if (s.get(ResourceNode.Y) instanceof ValueSlot.Unknown) return false;
                            if (s.getMem(binding) instanceof ValueSlot.Unknown) return false;
                            return goalState.containsSubterm(
                                    new ValueSlot.IndexedLoad(s.getMem(binding), s.get(ResourceNode.Y)));
                        },
                        s -> s.withRegister(ResourceNode.A,
                                new ValueSlot.IndexedLoad(s.getMem(binding), s.get(ResourceNode.Y))),
                        List.of(new MicroOp.Load(RegisterId.A, addrIZY)),
                        opIZY.getBytes(), opIZY.getCycles(), opIZY.getClobber()));
            }
        }
    }

    // ======================================================================
    // Goal analysis — pre-computed filtering context
    // ======================================================================

    /**
     * Pre-computes filtering properties from a {@link FragmentGoal}'s value tree.
     *
     * <p>This analysis is performed <em>once per A* call</em> (inside
     * {@link #outgoing(MachineState, FragmentGoal)}) rather than per state expansion, so the
     * same invariant information is not re-derived thousands of times.
     *
     * <p>Three categories of early-exit filtering are derived:
     * <ol>
     *   <li><b>Writable bindings</b> — only memory bindings that appear as destination slots
     *       in the goal state may receive stores.  This prevents the solver from writing to
     *       source-only bindings (e.g. {@code m2} in {@code m1 = m1 + m2}), which would waste
     *       time exploring dead-end states.</li>
     *   <li><b>Shift gate</b> — shift/rotate edges (accumulator and memory) are only generated
     *       when the goal value tree contains at least one {@link ValueSlot.Shifted} node.
     *       For pure assignment or ALU goals this eliminates every shift edge before any
     *       per-state predicate is evaluated.</li>
     *   <li><b>Indexed-load gate</b> — indexed-load edges ({@code lda b,x}/{@code lda b,y}/
     *       {@code lda (z),y}) are only generated when the goal tree contains at least one
     *       {@link ValueSlot.IndexedLoad} node.  Without this gate, those edges cause an
     *       unbounded state-space explosion for simple goals.</li>
     * </ol>
     */
    private static final class GoalAnalysis {

        /** True if any slot in the goal state contains a {@link ValueSlot.Shifted} node. */
        final boolean needsShifts;

        /** True if any slot in the goal state contains a {@link ValueSlot.IndexedLoad} node. */
        final boolean needsIndexedLoads;

        /**
         * Memory bindings that are destination slots in the goal state.
         * Only stores to these bindings are permitted; all other bindings are read-only
         * from the solver's perspective.
         */
        final java.util.Set<String> writableMemBindings;

        /**
         * All {@link ValueSlot.Binding} names referenced anywhere in the goal state's
         * value trees.  Available for finer-grained per-binding relevance checks (e.g.
         * filtering ALU edges to only the bindings that appear as operands in the goal).
         */
        final java.util.Set<String> goalValueBindings;

        /**
         * Registers that appear as <em>destination</em> slots (non-Unknown values) in the
         * goal state.
         *
         * <p>Used to filter directional register-transfer edges: a "register ← A" transfer
         * (TAX, TAY, TAZ, TAB) is only emitted when that register is either a goal
         * destination <em>or</em> is needed as an index register for an
         * {@link ValueSlot.IndexedLoad} goal (i.e. {@link #needsComputedIndex} is true).
         *
         * <p>Without this filter, the solver generates combinations like TAX followed by
         * scratch-ALU-on-X which produce values (e.g. {@code Result(MINUS, aval, aval)})
         * that can never satisfy the goal — yet A* must exhaust all such cheaper paths
         * before reaching the correct (more expensive) compound edge.  For the
         * {@code derefMemY} test this pruned search from ~4 000 ms to &lt;5 ms.
         */
        final java.util.Set<ResourceNode> goalDestRegisters;

        /**
         * True when at least one {@link ValueSlot.IndexedLoad} node in the goal tree has an
         * {@code idx} that is itself a <em>computed</em> value (another {@link ValueSlot.IndexedLoad},
         * a {@link ValueSlot.Shifted}, etc.) rather than a simple {@link ValueSlot.Binding}.
         *
         * <p>When false, every index register needed by the goal is already present in the
         * start state as a named binding (e.g. {@code Y = Binding("yval")}), so A→X and A→Y
         * transfer edges are unnecessary and can be suppressed.  When true, the A* solver
         * needs to compute a value and route it into an index register (e.g.
         * {@code lda (z1),y; TAX; lda c1,x}), so those transfers must be available.
         *
         * <p>Example: {@code IndexedLoad(Binding("c1"), Binding("yval"))} → false (Y is bound).
         *             {@code IndexedLoad(Binding("c1"), IndexedLoad(Binding("z1"), ...))} → true.
         */
        final boolean needsComputedIndex;

        GoalAnalysis(FragmentGoal goal) {
            boolean hasShifts  = false;
            boolean hasIndexed = false;
            java.util.Set<String>       writable  = new java.util.LinkedHashSet<>();
            java.util.Set<String>       goalNames = new java.util.LinkedHashSet<>();
            java.util.Set<ResourceNode> destRegs  = new java.util.HashSet<>();

            MachineState gs = goal.goalState();

            // Scan register-destination slots
            for (ResourceNode reg : ResourceNode.values()) {
                ValueSlot v = gs.get(reg);
                if (!(v instanceof ValueSlot.Unknown)) {
                    destRegs.add(reg);
                    hasShifts  |= ValueSlot.containsShifted(v);
                    hasIndexed |= ValueSlot.containsIndexedLoad(v);
                    ValueSlot.collectBindings(v, goalNames);
                }
            }

            // Scan memory-destination slots — these are the writable bindings
            for (String key : gs.memSlotKeys()) {
                ValueSlot v = gs.getMem(key);
                writable.add(key);
                hasShifts  |= ValueSlot.containsShifted(v);
                hasIndexed |= ValueSlot.containsIndexedLoad(v);
                ValueSlot.collectBindings(v, goalNames);
            }

            this.needsShifts        = hasShifts;
            this.needsIndexedLoads  = hasIndexed;
            this.writableMemBindings = java.util.Collections.unmodifiableSet(writable);
            this.goalValueBindings  = java.util.Collections.unmodifiableSet(goalNames);
            this.goalDestRegisters  = java.util.Collections.unmodifiableSet(destRegs);

            // Compute needsComputedIndex: true iff any IndexedLoad in the goal tree has
            // an idx that is not a plain Binding — meaning a computed value must be
            // routed into an index register via a transfer (TAX/TAY).
            boolean computed = false;
            for (ResourceNode reg : ResourceNode.values()) {
                ValueSlot v = gs.get(reg);
                if (!(v instanceof ValueSlot.Unknown)) computed |= hasDynamicIndexedLoad(v);
            }
            for (String key : gs.memSlotKeys()) computed |= hasDynamicIndexedLoad(gs.getMem(key));
            this.needsComputedIndex = computed;
        }

        /**
         * Returns true if any {@link ValueSlot.IndexedLoad} anywhere in {@code tree} has an
         * {@code idx} that is not a plain {@link ValueSlot.Binding} — i.e. the index must be
         * computed rather than simply read from a bound register.
         */
        private static boolean hasDynamicIndexedLoad(ValueSlot tree) {
            if (tree instanceof ValueSlot.IndexedLoad il) {
                if (!(il.idx() instanceof ValueSlot.Binding)) return true;
                return hasDynamicIndexedLoad(il.ptr()) || hasDynamicIndexedLoad(il.idx());
            }
            if (tree instanceof ValueSlot.Shifted s)   return hasDynamicIndexedLoad(s.operand());
            if (tree instanceof ValueSlot.Result r)
                return hasDynamicIndexedLoad(r.left()) || hasDynamicIndexedLoad(r.right());
            if (tree instanceof ValueSlot.DerefLoad dl) return hasDynamicIndexedLoad(dl.ptr());
            if (tree instanceof ValueSlot.ByteOf bo)   return hasDynamicIndexedLoad(bo.operand());
            return false;
        }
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
