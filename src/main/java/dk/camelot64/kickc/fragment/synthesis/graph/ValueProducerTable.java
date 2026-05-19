package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Producer-table dispatch and edge emitters for goal sub-terms.
 *
 * <p>All edges carry only typed {@link MicroOp}s — no {@link MicroOp.RawAsm}.
 * Cost metadata is computed by {@link MicroOps.Builder} from each op's
 * {@link MicroOp#info(Cpu65xx)}.
 */
public final class ValueProducerTable {

    /** Stage-3 producer kinds currently migrated behind producer-table demand analysis. */
    public enum ProducerKind {
        BINDING,
        CONST,
        RESULT,
        SHIFTED,
        /** Unsatisfied sub-term is an {@link ValueSlot.IndexedLoad}. */
        INDEXED_LOAD,
        /** An unsatisfied {@link ValueSlot.IndexedLoad} has a computed (non-{@link ValueSlot.Binding}) index. */
        COMPUTED_INDEX
    }

    /** One producer request derived from an unsatisfied sub-term. */
    public record ProducerRequest(ProducerKind kind, ValueSlot term) {
    }

    private ValueProducerTable() {
    }

    /**
     * Stage-4 compare+branch terminator macro-edge.
     *
     * <p>Invariance: the compare flags are only consumed by the immediately following
     * branch, so splitting compare/branch cannot improve any shortest path.
     */
    public static void emitCompareBranchTerminator(
            String rightBinding,
            boolean rightZp,
            BranchCond cond,
            String label,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        Addr rightAddr = rightZp ? Addr.zp(rightBinding) : Addr.abs(rightBinding);
        MicroOp.Cmp cmpOp = new MicroOp.Cmp(RegisterId.A, rightAddr);
        MicroOp.Branch branchOp = new MicroOp.Branch(cond, label);
        if (cmpOp.info(cpu) == null || branchOp.info(cpu) == null) return;

        MemKey.Binding rightKey = new MemKey.Binding(rightBinding);
        out.add(new FragmentEdge(
                s -> !(s.get(ResourceNode.A) instanceof ValueSlot.Unknown)
                        && !(s.getMem(rightKey) instanceof ValueSlot.Unknown),
                s -> s.withRegister(ResourceNode.A, new ValueSlot.BranchTaken(cond))
                        .withCarry(CarryState.UNKNOWN),
                MicroOps.of(cpu, cmpOp, branchOp)));
    }

    /**
     * Stage-4 multi-byte carry-chain ALU macro-edge step.
     *
     * <p>Invariance: once byte-0 carry setup is committed, each subsequent byte-step
     * (`lda; adc/sbc; sta`) is forced by carry-chain integrity.
     */
    public static void emitMultiByteCarryChainStep(
            String dstBinding,
            String rhsBinding,
            int byteIndex,
            AluOp aluOp,
            boolean zp,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        if (byteIndex < 1) return; // byte-0 step is the carry-setup macro-edge, not this chain-step.
        if (aluOp != AluOp.PLUS && aluOp != AluOp.MINUS) return;

        Addr dstAddr = zp ? Addr.zpOff(dstBinding, byteIndex) : Addr.absOff(dstBinding, byteIndex);
        Addr rhsAddr = zp ? Addr.zpOff(rhsBinding, byteIndex) : Addr.absOff(rhsBinding, byteIndex);
        MicroOp.Load ldaOp = new MicroOp.Load(RegisterId.A, dstAddr);
        MicroOp aluMicroOp = aluOp.toMicroOp(rhsAddr);
        MicroOp.Store staOp = new MicroOp.Store(RegisterId.A, dstAddr);
        if (ldaOp.info(cpu) == null || aluMicroOp.info(cpu) == null || staOp.info(cpu) == null) return;

        MemKey.BindingOff dstByte = new MemKey.BindingOff(dstBinding, byteIndex);
        MemKey.BindingOff rhsByte = new MemKey.BindingOff(rhsBinding, byteIndex);

        out.add(new FragmentEdge(
                s -> !(s.getMem(dstByte) instanceof ValueSlot.Unknown)
                        && !(s.getMem(rhsByte) instanceof ValueSlot.Unknown),
                s -> s.withRegister(ResourceNode.A,
                                new ValueSlot.Result(aluOp, s.getMem(dstByte), s.getMem(rhsByte)))
                        .withMem(dstByte, new ValueSlot.Result(aluOp, s.getMem(dstByte), s.getMem(rhsByte)))
                        .withCarry(CarryState.UNKNOWN),
                MicroOps.of(cpu, ldaOp, aluMicroOp, staOp)));
    }

    /**
     * Stage-4 multi-byte equality short-circuit macro-edge.
     *
     * <p>Invariance: every compare beyond byte 0 is dead unless all earlier compares
     * matched, so the compare/branch chain is emitted as one macro-edge.
     */
    public static void emitMultiByteEqShortCircuit(
            String leftBinding,
            String rightBinding,
            int byteWidth,
            String doneLabel,
            boolean zp,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        if (byteWidth < 1) return;

        // Probe addressing-mode support via representative MicroOp instances.
        if (new MicroOp.Load(RegisterId.A, zp ? Addr.zp(leftBinding) : Addr.abs(leftBinding)).info(cpu) == null) return;
        if (new MicroOp.Cmp(RegisterId.A, zp ? Addr.zp(rightBinding) : Addr.abs(rightBinding)).info(cpu) == null) return;
        if (new MicroOp.Branch(BranchCond.NEQ, doneLabel).info(cpu) == null) return;

        MicroOps.Builder b = MicroOps.builder(cpu);
        for (int i = 0; i < byteWidth; i++) {
            Addr leftAddr = zp ? Addr.zpOff(leftBinding, i) : Addr.absOff(leftBinding, i);
            Addr rightAddr = zp ? Addr.zpOff(rightBinding, i) : Addr.absOff(rightBinding, i);
            b.add(new MicroOp.Load(RegisterId.A, leftAddr));
            b.add(new MicroOp.Cmp(RegisterId.A, rightAddr));
            if (i != byteWidth - 1) {
                b.add(new MicroOp.Branch(BranchCond.NEQ, doneLabel));
            }
        }

        out.add(new FragmentEdge(
                s -> {
                    for (int i = 0; i < byteWidth; i++) {
                        if (s.getMem(new MemKey.BindingOff(leftBinding, i)) instanceof ValueSlot.Unknown) return false;
                        if (s.getMem(new MemKey.BindingOff(rightBinding, i)) instanceof ValueSlot.Unknown) return false;
                    }
                    return true;
                },
                s -> s.withRegister(ResourceNode.A, new ValueSlot.BranchTaken(BranchCond.NEQ))
                        .withCarry(CarryState.UNKNOWN),
                b.build()));
    }

    /**
     * Producer-table indexed/deref load emitters for one binding.
     */
    public static void emitIndexedLoadProducers(
            MemKey.Binding bindingKey,
            boolean isConst,
            boolean isZp,
            ResourceSet resources,
            Cpu65xx cpu,
            MachineState goalState,
            ScratchSlot scratchTemp,
            ScratchSlot scratchPtr,
            ScratchSlot scratchSavedY,
            List<FragmentEdge> out) {
        String binding = bindingKey.name();
        emitIndexedLoadByte1Producers(bindingKey, isConst, isZp, resources, cpu, goalState, out);
        if (isConst && resources.contains(ResourceNode.X)) {
            MicroOp ldaAbx = new MicroOp.Load(RegisterId.A, new Addr.AbsIdxX(binding));
            if (ldaAbx.info(cpu) != null) {
                out.add(new FragmentEdge(
                        s -> {
                            ValueSlot idx = s.get(ResourceNode.X);
                            if (idx instanceof ValueSlot.Unknown) return false;
                            ValueSlot val = new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), idx);
                            return goalState.containsSubterm(val);
                        },
                        s -> s.withRegister(ResourceNode.A,
                                new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), s.get(ResourceNode.X))),
                        ldaAbx, cpu));
            }

            MicroOp ldyAbx = new MicroOp.Load(RegisterId.Y, new Addr.AbsIdxX(binding));
            if (ldyAbx.info(cpu) != null && resources.contains(ResourceNode.Y)) {
                out.add(new FragmentEdge(
                        s -> {
                            ValueSlot idx = s.get(ResourceNode.X);
                            if (idx instanceof ValueSlot.Unknown) return false;
                            ValueSlot val = new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), idx);
                            return goalState.containsSubterm(val);
                        },
                        s -> s.withRegister(ResourceNode.Y,
                                new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), s.get(ResourceNode.X))),
                        ldyAbx, cpu));
            }
        }

        if (isConst) {
            MicroOp ldaAby = new MicroOp.Load(RegisterId.A, new Addr.AbsIdxY(binding));
            if (ldaAby.info(cpu) != null) {
                out.add(new FragmentEdge(
                        s -> {
                            ValueSlot idx = s.get(ResourceNode.Y);
                            if (idx instanceof ValueSlot.Unknown) return false;
                            ValueSlot val = new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), idx);
                            return goalState.containsSubterm(val);
                        },
                        s -> s.withRegister(ResourceNode.A,
                                new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), s.get(ResourceNode.Y))),
                        ldaAby, cpu));
            }

            MicroOp ldxAby = new MicroOp.Load(RegisterId.X, new Addr.AbsIdxY(binding));
            if (ldxAby.info(cpu) != null && resources.contains(ResourceNode.X)) {
                out.add(new FragmentEdge(
                        s -> {
                            ValueSlot idx = s.get(ResourceNode.Y);
                            if (idx instanceof ValueSlot.Unknown) return false;
                            ValueSlot val = new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), idx);
                            return goalState.containsSubterm(val);
                        },
                        s -> s.withRegister(ResourceNode.X,
                                new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), s.get(ResourceNode.Y))),
                        ldxAby, cpu));
            }
        }

        if (isZp && !isConst) {
            MicroOp ldaIzy = new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(binding));
            if (ldaIzy.info(cpu) != null) {
                out.add(new FragmentEdge(
                        s -> {
                            ValueSlot base = s.getMem(bindingKey);
                            ValueSlot idx = s.get(ResourceNode.Y);
                            if (base instanceof ValueSlot.Unknown || idx instanceof ValueSlot.Unknown) return false;
                            return goalState.containsSubterm(new ValueSlot.IndexedLoad(base, idx));
                        },
                        s -> s.withRegister(ResourceNode.A,
                                new ValueSlot.IndexedLoad(s.getMem(bindingKey), s.get(ResourceNode.Y))),
                        ldaIzy, cpu));
            }

            if (resources.contains(ResourceNode.X) && resources.contains(ResourceNode.Y)) {
                MicroOp stxZp     = new MicroOp.Store(RegisterId.X, new Addr.ZpScratch(scratchTemp));
                MicroOp ldyZp     = new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(scratchTemp));
                MicroOp ldaIzyX   = new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(binding));
                if (stxZp.info(cpu) != null && ldyZp.info(cpu) != null && ldaIzyX.info(cpu) != null) {
                    out.add(new FragmentEdge(
                            s -> {
                                ValueSlot base = s.getMem(bindingKey);
                                ValueSlot idx = s.get(ResourceNode.X);
                                if (base instanceof ValueSlot.Unknown || idx instanceof ValueSlot.Unknown) return false;
                                return goalState.containsSubterm(new ValueSlot.IndexedLoad(base, idx));
                            },
                            s -> s.withRegister(ResourceNode.A,
                                    new ValueSlot.IndexedLoad(s.getMem(bindingKey), s.get(ResourceNode.X))),
                            MicroOps.of(cpu, stxZp, ldyZp, ldaIzyX)));
                }
            }

            MicroOp ldyImm     = new MicroOp.LoadImm(RegisterId.Y, "#0");
            MicroOp ldaIzyConst = new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(binding));
            if (ldyImm.info(cpu) != null && ldaIzyConst.info(cpu) != null) {
                out.add(new FragmentEdge(
                        s -> {
                            ValueSlot base = s.getMem(bindingKey);
                            if (base instanceof ValueSlot.Unknown) return false;
                            return goalState.containsSubterm(new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0)));
                        },
                        s -> s.withRegister(ResourceNode.A,
                                new ValueSlot.IndexedLoad(s.getMem(bindingKey), new ValueSlot.Const(0))),
                        MicroOps.of(cpu, ldyImm, ldaIzyConst)));
            }
        }

        if (!isConst && !isZp) {
            MicroOp styZp        = new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(scratchPtr));
            MicroOp ldyAbsLo     = new MicroOp.Load(RegisterId.Y, Addr.abs(binding));
            MicroOp ldyAbsHi     = new MicroOp.Load(RegisterId.Y, Addr.absOff(binding, 1));
            MicroOp styZpHi      = new MicroOp.Store(RegisterId.Y, new Addr.ZpScratchOff(scratchPtr, 1));
            MicroOp ldyImm       = new MicroOp.LoadImm(RegisterId.Y, "#0");
            MicroOp ldaIzyScratch = new MicroOp.Load(RegisterId.A,
                    new Addr.ZpScratchIndIdx(scratchPtr, RegisterId.Y));
            boolean haveCore = styZp.info(cpu) != null && ldyAbsLo.info(cpu) != null
                    && ldyAbsHi.info(cpu) != null && styZpHi.info(cpu) != null
                    && ldaIzyScratch.info(cpu) != null;

            if (haveCore && ldyImm.info(cpu) != null) {
                out.add(new FragmentEdge(
                        s -> {
                            ValueSlot base = s.getMem(bindingKey);
                            if (base instanceof ValueSlot.Unknown) return false;
                            return goalState.containsSubterm(new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0)));
                        },
                        s -> s.withRegister(ResourceNode.A,
                                new ValueSlot.IndexedLoad(s.getMem(bindingKey), new ValueSlot.Const(0))),
                        MicroOps.of(cpu, ldyAbsLo, styZp, ldyAbsHi, styZpHi, ldyImm, ldaIzyScratch)));
            }

            MicroOp styScratchSaved = new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(scratchSavedY));
            MicroOp ldyScratchSaved = new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(scratchSavedY));
            if (haveCore && styScratchSaved.info(cpu) != null && ldyScratchSaved.info(cpu) != null) {
                out.add(new FragmentEdge(
                        s -> {
                            ValueSlot base = s.getMem(bindingKey);
                            ValueSlot idx = s.get(ResourceNode.Y);
                            if (base instanceof ValueSlot.Unknown || idx instanceof ValueSlot.Unknown) return false;
                            return goalState.containsSubterm(new ValueSlot.IndexedLoad(base, idx));
                        },
                        s -> s.withRegister(ResourceNode.A,
                                new ValueSlot.IndexedLoad(s.getMem(bindingKey), s.get(ResourceNode.Y))),
                        MicroOps.of(cpu, styScratchSaved, ldyAbsLo, styZp, ldyAbsHi, styZpHi, ldyScratchSaved, ldaIzyScratch)));
            }
        }
    }

    private static void emitIndexedLoadByte1Producers(
            MemKey.Binding bindingKey,
            boolean isConst,
            boolean isZp,
            ResourceSet resources,
            Cpu65xx cpu,
            MachineState goalState,
            List<FragmentEdge> out) {
        String binding = bindingKey.name();
        ValueSlot base = new ValueSlot.Binding(binding);

        if (isConst && resources.contains(ResourceNode.X)) {
            MicroOp loadAbxOff = new MicroOp.Load(RegisterId.A, new Addr.AbsIdxXOff(binding, 1));
            if (loadAbxOff.info(cpu) != null) {
                out.add(new FragmentEdge(
                        s -> {
                            ValueSlot idx = s.get(ResourceNode.X);
                            if (idx instanceof ValueSlot.Unknown) return false;
                            return goalState.containsSubterm(new ValueSlot.ByteOf(new ValueSlot.IndexedLoad(base, idx), 1));
                        },
                        s -> s.withRegister(ResourceNode.A,
                                new ValueSlot.ByteOf(new ValueSlot.IndexedLoad(base, s.get(ResourceNode.X)), 1)),
                        loadAbxOff, cpu));
            }
        }

        if (isConst && resources.contains(ResourceNode.Y)) {
            MicroOp loadAbyOff = new MicroOp.Load(RegisterId.A, new Addr.AbsIdxYOff(binding, 1));
            if (loadAbyOff.info(cpu) != null) {
                out.add(new FragmentEdge(
                        s -> {
                            ValueSlot idx = s.get(ResourceNode.Y);
                            if (idx instanceof ValueSlot.Unknown) return false;
                            return goalState.containsSubterm(new ValueSlot.ByteOf(new ValueSlot.IndexedLoad(base, idx), 1));
                        },
                        s -> s.withRegister(ResourceNode.A,
                                new ValueSlot.ByteOf(new ValueSlot.IndexedLoad(base, s.get(ResourceNode.Y)), 1)),
                        loadAbyOff, cpu));
            }
        }

        if (isZp && !isConst && resources.contains(ResourceNode.Y)) {
            MicroOp ldyOne = new MicroOp.LoadImm(RegisterId.Y, "#1");
            MicroOp ldaIzy = new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(binding));
            if (ldyOne.info(cpu) != null && ldaIzy.info(cpu) != null) {
                out.add(new FragmentEdge(
                        s -> !(s.getMem(bindingKey) instanceof ValueSlot.Unknown)
                                && goalState.containsSubterm(new ValueSlot.ByteOf(new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0)), 1)),
                        s -> s.withRegister(ResourceNode.Y, new ValueSlot.Const(1))
                                .withRegister(ResourceNode.A,
                                        new ValueSlot.ByteOf(new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0)), 1)),
                        MicroOps.of(cpu, ldyOne, ldaIzy)));
            }

            MicroOp iny = new MicroOp.IncReg(RegisterId.Y);
            if (iny.info(cpu) != null && ldaIzy.info(cpu) != null) {
                out.add(new FragmentEdge(
                        s -> {
                            ValueSlot idx = s.get(ResourceNode.Y);
                            if (s.getMem(bindingKey) instanceof ValueSlot.Unknown || idx instanceof ValueSlot.Unknown) return false;
                            return goalState.containsSubterm(new ValueSlot.ByteOf(new ValueSlot.IndexedLoad(base, idx), 1));
                        },
                        s -> s.withRegister(ResourceNode.Y, ValueSlotAlgebra.applyDelta(s.get(ResourceNode.Y), 1))
                                .withRegister(ResourceNode.A,
                                        new ValueSlot.ByteOf(new ValueSlot.IndexedLoad(base, s.get(ResourceNode.Y)), 1)),
                        MicroOps.of(cpu, iny, ldaIzy)));
            }

            for (String constIndexBinding : collectRequestedIndexedByteExtractConstBindings(goalState, base, 1)) {
                MicroOp ldyConstPlusOne = new MicroOp.LoadImm(RegisterId.Y, "#{" + constIndexBinding + "}+1");
                if (ldyConstPlusOne.info(cpu) == null || ldaIzy.info(cpu) == null) continue;
                ValueSlot idx = new ValueSlot.Binding(constIndexBinding);
                out.add(new FragmentEdge(
                        s -> !(s.getMem(bindingKey) instanceof ValueSlot.Unknown)
                                && goalState.containsSubterm(new ValueSlot.ByteOf(new ValueSlot.IndexedLoad(base, idx), 1)),
                        s -> s.withRegister(ResourceNode.Y,
                                        new ValueSlot.Result(AluOp.PLUS, idx, new ValueSlot.Const(1)))
                                .withRegister(ResourceNode.A,
                                        new ValueSlot.ByteOf(new ValueSlot.IndexedLoad(base, idx), 1)),
                        MicroOps.of(cpu, ldyConstPlusOne, ldaIzy)));
            }
        }
    }

    private static Set<String> collectRequestedIndexedByteExtractConstBindings(
            MachineState goalState,
            ValueSlot base,
            int byteOffset) {
        Set<String> out = new LinkedHashSet<>();
        for (ValueSlot term : collectUnsatisfiedSubterms(MachineState.empty(), goalState)) {
            if (!(term instanceof ValueSlot.ByteOf byteOf) || byteOf.byteIndex() != byteOffset) continue;
            if (!(byteOf.operand() instanceof ValueSlot.IndexedLoad indexedLoad)) continue;
            if (!indexedLoad.ptr().equals(base)) continue;
            if (indexedLoad.idx() instanceof ValueSlot.Binding binding && binding.name() != null && !binding.name().isEmpty()) {
                if (binding.name().charAt(0) == 'c') out.add(binding.name());
            }
        }
        return out;
    }

    /**
     * Producer-table indexed/deref ALU emitters for one binding.
     */
    public static void emitIndexedAluProducers(
            MemKey.Binding bindingKey,
            boolean isConst,
            boolean isZp,
            ResourceSet resources,
            Cpu65xx cpu,
            MachineState goalState,
            ScratchSlot scratchTemp,
            ScratchSlot scratchPtr,
            ScratchSlot scratchSavedY,
            List<FragmentEdge> out) {
        String binding = bindingKey.name();
        for (AluOp aluOp : AluOp.values()) {
            CarryState required = aluOp.requiredCarry();
            MicroOp carryOp = null;
            if (required == CarryState.CLEAR) {
                carryOp = new MicroOp.Clc();
                if (carryOp.info(cpu) == null) continue;
            } else if (required == CarryState.SET) {
                carryOp = new MicroOp.Sec();
                if (carryOp.info(cpu) == null) continue;
            }

            if (isConst && resources.contains(ResourceNode.X)) {
                MicroOp aluOpMicro = aluOp.toMicroOp(new Addr.AbsIdxX(binding));
                if (aluOpMicro.info(cpu) != null) {
                    MicroOps.Builder b = MicroOps.builder(cpu);
                    if (carryOp != null) b.add(carryOp);
                    b.add(aluOpMicro);
                    out.add(new FragmentEdge(
                            s -> {
                                ValueSlot idx = s.get(ResourceNode.X);
                                if (idx instanceof ValueSlot.Unknown) return false;
                                ValueSlot right = new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), idx);
                                if (!canApplyAlu(s, right)) return false;
                                return goalState.containsSubterm(new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right));
                            },
                            s -> {
                                ValueSlot right = new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), s.get(ResourceNode.X));
                                return s.withRegister(ResourceNode.A, new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right))
                                        .withCarry(CarryState.UNKNOWN);
                            },
                            b.build()));
                }
            }

            if (isConst) {
                MicroOp aluOpMicro = aluOp.toMicroOp(new Addr.AbsIdxY(binding));
                if (aluOpMicro.info(cpu) != null) {
                    MicroOps.Builder b = MicroOps.builder(cpu);
                    if (carryOp != null) b.add(carryOp);
                    b.add(aluOpMicro);
                    out.add(new FragmentEdge(
                            s -> {
                                ValueSlot idx = s.get(ResourceNode.Y);
                                if (idx instanceof ValueSlot.Unknown) return false;
                                ValueSlot right = new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), idx);
                                if (!canApplyAlu(s, right)) return false;
                                return goalState.containsSubterm(new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right));
                            },
                            s -> {
                                ValueSlot right = new ValueSlot.IndexedLoad(new ValueSlot.Binding(binding), s.get(ResourceNode.Y));
                                return s.withRegister(ResourceNode.A, new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right))
                                        .withCarry(CarryState.UNKNOWN);
                            },
                            b.build()));
                }
            }

            if (isZp && !isConst) {
                MicroOp aluOpMicro = aluOp.toMicroOp(new Addr.ZpIndY(binding));
                if (aluOpMicro.info(cpu) != null) {
                    MicroOps.Builder direct = MicroOps.builder(cpu);
                    if (carryOp != null) direct.add(carryOp);
                    direct.add(aluOpMicro);

                    out.add(new FragmentEdge(
                            s -> {
                                ValueSlot base = s.getMem(bindingKey);
                                ValueSlot idx = s.get(ResourceNode.Y);
                                if (base instanceof ValueSlot.Unknown || idx instanceof ValueSlot.Unknown) return false;
                                ValueSlot right = new ValueSlot.IndexedLoad(base, idx);
                                if (!canApplyAlu(s, right)) return false;
                                return goalState.containsSubterm(new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right));
                            },
                            s -> {
                                ValueSlot right = new ValueSlot.IndexedLoad(s.getMem(bindingKey), s.get(ResourceNode.Y));
                                return s.withRegister(ResourceNode.A, new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right))
                                        .withCarry(CarryState.UNKNOWN);
                            },
                            direct.build()));

                    if (resources.contains(ResourceNode.X) && resources.contains(ResourceNode.Y)) {
                        MicroOp stxZp   = new MicroOp.Store(RegisterId.X, new Addr.ZpScratch(scratchTemp));
                        MicroOp ldyZpSc = new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(scratchTemp));
                        if (stxZp.info(cpu) != null && ldyZpSc.info(cpu) != null) {
                            MicroOps.Builder macro = MicroOps.builder(cpu).add(stxZp).add(ldyZpSc);
                            if (carryOp != null) macro.add(carryOp);
                            macro.add(aluOpMicro);
                            out.add(new FragmentEdge(
                                    s -> {
                                        ValueSlot base = s.getMem(bindingKey);
                                        ValueSlot idx = s.get(ResourceNode.X);
                                        if (base instanceof ValueSlot.Unknown || idx instanceof ValueSlot.Unknown) return false;
                                        ValueSlot right = new ValueSlot.IndexedLoad(base, idx);
                                        if (!canApplyAlu(s, right)) return false;
                                        return goalState.containsSubterm(new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right));
                                    },
                                    s -> {
                                        ValueSlot right = new ValueSlot.IndexedLoad(s.getMem(bindingKey), s.get(ResourceNode.X));
                                        return s.withRegister(ResourceNode.A, new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right))
                                                .withCarry(CarryState.UNKNOWN);
                                    },
                                    macro.build()));
                        }
                    }

                    MicroOp ldyImm = new MicroOp.LoadImm(RegisterId.Y, "#0");
                    if (ldyImm.info(cpu) != null) {
                        MicroOps.Builder derefZp = MicroOps.builder(cpu).add(ldyImm);
                        if (carryOp != null) derefZp.add(carryOp);
                        derefZp.add(aluOpMicro);
                        out.add(new FragmentEdge(
                                s -> {
                                    ValueSlot base = s.getMem(bindingKey);
                                    if (base instanceof ValueSlot.Unknown) return false;
                                    ValueSlot right = new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0));
                                    if (!canApplyAlu(s, right)) return false;
                                    return goalState.containsSubterm(new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right));
                                },
                                s -> {
                                    ValueSlot right = new ValueSlot.IndexedLoad(s.getMem(bindingKey), new ValueSlot.Const(0));
                                    return s.withRegister(ResourceNode.A, new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right))
                                            .withCarry(CarryState.UNKNOWN);
                                },
                                derefZp.build()));
                    }
                }
            }

            if (!isConst && !isZp) {
                MicroOp styZp    = new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(scratchPtr));
                MicroOp ldyAbsLo = new MicroOp.Load(RegisterId.Y, Addr.abs(binding));
                MicroOp ldyAbsHi = new MicroOp.Load(RegisterId.Y, Addr.absOff(binding, 1));
                MicroOp styZpHi  = new MicroOp.Store(RegisterId.Y, new Addr.ZpScratchOff(scratchPtr, 1));
                MicroOp ldyImm   = new MicroOp.LoadImm(RegisterId.Y, "#0");
                MicroOp ldyZp    = new MicroOp.Load(RegisterId.Y, new Addr.ZpScratch(scratchSavedY));
                MicroOp styScratchSaved = new MicroOp.Store(RegisterId.Y, new Addr.ZpScratch(scratchSavedY));
                MicroOp aluOpMicro = aluOp.toMicroOp(new Addr.ZpScratchIndIdx(scratchPtr, RegisterId.Y));
                if (styZp.info(cpu) == null || ldyAbsLo.info(cpu) == null || ldyAbsHi.info(cpu) == null
                        || styZpHi.info(cpu) == null || aluOpMicro.info(cpu) == null) continue;

                List<MicroOp> derefMemOps = List.of(ldyAbsLo, styZp, ldyAbsHi, styZpHi);

                if (ldyImm.info(cpu) != null) {
                    MicroOps.Builder b = MicroOps.builder(cpu).addAll(derefMemOps).add(ldyImm);
                    if (carryOp != null) b.add(carryOp);
                    b.add(aluOpMicro);
                    out.add(new FragmentEdge(
                            s -> {
                                ValueSlot base = s.getMem(bindingKey);
                                if (base instanceof ValueSlot.Unknown) return false;
                                ValueSlot right = new ValueSlot.IndexedLoad(base, new ValueSlot.Const(0));
                                if (!canApplyAlu(s, right)) return false;
                                return goalState.containsSubterm(new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right));
                            },
                            s -> {
                                ValueSlot right = new ValueSlot.IndexedLoad(s.getMem(bindingKey), new ValueSlot.Const(0));
                                return s.withRegister(ResourceNode.A, new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right))
                                        .withCarry(CarryState.UNKNOWN);
                            },
                            b.build()));
                }

                if (ldyZp.info(cpu) != null && styScratchSaved.info(cpu) != null) {
                    MicroOps.Builder b = MicroOps.builder(cpu).add(styScratchSaved).addAll(derefMemOps).add(ldyZp);
                    if (carryOp != null) b.add(carryOp);
                    b.add(aluOpMicro);
                    out.add(new FragmentEdge(
                            s -> {
                                ValueSlot base = s.getMem(bindingKey);
                                ValueSlot idx = s.get(ResourceNode.Y);
                                if (base instanceof ValueSlot.Unknown || idx instanceof ValueSlot.Unknown) return false;
                                ValueSlot right = new ValueSlot.IndexedLoad(base, idx);
                                if (!canApplyAlu(s, right)) return false;
                                return goalState.containsSubterm(new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right));
                            },
                            s -> {
                                ValueSlot right = new ValueSlot.IndexedLoad(s.getMem(bindingKey), s.get(ResourceNode.Y));
                                return s.withRegister(ResourceNode.A, new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right))
                                        .withCarry(CarryState.UNKNOWN);
                            },
                            b.build()));
                }
            }
        }
    }

    /**
     * Producer-table literal-constant emitters used by expression goals with raw numbers.
     *
     * <p>This keeps numeric literals in the graph path (no legacy bypass), while avoiding
     * large detours to synthesize {@link ValueSlot.Const} values indirectly.
     */
    public static void emitLiteralConstProducers(
            Set<ProducerRequest> requests,
            ResourceSet resources,
            Cpu65xx cpu,
            MachineState goalState,
            boolean allowAlu,
            List<FragmentEdge> out) {
        Set<Integer> literals = requestedLiteralConsts(requests);
        if (literals.isEmpty()) return;

        for (Integer literal : literals) {
            emitLiteralLoad(RegisterId.A, ResourceNode.A, literal, cpu, out);
            if (resources.contains(ResourceNode.X)) emitLiteralLoad(RegisterId.X, ResourceNode.X, literal, cpu, out);
            if (resources.contains(ResourceNode.Y)) emitLiteralLoad(RegisterId.Y, ResourceNode.Y, literal, cpu, out);
            if (resources.contains(ResourceNode.Z)) emitLiteralLoad(RegisterId.Z, ResourceNode.Z, literal, cpu, out);

            if (!allowAlu) continue;
            for (AluOp aluOp : AluOp.values()) {
                CarryState required = aluOp.requiredCarry();
                MicroOp carryOp = null;
                if (required == CarryState.CLEAR) {
                    carryOp = new MicroOp.Clc();
                    if (carryOp.info(cpu) == null) continue;
                } else if (required == CarryState.SET) {
                    carryOp = new MicroOp.Sec();
                    if (carryOp.info(cpu) == null) continue;
                }

                ValueSlot right = new ValueSlot.Const(literal);
                // Use ImmInt (hex format: #$NN) so the emitted instruction matches
                // hand-written corpus templates (e.g. "eor #$ff" not "eor #255").
                MicroOp aluOpMicro = aluOp.toMicroOp(Addr.imm(literal));
                if (aluOpMicro.info(cpu) == null) continue;

                MicroOps.Builder b = MicroOps.builder(cpu);
                if (carryOp != null) b.add(carryOp);
                b.add(aluOpMicro);
                out.add(new FragmentEdge(
                        s -> {
                            if (!canApplyAlu(s, right)) return false;
                            return goalState.containsSubterm(new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right));
                        },
                        s -> s.withRegister(ResourceNode.A, new ValueSlot.Result(aluOp, s.get(ResourceNode.A), right))
                                .withCarry(CarryState.UNKNOWN),
                        b.build()));
            }
        }
    }

    /**
     * Producer-table primitive register +/-1 result emitters.
     *
     * <p>These emit only one-step {@code inc/dec} edges. Repeated applications are kept in the
     * graph as primitive transitions, while {@link ValueSlotAlgebra#applyDelta(ValueSlot, int)}
     * canonicalizes the semantic state so the resulting value still matches flat goals like
     * {@code Result(PLUS, x, Const(3))} rather than nesting {@code ((x+1)+1)+1}.
     */
    public static void emitRegisterIncDecPrimitiveProducers(
            Set<ProducerRequest> requests,
            ResourceSet resources,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        if (!needsKind(requests, ProducerKind.RESULT)) return;
        if (!resources.contains(ResourceNode.X) && !resources.contains(ResourceNode.Y)) return;

        List<ValueSlot> resultTerms = requests.stream()
                .filter(req -> req.kind() == ProducerKind.RESULT)
                .map(ProducerRequest::term)
                .toList();
        if (resultTerms.isEmpty()) return;

        if (resources.contains(ResourceNode.X)) {
            emitRegisterIncDecPrimitiveProducer(ResourceNode.X, RegisterId.X, +1, cpu, resultTerms, out);
            emitRegisterIncDecPrimitiveProducer(ResourceNode.X, RegisterId.X, -1, cpu, resultTerms, out);
        }
        if (resources.contains(ResourceNode.Y)) {
            emitRegisterIncDecPrimitiveProducer(ResourceNode.Y, RegisterId.Y, +1, cpu, resultTerms, out);
            emitRegisterIncDecPrimitiveProducer(ResourceNode.Y, RegisterId.Y, -1, cpu, resultTerms, out);
        }
    }

    private static void emitRegisterIncDecPrimitiveProducer(
            ResourceNode regNode,
            RegisterId regId,
            int signedDelta,
            Cpu65xx cpu,
            List<ValueSlot> resultTerms,
            List<FragmentEdge> out) {
        MicroOp step = signedDelta > 0 ? new MicroOp.IncReg(regId) : new MicroOp.DecReg(regId);
        if (step.info(cpu) == null) return;

        out.add(new FragmentEdge(
                s -> {
                    ValueSlot regVal = s.get(regNode);
                    if (regVal instanceof ValueSlot.Unknown) return false;
                    for (ValueSlot term : resultTerms) {
                        OptionalInt remaining = ValueSlotAlgebra.remainingDeltaTo(regVal, term);
                        if (remaining.isPresent() && Integer.signum(remaining.getAsInt()) == Integer.signum(signedDelta)) {
                            return remaining.getAsInt() != 0;
                        }
                    }
                    return false;
                },
                s -> {
                    ValueSlot regVal = s.get(regNode);
                    ValueSlot next = ValueSlotAlgebra.applyDelta(regVal, signedDelta);
                    return s.withRegister(regNode, next)
                            .withCarry(CarryState.UNKNOWN);
                },
                MicroOps.of(cpu, step)));
    }

    private static Set<Integer> requestedLiteralConsts(Set<ProducerRequest> requests) {
        Set<Integer> out = new LinkedHashSet<>();
        for (ProducerRequest req : requests) {
            if (req.term() instanceof ValueSlot.Result r && r.right() instanceof ValueSlot.Const c) {
                out.add(c.value());
            }
        }
        return out;
    }

    private static void emitLiteralLoad(
            RegisterId reg,
            ResourceNode node,
            int literal,
            Cpu65xx cpu,
            List<FragmentEdge> out) {
        MicroOp loadImm = new MicroOp.LoadImm(reg, "#" + literal);
        if (loadImm.info(cpu) == null) return;
        out.add(new FragmentEdge(
                s -> true,
                s -> s.withRegister(node, new ValueSlot.Const(literal)),
                loadImm,
                cpu));
    }

    private static boolean canApplyAlu(MachineState state, ValueSlot right) {
        ValueSlot left = state.get(ResourceNode.A);
        if (left instanceof ValueSlot.Unknown) return false;
        if (right instanceof ValueSlot.Unknown) return false;
        return !(left instanceof ValueSlot.Result);
    }

    /**
     * Collect producer requests derived from unsatisfied goal sub-terms.
     */
    public static Set<ProducerRequest> collectRequests(MachineState state, FragmentGoal goal) {
        Set<ProducerRequest> out = new LinkedHashSet<>();
        for (ValueSlot term : collectUnsatisfiedSubterms(state, goal.goalState())) {
            if (term instanceof ValueSlot.Binding) out.add(new ProducerRequest(ProducerKind.BINDING, term));
            if (term instanceof ValueSlot.Const) out.add(new ProducerRequest(ProducerKind.CONST, term));
            if (term instanceof ValueSlot.Result) out.add(new ProducerRequest(ProducerKind.RESULT, term));
            if (term instanceof ValueSlot.Shifted) out.add(new ProducerRequest(ProducerKind.SHIFTED, term));
            if (term instanceof ValueSlot.IndexedLoad il) {
                out.add(new ProducerRequest(ProducerKind.INDEXED_LOAD, term));
                if (!(il.idx() instanceof ValueSlot.Binding)) {
                    out.add(new ProducerRequest(ProducerKind.COMPUTED_INDEX, term));
                }
            }
        }
        return java.util.Collections.unmodifiableSet(out);
    }

    public static boolean needsKind(Set<ProducerRequest> requests, ProducerKind kind) {
        for (ProducerRequest req : requests) {
            if (req.kind() == kind) return true;
        }
        return false;
    }

    public static Set<String> referencedBindings(Set<ProducerRequest> requests) {
        Set<String> out = new LinkedHashSet<>();
        for (ProducerRequest req : requests) {
            ValueSlot.collectBindings(req.term(), out);
        }
        return java.util.Collections.unmodifiableSet(out);
    }

    /** Stage 3 primitive producer dispatch for binding-backed edges. */
    public static boolean shouldEmitBindingProducer(MemKey memKey, boolean writable, Set<ProducerRequest> requests) {
        if (writable) return true;
        Set<String> refs = referencedBindings(requests);
        if (refs.isEmpty()) return true;
        if (memKey instanceof MemKey.Binding binding) {
            return refs.contains(binding.name());
        }
        if (memKey instanceof MemKey.BindingOff off) {
            // slotName() returns "name+offset" (e.g. "m2+0") — the format used as the
            // ValueSlot.Binding name in the multiByteAssign start/goal state.
            return refs.contains(off.name()) || refs.contains(off.slotName());
        }
        return false;
    }


    /** Stage 3 primitive producer dispatch for constant/immediate edges. */
    public static boolean shouldEmitConstProducer(String binding, Set<ProducerRequest> requests) {
        if (needsKind(requests, ProducerKind.CONST)) return true;
        if (needsKind(requests, ProducerKind.RESULT)) return referencedBindings(requests).contains(binding);
        if (needsKind(requests, ProducerKind.BINDING)) return referencedBindings(requests).contains(binding);
        return false;
    }

    /** Stage 3 primitive producer dispatch for result/ALU edges. */
    public static boolean shouldEmitResultProducer(Set<ProducerRequest> requests) {
        return needsKind(requests, ProducerKind.RESULT);
    }

    /** Stage 3 primitive producer dispatch for shift/rotate edges. */
    public static boolean shouldEmitShiftedProducer(Set<ProducerRequest> requests) {
        return needsKind(requests, ProducerKind.SHIFTED);
    }

    /** Collect all unsatisfied sub-terms in the current goal against current state. */
    public static Set<ValueSlot> collectUnsatisfiedSubterms(MachineState state, MachineState goalState) {
        Set<ValueSlot> out = new LinkedHashSet<>();

        for (ResourceNode reg : ResourceNode.values()) {
            ValueSlot goalVal = goalState.get(reg);
            if (goalVal instanceof ValueSlot.Unknown) continue;
            if (!state.get(reg).matches(goalVal)) collectSubterms(goalVal, out);
        }

        for (MemKey key : goalState.memKeys()) {
            ValueSlot goalVal = goalState.getMem(key);
            if (goalVal instanceof ValueSlot.Unknown) continue;
            if (!state.getMem(key).matches(goalVal)) collectSubterms(goalVal, out);
        }

        return out;
    }

    /** Stage 5 dispatch: whether indexed-load producers should be emitted. */
    public static boolean shouldEmitIndexedLoadProducer(Set<ProducerRequest> requests) {
        return needsKind(requests, ProducerKind.INDEXED_LOAD);
    }

    /** Stage 5 dispatch: whether computed (dynamic) index transfers should be emitted. */
    public static boolean shouldEmitComputedIndexProducers(Set<ProducerRequest> requests) {
        return needsKind(requests, ProducerKind.COMPUTED_INDEX);
    }

    private static void collectSubterms(ValueSlot value, Set<ValueSlot> out) {
        out.add(value);
        if (value instanceof ValueSlot.Result r) {
            collectSubterms(r.left(), out);
            collectSubterms(r.right(), out);
            return;
        }
        if (value instanceof ValueSlot.Shifted s) {
            collectSubterms(s.operand(), out);
            return;
        }
        if (value instanceof ValueSlot.IndexedLoad il) {
            collectSubterms(il.ptr(), out);
            collectSubterms(il.idx(), out);
            return;
        }
        if (value instanceof ValueSlot.WordValue w) {
            collectSubterms(w.lo(), out);
            collectSubterms(w.hi(), out);
            return;
        }
        if (value instanceof ValueSlot.CompareResult c) {
            collectSubterms(c.left(), out);
            collectSubterms(c.right(), out);
            return;
        }
        if (value instanceof ValueSlot.ByteOf bo) {
            collectSubterms(bo.operand(), out);
            return;
        }
        if (value instanceof ValueSlot.StoredIndexed si) {
            collectSubterms(si.ptr(), out);
            collectSubterms(si.idx(), out);
            collectSubterms(si.value(), out);
        }
    }
}


