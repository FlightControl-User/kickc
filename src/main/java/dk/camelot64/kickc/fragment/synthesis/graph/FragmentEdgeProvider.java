package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.cpufamily6502.CpuAddressingMode;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Enumerates all {@link FragmentEdge}s that might be taken from a given {@link MachineState}.
 *
 * <p>All edges carry only typed {@link MicroOp}s — no {@link MicroOp.RawAsm}
 * is ever emitted into an edge payload. Z/B register paths use typed
 * {@code MicroOp.Load(Z, …)}, {@code MicroOp.Store(Z, …)} and
 * {@code MicroOp.Transfer(A,Z)} etc., resolved on the active CPU.
 */
public final class FragmentEdgeProvider {

    private static final dk.camelot64.kickc.fragment.microop.ScratchSlot SCRATCH_TEMP_0 =
            new dk.camelot64.kickc.fragment.microop.ScratchSlot(0, 1);
    private static final dk.camelot64.kickc.fragment.microop.ScratchSlot SCRATCH_PTR_0 =
            new dk.camelot64.kickc.fragment.microop.ScratchSlot(1, 2);
    private static final dk.camelot64.kickc.fragment.microop.ScratchSlot SCRATCH_SAVED_Y =
            new dk.camelot64.kickc.fragment.microop.ScratchSlot(2, 1);

    public List<FragmentEdge> outgoing(MachineState state, FragmentGoal goal) {
        Cpu65xx cpu = goal.cpu();
        ResourceSet resources = goal.resources();
        Map<MemKey, Boolean> bindings = goal.bindings();
        boolean isMultiByteAssign = goal.kind() == FragmentGoal.Kind.MULTI_BYTE_ASSIGN;
        boolean allowAlu = goal.kind() == FragmentGoal.Kind.BYTE_ALU;

        GoalAnalysis analysis = new GoalAnalysis(goal);
        final java.util.Set<ValueProducerTable.ProducerRequest> producerRequests =
                ValueProducerTable.collectRequests(state, goal);
        final boolean emitResultProducers = ValueProducerTable.shouldEmitResultProducer(producerRequests);
        final boolean emitShiftProducers = ValueProducerTable.shouldEmitShiftedProducer(producerRequests);
        final java.util.Set<MemKey> writableBindings =
                isMultiByteAssign ? goal.goalState().memKeys() : analysis.writableMemBindings;

        final MemKey activeGoalKey;
        final ValueSlot activeGoalValue;
        if (isMultiByteAssign) {
            activeGoalKey = firstUnsatisfiedGoalMemKey(state, goal.goalState());
            activeGoalValue = activeGoalKey == null ? null : goal.goalState().getMem(activeGoalKey);
        } else {
            activeGoalKey = null;
            activeGoalValue = null;
        }

        List<FragmentEdge> out = new ArrayList<>();

        if (!isMultiByteAssign) {
            addTransfer(RegisterId.X, ResourceNode.X, RegisterId.A, ResourceNode.A, cpu, out);
            addTransfer(RegisterId.Y, ResourceNode.Y, RegisterId.A, ResourceNode.A, cpu, out);
            if (analysis.goalDestRegisters.contains(ResourceNode.X) || analysis.needsComputedIndex)
                addTransfer(RegisterId.A, ResourceNode.A, RegisterId.X, ResourceNode.X, cpu, out);
            if (analysis.goalDestRegisters.contains(ResourceNode.Y) || analysis.needsComputedIndex)
                addTransfer(RegisterId.A, ResourceNode.A, RegisterId.Y, ResourceNode.Y, cpu, out);
            if (resources.contains(ResourceNode.Z)) {
                addTransfer(RegisterId.Z, ResourceNode.Z, RegisterId.A, ResourceNode.A, cpu, out);
                if (analysis.goalDestRegisters.contains(ResourceNode.Z))
                    addTransfer(RegisterId.A, ResourceNode.A, RegisterId.Z, ResourceNode.Z, cpu, out);
            }
            if (resources.contains(ResourceNode.B)) {
                addTransfer(RegisterId.B, ResourceNode.B, RegisterId.A, ResourceNode.A, cpu, out);
                if (analysis.goalDestRegisters.contains(ResourceNode.B))
                    addTransfer(RegisterId.A, ResourceNode.A, RegisterId.B, ResourceNode.B, cpu, out);
            }
        }

        if (allowAlu && emitResultProducers) addAslAcc(cpu, out);

        if (!isMultiByteAssign && analysis.needsShifts && emitShiftProducers) {
            MachineState goalState = goal.goalState();
            addShiftAcc(ShiftOp.ASL, cpu, goalState, out);
            addShiftAcc(ShiftOp.LSR, cpu, goalState, out);
            addShiftAcc(ShiftOp.ROL, cpu, goalState, out);
            addShiftAcc(ShiftOp.ROR, cpu, goalState, out);
        }

        if (!isMultiByteAssign && resources.contains(ResourceNode.X) && resources.contains(ResourceNode.Y)) {
            if (analysis.goalDestRegisters.contains(ResourceNode.Y) || analysis.needsComputedIndex)
                addScratchTransferMacroEdge(ResourceNode.X, ResourceNode.Y, RegisterId.X, RegisterId.Y, cpu, out);
            if (analysis.goalDestRegisters.contains(ResourceNode.X) || analysis.needsComputedIndex)
                addScratchTransferMacroEdge(ResourceNode.Y, ResourceNode.X, RegisterId.Y, RegisterId.X, cpu, out);
        }

        if (allowAlu && emitResultProducers) {
            if (resources.contains(ResourceNode.X)) addScratchRegisterAluMacroEdges(ResourceNode.X, RegisterId.X, cpu, out);
            if (resources.contains(ResourceNode.Y)) addScratchRegisterAluMacroEdges(ResourceNode.Y, RegisterId.Y, cpu, out);
        }

        for (Map.Entry<MemKey, Boolean> entry : bindings.entrySet()) {
            MemKey memKey = entry.getKey();
            boolean isZp = entry.getValue();
            if (isMultiByteAssign && !isActiveMultiByteBinding(memKey, activeGoalKey, activeGoalValue)) continue;

            boolean isWritable = writableBindings.contains(memKey);
            boolean emitBindingProducer = ValueProducerTable.shouldEmitBindingProducer(memKey, isWritable, producerRequests);
            if (memKey instanceof MemKey.BindingOff byteOffsetBinding) {
                boolean goalRequiresZero = new ValueSlot.Binding("0").equals(goal.goalState().getMem(byteOffsetBinding));
                if (!emitBindingProducer) continue;
                addByteOffsetEdges(byteOffsetBinding, isZp, resources, cpu, isWritable, goalRequiresZero, isMultiByteAssign, out);
                continue;
            }

            // Regular MemKey.Binding
            MemKey.Binding bindingKey = (MemKey.Binding) memKey;
            String bindingName = bindingKey.name();
            boolean isConst = isConstantBinding(bindingName);
            if (isConst) {
                boolean emitConstProducer = ValueProducerTable.shouldEmitConstProducer(bindingName, producerRequests);
                if (!emitConstProducer) continue;
                addLoadImm(RegisterId.A, ResourceNode.A, bindingKey, cpu, out);
                if (!isMultiByteAssign && resources.contains(ResourceNode.X))
                    addLoadImm(RegisterId.X, ResourceNode.X, bindingKey, cpu, out);
                if (!isMultiByteAssign && resources.contains(ResourceNode.Y))
                    addLoadImm(RegisterId.Y, ResourceNode.Y, bindingKey, cpu, out);
                if (!isMultiByteAssign && resources.contains(ResourceNode.Z))
                    addLoadImm(RegisterId.Z, ResourceNode.Z, bindingKey, cpu, out);
                if (allowAlu && emitResultProducers) {
                    addAluImm("adc", AluOp.PLUS, bindingKey, cpu, out);
                    addAluImm("sbc", AluOp.MINUS, bindingKey, cpu, out);
                    addAluImm("and", AluOp.AND, bindingKey, cpu, out);
                    addAluImm("ora", AluOp.OR, bindingKey, cpu, out);
                    addAluImm("eor", AluOp.XOR, bindingKey, cpu, out);
                    if (!isMultiByteAssign && analysis.needsIndexedLoads)
                        ValueProducerTable.emitIndexedAluProducers(
                                bindingKey,
                                true,
                                false,
                                resources,
                                cpu,
                                goal.goalState(),
                                SCRATCH_TEMP_0,
                                SCRATCH_PTR_0,
                                SCRATCH_SAVED_Y,
                                out);
                }
                if (!isMultiByteAssign && analysis.needsIndexedLoads)
                    ValueProducerTable.emitIndexedLoadProducers(
                            bindingKey,
                            true,
                            false,
                            resources,
                            cpu,
                            goal.goalState(),
                            SCRATCH_TEMP_0,
                            SCRATCH_PTR_0,
                            SCRATCH_SAVED_Y,
                            out);
            } else {
                if (!emitBindingProducer) continue;
                addLoadMem(RegisterId.A, ResourceNode.A, bindingKey, isZp, cpu, out);
                if (!isMultiByteAssign && resources.contains(ResourceNode.X))
                    addLoadMem(RegisterId.X, ResourceNode.X, bindingKey, isZp, cpu, out);
                if (!isMultiByteAssign && resources.contains(ResourceNode.Y))
                    addLoadMem(RegisterId.Y, ResourceNode.Y, bindingKey, isZp, cpu, out);
                if (!isMultiByteAssign && resources.contains(ResourceNode.Z))
                    addLoadMem(RegisterId.Z, ResourceNode.Z, bindingKey, isZp, cpu, out);
                if (isWritable) {
                    addStoreMem(RegisterId.A, ResourceNode.A, bindingKey, isZp, cpu, out);
                    if (!isMultiByteAssign && resources.contains(ResourceNode.X))
                        addStoreMem(RegisterId.X, ResourceNode.X, bindingKey, isZp, cpu, out);
                    if (!isMultiByteAssign && resources.contains(ResourceNode.Y))
                        addStoreMem(RegisterId.Y, ResourceNode.Y, bindingKey, isZp, cpu, out);
                    if (!isMultiByteAssign && resources.contains(ResourceNode.Z))
                        addStoreMem(RegisterId.Z, ResourceNode.Z, bindingKey, isZp, cpu, out);
                    if (new ValueSlot.Binding("0").equals(goal.goalState().getMem(bindingKey)))
                        addStoreZeroMem(bindingKey, isZp, cpu, out);
                }
                if (allowAlu && emitResultProducers) {
                    addAluMem("adc", AluOp.PLUS, bindingKey, isZp, cpu, out);
                    addAluMem("sbc", AluOp.MINUS, bindingKey, isZp, cpu, out);
                    addAluMem("and", AluOp.AND, bindingKey, isZp, cpu, out);
                    addAluMem("ora", AluOp.OR, bindingKey, isZp, cpu, out);
                    addAluMem("eor", AluOp.XOR, bindingKey, isZp, cpu, out);
                    if (!isMultiByteAssign && analysis.needsIndexedLoads)
                        ValueProducerTable.emitIndexedAluProducers(
                                bindingKey,
                                false,
                                isZp,
                                resources,
                                cpu,
                                goal.goalState(),
                                SCRATCH_TEMP_0,
                                SCRATCH_PTR_0,
                                SCRATCH_SAVED_Y,
                                out);
                }
                if (!isMultiByteAssign && analysis.needsShifts) {
                    addShiftMem(ShiftOp.ASL, bindingKey, isZp, cpu, goal.goalState(), out);
                    addShiftMem(ShiftOp.LSR, bindingKey, isZp, cpu, goal.goalState(), out);
                    addShiftMem(ShiftOp.ROL, bindingKey, isZp, cpu, goal.goalState(), out);
                    addShiftMem(ShiftOp.ROR, bindingKey, isZp, cpu, goal.goalState(), out);
                }
                if (!isMultiByteAssign && analysis.needsIndexedLoads)
                    ValueProducerTable.emitIndexedLoadProducers(
                            bindingKey,
                            false,
                            isZp,
                            resources,
                            cpu,
                            goal.goalState(),
                            SCRATCH_TEMP_0,
                            SCRATCH_PTR_0,
                            SCRATCH_SAVED_Y,
                            out);
            }
        }

        return out;
    }

    private static void addAslAcc(Cpu65xx cpu, List<FragmentEdge> out) {
        MicroOp microOp = new MicroOp.Asl(Addr.acc());
        if (microOp.info(cpu) == null) return;
        out.add(new FragmentEdge(
                s -> !(s.get(ResourceNode.A) instanceof ValueSlot.Unknown),
                s -> s.withRegister(ResourceNode.A,
                        new ValueSlot.Result(AluOp.PLUS, s.get(ResourceNode.A), s.get(ResourceNode.A)))
                       .withCarry(CarryState.UNKNOWN),
                microOp, cpu));
    }

    private static void addTransfer(
            RegisterId srcReg, ResourceNode srcNode,
            RegisterId dstReg, ResourceNode dstNode,
            Cpu65xx cpu, List<FragmentEdge> out) {
        MicroOp microOp = new MicroOp.Transfer(srcReg, dstReg);
        if (microOp.info(cpu) == null) return;
        out.add(new FragmentEdge(
                s -> !(s.get(srcNode) instanceof ValueSlot.Unknown),
                s -> s.withRegister(dstNode, s.get(srcNode)),
                microOp, cpu));
    }

    /**
     * Macro-edge: scratch transfer between index registers via one scratch slot.
     *
     * <p>Invariance: the store is dead without the matching load and vice versa,
     * so this pair is emitted as one indivisible edge.
     */
    private static void addScratchTransferMacroEdge(
            ResourceNode srcNode, ResourceNode dstNode,
            RegisterId srcReg, RegisterId dstReg,
            Cpu65xx cpu, List<FragmentEdge> out) {
        MicroOp storeOp = new MicroOp.Store(srcReg, new Addr.ZpScratch(SCRATCH_TEMP_0));
        MicroOp loadOp  = new MicroOp.Load(dstReg, new Addr.ZpScratch(SCRATCH_TEMP_0));
        if (storeOp.info(cpu) == null || loadOp.info(cpu) == null) return;
        out.add(new FragmentEdge(
                s -> !(s.get(srcNode) instanceof ValueSlot.Unknown),
                s -> s.withRegister(dstNode, s.get(srcNode)),
                MicroOps.of(cpu, storeOp, loadOp)));
    }

    private static void addLoadMem(
            RegisterId reg, ResourceNode regNode,
            MemKey.Binding memKey, boolean zp, Cpu65xx cpu, List<FragmentEdge> out) {
        String name = memKey.name();
        Addr addr = zp ? Addr.zp(name) : Addr.abs(name);
        MicroOp microOp = new MicroOp.Load(reg, addr);
        if (microOp.info(cpu) == null) return;
        out.add(new FragmentEdge(
                s -> !(s.getMem(memKey) instanceof ValueSlot.Unknown),
                s -> s.withRegister(regNode, s.getMem(memKey)),
                microOp, cpu));
    }

    // ======================================================================

    private static void addLoadImm(
            RegisterId reg, ResourceNode regNode,
            MemKey.Binding memKey, Cpu65xx cpu, List<FragmentEdge> out) {
        MicroOp microOp = new MicroOp.LoadImm(reg, formatImmediate(memKey.name()));
        if (microOp.info(cpu) == null) return;
        out.add(new FragmentEdge(
                s -> true,
                s -> s.withRegister(regNode, s.getMem(memKey)),
                microOp, cpu));
    }

    // ======================================================================
    // Store to memory
    // ======================================================================

    private static void addStoreMem(
            RegisterId reg, ResourceNode regNode,
            MemKey.Binding memKey, boolean zp, Cpu65xx cpu, List<FragmentEdge> out) {
        String name = memKey.name();
        Addr addr = zp ? Addr.zp(name) : Addr.abs(name);
        MicroOp microOp = new MicroOp.Store(reg, addr);
        if (microOp.info(cpu) == null) return;
        out.add(new FragmentEdge(
                s -> !(s.get(regNode) instanceof ValueSlot.Unknown),
                s -> s.withMem(memKey, s.get(regNode)),
                microOp, cpu));
    }

    private static void addStoreZeroMem(
            MemKey.Binding memKey, boolean zp, Cpu65xx cpu, List<FragmentEdge> out) {
        String name = memKey.name();
        Addr addr = zp ? Addr.zp(name) : Addr.abs(name);
        MicroOp microOp = new MicroOp.StoreZero(addr);
        if (microOp.info(cpu) == null) return;
        // StoreZero's info(cpu) already handles both the wdc65c02 stz path and
        // the mos6502 lda #0 + sta fallback, so the cost is correctly aggregated
        // whichever the active CPU supports.
        out.add(new FragmentEdge(
                s -> true,
                s -> {
                    MachineState ns = s.withMem(memKey, new ValueSlot.Binding("0"));
                    // When the lda #0+sta fallback is used the accumulator is clobbered;
                    // model the worst case so the solver never assumes A is preserved.
                    if (cpu.getOpcode("stz", CpuAddressingMode.ABS, zp) == null) {
                        ns = ns.withRegister(ResourceNode.A, new ValueSlot.Binding("0"));
                    }
                    return ns;
                },
                microOp, cpu));
    }

    private static void addByteOffsetEdges(
            MemKey.BindingOff binding,
            boolean isZp,
            ResourceSet resources,
            Cpu65xx cpu,
            boolean writable,
            boolean goalRequiresZero,
            boolean accumulatorOnly,
            List<FragmentEdge> out) {
        if (isConstantBinding(binding.name())) {
            addLoadImmOffset(RegisterId.A, ResourceNode.A, binding.name(), binding.offset(), cpu, out);
            if (!accumulatorOnly && resources.contains(ResourceNode.X))
                addLoadImmOffset(RegisterId.X, ResourceNode.X, binding.name(), binding.offset(), cpu, out);
            if (!accumulatorOnly && resources.contains(ResourceNode.Y))
                addLoadImmOffset(RegisterId.Y, ResourceNode.Y, binding.name(), binding.offset(), cpu, out);
            if (!accumulatorOnly && resources.contains(ResourceNode.Z))
                addLoadImmOffset(RegisterId.Z, ResourceNode.Z, binding.name(), binding.offset(), cpu, out);
            return;
        }

        addLoadMemOffset(RegisterId.A, ResourceNode.A, binding.name(), binding.offset(), isZp, cpu, out);
        if (!accumulatorOnly && resources.contains(ResourceNode.X))
            addLoadMemOffset(RegisterId.X, ResourceNode.X, binding.name(), binding.offset(), isZp, cpu, out);
        if (!accumulatorOnly && resources.contains(ResourceNode.Y))
            addLoadMemOffset(RegisterId.Y, ResourceNode.Y, binding.name(), binding.offset(), isZp, cpu, out);
        if (!accumulatorOnly && resources.contains(ResourceNode.Z))
            addLoadMemOffset(RegisterId.Z, ResourceNode.Z, binding.name(), binding.offset(), isZp, cpu, out);

        if (writable) {
            addStoreMemOffset(RegisterId.A, ResourceNode.A, binding.name(), binding.offset(), isZp, cpu, out);
            if (!accumulatorOnly && resources.contains(ResourceNode.X))
                addStoreMemOffset(RegisterId.X, ResourceNode.X, binding.name(), binding.offset(), isZp, cpu, out);
            if (!accumulatorOnly && resources.contains(ResourceNode.Y))
                addStoreMemOffset(RegisterId.Y, ResourceNode.Y, binding.name(), binding.offset(), isZp, cpu, out);
            // StoreZero only when the goal explicitly requires zero at this byte slot.
            if (goalRequiresZero) {
                addStoreZeroMemOffset(binding.name(), binding.offset(), isZp, cpu, out);
            }
        }
    }

    private static void addLoadMemOffset(
            RegisterId reg, ResourceNode regNode,
            String binding, int offset, boolean zp, Cpu65xx cpu, List<FragmentEdge> out) {
        MemKey.BindingOff encodedBinding = new MemKey.BindingOff(binding, offset);
        Addr addr = zp ? Addr.zpOff(binding, offset) : Addr.absOff(binding, offset);

        MicroOp microOp = new MicroOp.Load(reg, addr);
        if (microOp.info(cpu) == null) return;
        out.add(new FragmentEdge(
                s -> !(s.getMem(encodedBinding) instanceof ValueSlot.Unknown),
                s -> s.withRegister(regNode, s.getMem(encodedBinding)),
                microOp, cpu));
    }

    private static void addLoadImmOffset(
            RegisterId reg, ResourceNode regNode,
            String binding, int offset, Cpu65xx cpu, List<FragmentEdge> out) {
        MemKey.BindingOff encodedBinding = new MemKey.BindingOff(binding, offset);
        MicroOp microOp = new MicroOp.LoadImm(reg, formatImmediateOffset(binding, offset));
        if (microOp.info(cpu) == null) return;
        out.add(new FragmentEdge(
                s -> true,
                s -> s.withRegister(regNode, s.getMem(encodedBinding)),
                microOp, cpu));
    }

    private static void addStoreMemOffset(
            RegisterId reg, ResourceNode regNode,
            String binding, int offset, boolean zp, Cpu65xx cpu, List<FragmentEdge> out) {
        MemKey.BindingOff encodedBinding = new MemKey.BindingOff(binding, offset);
        Addr addr = zp ? Addr.zpOff(binding, offset) : Addr.absOff(binding, offset);
        MicroOp microOp = new MicroOp.Store(reg, addr);
        if (microOp.info(cpu) == null) return;
        out.add(new FragmentEdge(
                s -> !(s.get(regNode) instanceof ValueSlot.Unknown),
                s -> s.withMem(encodedBinding, s.get(regNode)),
                microOp, cpu));
    }

    private static void addStoreZeroMemOffset(
            String binding, int offset, boolean zp, Cpu65xx cpu, List<FragmentEdge> out) {
        MemKey.BindingOff encodedBinding = new MemKey.BindingOff(binding, offset);
        Addr addr = zp ? Addr.zpOff(binding, offset) : Addr.absOff(binding, offset);
        MicroOp microOp = new MicroOp.StoreZero(addr);
        if (microOp.info(cpu) == null) return;
        out.add(new FragmentEdge(
                s -> true,
                s -> {
                    MachineState ns = s.withMem(encodedBinding, new ValueSlot.Binding("0"));
                    if (cpu.getOpcode("stz", CpuAddressingMode.ABS, zp) == null) {
                        ns = ns.withRegister(ResourceNode.A, new ValueSlot.Binding("0"));
                    }
                    return ns;
                },
                microOp, cpu));
    }

    // ======================================================================
    // ALU scratch macro-edges against X/Y
    // ======================================================================

    /**
     * Macro-edge set: stage X/Y in scratch then consume with ALU on A.
     *
     * <p>Invariance: scratch staging has no value unless the paired ALU consumer
     * executes in the same edge.
     */
    private static void addScratchRegisterAluMacroEdges(
            ResourceNode srcNode, RegisterId srcReg,
            Cpu65xx cpu, List<FragmentEdge> out) {
        MicroOp storeOp = new MicroOp.Store(srcReg, new Addr.ZpScratch(SCRATCH_TEMP_0));
        if (storeOp.info(cpu) == null) return;

        for (AluOp aluOp : AluOp.values()) {
            MicroOp aluMicroOp = aluOp.toMicroOp(new Addr.ZpScratch(SCRATCH_TEMP_0));
            if (aluMicroOp.info(cpu) == null) continue;
            CarryState carrySetup = aluOp.requiredCarry();
            MicroOp carryOp = null;
            if (carrySetup == CarryState.CLEAR) {
                carryOp = new MicroOp.Clc();
                if (carryOp.info(cpu) == null) continue;
            } else if (carrySetup == CarryState.SET) {
                carryOp = new MicroOp.Sec();
                if (carryOp.info(cpu) == null) continue;
            }
            MicroOps.Builder b = MicroOps.builder(cpu).add(storeOp);
            if (carryOp != null) b.add(carryOp);
            b.add(aluMicroOp);
            out.add(new FragmentEdge(
                    s -> canApplyAlu(s, s.get(srcNode)),
                    s -> s.withRegister(ResourceNode.A,
                                    new ValueSlot.Result(aluOp, s.get(ResourceNode.A), s.get(srcNode)))
                           .withCarry(CarryState.UNKNOWN),
                    b.build()));
        }
    }

    // ======================================================================
    // ALU operations: ADC/SBC/AND/ORA/EOR from accumulator on a memory binding
    // ======================================================================

    private static void addAluMem(
            String mnemonic, AluOp aluOp,
            MemKey.Binding memKey, boolean zp, Cpu65xx cpu, List<FragmentEdge> out) {
        String name = memKey.name();
        Addr addr = zp ? Addr.zp(name) : Addr.abs(name);
        MicroOp aluMicroOp = aluOp.toMicroOp(addr);
        if (aluMicroOp.info(cpu) == null) return;
        MicroOps ops = buildAluSequence(aluOp, aluMicroOp, cpu);
        if (ops == null) return;
        out.add(new FragmentEdge(
                s -> canApplyAlu(s, s.getMem(memKey)),
                s -> s.withRegister(ResourceNode.A,
                                    new ValueSlot.Result(aluOp, s.get(ResourceNode.A), s.getMem(memKey)))
                       .withCarry(CarryState.UNKNOWN),
                ops));
    }

    private static void addAluImm(
            String mnemonic, AluOp aluOp,
            MemKey.Binding memKey, Cpu65xx cpu, List<FragmentEdge> out) {
        Addr addr = Addr.imm(formatImmediate(memKey.name()));
        MicroOp aluMicroOp = aluOp.toMicroOp(addr);
        if (aluMicroOp.info(cpu) == null) return;
        MicroOps ops = buildAluSequence(aluOp, aluMicroOp, cpu);
        if (ops == null) return;
        out.add(new FragmentEdge(
                s -> canApplyAlu(s, s.getMem(memKey)),
                s -> s.withRegister(ResourceNode.A,
                                    new ValueSlot.Result(aluOp, s.get(ResourceNode.A), s.getMem(memKey)))
                       .withCarry(CarryState.UNKNOWN),
                ops));
    }

    /**
     * Build the carry-paired ALU micro-op sequence (optional clc/sec + the ALU op).
     * Returns null if the required carry-setup opcode is unavailable on the CPU.
     */
    private static MicroOps buildAluSequence(AluOp aluOp, MicroOp aluMicroOp, Cpu65xx cpu) {
        MicroOps.Builder b = MicroOps.builder(cpu);
        CarryState required = aluOp.requiredCarry();
        if (required == CarryState.CLEAR) {
            MicroOp clc = new MicroOp.Clc();
            if (clc.info(cpu) == null) return null;
            b.add(clc);
        } else if (required == CarryState.SET) {
            MicroOp sec = new MicroOp.Sec();
            if (sec.info(cpu) == null) return null;
            b.add(sec);
        }
        b.add(aluMicroOp);
        return b.build();
    }


    private static boolean canApplyAlu(MachineState state, ValueSlot right) {
        ValueSlot left = state.get(ResourceNode.A);
        if (left instanceof ValueSlot.Unknown) return false;
        if (right instanceof ValueSlot.Unknown) return false;
        return !(left instanceof ValueSlot.Result);
    }

    // ======================================================================
    // Helpers
    // ======================================================================

    private static MemKey firstUnsatisfiedGoalMemKey(MachineState state, MachineState goalState) {
        for (MemKey key : goalState.memKeys()) {
            if (!state.getMem(key).matches(goalState.getMem(key))) {
                return key;
            }
        }
        return null;
    }

    /**
     * Returns the canonical slot name for a {@link MemKey}, used to identify
     * the binding in {@link ValueSlot.Binding} value trees.
     */
    private static String bindingSlotName(MemKey key) {
        return key.slotName();
    }

    private static boolean isActiveMultiByteBinding(MemKey binding, MemKey activeGoalKey, ValueSlot activeGoalValue) {
        if (activeGoalKey == null) return true;
        if (binding.equals(activeGoalKey)) return true;
        if (activeGoalValue instanceof ValueSlot.Binding vb) {
            return bindingSlotName(binding).equals(vb.name());
        }
        return false;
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
        MicroOp microOp = shiftMicroOp(shiftOp, Addr.acc());

        if (microOp.info(cpu) == null) return;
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
                microOp, cpu));
    }

    /**
     * Memory shift/rotate edge — shifts the value at {@code memKey} in-place.
     *
     * <p>Analogous to {@link #addShiftAcc}: accumulates count in {@link ValueSlot.Shifted}.
     */
    private static void addShiftMem(ShiftOp shiftOp, MemKey.Binding memKey, boolean zp,
                                    Cpu65xx cpu, MachineState goalState, List<FragmentEdge> out) {
        String name = memKey.name();
        Addr addr = zp ? Addr.zp(name) : Addr.abs(name);
        MicroOp microOp = shiftMicroOp(shiftOp, addr);
        if (microOp.info(cpu) == null) return;
        out.add(new FragmentEdge(
                s -> {
                    ValueSlot memVal = s.getMem(memKey);
                    if (memVal instanceof ValueSlot.Unknown) return false;
                    ValueSlot operand = (memVal instanceof ValueSlot.Shifted sh && sh.op() == shiftOp)
                            ? sh.operand() : memVal;
                    return goalState.containsMatchingShifted(shiftOp, operand);
                },
                s -> {
                    ValueSlot memVal = s.getMem(memKey);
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
                    return s.withMem(memKey, newVal).withCarry(CarryState.UNKNOWN);
                },
                microOp, cpu));
    }

    /** Builds the correct {@link MicroOp} for a shift/rotate on the given {@link Addr}. */
    private static MicroOp shiftMicroOp(ShiftOp shiftOp, Addr addr) {
        switch (shiftOp) {
            case ASL: return new MicroOp.Asl(addr);
            case LSR: return new MicroOp.Lsr(addr);
            case ROL: return new MicroOp.Rol(addr);
            case ROR: return new MicroOp.Ror(addr);
            default: throw new IllegalArgumentException("Unknown ShiftOp: " + shiftOp);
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
        final java.util.Set<MemKey> writableMemBindings;

        /**
         * All {@link ValueSlot.Binding} names referenced anywhere in the goal state's
         * value trees.
         */
        final java.util.Set<String> goalValueBindings;

        /**
         * Registers that appear as <em>destination</em> slots (non-Unknown values) in the
         * goal state.
         */
        final java.util.Set<ResourceNode> goalDestRegisters;

        /**
         * True when at least one {@link ValueSlot.IndexedLoad} node in the goal tree has an
         * {@code idx} that is itself a <em>computed</em> value.
         */
        final boolean needsComputedIndex;

        GoalAnalysis(FragmentGoal goal) {
            boolean hasShifts  = false;
            boolean hasIndexed = false;
            java.util.Set<MemKey>         writable  = new java.util.LinkedHashSet<>();
            java.util.Set<String>         goalNames = new java.util.LinkedHashSet<>();
            java.util.Set<ResourceNode>   destRegs  = new java.util.HashSet<>();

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
            for (MemKey key : gs.memKeys()) {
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

            boolean computed = false;
            for (ResourceNode reg : ResourceNode.values()) {
                ValueSlot v = gs.get(reg);
                if (!(v instanceof ValueSlot.Unknown)) computed |= hasDynamicIndexedLoad(v);
            }
            for (MemKey key : gs.memKeys()) computed |= hasDynamicIndexedLoad(gs.getMem(key));
            this.needsComputedIndex = computed;
        }

        /**
         * Returns true if any {@link ValueSlot.IndexedLoad} anywhere in {@code tree} has an
         * {@code idx} that is not a plain {@link ValueSlot.Binding}.
         */
        private static boolean hasDynamicIndexedLoad(ValueSlot tree) {
            if (tree instanceof ValueSlot.IndexedLoad il) {
                if (!(il.idx() instanceof ValueSlot.Binding)) return true;
                return hasDynamicIndexedLoad(il.ptr()) || hasDynamicIndexedLoad(il.idx());
            }
            if (tree instanceof ValueSlot.Shifted s)   return hasDynamicIndexedLoad(s.operand());
            if (tree instanceof ValueSlot.Result r)
                return hasDynamicIndexedLoad(r.left()) || hasDynamicIndexedLoad(r.right());
            if (tree instanceof ValueSlot.WordValue w)
                return hasDynamicIndexedLoad(w.lo()) || hasDynamicIndexedLoad(w.hi());
            if (tree instanceof ValueSlot.CompareResult c)
                return hasDynamicIndexedLoad(c.left()) || hasDynamicIndexedLoad(c.right());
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
                default -> "#byte" + offset + "{" + binding + "}";
            };
        }
        return switch (offset) {
            case 0 -> "#<" + binding;
            case 1 -> "#>" + binding;
            default -> "#byte" + offset + binding;
        };
    }
}

