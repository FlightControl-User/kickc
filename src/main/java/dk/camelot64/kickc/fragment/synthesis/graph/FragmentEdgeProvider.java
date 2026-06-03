package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.cpufamily6502.CpuAddressingMode;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchAllocator;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;

import java.util.ArrayList;
import java.util.EnumSet;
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

    public List<FragmentEdge> outgoing(MachineState state, FragmentGoal goal, ScratchAllocator allocator) {
        Cpu65xx cpu = goal.cpu();
        ResourceSet resources = goal.resources();
        Map<MemKey, Boolean> bindings = goal.bindings();
        if (goal.kind() == FragmentGoal.Kind.BYTE_COMPARE_BRANCH) {
            List<FragmentEdge> out = new ArrayList<>();
            ValueProducerTable.emitByteCompareBranchMacroProducers(goal.goalState(), cpu, out);
            return out;
        }
        if (goal.kind() == FragmentGoal.Kind.BYTE_SHIFT && goal.goalSpec() instanceof FragmentGoal.ByteShiftBySpec shiftBySpec) {
            List<FragmentEdge> out = new ArrayList<>();
            addByteShiftByRegisterMacroEdge(shiftBySpec, cpu, goal.goalState(), out);
            return out;
        }
        if (goal.kind() == FragmentGoal.Kind.MULTI_BYTE_COMPARE_BRANCH) {
            return outgoingSpecializedMultiByteGoal(goal, cpu);
        }
        if (goal.kind() == FragmentGoal.Kind.MULTI_BYTE_ALU
                || goal.kind() == FragmentGoal.Kind.MULTI_BYTE_SHIFT
                || goal.kind() == FragmentGoal.Kind.MULTI_BYTE_INC_DEC) {
            return outgoingSpecializedMultiByteGoal(goal, cpu);
        }
        boolean isMultiByteAssign = goal.kind() == FragmentGoal.Kind.MULTI_BYTE_ASSIGN;
        boolean allowAlu = goal.kind() == FragmentGoal.Kind.BYTE_ALU;
        ScratchSlot scratchTemp0 = allocator.alloc1();
        ScratchSlot scratchSavedY = allocator.alloc1();
        ScratchSlot scratchPtr0 = allocator.alloc2();
        ScratchSlot scratchPtr1 = goalNeedsSecondaryScratchPtr(goal.goalState()) ? allocator.alloc2() : null;

        // Compute producer-request demand flags from unsatisfied sub-terms (state-level).
        final java.util.Set<ValueProducerTable.ProducerRequest> producerRequests =
                ValueProducerTable.collectRequests(state, goal);
        final List<ValueSlot> requestedResults = producerRequests.stream()
                .filter(req -> req.kind() == ValueProducerTable.ProducerKind.RESULT)
                .map(ValueProducerTable.ProducerRequest::term)
                .toList();
        final EnumSet<AluOp> requestedAluOps = requestedAluOps(requestedResults);
        final boolean emitResultProducers       = ValueProducerTable.shouldEmitResultProducer(producerRequests);
        final boolean emitShiftProducers        = ValueProducerTable.shouldEmitShiftedProducer(producerRequests);
        final boolean emitSignExtendProducers   = ValueProducerTable.shouldEmitSignExtendProducer(producerRequests);
        final boolean emitIndexedLoadProducers  = ValueProducerTable.shouldEmitIndexedLoadProducer(producerRequests);
        final boolean needsComputedIndex        = ValueProducerTable.shouldEmitComputedIndexProducers(producerRequests);

        // Destination registers: which registers appear as non-Unknown goal slots.
        MachineState goalState = goal.goalState();
        final boolean goalNeedsX = !(goalState.get(ResourceNode.X) instanceof ValueSlot.Unknown);
        final boolean goalNeedsY = !(goalState.get(ResourceNode.Y) instanceof ValueSlot.Unknown);
        final boolean goalNeedsZ = !(goalState.get(ResourceNode.Z) instanceof ValueSlot.Unknown);
        final boolean goalNeedsB = !(goalState.get(ResourceNode.B) instanceof ValueSlot.Unknown);

        // Writable memory bindings: all goal destination memory keys.
        final java.util.Set<MemKey> writableBindings = goalState.memKeys();
        final List<ScratchSlot> scratchPtrSlots =
                goalNeedsSecondaryScratchPtr(goalState)
                        ? List.of(scratchPtr0, scratchPtr1)
                        : List.of(scratchPtr0);

        final MemKey activeGoalKey;
        final ValueSlot activeGoalValue;
        if (isMultiByteAssign) {
            activeGoalKey = firstUnsatisfiedGoalMemKey(state, goalState);
            activeGoalValue = activeGoalKey == null ? null : goalState.getMem(activeGoalKey);
        } else {
            activeGoalKey = null;
            activeGoalValue = null;
        }

        List<FragmentEdge> out = new ArrayList<>();

        if (!isMultiByteAssign) {
            if (resources.contains(ResourceNode.X))
                addTransfer(RegisterId.X, ResourceNode.X, RegisterId.A, ResourceNode.A, cpu, out);
            if (resources.contains(ResourceNode.Y))
                addTransfer(RegisterId.Y, ResourceNode.Y, RegisterId.A, ResourceNode.A, cpu, out);
            boolean preferYComputedIndex = needsComputedIndex
                    && !goalNeedsX
                    && !goalNeedsY
                    && shouldPreferYComputedIndex(state);
            if (preferYComputedIndex) {
                if (resources.contains(ResourceNode.Y) && (goalNeedsY || needsComputedIndex))
                    addTransfer(RegisterId.A, ResourceNode.A, RegisterId.Y, ResourceNode.Y, cpu, out);
                if (resources.contains(ResourceNode.X) && (goalNeedsX || needsComputedIndex))
                    addTransfer(RegisterId.A, ResourceNode.A, RegisterId.X, ResourceNode.X, cpu, out);
            } else {
                if (resources.contains(ResourceNode.X) && (goalNeedsX || needsComputedIndex))
                    addTransfer(RegisterId.A, ResourceNode.A, RegisterId.X, ResourceNode.X, cpu, out);
                if (resources.contains(ResourceNode.Y) && (goalNeedsY || needsComputedIndex))
                    addTransfer(RegisterId.A, ResourceNode.A, RegisterId.Y, ResourceNode.Y, cpu, out);
            }
            if (resources.contains(ResourceNode.Z)) {
                addTransfer(RegisterId.Z, ResourceNode.Z, RegisterId.A, ResourceNode.A, cpu, out);
                if (goalNeedsZ)
                    addTransfer(RegisterId.A, ResourceNode.A, RegisterId.Z, ResourceNode.Z, cpu, out);
            }
            if (resources.contains(ResourceNode.B)) {
                addTransfer(RegisterId.B, ResourceNode.B, RegisterId.A, ResourceNode.A, cpu, out);
                if (goalNeedsB)
                    addTransfer(RegisterId.A, ResourceNode.A, RegisterId.B, ResourceNode.B, cpu, out);
            }
            for (var scratchPtrSlot : scratchPtrSlots) {
                addScratchIndirectLoadEdge(RegisterId.Y, ResourceNode.Y, scratchPtrSlot, cpu, goalState, out);
                addScratchIndirectStoreEdge(RegisterId.Y, ResourceNode.Y, scratchPtrSlot, cpu, goalState, out);
            }
        }

        if (allowAlu && emitResultProducers) addAslAcc(cpu, out);
        if (allowAlu && emitResultProducers) {
            addIncDecAcc(+1, cpu, requestedResults, out);
            addIncDecAcc(-1, cpu, requestedResults, out);
            addNegateToAFromA(cpu, goalState, out);
            if (resources.contains(ResourceNode.X)) addNegateToAFromRegister(ResourceNode.X, RegisterId.X, cpu, goalState, out);
            if (resources.contains(ResourceNode.Y)) addNegateToAFromRegister(ResourceNode.Y, RegisterId.Y, cpu, goalState, out);
        }

        if (!isMultiByteAssign && emitShiftProducers) {
            addShiftAcc(ShiftOp.ASL, cpu, goalState, out);
            addShiftAcc(ShiftOp.LSR, cpu, goalState, out);
            addShiftAcc(ShiftOp.ROL, cpu, goalState, out);
            addShiftAcc(ShiftOp.ROR, cpu, goalState, out);
            addOptimizedAccumulatorShiftMacroEdges(ShiftOp.ASL, cpu, goalState, out);
            addOptimizedAccumulatorShiftMacroEdges(ShiftOp.LSR, cpu, goalState, out);
        }

        if (!isMultiByteAssign && resources.contains(ResourceNode.X) && resources.contains(ResourceNode.Y)) {
            if (goalNeedsY || needsComputedIndex)
                addScratchTransferMacroEdge(ResourceNode.X, ResourceNode.Y, RegisterId.X, RegisterId.Y, scratchTemp0, cpu, out);
            if (goalNeedsX || needsComputedIndex)
                addScratchTransferMacroEdge(ResourceNode.Y, ResourceNode.X, RegisterId.Y, RegisterId.X, scratchTemp0, cpu, out);
        }

        if (allowAlu && emitResultProducers) {
            if (resources.contains(ResourceNode.X)) addScratchRegisterAluMacroEdges(ResourceNode.X, RegisterId.X, requestedAluOps, scratchTemp0, cpu, out);
            if (resources.contains(ResourceNode.Y)) addScratchRegisterAluMacroEdges(ResourceNode.Y, RegisterId.Y, requestedAluOps, scratchTemp0, cpu, out);
            if (requestedAluOps.contains(AluOp.MINUS)) {
                if (resources.contains(ResourceNode.X)) addAConflictMinusRegisterMacroEdge(ResourceNode.X, RegisterId.X, scratchTemp0, cpu, goalState, out);
                if (resources.contains(ResourceNode.Y)) addAConflictMinusRegisterMacroEdge(ResourceNode.Y, RegisterId.Y, scratchTemp0, cpu, goalState, out);
            }
            if (needsComputedIndex && requestedAluOps.contains(AluOp.PLUS)) {
                ValueProducerTable.emitNestedIndexedPlusMacroProducers(
                        producerRequests,
                        cpu,
                        goalState,
                        scratchTemp0,
                        out);
            }
            ValueProducerTable.emitNestedIndexedAluMacroProducers(
                    producerRequests,
                    cpu,
                    goalState,
                    scratchTemp0,
                    scratchPtr0,
                    out);
        }

        if (emitSignExtendProducers) {
            addSignExtendAcc(cpu, goalState, out);
        }

        ValueProducerTable.emitLiteralConstProducers(
                producerRequests,
                resources,
                cpu,
                goalState,
                allowAlu && emitResultProducers,
                out);

        if (emitIndexedLoadProducers) {
            ValueProducerTable.emitNestedIndexedLoadMacroProducers(
                    producerRequests,
                    cpu,
                    goalState,
                    scratchTemp0,
                    scratchPtr0,
                    out);
        }

        if (!isMultiByteAssign) {
            for (var scratchPtrSlot : scratchPtrSlots) {
                addNestedQIndexedPointerStoreScratchPtrBuildEdges(
                        scratchTemp0,
                        scratchPtrSlot,
                        cpu,
                        goalState,
                        out);
            }
        }

        // CopiedMemory macro-edge: emits the complete memcpy loop as one atomic edge.
        if (goal.goalSpec() instanceof FragmentGoal.MemcpySpec memcpySpec) {
            addCopiedMemoryMacroEdge(memcpySpec, goal, cpu, out);
        }

        if (allowAlu && emitResultProducers) {
            ValueProducerTable.emitRegisterIncDecPrimitiveProducers(
                    producerRequests,
                    resources,
                    cpu,
                    out);
        }

        for (Map.Entry<MemKey, Boolean> entry : bindings.entrySet()) {
            MemKey memKey = entry.getKey();
            boolean isZp = entry.getValue();
            if (isMultiByteAssign && !isActiveMultiByteBinding(memKey, activeGoalKey, activeGoalValue)) continue;

            boolean isWritable = writableBindings.contains(memKey);
            boolean emitBindingProducer = ValueProducerTable.shouldEmitBindingProducer(memKey, isWritable, producerRequests);
            if (memKey instanceof MemKey.BindingOff byteOffsetBinding) {
                boolean goalRequiresZero = new ValueSlot.Binding("0").equals(goalState.getMem(byteOffsetBinding));
                if (!emitBindingProducer) continue;
                addByteOffsetEdges(byteOffsetBinding, isZp, resources, cpu, isWritable, goalRequiresZero,
                        isMultiByteAssign, allowAlu && emitResultProducers, requestedAluOps, out);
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
                    if (requestedAluOps.contains(AluOp.MINUS)) addMinusAFromConstMacroEdge(bindingKey, cpu, goalState, out);
                    if (requestedAluOps.contains(AluOp.PLUS)) addAluImm("adc", AluOp.PLUS, bindingKey, cpu, out);
                    if (requestedAluOps.contains(AluOp.MINUS)) addAluImm("sbc", AluOp.MINUS, bindingKey, cpu, out);
                    if (requestedAluOps.contains(AluOp.AND)) addAluImm("and", AluOp.AND, bindingKey, cpu, out);
                    if (requestedAluOps.contains(AluOp.OR)) addAluImm("ora", AluOp.OR, bindingKey, cpu, out);
                    if (requestedAluOps.contains(AluOp.XOR)) addAluImm("eor", AluOp.XOR, bindingKey, cpu, out);
                    if (!isMultiByteAssign && emitIndexedLoadProducers)
                        ValueProducerTable.emitIndexedAluProducers(
                                bindingKey,
                                true,
                                false,
                                resources,
                                cpu,
                                goalState,
                                scratchTemp0,
                                scratchPtr0,
                                scratchSavedY,
                                out);
                }
                if (emitIndexedLoadProducers)
                    ValueProducerTable.emitIndexedLoadProducers(
                            bindingKey,
                            true,
                            false,
                            resources,
                            cpu,
                            goalState,
                            scratchTemp0,
                            scratchPtr0,
                            scratchSavedY,
                            out);
                if (!isMultiByteAssign) {
                    for (var scratchPtrSlot : scratchPtrSlots) {
                        addScratchPtrBuildEdges(bindingKey, false, resources, cpu, goalState, scratchPtrSlot, out);
                        addNestedQConstScratchPtrBuildEdges(bindingKey, resources, cpu, goalState, scratchPtrSlot, out);
                    }
                }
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
                    if (new ValueSlot.Binding("0").equals(goalState.getMem(bindingKey)))
                        addStoreZeroMem(bindingKey, isZp, cpu, out);
                    // In-place memory inc/dec edges: "inc {m}" / "dec {m}".
                    // Only emitted for writable destinations within ALU goals so the
                    // solver can discover optimal patterns like "stx {m1}; inc {m1}"
                    // for cross-register-to-memory increment without a load-alu-store round-trip.
                    if (!isMultiByteAssign && allowAlu && emitResultProducers) {
                        addIncDecMem(+1, bindingKey, isZp, cpu, requestedResults, out);
                        addIncDecMem(-1, bindingKey, isZp, cpu, requestedResults, out);
                    }
                }
                if (allowAlu && emitResultProducers) {
                    if (requestedAluOps.contains(AluOp.MINUS)) addMinusAFromMemMacroEdge(bindingKey, isZp, cpu, goalState, out);
                    if (requestedAluOps.contains(AluOp.PLUS)) addAluMem("adc", AluOp.PLUS, bindingKey, isZp, cpu, out);
                    if (requestedAluOps.contains(AluOp.MINUS)) addAluMem("sbc", AluOp.MINUS, bindingKey, isZp, cpu, out);
                    if (requestedAluOps.contains(AluOp.AND)) addAluMem("and", AluOp.AND, bindingKey, isZp, cpu, out);
                    if (requestedAluOps.contains(AluOp.OR)) addAluMem("ora", AluOp.OR, bindingKey, isZp, cpu, out);
                    if (requestedAluOps.contains(AluOp.XOR)) addAluMem("eor", AluOp.XOR, bindingKey, isZp, cpu, out);
                    if (!isMultiByteAssign && emitIndexedLoadProducers)
                        ValueProducerTable.emitIndexedAluProducers(
                                bindingKey,
                                false,
                                isZp,
                                resources,
                                cpu,
                                goalState,
                                scratchTemp0,
                                scratchPtr0,
                                scratchSavedY,
                                out);
                }
                if (!isMultiByteAssign && emitShiftProducers) {
                    addShiftMem(ShiftOp.ASL, bindingKey, isZp, cpu, goalState, out);
                    addShiftMem(ShiftOp.LSR, bindingKey, isZp, cpu, goalState, out);
                    addShiftMem(ShiftOp.ROL, bindingKey, isZp, cpu, goalState, out);
                    addShiftMem(ShiftOp.ROR, bindingKey, isZp, cpu, goalState, out);
                }
                if (emitIndexedLoadProducers)
                    ValueProducerTable.emitIndexedLoadProducers(
                            bindingKey,
                            false,
                            isZp,
                            resources,
                            cpu,
                            goalState,
                            scratchTemp0,
                            scratchPtr0,
                            scratchSavedY,
                            out);
                if (!isMultiByteAssign) {
                    for (var scratchPtrSlot : scratchPtrSlots) {
                        addScratchPtrBuildEdges(bindingKey, isZp, resources, cpu, goalState, scratchPtrSlot, out);
                        if (isZp) {
                            addNestedQScratchPtrBuildEdges(bindingKey, cpu, goalState, scratchPtrSlot, out);
                        }
                    }
                }
            }
        }

        return out;
    }

    private static List<FragmentEdge> outgoingSpecializedMultiByteGoal(FragmentGoal goal, Cpu65xx cpu) {
        List<FragmentEdge> out = new ArrayList<>();
        MachineState goalState = goal.goalState();
        switch (goal.kind()) {
            case MULTI_BYTE_ALU -> {
                FragmentGoal.MultiByteAluSpec spec = (FragmentGoal.MultiByteAluSpec) goal.goalSpec();
                out.add(new FragmentEdge(
                        s -> allWideBytesKnown(s, spec.leftBinding(), spec.width())
                                && allWideBytesKnown(s, spec.rightBinding(), spec.width()),
                        s -> applyWideGoalMem(goalState, s),
                        buildMultiByteAluOps(spec, cpu)));
            }
            case MULTI_BYTE_SHIFT -> {
                FragmentGoal.MultiByteShiftSpec spec = (FragmentGoal.MultiByteShiftSpec) goal.goalSpec();
                out.add(new FragmentEdge(
                        s -> allWideBytesKnown(s, spec.srcBinding(), spec.width()),
                        s -> applyWideGoalMem(goalState, s),
                        buildMultiByteShiftOps(spec, cpu)));
            }
            case MULTI_BYTE_INC_DEC -> {
                FragmentGoal.MultiByteIncDecSpec spec = (FragmentGoal.MultiByteIncDecSpec) goal.goalSpec();
                out.add(new FragmentEdge(
                        s -> allWideBytesKnown(s, spec.srcBinding(), spec.width()),
                        s -> applyWideGoalMem(goalState, s),
                        buildMultiByteIncDecOps(spec, cpu)));
            }
            case MULTI_BYTE_COMPARE_BRANCH -> {
                FragmentGoal.MultiByteCompareBranchSpec spec = (FragmentGoal.MultiByteCompareBranchSpec) goal.goalSpec();
                MicroOps ops = buildMultiByteCompareBranchOps(spec, cpu);
                if (ops != null) {
                    out.add(new FragmentEdge(
                            s -> allWideBytesKnown(s, spec.leftBinding(), spec.width())
                                    && allWideBytesKnown(s, spec.rightBinding(), spec.width()),
                            s -> s.withRegister(ResourceNode.A, goalState.get(ResourceNode.A))
                                    .withCarry(CarryState.UNKNOWN),
                            ops));
                }
            }
            default -> throw new IllegalStateException("Unexpected specialized goal kind: " + goal.kind());
        }
        return out;
    }

    private static boolean allWideBytesKnown(MachineState state, String binding, int width) {
        for (int i = 0; i < width; i++) {
            if (state.getMem(new MemKey.BindingOff(binding, i)) instanceof ValueSlot.Unknown) return false;
        }
        return true;
    }

    private static MachineState applyWideGoalMem(MachineState goalState, MachineState state) {
        MachineState next = state;
        for (MemKey memKey : goalState.memKeys()) {
            next = next.withMem(memKey, goalState.getMem(memKey));
        }
        return next.withCarry(CarryState.UNKNOWN);
    }

    private static MicroOps buildMultiByteAluOps(FragmentGoal.MultiByteAluSpec spec, Cpu65xx cpu) {
        MicroOps.Builder b = MicroOps.builder(cpu);
        for (int i = 0; i < spec.width(); i++) {
            b.add(new MicroOp.Load(RegisterId.A, wideByteAddr(spec.leftBinding(), spec.leftZp(), i)));
            if (i == 0) {
                if (spec.aluOp() == AluOp.PLUS) b.add(new MicroOp.Clc());
                else if (spec.aluOp() == AluOp.MINUS) b.add(new MicroOp.Sec());
            }
            b.add(switch (spec.aluOp()) {
                case PLUS -> new MicroOp.Adc(wideRightAddr(spec, i));
                case MINUS -> new MicroOp.Sbc(wideRightAddr(spec, i));
                case AND -> new MicroOp.And(wideRightAddr(spec, i));
                case OR -> new MicroOp.Ora(wideRightAddr(spec, i));
                case XOR -> new MicroOp.Eor(wideRightAddr(spec, i));
            });
            b.add(new MicroOp.Store(RegisterId.A, wideByteAddr(spec.dstBinding(), spec.dstZp(), i)));
        }
        return b.build();
    }

    private static MicroOps buildMultiByteShiftOps(FragmentGoal.MultiByteShiftSpec spec, Cpu65xx cpu) {
        MicroOps.Builder b = MicroOps.builder(cpu);
        addWideCopyIfNeeded(b, spec.srcBinding(), spec.srcZp(), spec.dstBinding(), spec.dstZp(), spec.width());
        for (int step = 0; step < spec.count(); step++) {
            if (spec.left()) {
                b.add(new MicroOp.Asl(wideByteAddr(spec.dstBinding(), spec.dstZp(), 0)));
                for (int i = 1; i < spec.width(); i++) {
                    b.add(new MicroOp.Rol(wideByteAddr(spec.dstBinding(), spec.dstZp(), i)));
                }
            } else {
                int hi = spec.width() - 1;
                if (spec.signed()) {
                    b.add(new MicroOp.Load(RegisterId.A, wideByteAddr(spec.dstBinding(), spec.dstZp(), hi)));
                    b.add(new MicroOp.Cmp(RegisterId.A, Addr.imm("#$80")));
                    b.add(new MicroOp.Ror(wideByteAddr(spec.dstBinding(), spec.dstZp(), hi)));
                } else {
                    b.add(new MicroOp.Lsr(wideByteAddr(spec.dstBinding(), spec.dstZp(), hi)));
                }
                for (int i = hi - 1; i >= 0; i--) {
                    b.add(new MicroOp.Ror(wideByteAddr(spec.dstBinding(), spec.dstZp(), i)));
                }
            }
        }
        return b.build();
    }

    private static void addByteShiftByRegisterMacroEdge(
            FragmentGoal.ByteShiftBySpec spec,
            Cpu65xx cpu,
            MachineState goalState,
            List<FragmentEdge> out) {
        if (spec.dstNode() != ResourceNode.A) return;
        if (spec.shiftOp() != ShiftOp.ASL && spec.shiftOp() != ShiftOp.LSR
                && spec.shiftOp() != ShiftOp.ROL && spec.shiftOp() != ShiftOp.ROR) return;

        RegisterId countReg = registerIdForCountValue(spec.countValue());
        ResourceNode countNode = resourceNodeForRegisterId(countReg);
        if (countNode == null) return;

        MicroOps ops = buildByteShiftByRegisterOps(spec.shiftOp(), countReg, cpu);
        if (ops == null) return;

        out.add(new FragmentEdge(
                s -> {
                    ValueSlot aVal = s.get(ResourceNode.A);
                    ValueSlot countVal = s.get(countNode);
                    if (aVal instanceof ValueSlot.Unknown || countVal instanceof ValueSlot.Unknown) return false;
                    return goalState.containsSubterm(new ValueSlot.ShiftedBy(spec.shiftOp(), countVal, aVal));
                },
                s -> s.withRegister(ResourceNode.A, new ValueSlot.ShiftedBy(spec.shiftOp(), s.get(countNode), s.get(ResourceNode.A)))
                        .withRegister(countNode, new ValueSlot.Const(0))
                        .withCarry(CarryState.UNKNOWN),
                ops));
    }

    private static MicroOps buildByteShiftByRegisterOps(ShiftOp shiftOp, RegisterId countReg, Cpu65xx cpu) {
        MicroOps.Builder b = MicroOps.builder(cpu);
        MicroOp cmpZero = new MicroOp.Cmp(countReg, Addr.imm("#0"));
        MicroOp branchDone = new MicroOp.Branch(dk.camelot64.kickc.fragment.microop.BranchCond.EQ, "!e+");
        MicroOp shift = shiftMicroOp(shiftOp, Addr.acc());
        MicroOp decCount = new MicroOp.DecReg(countReg);
        MicroOp branchLoop = new MicroOp.Branch(dk.camelot64.kickc.fragment.microop.BranchCond.NEQ, "!-");
        if (cmpZero.info(cpu) == null || branchDone.info(cpu) == null || shift.info(cpu) == null
                || decCount.info(cpu) == null || branchLoop.info(cpu) == null) return null;

        b.add(cmpZero);
        b.add(branchDone);
        b.add(new MicroOp.Label("!:"));
        b.add(shift);
        b.add(decCount);
        b.add(branchLoop);
        b.add(new MicroOp.Label("!e:"));
        return b.build();
    }

    private static RegisterId registerIdForCountValue(ValueSlot countValue) {
        if (!(countValue instanceof ValueSlot.Binding binding)) return null;
        return switch (binding.name()) {
            case "xval" -> RegisterId.X;
            case "yval" -> RegisterId.Y;
            default -> null;
        };
    }

    private static ResourceNode resourceNodeForRegisterId(RegisterId reg) {
        return switch (reg) {
            case X -> ResourceNode.X;
            case Y -> ResourceNode.Y;
            default -> null;
        };
    }

    private static MicroOps buildMultiByteIncDecOps(FragmentGoal.MultiByteIncDecSpec spec, Cpu65xx cpu) {
        MicroOps.Builder b = MicroOps.builder(cpu);
        addWideCopyIfNeeded(b, spec.srcBinding(), spec.srcZp(), spec.dstBinding(), spec.dstZp(), spec.width());
        if (spec.increment()) {
            for (int i = 0; i < spec.width() - 1; i++) {
                b.add(new MicroOp.Inc(wideByteAddr(spec.dstBinding(), spec.dstZp(), i)));
                b.add(new MicroOp.Branch(dk.camelot64.kickc.fragment.microop.BranchCond.NEQ, "!e+"));
            }
            b.add(new MicroOp.Inc(wideByteAddr(spec.dstBinding(), spec.dstZp(), spec.width() - 1)));
            b.add(new MicroOp.Label("!e:"));
        } else {
            for (int i = 0; i < spec.width() - 1; i++) {
                char lbl = (char) ('a' + i);
                b.add(new MicroOp.Load(RegisterId.A, wideByteAddr(spec.dstBinding(), spec.dstZp(), i)));
                b.add(new MicroOp.Branch(dk.camelot64.kickc.fragment.microop.BranchCond.NEQ, "!" + lbl + "+"));
            }
            for (int i = spec.width() - 1; i > 0; i--) {
                b.add(new MicroOp.Dec(wideByteAddr(spec.dstBinding(), spec.dstZp(), i)));
                char lbl = (char) ('a' + (i - 1));
                b.add(new MicroOp.Label("!" + lbl + ":"));
            }
            b.add(new MicroOp.Dec(wideByteAddr(spec.dstBinding(), spec.dstZp(), 0)));
        }
        return b.build();
    }

    /**
     * Builds the micro-op sequence for a multi-byte compare/branch.
     *
     * <p>Supported shapes:
     * <ul>
     *   <li><b>EQ/NEQ</b> — byte-by-byte {@code lda+cmp+bne} short-circuit chain (same for signed/unsigned)</li>
     *   <li><b>Unsigned LT</b> — high-to-low byte comparison: compare MSB first, branch if unequal,
     *       fall through to next lower byte; final byte uses {@code bcc} for LT</li>
     *   <li><b>Unsigned GE</b> — same structure as LT but final branch uses {@code bcs}</li>
     *   <li><b>Signed LT/GE</b> — XOR MSBs to check sign difference, then unsigned compare on remaining bytes.
     *       Uses the {@code sec; sbc; bvc !+; eor #$80; !:} signed comparison pattern on the MSB,
     *       then unsigned high-to-low on lower bytes.</li>
     * </ul>
     */
    private static MicroOps buildMultiByteCompareBranchOps(FragmentGoal.MultiByteCompareBranchSpec spec, Cpu65xx cpu) {
        String op = spec.compareOp();
        if ("EQ".equals(op) || "NEQ".equals(op)) {
            return buildMultiByteEqNeqOps(spec, cpu);
        }
        if ("LT".equals(op) || "GE".equals(op)) {
            if (spec.signed()) {
                return buildMultiByteSignedLtGeOps(spec, cpu);
            } else {
                return buildMultiByteUnsignedLtGeOps(spec, cpu);
            }
        }
        return null;
    }

    /**
     * EQ/NEQ: byte-by-byte compare from low to high with short-circuit on mismatch.
     * For EQ: all bytes must match → branch to label on final beq.
     * For NEQ: any mismatch → branch to label on any bne.
     */
    private static MicroOps buildMultiByteEqNeqOps(FragmentGoal.MultiByteCompareBranchSpec spec, Cpu65xx cpu) {
        MicroOps.Builder b = MicroOps.builder(cpu);
        Addr rightAddr;
        for (int i = 0; i < spec.width(); i++) {
            b.add(new MicroOp.Load(RegisterId.A, wideByteAddr(spec.leftBinding(), spec.leftZp(), i)));
            rightAddr = spec.rightConst()
                    ? Addr.imm(formatImmediateOffset(spec.rightBinding(), i))
                    : wideByteAddr(spec.rightBinding(), spec.rightZp(), i);
            b.add(new MicroOp.Cmp(RegisterId.A, rightAddr));
            if (i < spec.width() - 1) {
                // Short-circuit: if any byte differs, skip to done label for NEQ,
                // or skip to "not equal" for EQ
                b.add(new MicroOp.Branch(dk.camelot64.kickc.fragment.microop.BranchCond.NEQ, "!e+"));
            }
        }
        // Final branch: the last cmp sets Z flag
        if ("EQ".equals(spec.compareOp())) {
            b.add(new MicroOp.Branch(dk.camelot64.kickc.fragment.microop.BranchCond.EQ, "{la1}"));
        } else {
            b.add(new MicroOp.Branch(dk.camelot64.kickc.fragment.microop.BranchCond.NEQ, "{la1}"));
        }
        b.add(new MicroOp.Label("!e:"));
        return b.build();
    }

    /**
     * Unsigned LT/GE: high-to-low byte comparison.
     *
     * <p>Compare MSB first. If MSB differs, the carry flag after {@code cmp} tells us
     * the ordering. If equal, fall through to the next lower byte. The final byte's
     * carry determines the result.
     *
     * <p>For LT: branch taken when C=0 ({@code bcc}).
     * For GE: branch taken when C=1 ({@code bcs}).
     */
    private static MicroOps buildMultiByteUnsignedLtGeOps(FragmentGoal.MultiByteCompareBranchSpec spec, Cpu65xx cpu) {
        MicroOps.Builder b = MicroOps.builder(cpu);
        dk.camelot64.kickc.fragment.microop.BranchCond trueCond =
                "LT".equals(spec.compareOp())
                        ? dk.camelot64.kickc.fragment.microop.BranchCond.LT_U
                        : dk.camelot64.kickc.fragment.microop.BranchCond.GE_U;
        dk.camelot64.kickc.fragment.microop.BranchCond falseCond =
                "LT".equals(spec.compareOp())
                        ? dk.camelot64.kickc.fragment.microop.BranchCond.GE_U
                        : dk.camelot64.kickc.fragment.microop.BranchCond.LT_U;

        for (int i = spec.width() - 1; i >= 0; i--) {
            b.add(new MicroOp.Load(RegisterId.A, wideByteAddr(spec.leftBinding(), spec.leftZp(), i)));
            Addr rightAddr = spec.rightConst()
                    ? Addr.imm(formatImmediateOffset(spec.rightBinding(), i))
                    : wideByteAddr(spec.rightBinding(), spec.rightZp(), i);
            b.add(new MicroOp.Cmp(RegisterId.A, rightAddr));
            if (i > 0) {
                // If this byte shows definite ordering, branch immediately
                b.add(new MicroOp.Branch(trueCond, "{la1}"));
                b.add(new MicroOp.Branch(dk.camelot64.kickc.fragment.microop.BranchCond.NEQ, "!e+"));
            }
        }
        // Final byte: just branch on the condition
        b.add(new MicroOp.Branch(trueCond, "{la1}"));
        b.add(new MicroOp.Label("!e:"));
        return b.build();
    }

    /**
     * Signed LT/GE: sign-aware MSB comparison + unsigned lower bytes.
     *
     * <p>Strategy: compare MSB using the signed comparison pattern
     * ({@code sec; lda left_msb; sbc right_msb; bvc !+; eor #$80; !:})
     * which leaves N flag reflecting the true signed ordering of the MSBs.
     * If MSBs are equal (Z=1 after the sbc), fall through to unsigned
     * comparison of the remaining bytes from high to low.
     *
     * <p>For signed LT: branch taken when N=1 ({@code bmi}).
     * For signed GE: branch taken when N=0 ({@code bpl}).
     */
    private static MicroOps buildMultiByteSignedLtGeOps(FragmentGoal.MultiByteCompareBranchSpec spec, Cpu65xx cpu) {
        MicroOps.Builder b = MicroOps.builder(cpu);
        int msb = spec.width() - 1;
        dk.camelot64.kickc.fragment.microop.BranchCond signedTrueCond =
                "LT".equals(spec.compareOp())
                        ? dk.camelot64.kickc.fragment.microop.BranchCond.MINUS
                        : dk.camelot64.kickc.fragment.microop.BranchCond.PLUS;

        // Signed MSB comparison: sec; lda left_msb; sbc right_msb; bvc !+; eor #$80; !:
        b.add(new MicroOp.Load(RegisterId.A, wideByteAddr(spec.leftBinding(), spec.leftZp(), msb)));
        b.add(new MicroOp.Sec());
        Addr rightMsbAddr = spec.rightConst()
                ? Addr.imm(formatImmediateOffset(spec.rightBinding(), msb))
                : wideByteAddr(spec.rightBinding(), spec.rightZp(), msb);
        b.add(new MicroOp.Sbc(rightMsbAddr));
        b.add(new MicroOp.Branch(dk.camelot64.kickc.fragment.microop.BranchCond.V_CLR, "!msb+"));
        b.add(new MicroOp.Eor(Addr.imm("#$80")));
        b.add(new MicroOp.Label("!msb:"));

        if (spec.width() == 1) {
            // Single byte signed — just branch on sign
            b.add(new MicroOp.Branch(signedTrueCond, "{la1}"));
        } else {
            // If MSBs differ (N set or clear after signed subtract), branch on sign
            b.add(new MicroOp.Branch(signedTrueCond, "{la1}"));
            // If MSBs are not equal, the comparison is decided — skip lower bytes
            b.add(new MicroOp.Branch(dk.camelot64.kickc.fragment.microop.BranchCond.NEQ, "!e+"));

            // Unsigned comparison of remaining bytes (high to low)
            dk.camelot64.kickc.fragment.microop.BranchCond unsignedTrueCond =
                    "LT".equals(spec.compareOp())
                            ? dk.camelot64.kickc.fragment.microop.BranchCond.LT_U
                            : dk.camelot64.kickc.fragment.microop.BranchCond.GE_U;

            for (int i = msb - 1; i >= 0; i--) {
                b.add(new MicroOp.Load(RegisterId.A, wideByteAddr(spec.leftBinding(), spec.leftZp(), i)));
                Addr rightAddr = spec.rightConst()
                        ? Addr.imm(formatImmediateOffset(spec.rightBinding(), i))
                        : wideByteAddr(spec.rightBinding(), spec.rightZp(), i);
                b.add(new MicroOp.Cmp(RegisterId.A, rightAddr));
                if (i > 0) {
                    b.add(new MicroOp.Branch(unsignedTrueCond, "{la1}"));
                    b.add(new MicroOp.Branch(dk.camelot64.kickc.fragment.microop.BranchCond.NEQ, "!e+"));
                }
            }
            b.add(new MicroOp.Branch(unsignedTrueCond, "{la1}"));
            b.add(new MicroOp.Label("!e:"));
        }
        return b.build();
    }

    private static void addWideCopyIfNeeded(MicroOps.Builder b, String srcBinding, boolean srcZp, String dstBinding, boolean dstZp, int width) {
        if (srcBinding.equals(dstBinding) && srcZp == dstZp) return;
        for (int i = 0; i < width; i++) {
            b.add(new MicroOp.Load(RegisterId.A, wideByteAddr(srcBinding, srcZp, i)));
            b.add(new MicroOp.Store(RegisterId.A, wideByteAddr(dstBinding, dstZp, i)));
        }
    }

    private static Addr wideByteAddr(String binding, boolean zp, int byteIndex) {
        return zp ? Addr.zpOff(binding, byteIndex) : Addr.absOff(binding, byteIndex);
    }

    private static Addr wideRightAddr(FragmentGoal.MultiByteAluSpec spec, int byteIndex) {
        if (spec.rightConst()) return Addr.imm(formatImmediateOffset(spec.rightBinding(), byteIndex));
        return wideByteAddr(spec.rightBinding(), spec.rightZp(), byteIndex);
    }

    private static boolean goalNeedsSecondaryScratchPtr(MachineState goalState) {
        for (MemKey key : goalState.memKeys()) {
            if (!(key instanceof MemKey.ScratchPtrIndexed)) continue;
            ValueSlot goalValue = goalState.getMem(key);
            if (goalValue instanceof ValueSlot.StoredIndexed si
                    && (containsIndexedLoadFromPointerWord(si.value())
                    || containsAbsolutePointerIndexedLoad(si.value()))) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsIndexedLoadFromPointerWord(ValueSlot value) {
        if (value instanceof ValueSlot.IndexedLoad il) {
            if (il.ptr() instanceof ValueSlot.WordValue) return true;
            return containsIndexedLoadFromPointerWord(il.ptr()) || containsIndexedLoadFromPointerWord(il.idx());
        }
        if (value instanceof ValueSlot.Result r)
            return containsIndexedLoadFromPointerWord(r.left()) || containsIndexedLoadFromPointerWord(r.right());
        if (value instanceof ValueSlot.Shifted s)
            return containsIndexedLoadFromPointerWord(s.operand());
        if (value instanceof ValueSlot.WordValue w)
            return containsIndexedLoadFromPointerWord(w.lo()) || containsIndexedLoadFromPointerWord(w.hi());
        if (value instanceof ValueSlot.CompareResult c)
            return containsIndexedLoadFromPointerWord(c.left()) || containsIndexedLoadFromPointerWord(c.right());
        if (value instanceof ValueSlot.SignExtend sx)
            return containsIndexedLoadFromPointerWord(sx.operand());
        if (value instanceof ValueSlot.StoredIndexed si)
            return containsIndexedLoadFromPointerWord(si.ptr())
                    || containsIndexedLoadFromPointerWord(si.idx())
                    || containsIndexedLoadFromPointerWord(si.value());
        if (value instanceof ValueSlot.ByteOf bo)
            return containsIndexedLoadFromPointerWord(bo.operand());
        return false;
    }

    private static boolean containsAbsolutePointerIndexedLoad(ValueSlot value) {
        if (value instanceof ValueSlot.IndexedLoad il) {
            if (il.ptr() instanceof ValueSlot.Binding binding
                    && binding.name() != null
                    && !binding.name().isEmpty()
                    && binding.name().charAt(0) == 'm') {
                return true;
            }
            return containsAbsolutePointerIndexedLoad(il.ptr()) || containsAbsolutePointerIndexedLoad(il.idx());
        }
        if (value instanceof ValueSlot.Result r)
            return containsAbsolutePointerIndexedLoad(r.left()) || containsAbsolutePointerIndexedLoad(r.right());
        if (value instanceof ValueSlot.Shifted s)
            return containsAbsolutePointerIndexedLoad(s.operand());
        if (value instanceof ValueSlot.WordValue w)
            return containsAbsolutePointerIndexedLoad(w.lo()) || containsAbsolutePointerIndexedLoad(w.hi());
        if (value instanceof ValueSlot.CompareResult c)
            return containsAbsolutePointerIndexedLoad(c.left()) || containsAbsolutePointerIndexedLoad(c.right());
        if (value instanceof ValueSlot.SignExtend sx)
            return containsAbsolutePointerIndexedLoad(sx.operand());
        if (value instanceof ValueSlot.StoredIndexed si)
            return containsAbsolutePointerIndexedLoad(si.ptr())
                    || containsAbsolutePointerIndexedLoad(si.idx())
                    || containsAbsolutePointerIndexedLoad(si.value());
        if (value instanceof ValueSlot.ByteOf bo)
            return containsAbsolutePointerIndexedLoad(bo.operand());
        return false;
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

    private static void addIncDecAcc(int signedDelta, Cpu65xx cpu, List<ValueSlot> requestedResults, List<FragmentEdge> out) {
        if (requestedResults.isEmpty()) return;
        MicroOp microOp = signedDelta > 0 ? new MicroOp.Inc(Addr.acc()) : new MicroOp.Dec(Addr.acc());
        if (microOp.info(cpu) == null) return;
        out.add(new FragmentEdge(
                s -> {
                    ValueSlot aVal = s.get(ResourceNode.A);
                    if (aVal instanceof ValueSlot.Unknown) return false;
                    for (ValueSlot result : requestedResults) {
                        java.util.OptionalInt remaining = ValueSlotAlgebra.remainingDeltaTo(aVal, result);
                        if (remaining.isPresent() && remaining.getAsInt() == signedDelta) return true;
                    }
                    return false;
                },
                s -> s.withRegister(ResourceNode.A, ValueSlotAlgebra.applyDelta(s.get(ResourceNode.A), signedDelta))
                        .withCarry(CarryState.UNKNOWN),
                microOp, cpu));
    }

    private static void addNegateToAFromA(Cpu65xx cpu, MachineState goalState, List<FragmentEdge> out) {
        MicroOp eorFF = new MicroOp.Eor(Addr.imm("#$ff"));
        MicroOp clc = new MicroOp.Clc();
        MicroOp adcOne = new MicroOp.Adc(Addr.imm("#$01"));
        if (eorFF.info(cpu) == null || clc.info(cpu) == null || adcOne.info(cpu) == null) return;

        out.add(new FragmentEdge(
                s -> {
                    ValueSlot aVal = s.get(ResourceNode.A);
                    return !(aVal instanceof ValueSlot.Unknown)
                            && goalState.containsSubterm(new ValueSlot.Result(AluOp.MINUS, new ValueSlot.Const(0), aVal));
                },
                s -> s.withRegister(ResourceNode.A,
                                new ValueSlot.Result(AluOp.MINUS, new ValueSlot.Const(0), s.get(ResourceNode.A)))
                        .withCarry(CarryState.UNKNOWN),
                MicroOps.of(cpu, eorFF, clc, adcOne)));
    }

    private static void addNegateToAFromRegister(
            ResourceNode srcNode,
            RegisterId srcReg,
            Cpu65xx cpu,
            MachineState goalState,
            List<FragmentEdge> out) {
        MicroOp decReg = new MicroOp.DecReg(srcReg);
        MicroOp transfer = new MicroOp.Transfer(srcReg, RegisterId.A);
        MicroOp eorFF = new MicroOp.Eor(Addr.imm("#$ff"));
        if (decReg.info(cpu) == null || transfer.info(cpu) == null || eorFF.info(cpu) == null) return;

        out.add(new FragmentEdge(
                s -> {
                    ValueSlot srcVal = s.get(srcNode);
                    return !(srcVal instanceof ValueSlot.Unknown)
                            && goalState.containsSubterm(new ValueSlot.Result(AluOp.MINUS, new ValueSlot.Const(0), srcVal));
                },
                s -> s.withRegister(srcNode, ValueSlotAlgebra.applyDelta(s.get(srcNode), -1))
                        .withRegister(ResourceNode.A,
                                new ValueSlot.Result(AluOp.MINUS, new ValueSlot.Const(0), s.get(srcNode)))
                        .withCarry(CarryState.UNKNOWN),
                MicroOps.of(cpu, decReg, transfer, eorFF)));
    }

    private static void addSignExtendAcc(Cpu65xx cpu, MachineState goalState, List<FragmentEdge> out) {
        MicroOp ora7f = new MicroOp.Ora(Addr.imm("#$7f"));
        MicroOp branch = new MicroOp.Branch(dk.camelot64.kickc.fragment.microop.BranchCond.MINUS, "!+");
        MicroOp lda0 = new MicroOp.LoadImm(RegisterId.A, "#0");
        MicroOp label = new MicroOp.Label("!:");
        if (ora7f.info(cpu) == null || branch.info(cpu) == null || lda0.info(cpu) == null || label.info(cpu) == null) return;

        out.add(new FragmentEdge(
                s -> {
                    ValueSlot aVal = s.get(ResourceNode.A);
                    return !(aVal instanceof ValueSlot.Unknown)
                            && goalState.containsSubterm(new ValueSlot.SignExtend(aVal));
                },
                s -> s.withRegister(ResourceNode.A, new ValueSlot.SignExtend(s.get(ResourceNode.A))),
                MicroOps.of(cpu, ora7f, branch, lda0, label)));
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
     * Prefer keeping a computed nested index in Y when the accumulator currently holds a value
     * loaded via the live Y index and the solver only needs an index register for a later step.
     */
    private static boolean shouldPreferYComputedIndex(MachineState state) {
        ValueSlot aVal = state.get(ResourceNode.A);
        ValueSlot yVal = state.get(ResourceNode.Y);
        return aVal instanceof ValueSlot.IndexedLoad indexedLoad
                && !(yVal instanceof ValueSlot.Unknown)
                && indexedLoad.idx().equals(yVal);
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
            ScratchSlot scratchSlot,
            Cpu65xx cpu, List<FragmentEdge> out) {
        MicroOp storeOp = new MicroOp.Store(srcReg, new Addr.ZpScratch(scratchSlot));
        MicroOp loadOp  = new MicroOp.Load(dstReg, new Addr.ZpScratch(scratchSlot));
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
            boolean allowAlu,
            EnumSet<AluOp> requestedAluOps,
            List<FragmentEdge> out) {
        if (isConstantBinding(binding.name())) {
            addLoadImmOffset(RegisterId.A, ResourceNode.A, binding.name(), binding.offset(), cpu, out);
            if (!accumulatorOnly && resources.contains(ResourceNode.X))
                addLoadImmOffset(RegisterId.X, ResourceNode.X, binding.name(), binding.offset(), cpu, out);
            if (!accumulatorOnly && resources.contains(ResourceNode.Y))
                addLoadImmOffset(RegisterId.Y, ResourceNode.Y, binding.name(), binding.offset(), cpu, out);
            if (!accumulatorOnly && resources.contains(ResourceNode.Z))
                addLoadImmOffset(RegisterId.Z, ResourceNode.Z, binding.name(), binding.offset(), cpu, out);
            if (allowAlu) {
                if (requestedAluOps.contains(AluOp.PLUS)) addAluImmOffset(AluOp.PLUS, binding.name(), binding.offset(), cpu, out);
                if (requestedAluOps.contains(AluOp.MINUS)) addAluImmOffset(AluOp.MINUS, binding.name(), binding.offset(), cpu, out);
                if (requestedAluOps.contains(AluOp.AND)) addAluImmOffset(AluOp.AND, binding.name(), binding.offset(), cpu, out);
                if (requestedAluOps.contains(AluOp.OR)) addAluImmOffset(AluOp.OR, binding.name(), binding.offset(), cpu, out);
                if (requestedAluOps.contains(AluOp.XOR)) addAluImmOffset(AluOp.XOR, binding.name(), binding.offset(), cpu, out);
            }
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
        if (allowAlu) {
            if (requestedAluOps.contains(AluOp.PLUS)) addAluMemOffset(AluOp.PLUS, binding.name(), binding.offset(), isZp, cpu, out);
            if (requestedAluOps.contains(AluOp.MINUS)) addAluMemOffset(AluOp.MINUS, binding.name(), binding.offset(), isZp, cpu, out);
            if (requestedAluOps.contains(AluOp.AND)) addAluMemOffset(AluOp.AND, binding.name(), binding.offset(), isZp, cpu, out);
            if (requestedAluOps.contains(AluOp.OR)) addAluMemOffset(AluOp.OR, binding.name(), binding.offset(), isZp, cpu, out);
            if (requestedAluOps.contains(AluOp.XOR)) addAluMemOffset(AluOp.XOR, binding.name(), binding.offset(), isZp, cpu, out);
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
    // In-place memory inc/dec edges
    // ======================================================================

    /**
     * In-place memory increment/decrement edge: {@code inc {m}} or {@code dec {m}}.
     *
     * <p>This edge modifies M[binding] in place by {@code signedDelta} (+1 or -1),
     * emitting the native 6502 {@code inc}/{@code dec} instruction.  It is only
     * emitted inside the {@code isWritable} block so it is never applied to source
     * bindings that must not be side-effected.
     *
     * <p>With this edge the A* solver can discover short patterns such as
     * <ul>
     *   <li>{@code inc {m1}} for {@code vbum1 = _inc_vbum1} (self-increment)</li>
     *   <li>{@code stx {m1}; inc {m1}} for {@code vbum1 = _inc_vbuxx} (cross-register)</li>
     * </ul>
     * without a load-ALU-store round-trip.
     *
     * @param signedDelta +1 for increment, -1 for decrement
     * @param memKey      the writable memory binding (e.g. {@code MemKey.Binding("m1")})
     * @param zp          {@code true} if the binding is in zero page
     * @param requestedResults the list of currently unsatisfied {@link ValueSlot.Result} goal terms
     */
    private static void addIncDecMem(
            int signedDelta,
            MemKey.Binding memKey, boolean zp,
            Cpu65xx cpu,
            List<ValueSlot> requestedResults,
            List<FragmentEdge> out) {
        if (requestedResults.isEmpty()) return;
        String name = memKey.name();
        Addr addr = zp ? Addr.zp(name) : Addr.abs(name);
        MicroOp microOp = signedDelta > 0 ? new MicroOp.Inc(addr) : new MicroOp.Dec(addr);
        if (microOp.info(cpu) == null) return;
        out.add(new FragmentEdge(
                s -> {
                    ValueSlot memVal = s.getMem(memKey);
                    if (memVal instanceof ValueSlot.Unknown) return false;
                    for (ValueSlot result : requestedResults) {
                        java.util.OptionalInt remaining = ValueSlotAlgebra.remainingDeltaTo(memVal, result);
                        if (remaining.isPresent() && remaining.getAsInt() == signedDelta) return true;
                    }
                    return false;
                },
                s -> s.withMem(memKey, ValueSlotAlgebra.applyDelta(s.getMem(memKey), signedDelta)),
                microOp, cpu));
    }

    private static void addScratchPtrBuildEdges(
            MemKey.Binding bindingKey,
            boolean zp,
            ResourceSet resources,
            Cpu65xx cpu,
            MachineState goalState,
            dk.camelot64.kickc.fragment.microop.ScratchSlot scratchPtr,
            List<FragmentEdge> out) {
        ValueSlot ptrWord = pointerWordValue(bindingKey);
        if (!goalState.containsSubterm(ptrWord)) return;

        addScratchPtrBuildEdge(bindingKey, zp, ResourceNode.A, RegisterId.A, cpu, goalState, scratchPtr, out);
        addScratchPtrBuildEdgePreserveA(bindingKey, zp, cpu, goalState, scratchPtr, out);
        if (resources.contains(ResourceNode.X)) {
            addScratchPtrBuildEdge(bindingKey, zp, ResourceNode.X, RegisterId.X, cpu, goalState, scratchPtr, out);
        }
        if (resources.contains(ResourceNode.Y)) {
            addScratchPtrBuildEdge(bindingKey, zp, ResourceNode.Y, RegisterId.Y, cpu, goalState, scratchPtr, out);
        }
        if (resources.contains(ResourceNode.Z)) {
            addScratchPtrBuildEdge(bindingKey, zp, ResourceNode.Z, RegisterId.Z, cpu, goalState, scratchPtr, out);
        }
    }

    private static void addNestedQConstScratchPtrBuildEdges(
            MemKey.Binding bindingKey,
            ResourceSet resources,
            Cpu65xx cpu,
            MachineState goalState,
            dk.camelot64.kickc.fragment.microop.ScratchSlot scratchPtr,
            List<FragmentEdge> out) {
        ValueSlot ptrWord = qPointerWordValue(bindingKey);
        if (!goalState.containsSubterm(ptrWord)) return;

        addNestedQConstScratchPtrBuildEdge(bindingKey, ResourceNode.A, RegisterId.A, cpu, goalState, scratchPtr, out);
        addNestedQConstScratchPtrBuildEdgePreserveA(bindingKey, cpu, goalState, scratchPtr, out);
        if (resources.contains(ResourceNode.X)) {
            addNestedQConstScratchPtrBuildEdge(bindingKey, ResourceNode.X, RegisterId.X, cpu, goalState, scratchPtr, out);
        }
        if (resources.contains(ResourceNode.Y)) {
            addNestedQConstScratchPtrBuildEdge(bindingKey, ResourceNode.Y, RegisterId.Y, cpu, goalState, scratchPtr, out);
        }
        if (resources.contains(ResourceNode.Z)) {
            addNestedQConstScratchPtrBuildEdge(bindingKey, ResourceNode.Z, RegisterId.Z, cpu, goalState, scratchPtr, out);
        }
    }

    private static void addNestedQConstScratchPtrBuildEdge(
            MemKey.Binding bindingKey,
            ResourceNode carrierNode,
            RegisterId carrierReg,
            Cpu65xx cpu,
            MachineState goalState,
            dk.camelot64.kickc.fragment.microop.ScratchSlot scratchPtr,
            List<FragmentEdge> out) {
        ValueSlot ptrWord = qPointerWordValue(bindingKey);
        Addr loAddr = Addr.abs(bindingKey.name());
        Addr hiAddr = Addr.absOff(bindingKey.name(), 1);
        MicroOp loadLo = new MicroOp.Load(carrierReg, loAddr);
        MicroOp storeLo = new MicroOp.Store(carrierReg, new Addr.ZpScratch(scratchPtr));
        MicroOp loadHi = new MicroOp.Load(carrierReg, hiAddr);
        MicroOp storeHi = new MicroOp.Store(carrierReg, new Addr.ZpScratchOff(scratchPtr, 1));
        if (loadLo.info(cpu) == null || storeLo.info(cpu) == null || loadHi.info(cpu) == null || storeHi.info(cpu) == null) return;

        ValueSlot hiByte = new ValueSlot.IndexedLoad(new ValueSlot.Binding(bindingKey.name()), new ValueSlot.Const(1));
        MemKey.ScratchPtr scratchPtrKey = new MemKey.ScratchPtr(scratchPtr);
        out.add(new FragmentEdge(
                s -> !(s.getMem(bindingKey) instanceof ValueSlot.Unknown)
                        && goalState.containsSubterm(ptrWord),
                s -> s.withMem(scratchPtrKey, ptrWord)
                        .withRegister(carrierNode, hiByte),
                MicroOps.of(cpu, loadLo, storeLo, loadHi, storeHi)));
    }

    private static void addNestedQScratchPtrBuildEdges(
            MemKey.Binding bindingKey,
            Cpu65xx cpu,
            MachineState goalState,
            dk.camelot64.kickc.fragment.microop.ScratchSlot scratchPtr,
            List<FragmentEdge> out) {
        ValueSlot ptrWord = qPointerWordValue(bindingKey);
        if (!goalState.containsSubterm(ptrWord)) return;

        MicroOp loadYOne = new MicroOp.LoadImm(RegisterId.Y, "#1");
        MicroOp loadHi = new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(bindingKey.name()));
        MicroOp storeHi = new MicroOp.Store(RegisterId.A, new Addr.ZpScratchOff(scratchPtr, 1));
        MicroOp decY = new MicroOp.DecReg(RegisterId.Y);
        MicroOp loadLo = new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(bindingKey.name()));
        MicroOp storeLo = new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(scratchPtr));
        if (loadYOne.info(cpu) == null || loadHi.info(cpu) == null || storeHi.info(cpu) == null
                || decY.info(cpu) == null || loadLo.info(cpu) == null || storeLo.info(cpu) == null) return;

        ValueSlot loByte = new ValueSlot.IndexedLoad(new ValueSlot.Binding(bindingKey.name()), new ValueSlot.Const(0));
        MemKey.ScratchPtr scratchPtrKey = new MemKey.ScratchPtr(scratchPtr);
        out.add(new FragmentEdge(
                s -> !(s.getMem(bindingKey) instanceof ValueSlot.Unknown)
                        && goalState.containsSubterm(ptrWord),
                s -> s.withMem(scratchPtrKey, ptrWord)
                        .withRegister(ResourceNode.Y, new ValueSlot.Const(0))
                        .withRegister(ResourceNode.A, loByte),
                MicroOps.of(cpu, loadYOne, loadHi, storeHi, decY, loadLo, storeLo)));

        addNestedQScratchPtrBuildEdgePreserveA(bindingKey, cpu, goalState, scratchPtr, out);
    }

    private static void addNestedQIndexedPointerStoreScratchPtrBuildEdges(
            ScratchSlot scratchTemp,
            ScratchSlot scratchPtr,
            Cpu65xx cpu,
            MachineState goalState,
            List<FragmentEdge> out) {
        MemKey.ScratchPtr scratchPtrKey = new MemKey.ScratchPtr(scratchPtr);
        for (MemKey key : goalState.memKeys()) {
            if (!(key instanceof MemKey.ScratchPtrIndexed storeKey)) continue;
            if (!scratchPtr.equals(storeKey.slot()) || storeKey.indexReg() != RegisterId.Y) continue;
            ValueSlot goalValue = goalState.getMem(key);
            if (!(goalValue instanceof ValueSlot.StoredIndexed store)) continue;
            if (!(store.idx() instanceof ValueSlot.Const idxConst) || idxConst.value() != 0) continue;
            NestedQIndexedPointerSpec spec = matchNestedQIndexedPointerSpec(store.ptr());
            if (spec == null) continue;

            MicroOp pushA = new MicroOp.Push(RegisterId.A);
            MicroOp loadLo = new MicroOp.Load(RegisterId.A, spec.baseZp()
                    ? new Addr.ZpIndY(spec.baseBinding())
                    : new Addr.AbsIdxY(spec.baseBinding()));
            MicroOp pushLo = new MicroOp.Push(RegisterId.A);
            MicroOp incY = new MicroOp.IncReg(RegisterId.Y);
            MicroOp loadHi = new MicroOp.Load(RegisterId.A, spec.baseZp()
                    ? new Addr.ZpIndY(spec.baseBinding())
                    : new Addr.AbsIdxY(spec.baseBinding()));
            MicroOp storeHi = new MicroOp.Store(RegisterId.A, new Addr.ZpScratchOff(scratchPtr, 1));
            MicroOp pullLo = new MicroOp.Pull(RegisterId.A);
            MicroOp storeLo = new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(scratchPtr));
            MicroOp loadYZero = new MicroOp.LoadImm(RegisterId.Y, "#0");
            MicroOp pullA = new MicroOp.Pull(RegisterId.A);

            List<MicroOp> ops = new ArrayList<>();
            ops.add(pushA);
            switch (spec.indexSource()) {
                case CONST_ZERO -> ops.add(loadYZero);
                case X_REG -> {
                    ops.add(new MicroOp.Store(RegisterId.X, new Addr.ZpScratch(scratchTemp)));
                    ops.add(new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(scratchTemp)));
                }
                case Y_REG -> {
                }
                case MEMORY -> ops.add(new MicroOp.Load(RegisterId.Y, Addr.abs(spec.indexBinding())));
            }
            ops.add(loadLo);
            ops.add(pushLo);
            ops.add(incY);
            ops.add(loadHi);
            ops.add(storeHi);
            ops.add(pullLo);
            ops.add(storeLo);
            ops.add(loadYZero);
            ops.add(pullA);

            boolean supported = true;
            for (MicroOp op : ops) {
                if (op.info(cpu) == null) {
                    supported = false;
                    break;
                }
            }
            if (!supported) continue;

            out.add(new FragmentEdge(
                    s -> {
                        ValueSlot aVal = s.get(ResourceNode.A);
                        if (aVal instanceof ValueSlot.Unknown) return false;
                        if (s.getMem(new MemKey.Binding(spec.baseBinding())) instanceof ValueSlot.Unknown) return false;
                        return switch (spec.indexSource()) {
                            case CONST_ZERO -> true;
                            case X_REG -> !(s.get(ResourceNode.X) instanceof ValueSlot.Unknown);
                            case Y_REG -> !(s.get(ResourceNode.Y) instanceof ValueSlot.Unknown);
                            case MEMORY -> !(s.getMem(new MemKey.Binding(spec.indexBinding())) instanceof ValueSlot.Unknown);
                        };
                    },
                    s -> s.withMem(scratchPtrKey, spec.pointerWord())
                            .withRegister(ResourceNode.Y, new ValueSlot.Const(0))
                            .withRegister(ResourceNode.A, s.get(ResourceNode.A)),
                    MicroOps.of(cpu, ops.toArray(new MicroOp[0]))));
        }
    }

    private static void addScratchPtrBuildEdge(
            MemKey.Binding bindingKey,
            boolean zp,
            ResourceNode carrierNode,
            RegisterId carrierReg,
            Cpu65xx cpu,
            MachineState goalState,
            dk.camelot64.kickc.fragment.microop.ScratchSlot scratchPtr,
            List<FragmentEdge> out) {
        Addr loAddr = pointerByteAddr(bindingKey.name(), zp, 0);
        Addr hiAddr = pointerByteAddr(bindingKey.name(), zp, 1);
        MicroOp loadLo = new MicroOp.Load(carrierReg, loAddr);
        MicroOp storeLo = new MicroOp.Store(carrierReg, new Addr.ZpScratch(scratchPtr));
        MicroOp loadHi = new MicroOp.Load(carrierReg, hiAddr);
        MicroOp storeHi = new MicroOp.Store(carrierReg, new Addr.ZpScratchOff(scratchPtr, 1));
        if (loadLo.info(cpu) == null || storeLo.info(cpu) == null || loadHi.info(cpu) == null || storeHi.info(cpu) == null) return;

        ValueSlot ptrWord = pointerWordValue(bindingKey);
        ValueSlot hiByte = new ValueSlot.ByteOf(new ValueSlot.Binding(bindingKey.name()), 1);
        MemKey.ScratchPtr scratchPtrKey = new MemKey.ScratchPtr(scratchPtr);

        out.add(new FragmentEdge(
                s -> !(s.getMem(bindingKey) instanceof ValueSlot.Unknown)
                        && goalState.containsSubterm(ptrWord),
                s -> s.withMem(scratchPtrKey, ptrWord)
                        .withRegister(carrierNode, hiByte),
                MicroOps.of(cpu, loadLo, storeLo, loadHi, storeHi)));
    }

    private static void addScratchPtrBuildEdgePreserveA(
            MemKey.Binding bindingKey,
            boolean zp,
            Cpu65xx cpu,
            MachineState goalState,
            dk.camelot64.kickc.fragment.microop.ScratchSlot scratchPtr,
            List<FragmentEdge> out) {
        Addr loAddr = pointerByteAddr(bindingKey.name(), zp, 0);
        Addr hiAddr = pointerByteAddr(bindingKey.name(), zp, 1);
        MicroOp pushA = new MicroOp.Push(RegisterId.A);
        MicroOp loadLo = new MicroOp.Load(RegisterId.A, loAddr);
        MicroOp storeLo = new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(scratchPtr));
        MicroOp loadHi = new MicroOp.Load(RegisterId.A, hiAddr);
        MicroOp storeHi = new MicroOp.Store(RegisterId.A, new Addr.ZpScratchOff(scratchPtr, 1));
        MicroOp pullA = new MicroOp.Pull(RegisterId.A);
        if (pushA.info(cpu) == null || loadLo.info(cpu) == null || storeLo.info(cpu) == null
                || loadHi.info(cpu) == null || storeHi.info(cpu) == null || pullA.info(cpu) == null) return;

        ValueSlot ptrWord = pointerWordValue(bindingKey);
        MemKey.ScratchPtr scratchPtrKey = new MemKey.ScratchPtr(scratchPtr);
        out.add(new FragmentEdge(
                s -> {
                    ValueSlot aVal = s.get(ResourceNode.A);
                    return !(s.getMem(bindingKey) instanceof ValueSlot.Unknown)
                            && !(aVal instanceof ValueSlot.Unknown)
                            && goalState.containsSubterm(ptrWord)
                            && goalState.containsSubterm(aVal);
                },
                s -> s.withMem(scratchPtrKey, ptrWord)
                        .withRegister(ResourceNode.A, s.get(ResourceNode.A)),
                MicroOps.of(cpu, pushA, loadLo, storeLo, loadHi, storeHi, pullA)));
    }

    private static void addNestedQConstScratchPtrBuildEdgePreserveA(
            MemKey.Binding bindingKey,
            Cpu65xx cpu,
            MachineState goalState,
            dk.camelot64.kickc.fragment.microop.ScratchSlot scratchPtr,
            List<FragmentEdge> out) {
        ValueSlot ptrWord = qPointerWordValue(bindingKey);
        MicroOp pushA = new MicroOp.Push(RegisterId.A);
        MicroOp loadLo = new MicroOp.Load(RegisterId.A, Addr.abs(bindingKey.name()));
        MicroOp storeLo = new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(scratchPtr));
        MicroOp loadHi = new MicroOp.Load(RegisterId.A, Addr.absOff(bindingKey.name(), 1));
        MicroOp storeHi = new MicroOp.Store(RegisterId.A, new Addr.ZpScratchOff(scratchPtr, 1));
        MicroOp pullA = new MicroOp.Pull(RegisterId.A);
        if (pushA.info(cpu) == null || loadLo.info(cpu) == null || storeLo.info(cpu) == null
                || loadHi.info(cpu) == null || storeHi.info(cpu) == null || pullA.info(cpu) == null) return;

        MemKey.ScratchPtr scratchPtrKey = new MemKey.ScratchPtr(scratchPtr);
        out.add(new FragmentEdge(
                s -> {
                    ValueSlot aVal = s.get(ResourceNode.A);
                    return !(s.getMem(bindingKey) instanceof ValueSlot.Unknown)
                            && !(aVal instanceof ValueSlot.Unknown)
                            && goalState.containsSubterm(ptrWord)
                            && goalState.containsSubterm(aVal);
                },
                s -> s.withMem(scratchPtrKey, ptrWord)
                        .withRegister(ResourceNode.A, s.get(ResourceNode.A)),
                MicroOps.of(cpu, pushA, loadLo, storeLo, loadHi, storeHi, pullA)));
    }

    private static void addNestedQScratchPtrBuildEdgePreserveA(
            MemKey.Binding bindingKey,
            Cpu65xx cpu,
            MachineState goalState,
            dk.camelot64.kickc.fragment.microop.ScratchSlot scratchPtr,
            List<FragmentEdge> out) {
        ValueSlot ptrWord = qPointerWordValue(bindingKey);
        MicroOp pushA = new MicroOp.Push(RegisterId.A);
        MicroOp loadYOne = new MicroOp.LoadImm(RegisterId.Y, "#1");
        MicroOp loadHi = new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(bindingKey.name()));
        MicroOp storeHi = new MicroOp.Store(RegisterId.A, new Addr.ZpScratchOff(scratchPtr, 1));
        MicroOp decY = new MicroOp.DecReg(RegisterId.Y);
        MicroOp loadLo = new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(bindingKey.name()));
        MicroOp storeLo = new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(scratchPtr));
        MicroOp pullA = new MicroOp.Pull(RegisterId.A);
        if (pushA.info(cpu) == null || loadYOne.info(cpu) == null || loadHi.info(cpu) == null
                || storeHi.info(cpu) == null || decY.info(cpu) == null || loadLo.info(cpu) == null
                || storeLo.info(cpu) == null || pullA.info(cpu) == null) return;

        MemKey.ScratchPtr scratchPtrKey = new MemKey.ScratchPtr(scratchPtr);
        out.add(new FragmentEdge(
                s -> {
                    ValueSlot aVal = s.get(ResourceNode.A);
                    return !(s.getMem(bindingKey) instanceof ValueSlot.Unknown)
                            && !(aVal instanceof ValueSlot.Unknown)
                            && goalState.containsSubterm(ptrWord)
                            && goalState.containsSubterm(aVal);
                },
                s -> s.withMem(scratchPtrKey, ptrWord)
                        .withRegister(ResourceNode.Y, new ValueSlot.Const(0))
                        .withRegister(ResourceNode.A, s.get(ResourceNode.A)),
                MicroOps.of(cpu, pushA, loadYOne, loadHi, storeHi, decY, loadLo, storeLo, pullA)));
    }

    private static void addScratchIndirectStoreEdge(
            RegisterId indexReg,
            ResourceNode indexNode,
            dk.camelot64.kickc.fragment.microop.ScratchSlot scratchPtr,
            Cpu65xx cpu,
            MachineState goalState,
            List<FragmentEdge> out) {
        MemKey.ScratchPtr scratchPtrKey = new MemKey.ScratchPtr(scratchPtr);
        MemKey.ScratchPtrIndexed storeKey = new MemKey.ScratchPtrIndexed(scratchPtr, indexReg);
        ValueSlot goalStore = goalState.getMem(storeKey);
        if (goalStore instanceof ValueSlot.Unknown) return;

        MicroOp storeOp = new MicroOp.Store(RegisterId.A, new Addr.ZpScratchIndIdx(scratchPtr, indexReg));
        if (storeOp.info(cpu) == null) return;

        out.add(new FragmentEdge(
                s -> {
                    ValueSlot ptr = s.getMem(scratchPtrKey);
                    ValueSlot idx = s.get(indexNode);
                    ValueSlot value = s.get(ResourceNode.A);
                    if (ptr instanceof ValueSlot.Unknown || idx instanceof ValueSlot.Unknown || value instanceof ValueSlot.Unknown) return false;
                    return new ValueSlot.StoredIndexed(ptr, idx, value).matches(goalStore);
                },
                s -> s.withMem(storeKey, new ValueSlot.StoredIndexed(
                        s.getMem(scratchPtrKey),
                        s.get(indexNode),
                        s.get(ResourceNode.A))),
                storeOp, cpu));
    }

    private static void addScratchIndirectLoadEdge(
            RegisterId indexReg,
            ResourceNode indexNode,
            dk.camelot64.kickc.fragment.microop.ScratchSlot scratchPtr,
            Cpu65xx cpu,
            MachineState goalState,
            List<FragmentEdge> out) {
        MemKey.ScratchPtr scratchPtrKey = new MemKey.ScratchPtr(scratchPtr);
        MicroOp loadOp = new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(scratchPtr, indexReg));
        if (loadOp.info(cpu) == null) return;

        out.add(new FragmentEdge(
                s -> {
                    ValueSlot ptr = s.getMem(scratchPtrKey);
                    ValueSlot idx = s.get(indexNode);
                    if (ptr instanceof ValueSlot.Unknown || idx instanceof ValueSlot.Unknown) return false;
                    return goalState.containsSubterm(new ValueSlot.IndexedLoad(ptr, idx));
                },
                s -> s.withRegister(ResourceNode.A, new ValueSlot.IndexedLoad(
                        s.getMem(scratchPtrKey),
                        s.get(indexNode))),
                loadOp, cpu));
    }

    /**
     * Emits a complete memcpy loop as a single macro-edge.
     *
     * <p>Pattern: stage dst pointer into dstScratch, src pointer into srcScratch,
     * load count into X, then: {@code ldy #0; !: lda (src),y; sta (dst),y; iny; dex; bne !-}
     *
     * <p>Precondition: both pointer bindings and the count binding must be known in the start state.
     * The edge produces the {@link ValueSlot.CopiedMemory} effect at the goal's
     * {@link MemKey.ScratchPtrIndexed} key.
     */
    private static void addCopiedMemoryMacroEdge(
            FragmentGoal.MemcpySpec memcpySpec,
            FragmentGoal goal,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        MachineState goalState = goal.goalState();
        ScratchSlot dstScratch = memcpySpec.dstScratchPtr();
        ScratchSlot srcScratch = memcpySpec.srcScratchPtr();

        // Find the CopiedMemory goal value
        MemKey.ScratchPtrIndexed goalKey = new MemKey.ScratchPtrIndexed(dstScratch, memcpySpec.indexReg());
        ValueSlot goalValue = goalState.getMem(goalKey);
        if (!(goalValue instanceof ValueSlot.CopiedMemory cm)) return;

        // Extract pointer bindings — both must be zp pointer WordValues
        String dstPtrBinding = extractPointerBinding(cm.dstPtr());
        String srcPtrBinding = extractPointerBinding(cm.srcPtr());
        if (dstPtrBinding == null || srcPtrBinding == null) return;
        boolean dstZp = dstPtrBinding.charAt(0) == 'z';
        boolean srcZp = srcPtrBinding.charAt(0) == 'z';

        // Extract count binding
        String countBinding = null;
        Addr countAddr = null;
        if (cm.count() instanceof ValueSlot.Binding countBind) {
            countBinding = countBind.name();
            boolean countZp = countBinding.charAt(0) == 'z';
            countAddr = countZp ? Addr.zp(countBinding) : Addr.abs(countBinding);
        } else if (cm.count() instanceof ValueSlot.Const) {
            // Constant count — use immediate
            countAddr = Addr.imm("#" + ((ValueSlot.Const) cm.count()).value());
        }
        if (countAddr == null) return;

        // Only support Const(0) index for now (standard memcpy pattern)
        if (!(cm.dstIdx() instanceof ValueSlot.Const dstIdxConst) || dstIdxConst.value() != 0) return;
        if (!(cm.srcIdx() instanceof ValueSlot.Const srcIdxConst) || srcIdxConst.value() != 0) return;

        // Build the micro-op sequence
        List<MicroOp> ops = new ArrayList<>();

        // Stage dst pointer: lda dstPtr; sta dstScratch; lda dstPtr+1; sta dstScratch+1
        Addr dstLoAddr = pointerByteAddr(dstPtrBinding, dstZp, 0);
        Addr dstHiAddr = pointerByteAddr(dstPtrBinding, dstZp, 1);
        ops.add(new MicroOp.Load(RegisterId.A, dstLoAddr));
        ops.add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(dstScratch)));
        ops.add(new MicroOp.Load(RegisterId.A, dstHiAddr));
        ops.add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchOff(dstScratch, 1)));

        // Stage src pointer: lda srcPtr; sta srcScratch; lda srcPtr+1; sta srcScratch+1
        Addr srcLoAddr = pointerByteAddr(srcPtrBinding, srcZp, 0);
        Addr srcHiAddr = pointerByteAddr(srcPtrBinding, srcZp, 1);
        ops.add(new MicroOp.Load(RegisterId.A, srcLoAddr));
        ops.add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(srcScratch)));
        ops.add(new MicroOp.Load(RegisterId.A, srcHiAddr));
        ops.add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchOff(srcScratch, 1)));

        // Load count into X
        ops.add(new MicroOp.Load(RegisterId.X, countAddr));

        // ldy #0
        ops.add(new MicroOp.LoadImm(RegisterId.Y, "#0"));

        // Copy loop: !: lda (srcScratch),y; sta (dstScratch),y; iny; dex; bne !-
        ops.add(new MicroOp.Label("!:"));
        ops.add(new MicroOp.Load(RegisterId.A, new Addr.ZpScratchIndIdx(srcScratch, RegisterId.Y)));
        ops.add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratchIndIdx(dstScratch, RegisterId.Y)));
        ops.add(new MicroOp.IncReg(RegisterId.Y));
        ops.add(new MicroOp.DecReg(RegisterId.X));
        ops.add(new MicroOp.Branch(dk.camelot64.kickc.fragment.microop.BranchCond.NEQ, "!-"));

        // Verify all ops are supported
        for (MicroOp op : ops) {
            if (op.info(cpu) == null) return;
        }

        // Collect precondition bindings
        MemKey.Binding dstPtrKey = new MemKey.Binding(dstPtrBinding);
        MemKey.Binding srcPtrKey = new MemKey.Binding(srcPtrBinding);
        final String finalCountBinding = countBinding;

        out.add(new FragmentEdge(
                s -> {
                    if (s.getMem(dstPtrKey) instanceof ValueSlot.Unknown) return false;
                    if (s.getMem(srcPtrKey) instanceof ValueSlot.Unknown) return false;
                    if (finalCountBinding != null && s.getMem(new MemKey.Binding(finalCountBinding)) instanceof ValueSlot.Unknown) return false;
                    return true;
                },
                s -> s.withMem(goalKey, goalValue)
                        .withRegister(ResourceNode.A, new ValueSlot.Unknown())
                        .withRegister(ResourceNode.X, new ValueSlot.Unknown())
                        .withRegister(ResourceNode.Y, new ValueSlot.Unknown()),
                MicroOps.of(cpu, ops.toArray(new MicroOp[0]))));
    }

    /**
     * Extracts the binding name from a pointer WordValue.
     * Expects {@code WordValue(ByteOf(Binding(name), 0), ByteOf(Binding(name), 1))}.
     */
    private static String extractPointerBinding(ValueSlot ptrValue) {
        if (!(ptrValue instanceof ValueSlot.WordValue w)) return null;
        if (!(w.lo() instanceof ValueSlot.ByteOf loOf) || loOf.byteIndex() != 0) return null;
        if (!(w.hi() instanceof ValueSlot.ByteOf hiOf) || hiOf.byteIndex() != 1) return null;
        if (!(loOf.operand() instanceof ValueSlot.Binding loBinding)) return null;
        if (!(hiOf.operand() instanceof ValueSlot.Binding hiBinding)) return null;
        if (!loBinding.name().equals(hiBinding.name())) return null;
        return loBinding.name();
    }

    private static ValueSlot pointerWordValue(MemKey.Binding bindingKey) {
        ValueSlot base = new ValueSlot.Binding(bindingKey.name());
        return new ValueSlot.WordValue(
                new ValueSlot.ByteOf(base, 0),
                new ValueSlot.ByteOf(base, 1));
    }

    private static ValueSlot qPointerWordValue(MemKey.Binding bindingKey) {
        ValueSlot base = new ValueSlot.Binding(bindingKey.name());
        return new ValueSlot.WordValue(
                new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0)),
                new ValueSlot.IndexedLoad(base, new ValueSlot.Const(1)));
    }

    private static NestedQIndexedPointerSpec matchNestedQIndexedPointerSpec(ValueSlot pointerWord) {
        if (!(pointerWord instanceof ValueSlot.WordValue wordValue)) return null;
        if (!(wordValue.lo() instanceof ValueSlot.IndexedLoad lo)) return null;
        if (!(wordValue.hi() instanceof ValueSlot.IndexedLoad hi)) return null;
        if (!lo.ptr().equals(hi.ptr())) return null;
        String baseBinding = qPointerWordBinding(lo.ptr());
        if (baseBinding == null) return null;
        IndexMatch indexMatch = matchNestedPointerIndex(lo.idx(), hi.idx());
        if (indexMatch == null) return null;
        boolean baseZp = !baseBinding.isEmpty() && baseBinding.charAt(0) == 'z';
        if (!baseZp && (baseBinding.isEmpty() || baseBinding.charAt(0) != 'c')) return null;
        return new NestedQIndexedPointerSpec(pointerWord, baseBinding, baseZp, indexMatch.source(), indexMatch.binding());
    }

    private static String qPointerWordBinding(ValueSlot ptr) {
        if (!(ptr instanceof ValueSlot.WordValue wordValue)) return null;
        if (!(wordValue.lo() instanceof ValueSlot.IndexedLoad lo)) return null;
        if (!(wordValue.hi() instanceof ValueSlot.IndexedLoad hi)) return null;
        if (!(lo.ptr() instanceof ValueSlot.Binding loBase) || !(hi.ptr() instanceof ValueSlot.Binding hiBase)) return null;
        if (!loBase.equals(hiBase)) return null;
        if (!(lo.idx() instanceof ValueSlot.Const loIdx) || loIdx.value() != 0) return null;
        if (!(hi.idx() instanceof ValueSlot.Const hiIdx) || hiIdx.value() != 1) return null;
        return loBase.name();
    }

    private static IndexMatch matchNestedPointerIndex(ValueSlot loIdx, ValueSlot hiIdx) {
        if (loIdx instanceof ValueSlot.Const loConst && loConst.value() == 0
                && hiIdx instanceof ValueSlot.Const hiConst && hiConst.value() == 1) {
            return new IndexMatch(NestedQIndexSource.CONST_ZERO, null);
        }
        if (loIdx instanceof ValueSlot.Binding binding && isPlusOneOf(hiIdx, loIdx)) {
            String name = binding.name();
            if ("xval".equals(name)) return new IndexMatch(NestedQIndexSource.X_REG, null);
            if ("yval".equals(name)) return new IndexMatch(NestedQIndexSource.Y_REG, null);
            if (name != null && !name.isEmpty() && name.charAt(0) == 'm') {
                return new IndexMatch(NestedQIndexSource.MEMORY, name);
            }
        }
        return null;
    }

    private static boolean isPlusOneOf(ValueSlot candidate, ValueSlot base) {
        if (candidate instanceof ValueSlot.Const constIdx && base instanceof ValueSlot.Const baseConst) {
            return constIdx.value() == baseConst.value() + 1;
        }
        return ValueSlotAlgebra.canonicalResult(AluOp.PLUS, base, new ValueSlot.Const(1)).equals(candidate);
    }

    private enum NestedQIndexSource {
        CONST_ZERO,
        X_REG,
        Y_REG,
        MEMORY
    }

    private record IndexMatch(NestedQIndexSource source, String binding) {
    }

    private record NestedQIndexedPointerSpec(
            ValueSlot pointerWord,
            String baseBinding,
            boolean baseZp,
            NestedQIndexSource indexSource,
            String indexBinding) {
    }

    private static Addr pointerByteAddr(String binding, boolean zp, int offset) {
        return zp ? Addr.zpOff(binding, offset) : Addr.absOff(binding, offset);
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
            EnumSet<AluOp> requestedAluOps,
            ScratchSlot scratchSlot,
            Cpu65xx cpu, List<FragmentEdge> out) {
        MicroOp storeOp = new MicroOp.Store(srcReg, new Addr.ZpScratch(scratchSlot));
        if (storeOp.info(cpu) == null) return;

        for (AluOp aluOp : requestedAluOps) {
            MicroOp aluMicroOp = aluOp.toMicroOp(new Addr.ZpScratch(scratchSlot));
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

    private static void addAConflictMinusRegisterMacroEdge(
            ResourceNode leftNode,
            RegisterId leftReg,
            ScratchSlot scratchSlot,
            Cpu65xx cpu,
            MachineState goalState,
            List<FragmentEdge> out) {
        MicroOp storeA = new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(scratchSlot));
        MicroOp moveLeftToA = new MicroOp.Transfer(leftReg, RegisterId.A);
        MicroOp sec = new MicroOp.Sec();
        MicroOp sbcScratch = new MicroOp.Sbc(new Addr.ZpScratch(scratchSlot));
        if (storeA.info(cpu) == null || moveLeftToA.info(cpu) == null || sec.info(cpu) == null || sbcScratch.info(cpu) == null) return;

        out.add(new FragmentEdge(
                s -> {
                    ValueSlot left = s.get(leftNode);
                    ValueSlot right = s.get(ResourceNode.A);
                    if (left instanceof ValueSlot.Unknown || right instanceof ValueSlot.Unknown || right instanceof ValueSlot.Result) return false;
                    return goalState.containsSubterm(new ValueSlot.Result(AluOp.MINUS, left, right));
                },
                s -> {
                    ValueSlot left = s.get(leftNode);
                    ValueSlot right = s.get(ResourceNode.A);
                    return s.withRegister(ResourceNode.A, new ValueSlot.Result(AluOp.MINUS, left, right))
                            .withCarry(CarryState.UNKNOWN);
                },
                MicroOps.of(cpu, storeA, moveLeftToA, sec, sbcScratch)));
    }

    private static void addMinusAFromConstMacroEdge(
            MemKey.Binding memKey,
            Cpu65xx cpu,
            MachineState goalState,
            List<FragmentEdge> out) {
        MicroOp eorFF = new MicroOp.Eor(Addr.imm("#$ff"));
        MicroOp sec = new MicroOp.Sec();
        MicroOp adcImm = new MicroOp.Adc(Addr.imm(formatImmediate(memKey.name())));
        if (eorFF.info(cpu) == null || sec.info(cpu) == null || adcImm.info(cpu) == null) return;

        out.add(new FragmentEdge(
                s -> {
                    ValueSlot left = s.getMem(memKey);
                    ValueSlot right = s.get(ResourceNode.A);
                    if (left instanceof ValueSlot.Unknown || right instanceof ValueSlot.Unknown || right instanceof ValueSlot.Result) return false;
                    return goalState.containsSubterm(new ValueSlot.Result(AluOp.MINUS, left, right));
                },
                s -> s.withRegister(ResourceNode.A, new ValueSlot.Result(AluOp.MINUS, s.getMem(memKey), s.get(ResourceNode.A)))
                        .withCarry(CarryState.UNKNOWN),
                MicroOps.of(cpu, eorFF, sec, adcImm)));
    }

    private static void addMinusAFromMemMacroEdge(
            MemKey.Binding memKey,
            boolean zp,
            Cpu65xx cpu,
            MachineState goalState,
            List<FragmentEdge> out) {
        Addr addr = zp ? Addr.zp(memKey.name()) : Addr.abs(memKey.name());
        MicroOp eorFF = new MicroOp.Eor(Addr.imm("#$ff"));
        MicroOp sec = new MicroOp.Sec();
        MicroOp adcMem = new MicroOp.Adc(addr);
        if (eorFF.info(cpu) == null || sec.info(cpu) == null || adcMem.info(cpu) == null) return;

        out.add(new FragmentEdge(
                s -> {
                    ValueSlot left = s.getMem(memKey);
                    ValueSlot right = s.get(ResourceNode.A);
                    if (left instanceof ValueSlot.Unknown || right instanceof ValueSlot.Unknown || right instanceof ValueSlot.Result) return false;
                    return goalState.containsSubterm(new ValueSlot.Result(AluOp.MINUS, left, right));
                },
                s -> s.withRegister(ResourceNode.A, new ValueSlot.Result(AluOp.MINUS, s.getMem(memKey), s.get(ResourceNode.A)))
                        .withCarry(CarryState.UNKNOWN),
                MicroOps.of(cpu, eorFF, sec, adcMem)));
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
        MicroOps.Builder opsBuilder = MicroOps.builder(cpu);
        CarryState required = aluOp.requiredCarry();
        if (required == CarryState.CLEAR) {
            MicroOp clc = new MicroOp.Clc();
            if (clc.info(cpu) == null) return;
            opsBuilder.add(clc);
        } else if (required == CarryState.SET) {
            MicroOp sec = new MicroOp.Sec();
            if (sec.info(cpu) == null) return;
            opsBuilder.add(sec);
        }
        MicroOps ops = opsBuilder.add(aluMicroOp).build();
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
        MicroOps.Builder opsBuilder = MicroOps.builder(cpu);
        CarryState required = aluOp.requiredCarry();
        if (required == CarryState.CLEAR) {
            MicroOp clc = new MicroOp.Clc();
            if (clc.info(cpu) == null) return;
            opsBuilder.add(clc);
        } else if (required == CarryState.SET) {
            MicroOp sec = new MicroOp.Sec();
            if (sec.info(cpu) == null) return;
            opsBuilder.add(sec);
        }
        MicroOps ops = opsBuilder.add(aluMicroOp).build();
        out.add(new FragmentEdge(
                s -> canApplyAlu(s, s.getMem(memKey)),
                s -> s.withRegister(ResourceNode.A,
                                    new ValueSlot.Result(aluOp, s.get(ResourceNode.A), s.getMem(memKey)))
                       .withCarry(CarryState.UNKNOWN),
                ops));
    }

    private static void addAluMemOffset(
            AluOp aluOp,
            String binding,
            int offset,
            boolean zp,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        MemKey.BindingOff memKey = new MemKey.BindingOff(binding, offset);
        Addr addr = zp ? Addr.zpOff(binding, offset) : Addr.absOff(binding, offset);
        MicroOp aluMicroOp = aluOp.toMicroOp(addr);
        if (aluMicroOp.info(cpu) == null) return;
        MicroOps.Builder opsBuilder = MicroOps.builder(cpu);
        CarryState required = aluOp.requiredCarry();
        if (required == CarryState.CLEAR) {
            MicroOp clc = new MicroOp.Clc();
            if (clc.info(cpu) == null) return;
            opsBuilder.add(clc);
        } else if (required == CarryState.SET) {
            MicroOp sec = new MicroOp.Sec();
            if (sec.info(cpu) == null) return;
            opsBuilder.add(sec);
        }
        MicroOps ops = opsBuilder.add(aluMicroOp).build();
        out.add(new FragmentEdge(
                s -> canApplyAlu(s, s.getMem(memKey)),
                s -> s.withRegister(ResourceNode.A,
                                new ValueSlot.Result(aluOp, s.get(ResourceNode.A), s.getMem(memKey)))
                        .withCarry(CarryState.UNKNOWN),
                ops));
    }

    private static void addAluImmOffset(
            AluOp aluOp,
            String binding,
            int offset,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        MemKey.BindingOff memKey = new MemKey.BindingOff(binding, offset);
        Addr addr = Addr.imm(formatImmediateOffset(binding, offset));
        MicroOp aluMicroOp = aluOp.toMicroOp(addr);
        if (aluMicroOp.info(cpu) == null) return;
        MicroOps.Builder opsBuilder = MicroOps.builder(cpu);
        CarryState required = aluOp.requiredCarry();
        if (required == CarryState.CLEAR) {
            MicroOp clc = new MicroOp.Clc();
            if (clc.info(cpu) == null) return;
            opsBuilder.add(clc);
        } else if (required == CarryState.SET) {
            MicroOp sec = new MicroOp.Sec();
            if (sec.info(cpu) == null) return;
            opsBuilder.add(sec);
        }
        MicroOps ops = opsBuilder.add(aluMicroOp).build();
        out.add(new FragmentEdge(
                s -> canApplyAlu(s, s.getMem(memKey)),
                s -> s.withRegister(ResourceNode.A,
                                new ValueSlot.Result(aluOp, s.get(ResourceNode.A), s.getMem(memKey)))
                        .withCarry(CarryState.UNKNOWN),
                ops));
    }

    private static EnumSet<AluOp> requestedAluOps(List<ValueSlot> requestedResults) {
        EnumSet<AluOp> ops = EnumSet.noneOf(AluOp.class);
        for (ValueSlot requestedResult : requestedResults) {
            if (requestedResult instanceof ValueSlot.Result result) {
                ops.add(result.op());
            }
        }
        return ops;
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
        java.util.Set<String> refs = new java.util.LinkedHashSet<>();
        ValueSlot.collectBindings(activeGoalValue, refs);
        return refs.contains(bindingSlotName(binding))
                || (binding instanceof MemKey.Binding named && refs.contains(named.name()));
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
                    ValueSlot newVal = ValueSlotAlgebra.applyShift(shiftOp, aVal);
                    return s.withRegister(ResourceNode.A, newVal).withCarry(CarryState.UNKNOWN);
                },
                microOp, cpu));
    }

    /**
     * Optimized accumulator shift macro-edges for unsigned shift counts 5..7.
     *
     * <p>Invariance: for exact accumulator goals {@code Shifted(ASL|LSR, 5..7, v)}, the reverse
     * rotate+mask forms used by the hand-written corpus are never worse in bytes and are strictly
     * better in cycles than continuing the primitive one-bit shift chain, so keeping them fused
     * cannot hide a better minimum-cost solution for those goal shapes.
     */
    private static void addOptimizedAccumulatorShiftMacroEdges(ShiftOp shiftOp, Cpu65xx cpu,
                                                               MachineState goalState, List<FragmentEdge> out) {
        addOptimizedAccumulatorShiftMacroEdge(shiftOp, 5, cpu, goalState, out);
        addOptimizedAccumulatorShiftMacroEdge(shiftOp, 6, cpu, goalState, out);
        addOptimizedAccumulatorShiftMacroEdge(shiftOp, 7, cpu, goalState, out);
    }

    private static void addOptimizedAccumulatorShiftMacroEdge(ShiftOp shiftOp, int count, Cpu65xx cpu,
                                                              MachineState goalState, List<FragmentEdge> out) {
        MicroOps ops = optimizedAccumulatorShiftOps(shiftOp, count, cpu);
        if (ops == null) return;
        out.add(new FragmentEdge(
                s -> {
                    ValueSlot aVal = s.get(ResourceNode.A);
                    if (aVal instanceof ValueSlot.Unknown) return false;
                    return goalState.containsSubterm(ValueSlotAlgebra.applyShift(shiftOp, aVal, count));
                },
                s -> s.withRegister(ResourceNode.A,
                                ValueSlotAlgebra.applyShift(shiftOp, s.get(ResourceNode.A), count))
                        .withCarry(CarryState.UNKNOWN),
                ops));
    }

    private static MicroOps optimizedAccumulatorShiftOps(ShiftOp shiftOp, int count, Cpu65xx cpu) {
        if (count < 5 || count > 7) return null;
        final ShiftOp reverseOp;
        final int reverseCount;
        final int mask;
        if (shiftOp == ShiftOp.ASL) {
            reverseOp = ShiftOp.ROR;
            reverseCount = count == 7 ? 2 : 3;
            mask = switch (count) {
                case 5 -> 0xe0;
                case 6 -> 0xc0;
                case 7 -> 0x80;
                default -> throw new IllegalArgumentException("Unsupported optimized ASL count " + count);
            };
        } else if (shiftOp == ShiftOp.LSR) {
            reverseOp = ShiftOp.ROL;
            reverseCount = count == 7 ? 2 : 3;
            mask = switch (count) {
                case 5 -> 0x07;
                case 6 -> 0x03;
                case 7 -> 0x01;
                default -> throw new IllegalArgumentException("Unsupported optimized LSR count " + count);
            };
        } else {
            return null;
        }

        MicroOps.Builder builder = MicroOps.builder(cpu);
        MicroOp reverseMicroOp = shiftMicroOp(reverseOp, Addr.acc());
        if (reverseMicroOp.info(cpu) == null) return null;
        for (int i = 0; i < reverseCount; i++) {
            builder.add(reverseMicroOp);
        }
        builder.add(new MicroOp.And(Addr.imm(mask)));
        return builder.build();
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
                    ValueSlot newVal = ValueSlotAlgebra.applyShift(shiftOp, memVal);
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

