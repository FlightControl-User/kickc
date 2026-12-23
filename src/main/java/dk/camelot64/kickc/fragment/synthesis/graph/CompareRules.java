package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.synthesis.graph.ProducerRegistry.Context;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/** Byte comparisons, including separate producers and consumers of status flags. */
final class CompareRules {
    private CompareRules() {}

    /** A mismatch target short-circuits a wide equality test. Ordering propagates the borrow. */
    record Condition(BranchCond unsignedBranch, BranchCond signedBranch, String inverse, String mismatchTarget) {
        boolean ordering() { return mismatchTarget == null; }
        BranchCond branch(boolean signed) { return signed ? signedBranch : unsignedBranch; }
    }

    /** After the final SBC, signed order depends on N xor V. */
    static final List<MicroOp> SIGN_CORRECTION = List.of(
            new MicroOp.Branch(BranchCond.V_CLR, "!+"),
            new MicroOp.Eor(Addr.imm("#$80")), new MicroOp.Label("!:"));

    private static final ValueSlot ZERO = new ValueSlot.Const(0);

    static void branch(Context ctx, boolean reverse) {
        MachineState goal = ctx.goal().goalState();
        if (!(goal.get(ResourceNode.B) instanceof ValueSlot.CompareResult cmp)
                || !(goal.get(ResourceNode.A) instanceof ValueSlot.BranchTaken taken)) return;
        Plan plan = reverse ? reversed(ctx, cmp) : plan(ctx, cmp, true);
        if (plan == null) return;
        if (!reverse) plan.ops().add(new MicroOp.Branch(plan.test().branch(cmp.signed()), "{la1}"));
        plan.emit(ctx, s -> s.withRegister(ResourceNode.B, cmp).withRegister(ResourceNode.A, taken));
    }

    /** A branch or a materialized Boolean can use the same pair of indexed byte suppliers. */
    static void indexed(Context ctx) {
        MachineState target = ctx.goal().goalState();
        if (!(target.get(ResourceNode.B) instanceof ValueSlot.CompareResult cmp)
                || !(target.get(ResourceNode.A) instanceof ValueSlot.BranchTaken taken)) return;
        indexedPlans(ctx, cmp, plan -> {
            plan.ops().add(new MicroOp.Branch(plan.test().branch(cmp.signed()), "{la1}"));
            plan.emit(ctx, s -> s.withRegister(ResourceNode.B, cmp).withRegister(ResourceNode.A, taken));
        });
    }

    private static void indexedPlans(Context ctx, ValueSlot.CompareResult cmp,
                                     java.util.function.Consumer<Plan> emit) {
        boolean word = cmp.left() instanceof ValueSlot.WordValue || cmp.right() instanceof ValueSlot.WordValue;
        if (!word && !(cmp.left() instanceof ValueSlot.IndexedLoad || cmp.right() instanceof ValueSlot.IndexedLoad
                || cmp.left() instanceof ValueSlot.ByteOf || cmp.right() instanceof ValueSlot.ByteOf)) return;
        WideOperand left = source(cmp.left());
        WideOperand right = source(cmp.right());
        Condition test = ProducerRegistry.COMPARISONS.get(cmp.op());
        if (left == null || right == null || test == null || word && test.ordering()) return;
        if (!word) {
            WideOperand indexed = left.register() == RegisterId.A ? right
                    : !test.ordering() && right.register() == RegisterId.A ? left : null;
            if (indexed != null) {
                Plan live = compareAccumulator(ctx, indexed, test, cmp.signed());
                if (live != null) emit.accept(live);
                // The scratch path can preserve the complementary index register.
            }
        }
        WideAccess plan = new WideAccess(ctx, left, right);
        var pair = plan.pair(left, right, word ? 2 : 1);
        if (pair == null) return;
        // A mismatch leaves Z clear. Both paths join at the ordinary Boolean materializer.
        if (word) {
            plan.load(pair.left().get(1));
            compare(plan.ops, RegisterId.A, plan.address(pair.right().get(1)), false);
            plan.ops.add(new MicroOp.Branch(BranchCond.NEQ, "!cmp+"));
        }
        plan.load(pair.left().get(0));
        boolean subtract = cmp.signed() && test.ordering();
        if (!ZERO.equals(cmp.right()) || test.ordering()) {
            compare(plan.ops, RegisterId.A, plan.address(pair.right().get(0)), subtract);
            if (subtract) plan.ops.addAll(SIGN_CORRECTION);
        }
        if (word) plan.ops.add(new MicroOp.Label("!cmp:"));
        if (!plan.legal()) return;
        emit.accept(new Plan(test, plan.ops, s -> s.satisfies(ctx.goal().startState()),
                s -> WideAccess.needsY(left) || WideAccess.needsY(right)
                        ? s.withRegister(ResourceNode.Y, ValueSlot.UNKNOWN) : s));
    }

    /** Keep the compared value in A when addressing the other byte only needs index registers. */
    private static Plan compareAccumulator(Context ctx, WideOperand indexed, Condition test, boolean signed) {
        WideAccess plan = new WideAccess(ctx, indexed);
        Addr address = computedAddress(ctx, indexed, plan.ops);
        if (address == null) {
            var bytes = plan.bytes(indexed, 1);
            if (bytes == null || !plan.ops.isEmpty()) return null;
            address = plan.address(bytes.get(0));
        }
        boolean subtract = signed && test.ordering();
        compare(plan.ops, RegisterId.A, address, subtract);
        if (subtract) plan.ops.addAll(SIGN_CORRECTION);
        if (!plan.legal()) return null;
        return new Plan(test, plan.ops, s -> s.satisfies(ctx.goal().startState()), UnaryOperator.identity());
    }

    /** For outer[inner[X]], LDY inner,X supplies the outer index without touching A.
     * The complementary row uses LDX inner,Y. */
    private static Addr computedAddress(Context ctx, WideOperand indexed, List<MicroOp> ops) {
        if (indexed.storage() != WideOperand.Storage.ABSOLUTE_INDEXED
                || !(indexed.value() instanceof ValueSlot.IndexedLoad outer)
                || !(outer.idx() instanceof ValueSlot.IndexedLoad inner)
                || !(inner.ptr() instanceof ValueSlot.Binding base) || !base.name().startsWith("c")) return null;
        RegisterId input = WideAccess.reg(inner.idx());
        RegisterId index = input == null ? null : ProducerRegistry.OTHER_INDEX.get(input);
        if (index == null || !ctx.available(index) || !ctx.available(input)) return null;
        ops.add(new MicroOp.Load(index, IndexedAddressRules.absoluteOffset(base.name(), input, 0)));
        return IndexedAddressRules.absoluteOffset(((ValueSlot.Binding) outer.ptr()).name(), index, indexed.offset());
    }

    private static WideOperand source(ValueSlot value) {
        if (value instanceof ValueSlot.WordValue word) {
            if (!(word.hi() instanceof ValueSlot.SignExtend sign) || !sign.operand().equals(word.lo()))
                return ScalarRules.wordSource(word);
            var low = source(word.lo());
            return low == null || low.width() != 1 ? null : new WideOperand(low.value(), 1, true, low.offset());
        }
        if (value instanceof ValueSlot.Const c) return WideOperand.binding(Integer.toString(c.value()), 1, false);
        int offset = 0;
        if (value instanceof ValueSlot.ByteOf part) {
            offset = part.byteIndex();
            value = part.operand();
            if (offset < 0 || offset > 3 || offset != 0 && WideAccess.reg(value) != null) return null;
        }
        if (value instanceof ValueSlot.IndexedLoad read) {
            if (read.ptr() instanceof ValueSlot.Binding b
                    && !ProducerRegistry.WIDE_POINTERS.containsKey(b.name().charAt(0))) return null;
        } else if (!(value instanceof ValueSlot.Binding)) return null;
        return new WideOperand(value, 1, false, offset);
    }

    record Reversed(boolean includeEquality, BranchCond unsignedZero) {}

    /** Compare a right-hand register directly with the left address. For ordered tests,
     * equality must branch before the signed overflow correction can change Z. */
    private static Plan reversed(Context ctx, ValueSlot.CompareResult cmp) {
        Operand left = direct(ctx, cmp.left());
        Operand right = direct(ctx, cmp.right());
        Condition test = ProducerRegistry.COMPARISONS.get(cmp.op());
        if (test == null || right == null || right.reg() == null) return null;
        Reversed order = ProducerRegistry.REVERSED_ORDER.get(cmp.op());
        if (right.reg() == RegisterId.A && order != null && !cmp.signed()
                && cmp.left() instanceof ValueSlot.IndexedLoad) {
            WideOperand src = source(cmp.left());
            Plan live = src == null ? null : compareAccumulator(ctx, src, test, false);
            if (live == null) return null;
            reverseOrder(live.ops(), order, test, false, false);
            return live;
        }
        if (left == null || left.address() == null) return null;

        boolean zero = ZERO.equals(cmp.left());
        boolean subtract = order != null && cmp.signed() && !zero;
        List<MicroOp> ops = new ArrayList<>();
        compare(ops, right.reg(), left.address(), subtract);

        if (order == null || zero && !cmp.signed()) {
            ops.add(new MicroOp.Branch(order == null ? test.unsignedBranch() : order.unsignedZero(), "{la1}"));
        } else reverseOrder(ops, order, test, cmp.signed(), subtract);
        return new Plan(test, ops, left.ready().and(right.ready()), UnaryOperator.identity());
    }

    private static void reverseOrder(List<MicroOp> ops, Reversed order, Condition test, boolean signed, boolean subtract) {
        ops.add(new MicroOp.Branch(BranchCond.EQ, order.includeEquality() ? "{la1}" : "!e+"));
        if (subtract) ops.addAll(SIGN_CORRECTION);
        Condition inverse = ProducerRegistry.COMPARISONS.get(test.inverse());
        ops.add(new MicroOp.Branch(inverse.branch(signed), "{la1}"));
        if (!order.includeEquality()) ops.add(new MicroOp.Label("!e:"));
    }

    private static void compare(List<MicroOp> ops, RegisterId reg, Addr address, boolean subtract) {
        if (subtract) {
            if (reg != RegisterId.A) ops.add(new MicroOp.Transfer(reg, RegisterId.A));
            ops.add(new MicroOp.Sec());
            ops.add(new MicroOp.Sbc(address));
        } else ops.add(new MicroOp.Cmp(reg, address));
    }

    /** A caller may require comparison flags as outputs even when all
     * destination register values are already in place. */
    static void status(Context ctx, FlagState wanted) {
        var requests = new java.util.LinkedHashSet<ValueSlot.CompareResult>();
        for (var fact : List.of(wanted.z(), wanted.n(), wanted.c())) {
            if (!(fact instanceof FlagState.Expression e) || e.width() != 8) continue;
            ValueSlot right = switch (e.predicate()) {
                case ZERO, NEGATIVE -> ZERO;
                case EQUAL, DIFFERENCE_NEGATIVE, NO_BORROW -> e.carryIn() == FlagState.Bit.SET ? e.right() : null;
                default -> null;
            };
            if (right != null) requests.add(new ValueSlot.CompareResult("EQ", e.left(), right, false));
        }
        for (var request : requests) prepareFlags(ctx, request);
    }

    /** Separate the production of status from its use. A register may be reused
     * between these two edges as long as the consumer's flag fact survives. */
    static void prepareFlags(Context ctx, ValueSlot.CompareResult cmp) {
        // An indirect comparison may involve stack and pointer setup. Keep it
        // fused until that memory access has a proven symbolic value.
        if (cmp.left() instanceof ValueSlot.IndexedLoad || cmp.right() instanceof ValueSlot.IndexedLoad) return;
        Plan setup = plan(ctx, cmp, true);
        if (setup == null) return;
        List<MicroOp> ops = setup.ops();
        if (ops.size() >= SIGN_CORRECTION.size()
                && ops.subList(ops.size() - SIGN_CORRECTION.size(), ops.size()).equals(SIGN_CORRECTION))
            ops.subList(ops.size() - SIGN_CORRECTION.size(), ops.size()).clear();
        // Keep the actual register contents for a later overflow correction.
        MicroOps sequence = MicroOps.tryOf(ctx.cpu(), ops.toArray(MicroOp[]::new));
        if (sequence == null) return;
        ctx.add(setup.ready(), s -> {
            for (MicroOp op : ops)
                if (!(op instanceof MicroOp.Cmp)) s = FragmentTransitions.step(s, op, null);
            return s;
        }, sequence);
    }

    /** Require the exact operands, width and carry provenance of the tested flag.
     * CMP leaves V untouched, so it cannot establish a general signed comparison. */
    private static Plan fromFlags(ValueSlot.CompareResult cmp) {
        Condition test = ProducerRegistry.COMPARISONS.get(cmp.op());
        ValueSlot a = cmp.left(), b = cmp.right();
        if (test == null || a instanceof ValueSlot.WordValue || b instanceof ValueSlot.WordValue
                || a instanceof ValueSlot.Unknown || b instanceof ValueSlot.Unknown) return null;
        FlagState comparison = FlagState.EMPTY.compare(a, b, 8);
        List<MicroOp> ops = new ArrayList<>();
        Predicate<MachineState> ready;
        if (!test.ordering()) {
            ready = s -> s.flags().z().equals(comparison.z());
        } else if (!cmp.signed()) {
            ready = s -> s.flags().c().equals(comparison.c());
        } else if (ZERO.equals(b)) {
            ready = s -> s.flags().n().equals(comparison.n());
        } else {
            ValueSlot difference = ValueSlotAlgebra.canonicalResult(AluOp.MINUS, a, b);
            FlagState sub = FlagState.EMPTY.withCarry(FlagState.Bit.SET).arithmetic(true, a, b, difference, 8);
            ready = s -> s.flags().n().equals(sub.n()) && s.flags().v().equals(sub.v())
                    && s.get(ResourceNode.A).equals(difference);
            if (sub.v() != FlagState.Bit.CLEAR) ops.addAll(SIGN_CORRECTION);
        }
        return new Plan(test, ops, ready, UnaryOperator.identity());
    }

    static void branchFlags(Context ctx) {
        MachineState target = ctx.goal().goalState();
        if (!(target.get(ResourceNode.B) instanceof ValueSlot.CompareResult cmp)
                || !(target.get(ResourceNode.A) instanceof ValueSlot.BranchTaken taken)) return;
        Plan plan = fromFlags(cmp);
        if (plan == null) return;
        plan.ops().add(new MicroOp.Branch(plan.test().branch(cmp.signed()), "{la1}"));
        plan.emit(ctx, s -> s.withRegister(ResourceNode.B, cmp).withRegister(ResourceNode.A, taken));
    }

    static void bool(Context ctx) {
        MachineState goal = ctx.goal().goalState();
        for (RegisterId reg : ctx.registers()) {
            if (goal.get(FragmentTransitions.node(reg)) instanceof ValueSlot.CompareResult cmp)
                materialize(ctx, cmp, reg, null);
        }
        for (MemKey key : goal.memKeys()) {
            if (key instanceof MemKey.Binding dst && goal.getMem(key) instanceof ValueSlot.CompareResult cmp)
                materialize(ctx, cmp, RegisterId.A, dst);
        }
    }

    private static void materialize(Context ctx, ValueSlot.CompareResult cmp, RegisterId dst, MemKey.Binding memory) {
        if (ctx.goal().goalSpec() instanceof FragmentGoal.MultiByteCompareBranchSpec spec) {
            Plan wide = WideCompareRules.booleanFlags(ctx, spec);
            if (wide != null) materialize(ctx, cmp, dst, memory, wide);
            return;
        }
        Plan plan = plan(ctx, cmp, false);
        if (plan != null) materialize(ctx, cmp, dst, memory, plan);
        else indexedPlans(ctx, cmp, candidate -> materialize(ctx, cmp, dst, memory, candidate));
        Plan reverse = signedDifference(ctx, cmp);
        if (reverse != null) finishBoolean(ctx, cmp, dst, memory, reverse);
        Plan reuse = fromFlags(cmp);
        if (reuse != null) materialize(ctx, cmp, dst, memory, reuse);
    }

    /** For a signed right-hand accumulator, subtract in reverse. A zero difference
     * is already false for strict order. Otherwise bit 7 of the corrected result
     * represents a positive difference and can be rotated into bit 0. */
    private static Plan signedDifference(Context ctx, ValueSlot.CompareResult cmp) {
        if (!cmp.signed() || WideAccess.reg(cmp.right()) != RegisterId.A) return null;
        Reversed order = ProducerRegistry.REVERSED_ORDER.get(cmp.op());
        Operand left = direct(ctx, cmp.left());
        Operand right = direct(ctx, cmp.right());
        if (order == null || left == null || left.address() == null || right == null) return null;
        List<MicroOp> ops = new ArrayList<>();
        compare(ops, RegisterId.A, left.address(), true);
        ops.add(new MicroOp.Branch(BranchCond.EQ, "!equal+"));
        ops.add(new MicroOp.Branch(BranchCond.V_SET, "!+"));
        ops.add(new MicroOp.Eor(Addr.imm("#$80")));
        ops.add(new MicroOp.Label("!:"));
        ops.add(new MicroOp.Asl(Addr.acc()));
        ops.add(new MicroOp.LoadImm(RegisterId.A, "#0"));
        ops.add(new MicroOp.Rol(Addr.acc()));
        ops.add(new MicroOp.Label("!equal:"));
        if (order.includeEquality()) ops.add(new MicroOp.Eor(Addr.imm("#1")));
        return new Plan(ProducerRegistry.COMPARISONS.get(cmp.op()), ops,
                left.ready().and(right.ready()), UnaryOperator.identity());
    }

    @FunctionalInterface
    interface BooleanRule {
        Plan apply(Plan prefix, boolean signed);
    }

    private static void materialize(Context ctx, ValueSlot.CompareResult cmp, RegisterId dst,
                                    MemKey.Binding memory, Plan plan) {
        for (var rule : ProducerRegistry.BOOLEAN_RESULTS) {
            var candidate = rule.apply(plan, cmp.signed());
            if (candidate != null) finishBoolean(ctx, cmp, dst, memory, candidate);
        }
    }

    /** A final CMP excludes joined word comparisons and comparisons reusing earlier flags. */
    private static MicroOp.Cmp equality(Plan plan) {
        int last = plan.ops().size() - 1;
        return !plan.test().ordering() && last >= 0 && plan.ops().get(last) instanceof MicroOp.Cmp cmp ? cmp : null;
    }

    /** An index register holds the input, so A can already hold the common non-equal result. */
    static Plan preload(Plan plan, boolean signed) {
        var compare = equality(plan);
        if (compare == null || compare.reg() == RegisterId.A) return null;
        boolean eq = plan.test().unsignedBranch() == BranchCond.EQ;
        List<MicroOp> ops = new ArrayList<>(plan.ops().subList(0, plan.ops().size() - 1));
        ops.add(new MicroOp.LoadImm(RegisterId.A, eq ? "#0" : "#1"));
        ops.add(compare);
        ops.add(new MicroOp.Branch(BranchCond.NEQ, "!+"));
        ops.add(new MicroOp.LoadImm(RegisterId.A, eq ? "#1" : "#0"));
        ops.add(new MicroOp.Label("!:"));
        return new Plan(plan.test(), ops, plan.ready(), plan.setup());
    }

    /** EOR is zero exactly on equality. Normalize only the nonzero path to one. */
    static Plan xor(Plan plan, boolean signed) {
        var compare = equality(plan);
        if (compare == null) return null;
        List<MicroOp> ops = new ArrayList<>(plan.ops().subList(0, plan.ops().size() - 1));
        if (compare.reg() != RegisterId.A) ops.add(new MicroOp.Transfer(compare.reg(), RegisterId.A));
        ops.add(new MicroOp.Eor(compare.addr()));
        ops.add(new MicroOp.Branch(BranchCond.EQ, "!+"));
        ops.add(new MicroOp.LoadImm(RegisterId.A, "#1"));
        ops.add(new MicroOp.Label("!:"));
        if (plan.test().unsignedBranch() == BranchCond.EQ) ops.add(new MicroOp.Eor(Addr.imm("#1")));
        return new Plan(plan.test(), ops, plan.ready(), plan.setup());
    }

    /** CMP sets C for unsigned >=. LDA preserves C, so ROL produces exactly 0 or 1. */
    static Plan carry(Plan plan, boolean signed) {
        if (signed || !plan.test().ordering()) return null;
        List<MicroOp> ops = new ArrayList<>(plan.ops());
        ops.add(new MicroOp.LoadImm(RegisterId.A, "#0"));
        ops.add(new MicroOp.Rol(Addr.acc()));
        if (plan.test().unsignedBranch() == BranchCond.LT_U)
            ops.add(new MicroOp.Eor(Addr.imm("#1")));
        return new Plan(plan.test(), ops, plan.ready(), s -> plan.setup().apply(s).withCarry(CarryState.CLEAR));
    }

    static Plan branchResult(Plan plan, boolean signed) {
        Condition inverse = ProducerRegistry.COMPARISONS.get(plan.test().inverse());
        List<MicroOp> ops = new ArrayList<>(plan.ops());
        ops.add(new MicroOp.Branch(inverse.branch(signed), "!+"));
        ops.add(new MicroOp.LoadImm(RegisterId.A, "#1"));
        ops.add(new MicroOp.Branch(BranchCond.NEQ, "!++"));
        ops.add(new MicroOp.Label("!:"));
        ops.add(new MicroOp.LoadImm(RegisterId.A, "#0"));
        ops.add(new MicroOp.Label("!:"));
        return new Plan(plan.test(), ops, plan.ready(), plan.setup());
    }

    private static void finishBoolean(Context ctx, ValueSlot.CompareResult cmp, RegisterId dst,
                                      MemKey.Binding memory, Plan plan) {
        List<MicroOp> ops = plan.ops();
        if (memory != null) {
            ops.add(new MicroOp.Store(RegisterId.A, BindingRules.address(memory.name(), memory.name().startsWith("z"), 0)));
        } else if (dst != RegisterId.A) {
            ops.add(new MicroOp.Transfer(RegisterId.A, dst));
        }
        plan.emit(ctx, s -> {
            MachineState next = s.withRegister(ResourceNode.A, cmp);
            return memory == null ? next.withRegister(FragmentTransitions.node(dst), cmp) : next.withMem(memory, cmp);
        });
    }

    record Plan(Condition test, List<MicroOp> ops, Predicate<MachineState> ready,
                        UnaryOperator<MachineState> setup) {
        void emit(Context ctx, UnaryOperator<MachineState> result) {
            MicroOps sequence = MicroOps.tryOf(ctx.cpu(), ops.toArray(MicroOp[]::new));
            if (sequence == null) return;
            ctx.add(ready, s -> result.apply(setup.apply(FragmentTransitions.invalidate(s, sequence.clobber()))),
                    sequence);
        }
    }

    private static Plan plan(Context ctx, ValueSlot.CompareResult cmp, boolean branch) {
        Condition test = ProducerRegistry.COMPARISONS.get(cmp.op());
        Operand left = direct(ctx, cmp.left());
        if (test == null || left == null) return null;
        List<MicroOp> ops = new ArrayList<>();
        Operand right;
        UnaryOperator<MachineState> setup = UnaryOperator.identity();
        if (cmp.right() instanceof ValueSlot.IndexedLoad load) {
            if (!branch || left.reg() != RegisterId.A || !ZERO.equals(load.idx())) return null;
            right = indirect(ctx, load.ptr(), ops);
            if (right == null) return null;
            ops.add(new MicroOp.LoadImm(RegisterId.Y, "#0"));
            setup = s -> {
                MachineState next = s.withRegister(ResourceNode.Y, ZERO);
                return load.ptr() instanceof ValueSlot.WordValue word
                        ? FragmentTransitions.withPointer(next, ctx.pointer(), word) : next;
            };
        } else {
            right = direct(ctx, cmp.right());
            if (right == null) return null;
            // CMP/CPX/CPY/CPZ and SBC take an address, never a second register.
            // Save it before a load or transfer might overwrite the accumulator.
            if (right.reg() != null) {
                var store = new MicroOp.Store(right.reg(), new Addr.ZpScratch(ctx.temp()));
                ops.add(store);
                // The ready predicate proves the original register contains this operand.
                // At the join that register may already have been overwritten by the load.
                MemKey scratch = new MemKey.Scratch(ctx.temp());
                setup = s -> s.withMem(scratch, cmp.right());
                right = new Operand(null, store.addr(), right.ready());
            }
        }

        RegisterId reg = left.reg();
        boolean loaded = reg == null;
        if (loaded) {
            reg = RegisterId.A;
            if (left.address() instanceof Addr.ImmStr imm) ops.add(new MicroOp.LoadImm(reg, imm.value()));
            else ops.add(new MicroOp.Load(reg, left.address()));
        }

        // A load supplies N and Z for tests against zero. Unsigned order also needs C.
        boolean zero = ZERO.equals(cmp.right());
        if (!(loaded && zero && (cmp.signed() || !test.ordering()))) {
            boolean subtract = cmp.signed() && test.ordering() && !zero;
            compare(ops, reg, right.address(), subtract);
            if (subtract) ops.addAll(SIGN_CORRECTION);
        }
        return new Plan(test, ops, left.ready().and(right.ready()), setup);
    }

    /** Addressing mode and availability must refer to the same register or binding. */
    private record Operand(RegisterId reg, Addr address, Predicate<MachineState> ready) {}

    private static Operand direct(Context ctx, ValueSlot value) {
        if (value instanceof ValueSlot.Const literal)
            return new Operand(null, Addr.imm("#" + literal.value()), s -> true);
        if (!(value instanceof ValueSlot.Binding binding)) return null;
        String name = binding.name();
        RegisterId reg = ProducerRegistry.INPUT_REGISTERS.get(name);
        if (reg != null) {
            // STZ means store zero on the 65C02, so an opcode check alone is insufficient.
            if (reg == RegisterId.B || !ctx.available(reg) || (reg == RegisterId.Z && !ctx.cpu().hasRegisterZ())) return null;
            return new Operand(reg, null, s -> s.get(FragmentTransitions.node(reg)).matches(value));
        }
        Addr addr = BindingRules.direct(name);
        return addr == null ? null : bound(binding, addr);
    }

    private static Operand indirect(Context ctx, ValueSlot pointer, List<MicroOp> ops) {
        if (pointer instanceof ValueSlot.Binding base && base.name().startsWith("z") && !ProducerRegistry.INPUT_REGISTERS.containsKey(base.name()))
            return bound(base, new Addr.ZpIndY(base.name()));
        if (!(pointer instanceof ValueSlot.WordValue word)) return null;
        ValueSlot.IndexedLoad lo = IndexedAddressRules.wordRead(word);
        if (lo == null || !ZERO.equals(lo.idx()) || !(lo.ptr() instanceof ValueSlot.Binding base)) return null;
        if (ProducerRegistry.INPUT_REGISTERS.containsKey(base.name()) || !IndexedAddressRules.readPointer(ops, base.name(), ctx.pointer(), true)) return null;
        return bound(base, new Addr.ZpScratchIndIdx(ctx.pointer(), RegisterId.Y));
    }

    private static Operand bound(ValueSlot.Binding binding, Addr addr) {
        MemKey.Binding key = new MemKey.Binding(binding.name());
        return new Operand(null, addr, s -> s.getMem(key).matches(binding));
    }
}
