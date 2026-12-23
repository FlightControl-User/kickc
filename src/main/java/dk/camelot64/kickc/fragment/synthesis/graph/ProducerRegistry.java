package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchAllocator;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;
import dk.camelot64.kickc.fragment.synthesis.graph.BindingRules.Bound;
import dk.camelot64.kickc.fragment.synthesis.graph.ComputedIndexRules.Operand;
import dk.camelot64.kickc.fragment.synthesis.graph.ComputedIndexRules.Schedule;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAddresses.Comparison;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal.Kind;
import dk.camelot64.kickc.fragment.synthesis.graph.IndexedAddressRules.Base;
import dk.camelot64.kickc.fragment.synthesis.graph.IndexedAddressRules.Fetch;
import dk.camelot64.kickc.fragment.synthesis.graph.IndexedAddressRules.Preparation;
import dk.camelot64.kickc.fragment.synthesis.graph.ValueProducerTable.ProducerKind;
import dk.camelot64.kickc.fragment.synthesis.graph.ValueProducerTable.ProducerRequest;
import dk.camelot64.kickc.fragment.synthesis.graph.WideOperand.Storage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

import static dk.camelot64.kickc.fragment.microop.RegisterId.*;
import static dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal.Kind.*;
import static dk.camelot64.kickc.fragment.synthesis.graph.FragmentTransitions.node;
import static dk.camelot64.kickc.fragment.synthesis.graph.ValueProducerTable.ProducerKind.*;

/**
 * Ordered producer decisions. Each matching row contributes all of its legal candidates.
 * A terminal goal has an indivisible effect and can have several competing encodings.
 * Ordinary goals combine scalar and binding rows in declaration order for stable ties.
 * Keep legality and instruction selection here. Search cost belongs to the emitted ops.
 * Candidate lists are reused per demand, so state-dependent tests run on the edge.
 */
final class ProducerRegistry {
    private ProducerRegistry() {}

    private static final Set<Kind> SCALAR = Set.of(BYTE_ASSIGN, BYTE_SHIFT, BYTE_ALU);
    private static final Set<Kind> MOVES = Set.of(BYTE_ASSIGN, BYTE_SHIFT, BYTE_ALU, MULTI_BYTE_ASSIGN);
    private static final Set<Kind> ALU = Set.of(BYTE_ALU);
    private static final List<RegisterId> REGISTERS = List.of(A, X, Y, Z);
    private static final List<RegisterId> INDEXES = List.of(X, Y);
    private static final List<RegisterId> ALU_REGISTERS = List.of(X, Y, Z);
    private static final List<RegisterId> ACC = List.of(A);
    private static final List<Integer> DELTAS = List.of(1, -1);

    /** Fraction of low-byte operations requiring an increment or decrement.
     * Stable for the lifetime of the generation cache, like the size/speed objective. */
    static final double HIGH_ADJUST_RATE = highAdjustRate();

    private static double highAdjustRate() {
        double rate = Double.parseDouble(System.getProperty("kickc.fragment.highAdjustRate", "0.5"));
        if (!(rate >= 0 && rate <= 1))
            throw new IllegalArgumentException("Expected kickc.fragment.highAdjustRate between 0 and 1");
        return rate;
    }

    record AliasRule(Predicate<Comparison> applies, Predicate<Comparison> overlaps) {}

    /** First decisive proof wins. A concrete overlap takes precedence over allocation
     * independence. Distinct plain variable slots follow the allocator's contract.
     * Without a proof, a potentially aliased store must wait. */
    static final List<AliasRule> ALIAS_RULES = List.of(
            new AliasRule(Comparison::sameSlot, Comparison::withinSlot),
            new AliasRule(Comparison::numeric, Comparison::absolute),
            new AliasRule(Comparison::sameObject, Comparison::relative),
            new AliasRule(Comparison::separateObjects, pair -> false),
            new AliasRule(Comparison::directSlots, pair -> false));

    static final List<PointerRules.Carrier> POINTER_CARRIERS = List.of(
            new PointerRules.Carrier(A, false), new PointerRules.Carrier(A, true),
            new PointerRules.Carrier(X, false), new PointerRules.Carrier(Y, false),
            new PointerRules.Carrier(Z, false));

    static final List<IndexedAddressRules.Rule> ADDRESSES = List.of(
            new IndexedAddressRules.Rule(Base.ABSOLUTE, X, Preparation.NONE, List.of(A, Y, Z)),
            new IndexedAddressRules.Rule(Base.ABSOLUTE, Y, Preparation.NONE, List.of(A, X)),
            new IndexedAddressRules.Rule(Base.ZP_POINTER, Y, Preparation.NONE, ACC),
            new IndexedAddressRules.Rule(Base.ZP_POINTER, X, Preparation.X_TO_Y, ACC),
            new IndexedAddressRules.Rule(Base.ZP_POINTER, X, Preparation.X_VIA_A, ACC),
            new IndexedAddressRules.Rule(Base.ZP_POINTER, null, Preparation.NONE, ACC),
            new IndexedAddressRules.Rule(Base.ZP_POINTER, null, Preparation.ZERO_Y, ACC),
            new IndexedAddressRules.Rule(Base.ZP_POINTER, Z, Preparation.NONE, ACC),
            IndexedAddressRules.Rule.pointer(null, Y),
            IndexedAddressRules.Rule.pointer(Y, Y),
            IndexedAddressRules.Rule.pointer(Y, A),
            IndexedAddressRules.Rule.pointer(Y, X));

    static final Map<Character, Base> DIRECT_BASES = Map.of('c', Base.ABSOLUTE, 'z', Base.ZP_POINTER);
    static final Map<RegisterId, RegisterId> OTHER_INDEX = Map.of(X, Y, Y, X);
    static final Map<RegisterId, ValueSlot> WORD_INDICES = Map.of(
            X, new ValueSlot.Binding("xval"), Y, new ValueSlot.Binding("yval"));
    static final Map<Character, Storage> WIDE_POINTERS = Map.of(
            'c', Storage.ABSOLUTE_INDEXED, 'z', Storage.ZP_POINTER, 'm', Storage.MEMORY_POINTER);

    /** Each storage class selects one reader and its safe repeated-store strategy.
     * A single final write can use the live reader even for a zero-page pointer. */
    static final Map<Storage, WideAccess.Mode> WIDE_ACCESS = Map.of(
            Storage.IMMEDIATE, WideAccess.Mode.readOnly(WideAccess::immediate),
            Storage.REGISTER, WideAccess.Mode.readOnly(WideAccess::register),
            Storage.ZERO_PAGE, WideAccess.Mode.shared(WideAccess::memory),
            Storage.MEMORY, WideAccess.Mode.shared(WideAccess::memory),
            Storage.ABSOLUTE_INDEXED, WideAccess.Mode.shared(WideAccess::absolute),
            Storage.ZP_POINTER, new WideAccess.Mode(WideAccess::zeroPage, WideAccess::pointer),
            Storage.MEMORY_POINTER, WideAccess.Mode.shared(WideAccess::pointer),
            Storage.NESTED, WideAccess.Mode.shared(WideAccess::nested));

    /** Defer the first result on the stack or in an index register free during addressing. */
    static final List<WideAccess.Schedule> WIDE_SCHEDULES = List.of(
            new WideAccess.Schedule(false, null), new WideAccess.Schedule(true, null),
            new WideAccess.Schedule(false, X), new WideAccess.Schedule(true, X),
            new WideAccess.Schedule(false, Y),
            WideAccess.Schedule.boundedY(null), WideAccess.Schedule.boundedY(X));

    static final List<Fetch> WORD_FETCHES = List.of(
            new Fetch(Base.ABSOLUTE, null, IndexedAddressRules::absolute, null, false),
            new Fetch(Base.ABSOLUTE, X, IndexedAddressRules::absolute, null, false),
            new Fetch(Base.ABSOLUTE, Y, IndexedAddressRules::absolute, null, false),
            new Fetch(Base.ZP_POINTER, null, IndexedAddressRules::indirect, 0, false),
            new Fetch(Base.ZP_POINTER, X, IndexedAddressRules::indexed, 1, true),
            new Fetch(Base.ZP_POINTER, Y, IndexedAddressRules::indexed, 1, true),
            new Fetch(Base.SCRATCH, Y, IndexedAddressRules::staged, 0, false));

    static final List<ComputedIndexRules.Rule> COMPUTED_INDEX_RULES = List.of(
            new ComputedIndexRules.Rule(Operand.COMPUTED, Operand.DIRECT, Schedule.DIRECT),
            new ComputedIndexRules.Rule(Operand.DIRECT, Operand.COMPUTED, Schedule.DIRECT),
            new ComputedIndexRules.Rule(Operand.ACCUMULATOR, Operand.COMPUTED, Schedule.SAVE_VALUE),
            new ComputedIndexRules.Rule(Operand.COMPUTED, Operand.ACCUMULATOR, Schedule.SAVE_VALUE),
            new ComputedIndexRules.Rule(Operand.INDEXED, Operand.COMPUTED, Schedule.SAVE_VALUE),
            new ComputedIndexRules.Rule(Operand.COMPUTED, Operand.INDEXED, Schedule.SAVE_VALUE),
            new ComputedIndexRules.Rule(Operand.COMPUTED, Operand.COMPUTED, Schedule.SAVE_INDEX));

    static final Map<String, CompareRules.Condition> COMPARISONS = Map.of(
            "EQ", new CompareRules.Condition(BranchCond.EQ, BranchCond.EQ, "NEQ", "!e+"),
            "NEQ", new CompareRules.Condition(BranchCond.NEQ, BranchCond.NEQ, "EQ", "{la1}"),
            "LT", new CompareRules.Condition(BranchCond.LT_U, BranchCond.MINUS, "GE", null),
            "GE", new CompareRules.Condition(BranchCond.GE_U, BranchCond.PLUS, "LT", null));

    static final List<CompareRules.BooleanRule> BOOLEAN_RESULTS = List.of(
            CompareRules::preload, CompareRules::xor, CompareRules::carry, CompareRules::branchResult);

    static final Map<String, CompareRules.Condition> COMPARE_FROM_ZERO = Map.of(
            "LT", COMPARISONS.get("NEQ"), "GE", COMPARISONS.get("EQ"));

    static final Map<String, CompareRules.Reversed> REVERSED_ORDER = Map.of(
            "LT", new CompareRules.Reversed(false, BranchCond.NEQ),
            "GE", new CompareRules.Reversed(true, BranchCond.EQ));

    static final Map<ShiftOp, ShiftRules.Definition> SHIFTS = Map.of(
            ShiftOp.ASL, new ShiftRules.Definition(MicroOp.Asl::new, MicroOp.Rol::new,  1, false),
            ShiftOp.LSR, new ShiftRules.Definition(MicroOp.Lsr::new, MicroOp.Ror::new, -1, false),
            ShiftOp.ASR, new ShiftRules.Definition(MicroOp.Ror::new, MicroOp.Ror::new, -1, true),
            ShiftOp.ROL, new ShiftRules.Definition(MicroOp.Rol::new, MicroOp.Rol::new,  1, false),
            ShiftOp.ROR, new ShiftRules.Definition(MicroOp.Ror::new, MicroOp.Ror::new, -1, false));

    static final Map<ShiftOp, List<ShiftRules.Shortcut>> SHIFT_SHORTCUTS = Map.of(
            ShiftOp.ASL, List.of(ShiftRules.Shortcut.masked(ShiftOp.ROR, 6, 0xc0),
                    ShiftRules.Shortcut.masked(ShiftOp.ROR, 7, 0x80)),
            ShiftOp.LSR, List.of(
                    // ANC copies bit seven to carry, then ROL moves it into bit zero.
                    new ShiftRules.Shortcut(7, List.of(new MicroOp.Anc(Addr.imm(0x80)), new MicroOp.Rol(Addr.acc()))),
                    ShiftRules.Shortcut.masked(ShiftOp.ROL, 6, 0x03), ShiftRules.Shortcut.masked(ShiftOp.ROL, 7, 0x01)));

    /** Low-first requires ordinary storage. High-first can use a spare register or scratch alone. */
    static final List<ShiftRules.Reverse> REVERSE_WORD_SHIFTS = List.of(
            new ShiftRules.Reverse(true, null),
            new ShiftRules.Reverse(false, X), new ShiftRules.Reverse(false, Y), new ShiftRules.Reverse(false, Z),
            new ShiftRules.Reverse(false, null));
    static final Map<String, RegisterId> INPUT_REGISTERS = Map.of(
            "aval", A, "xval", X, "yval", Y, "zval", Z, "bval", B);

    private record Transfer(RegisterId src, RegisterId dst, boolean scratch) {}
    private static final List<Transfer> TRANSFERS = List.of(
            new Transfer(X, A, false), new Transfer(Y, A, false),
            new Transfer(A, X, false), new Transfer(A, Y, false),
            new Transfer(Z, A, false), new Transfer(A, Z, false),
            new Transfer(B, A, false), new Transfer(A, B, false),
            new Transfer(X, Y, true), new Transfer(Y, X, true));

    private enum Guard {
        WIDE_COMPARE((c, b) -> c.goal().goalSpec() instanceof FragmentGoal.MultiByteCompareBranchSpec),
        DOUBLE((c, b) -> c.results().stream().anyMatch(r -> r.op() == AluOp.PLUS && r.left().equals(r.right()))),
        NEGATE((c, b) -> c.results().stream().anyMatch(r -> r.op() == AluOp.MINUS
                && r.left() instanceof ValueSlot.Const zero && zero.value() == 0)),
        DELTA((c, b) -> c.results().stream().anyMatch(r -> r.right() instanceof ValueSlot.Const
                && (r.op() == AluOp.PLUS || r.op() == AluOp.MINUS))),
        SUBTRACT((c, b) -> c.operations().contains(AluOp.MINUS)),
        EXPRESSION((c, b) -> c.alu()),
        SCALAR_INPUT((c, b) -> c.inputs.contains(b.key().slotName())),
        WHOLE_BINDING((c, b) -> b.key() instanceof MemKey.Binding),
        WRITABLE((c, b) -> b.writable()),
        ZERO((c, b) -> b.zero());

        final BiPredicate<Context, Bound> test;
        Guard(BiPredicate<Context, Bound> test) { this.test = test; }
    }

    /** A null input denotes infrastructure shared by every goal in the indicated set. */
    private record Row(String name, Set<Kind> goals, ProducerKind input, List<Guard> guards,
                       BiConsumer<Context, Bound> producer) {
        boolean matches(Context ctx, Bound binding) {
            if (!goals.contains(ctx.goal().kind()) || input != null && !ctx.has(input)) return false;
            for (Guard guard : guards) if (!guard.test.test(ctx, binding)) return false;
            return true;
        }

        void emit(Context ctx, Bound binding) {
            ctx.ruleName = name;
            producer.accept(ctx, binding);
        }
    }

    private static Row rule(String name, Set<Kind> goals, ProducerKind input,
                            Consumer<Context> emit, Guard... guards) {
        return new Row(name, goals, input, List.of(guards), (ctx, unused) -> emit.accept(ctx));
    }

    private static Row binding(String name, Set<Kind> goals, ProducerKind input,
                               BiConsumer<Context, Bound> emit, Guard... guards) {
        return new Row(name, goals, input, List.of(guards), emit);
    }

    private static final List<Row> TERMINAL = List.of(
            rule("branch.byte", Set.of(BYTE_COMPARE_BRANCH), COMPARE, c -> CompareRules.branch(c, false)),
            rule("branch.indexed", Set.of(BYTE_COMPARE_BRANCH), COMPARE, CompareRules::indexed),
            rule("branch.flags", Set.of(BYTE_COMPARE_BRANCH), COMPARE, CompareRules::branchFlags),
            rule("compare.prepare", Set.of(BYTE_COMPARE_BRANCH), COMPARE,
                    c -> c.eachTerm(COMPARE, ValueSlot.CompareResult.class, CompareRules::prepareFlags)),
            rule("branch.reversed", Set.of(BYTE_COMPARE_BRANCH), COMPARE, c -> CompareRules.branch(c, true)),
            rule("wide.compose", Set.of(MULTI_BYTE_COMPOSE), null, CompositionRules::compose),
            rule("wide.q.alu", Set.of(MULTI_BYTE_ALU), null, WideRules::qAlu),
            rule("wide.q.inc-dec", Set.of(MULTI_BYTE_INC_DEC), null, WideRules::qIncDec),
            rule("wide.q.shift", Set.of(MULTI_BYTE_SHIFT), null, WideRules::qShift),
            rule("wide.q.compare", Set.of(MULTI_BYTE_COMPARE_BRANCH), null, WideRules::qCompare),
            rule("wide.word.shift", Set.of(MULTI_BYTE_SHIFT), null, WideRules::wordShift),
            rule("wide.alu", Set.of(MULTI_BYTE_ALU), null, c -> WideRules.alu(c, false)),
            rule("wide.alu.stream", Set.of(MULTI_BYTE_ALU), null, c -> WideRules.alu(c, true)),
            rule("wide.alu.index-x", Set.of(MULTI_BYTE_ALU), null, WideIndexRules::indexX),
            rule("wide.alu.preload-index", Set.of(MULTI_BYTE_ALU), null, WideIndexRules::preload),
            rule("wide.alu.high-input", Set.of(MULTI_BYTE_ALU), null, WideIndexRules::highInput),
            rule("wide.alu.signed-byte", Set.of(MULTI_BYTE_ALU), null, WideIndexRules::signedByte),
            rule("wide.alu.carry", Set.of(MULTI_BYTE_ALU), null, c -> WideRules.carry(c, false)),
            rule("wide.alu.conditional", Set.of(MULTI_BYTE_ALU), null, c -> WideRules.carry(c, true)),
            rule("wide.shift.copy", Set.of(MULTI_BYTE_SHIFT), null, WideRules::shiftCopy),
            rule("wide.shift.accumulator", Set.of(MULTI_BYTE_SHIFT), null, WideRules::shiftAccumulator),
            rule("wide.shift", Set.of(MULTI_BYTE_SHIFT), null, WideRules::shift),
            rule("wide.inc-dec", Set.of(MULTI_BYTE_INC_DEC), null, WideRules::incDec),
            rule("wide.compare.zero", Set.of(MULTI_BYTE_COMPARE_BRANCH), null, WideCompareRules::compareZero),
            rule("wide.compare.promoted", Set.of(MULTI_BYTE_COMPARE_BRANCH), null, WideCompareRules::promoted),
            rule("wide.compare", Set.of(MULTI_BYTE_COMPARE_BRANCH), null, WideCompareRules::compare),
            rule("wide.compare.boolean", Set.of(BYTE_ASSIGN), COMPARE, CompareRules::bool, Guard.WIDE_COMPARE),
            rule("memory.copy", Set.of(BYTE_ASSIGN), COPIED_MEMORY, IndirectMemoryRules::emit),
            rule("stack.transfer", Set.of(BYTE_ASSIGN), STACK_TRANSFER,
                    c -> c.eachTerm(STACK_TRANSFER, ValueSlot.StackTransfer.class, StackAccess::emit)),
            rule("memory.fill", Set.of(BYTE_ASSIGN), FILLED_MEMORY, IndirectMemoryRules::emit));

    private static final List<Row> STEPS = List.of(
            rule("shift.count", SCALAR, SHIFTED_BY,
                    c -> c.eachTerm(SHIFTED_BY, ValueSlot.ShiftedBy.class, ShiftRules::byRegister)),
            rule("wide.q.copy", Set.of(MULTI_BYTE_ASSIGN), null, WideRules::qCopy),
            rule("register.transfer", SCALAR, null, c -> transfers(c, false)),
            rule("register.swap", SCALAR, null, ScalarRules::swap),
            rule("pointer.direct-load", SCALAR, INDEXED_LOAD, PointerRules::directLoad),
            rule("pointer.direct-store", SCALAR, STORED_INDEXED, PointerRules::directStore),
            rule("pointer.load", SCALAR, INDEXED_LOAD, PointerRules::load),
            rule("pointer.store", SCALAR, STORED_INDEXED, PointerRules::store),
            rule("alu.double", ALU, RESULT, ScalarRules::doubleAccumulator, Guard.DOUBLE),
            rule("alu.adjust", ALU, RESULT, c -> adjust(c, A, null), Guard.DELTA),
            rule("alu.negate", ALU, RESULT, c -> c.each(List.of(A, X, Y), ScalarRules::negate), Guard.NEGATE),
            rule("shift.accumulator", SCALAR, SHIFTED, ShiftRules::accumulator),
            rule("register.scratch", SCALAR, null, c -> transfers(c, true)),
            rule("alu.axs", ALU, RESULT, ScalarRules::axs),
            rule("alu.scratch", ALU, RESULT, c -> c.each(ALU_REGISTERS, ScalarRules::scratchAlu)),
            rule("alu.subtract-register", ALU, RESULT, c -> c.each(ALU_REGISTERS, ScalarRules::reverseSubtract), Guard.SUBTRACT),
            rule("shift.word-to-byte", Set.of(BYTE_SHIFT), SHIFTED, c -> ShiftRules.narrow(c, false)),
            rule("shift.word-to-byte.reverse", Set.of(BYTE_SHIFT), SHIFTED, c -> ShiftRules.narrow(c, true)),
            rule("alu.subtract-indexed", ALU, RESULT, ScalarRules::subtractIndexed, Guard.SUBTRACT),
            rule("alu.computed-index", ALU, RESULT, ComputedIndexRules::emit),
            rule("sign.extend", MOVES, SIGN_EXTEND, ScalarRules::signExtend),
            rule("literal.load", MOVES, CONST, c -> c.eachTerm(CONST, ValueSlot.Const.class, ScalarRules::literal)),
            rule("literal.alu", SCALAR, RESULT, c -> c.results().forEach(r -> ScalarRules.literalAlu(c, r)), Guard.EXPRESSION),
            rule("index.adjust", SCALAR, RESULT, c -> c.each(ALU_REGISTERS, (ctx, reg) -> adjust(ctx, reg, null)), Guard.EXPRESSION, Guard.DELTA),
            rule("indexed.alu", SCALAR, RESULT, IndexedAddressRules::arithmetic, Guard.EXPRESSION),
            rule("compare.prepare-boolean", MOVES, COMPARE,
                    c -> c.eachTerm(COMPARE, ValueSlot.CompareResult.class, CompareRules::prepareFlags)),
            rule("compare.boolean", MOVES, COMPARE, CompareRules::bool),
            rule("indexed.load", MOVES, INDEXED_LOAD,
                    c -> c.eachTerm(INDEXED_LOAD, ValueSlot.IndexedLoad.class, (ctx, load) -> IndexedAddressRules.emit(ctx, load, null))),
            rule("pointer.fetch", MOVES, WORD_VALUE,
                    c -> c.eachTerm(WORD_VALUE, ValueSlot.WordValue.class, IndexedAddressRules::prepareWord)),
            rule("indexed.byte", MOVES, BYTE_OF,
                    c -> c.eachTerm(BYTE_OF, ValueSlot.ByteOf.class, IndexedAddressRules::emitByte)));

    private static final List<Row> BINDINGS = List.of(
            binding("binding.load", MOVES, null, BindingRules::load, Guard.SCALAR_INPUT),
            binding("binding.store", MOVES, null, BindingRules::store, Guard.WRITABLE),
            binding("binding.sax", ALU, RESULT, BindingRules::sax, Guard.WRITABLE),
            binding("binding.update-bits", ALU, RESULT, BindingRules::updateBits, Guard.WRITABLE),
            binding("binding.clear", MOVES, null, BindingRules::clear, Guard.ZERO),
            binding("binding.adjust", ALU, RESULT, (c, b) -> adjust(c, null, b), Guard.DELTA, Guard.WHOLE_BINDING, Guard.WRITABLE),
            binding("binding.subtract", ALU, RESULT, BindingRules::reverseSubtract, Guard.SCALAR_INPUT, Guard.WHOLE_BINDING, Guard.SUBTRACT),
            binding("binding.alu", ALU, RESULT, BindingRules::arithmetic, Guard.SCALAR_INPUT),
            binding("binding.shift", SCALAR, SHIFTED, (c, b) -> ShiftRules.memory(c, (MemKey.Binding) b.key(), b.zp()),
                    Guard.WHOLE_BINDING, Guard.WRITABLE),
            binding("pointer.prepare", SCALAR, WORD_VALUE, (c, b) -> PointerRules.prepare(c, (MemKey.Binding) b.key(), b.zp()),
                    Guard.WHOLE_BINDING));

    private static void transfers(Context ctx, boolean scratch) {
        // Only the order of the two accumulator-to-index proposals is state-dependent.
        boolean swap = ctx.demand.preferY() && ctx.has(COMPUTED_INDEX) && !ctx.destination(X) && !ctx.destination(Y);
        for (Transfer row : TRANSFERS) {
            if (row.scratch() != scratch) continue;
            RegisterId dst = row.dst();
            if (swap && row.src() == A && INDEXES.contains(dst)) dst = OTHER_INDEX.get(dst);
            if (!ctx.available(row.src()) || !ctx.available(dst)) continue;
            if (dst != A && !ctx.destination(dst) && !(INDEXES.contains(dst)
                    && (ctx.has(COMPUTED_INDEX) || ctx.has(SHIFTED_BY)))) continue;
            ScalarRules.transfer(ctx, row.src(), dst, scratch);
        }
    }

    private static void adjust(Context ctx, RegisterId register, Bound binding) {
        for (int delta : DELTAS) ScalarRules.adjust(ctx, register, binding, delta);
    }

    static List<FragmentEdge> candidates(FragmentEdgeProvider.Demand demand, FragmentGoal goal, ScratchAllocator allocator) {
        Context ctx = new Context(demand, goal, allocator);
        status(ctx);
        boolean terminal = false;
        for (Row row : TERMINAL) {
            if (!row.matches(ctx, null)) continue;
            terminal = true;
            row.emit(ctx, null);
        }
        // A terminal match excludes scalar steps even when its CPU has no legal encoding.
        if (terminal) return ctx.out();
        for (Row row : STEPS) if (row.matches(ctx, null)) row.emit(ctx, null);
        goal.bindings().forEach((key, zp) -> {
            Bound bound = Bound.resolve(ctx, key, zp);
            if (bound == null) return;
            for (Row row : BINDINGS) if (row.matches(ctx, bound)) row.emit(ctx, bound);
        });
        return ctx.out();
    }

    private static final String STATUS_COMPARE = "status.compare";
    private static final String STATUS_SET = "status.set";

    /** Status-only goals are independent of demand for register or memory values. */
    private static void status(Context ctx) {
        FlagState flags = ctx.goal().goalState().flags();
        if (flags.equals(FlagState.EMPTY)) return;
        ctx.ruleName = STATUS_COMPARE;
        CompareRules.status(ctx, flags);
        ctx.ruleName = STATUS_SET;
        set(ctx, flags.c(), FlagState::c, new MicroOp.Clc(), new MicroOp.Sec());
        set(ctx, flags.v(), FlagState::v, new MicroOp.Clv(), null);
        set(ctx, flags.d(), FlagState::d, new MicroOp.Cld(), new MicroOp.Sed());
        set(ctx, flags.i(), FlagState::i, new MicroOp.Cli(), new MicroOp.Sei());
        set(ctx, flags.e(), FlagState::e, new MicroOp.Cle(), new MicroOp.See());
    }

    private static void set(Context ctx, FlagState.Fact wanted, Function<FlagState, FlagState.Fact> read,
                            MicroOp clear, MicroOp set) {
        MicroOp instruction = wanted == FlagState.Bit.CLEAR ? clear : wanted == FlagState.Bit.SET ? set : null;
        if (instruction != null)
            ctx.add(s -> !read.apply(s.flags()).equals(wanted), s -> s, instruction);
    }

    /** Read-only view for the design guide. A null input means no producer request is required. */
    record Description(String name, String group, List<Kind> goals, ProducerKind input, List<String> guards) {
        Description {
            goals = List.copyOf(goals);
            guards = List.copyOf(guards);
        }
    }

    static List<Description> descriptions() {
        List<Description> result = new ArrayList<>();
        for (String name : List.of(STATUS_SET, STATUS_COMPARE))
            result.add(new Description(name, "status", List.of(Kind.values()), null, List.of()));
        describe(result, "terminal", TERMINAL);
        describe(result, "steps", STEPS);
        describe(result, "bindings", BINDINGS);
        return List.copyOf(result);
    }

    private static void describe(List<Description> result, String group, List<Row> rows) {
        for (Row row : rows)
            result.add(new Description(row.name(), group, row.goals().stream().sorted().toList(),
                    row.input(), row.guards().stream().map(Guard::name).toList()));
    }

    /** Stable identifiers used by diagnostics and decision-table coverage tests. */
    static Set<String> names() {
        Set<String> names = new LinkedHashSet<>();
        for (Description rule : descriptions())
            if (!names.add(rule.name())) throw new IllegalStateException("Duplicate producer " + rule.name());
        return Collections.unmodifiableSet(names);
    }

    /** Computed once per distinct demand in a solve. No mutable search state is cached here. */
    static final class Context {
        private final FragmentEdgeProvider.Demand demand;
        private final FragmentGoal goal;
        private final ScratchSlot temp, savedY, pointer;
        private final ScratchAllocator allocator;
        private String ruleName = "unregistered";
        private final List<FragmentEdge> out = new ArrayList<>();
        private final Map<ProducerKind, List<ValueSlot>> terms = new EnumMap<>(ProducerKind.class);
        private final List<ValueSlot.Result> results = new ArrayList<>();
        private final Set<AluOp> operations = EnumSet.noneOf(AluOp.class);
        private final Set<ShiftOp> shifts = EnumSet.noneOf(ShiftOp.class);
        private final Set<String> inputs = new LinkedHashSet<>();
        private final Set<String> references;
        private final Set<String> active = new LinkedHashSet<>();
        private final List<RegisterId> registers;

        Context(FragmentEdgeProvider.Demand demand, FragmentGoal goal, ScratchAllocator allocator) {
            this.demand = demand;
            this.allocator = allocator;
            this.goal = goal;
            // A standalone compare uses the first scratch slot for its pointer. Scalar
            // goals share the builder's layout of two temporary bytes followed by a pair.
            boolean compare = goal.kind() == BYTE_COMPARE_BRANCH;
            ScratchSlot comparePointer = compare ? allocator.alloc2() : null;
            temp = allocator.alloc1();
            savedY = allocator.alloc1();
            pointer = compare ? comparePointer : allocator.alloc2();
            for (ProducerRequest request : demand.requests()) {
                terms.computeIfAbsent(request.kind(), k -> new ArrayList<>()).add(request.term());
                if (request.kind() == BINDING || request.kind() == BYTE_OF)
                    ValueSlot.collectBindings(request.term(), inputs);
                if (request.term() instanceof ValueSlot.Result r) {
                    results.add(r);
                    operations.add(r.op());
                }
                if (request.term() instanceof ValueSlot.Shifted shift) shifts.add(shift.op());
            }
            references = ValueProducerTable.referencedBindings(demand.requests());
            if (demand.activeKey() != null) {
                active.add(demand.activeKey().slotName());
                ValueSlot.collectBindings(goal.goalState().getMem(demand.activeKey()), active);
            }
            registers = REGISTERS.stream().filter(this::available).toList();
        }

        FragmentGoal goal() { return goal; }
        Cpu65xx cpu() { return goal.cpu(); }
        ScratchSlot temporary(int bytes) { return allocator.alloc(bytes); }
        ScratchSlot temp() { return temp; }
        ScratchSlot savedY() { return savedY; }
        ScratchSlot pointer() { return pointer; }
        List<FragmentEdge> out() { return out; }
        List<ValueSlot.Result> results() { return results; }
        Set<ShiftOp> shifts() { return shifts; }
        Set<AluOp> operations() { return operations; }
        List<RegisterId> registers() { return registers; }
        List<RegisterId> moveRegisters() { return goal.kind() == MULTI_BYTE_ASSIGN ? ACC : registers; }
        boolean available(RegisterId reg) { return reg == A || goal.resources().contains(node(reg)); }
        boolean destination(RegisterId reg) { return !(goal.goalState().get(node(reg)) instanceof ValueSlot.Unknown); }
        boolean has(ProducerKind kind) { return terms.containsKey(kind); }

        /** Permit intermediate results only when the goal actually consumes them. */
        boolean wants(AluOp op, ValueSlot left, ValueSlot right) {
            if (left instanceof ValueSlot.Unknown || right instanceof ValueSlot.Unknown) return false;
            for (var r : results)
                if (r.op() == op && r.left().equals(left) && r.right().equals(right)) return true;
            return false;
        }

        /** A partial shift must still be a prefix of a requested shift on the same operand. */
        boolean wantsShift(ShiftOp op, ValueSlot current, int count) {
            if (current instanceof ValueSlot.Unknown) return false;
            if (current instanceof ValueSlot.Shifted sh && sh.op() == op) {
                current = sh.operand();
                count += sh.count();
            }
            for (var term : terms.get(SHIFTED)) {
                var wanted = (ValueSlot.Shifted) term;
                if (wanted.op() == op && count <= wanted.count() && wanted.operand().equals(current)) return true;
            }
            return false;
        }

        boolean alu() { return goal.kind() == BYTE_ALU || has(STORED_INDEXED); }

        boolean references(MemKey key, boolean writable) {
            if (!active.isEmpty() && !active.contains(key.slotName())) return false;
            return ValueProducerTable.references(key, writable, references);
        }

        void each(List<RegisterId> sources, BiConsumer<Context, RegisterId> action) {
            for (RegisterId src : sources) if (available(src)) action.accept(this, src);
        }

        <T extends ValueSlot> void eachTerm(ProducerKind kind, Class<T> type, BiConsumer<Context, T> action) {
            for (ValueSlot term : terms.getOrDefault(kind, List.of())) action.accept(this, type.cast(term));
        }

        void add(Predicate<MachineState> enabled, Function<MachineState, MachineState> transition, MicroOps ops) {
            out.add(new FragmentEdge(ruleName, enabled, transition, ops));
            if (demand.carry() == CarryState.UNKNOWN) return;
            // An earlier edge may already have established the required carry.
            // Only cross an unbranched prefix proven to preserve that bit.
            var list = ops.getOps();
            for (int i = 0; i + 1 < list.size(); i++) {
                MicroOp op = list.get(i);
                if (op instanceof MicroOp.Load || op instanceof MicroOp.LoadImm
                        || op instanceof MicroOp.Store || op instanceof MicroOp.Transfer
                        || op instanceof MicroOp.QOp q && q.instruction() == MicroOp.QInstruction.LDQ) continue;
                if (!(op instanceof MicroOp.Clc || op instanceof MicroOp.Sec)) return;
                MicroOp consumer = list.get(i + 1);
                if (!(consumer instanceof MicroOp.Adc || consumer instanceof MicroOp.Sbc
                        || consumer instanceof MicroOp.QOp q && (q.instruction() == MicroOp.QInstruction.ADCQ
                        || q.instruction() == MicroOp.QInstruction.SBCQ))) return;
                CarryState carry = op instanceof MicroOp.Sec ? CarryState.SET : CarryState.CLEAR;
                if (demand.carry() != carry) return;
                var shorter = new ArrayList<>(list);
                shorter.remove(i);
                var sequence = MicroOps.of(cpu(), shorter.toArray(MicroOp[]::new));
                out.add(new FragmentEdge(ruleName, s -> s.carry() == carry && enabled.test(s), transition, sequence));
                return;
            }
        }

        void add(Predicate<MachineState> enabled, Function<MachineState, MachineState> transition, MicroOp... ops) {
            MicroOps sequence = MicroOps.tryOf(cpu(), ops);
            if (sequence == null) return;
            add(enabled, transition != null ? transition : s -> FragmentTransitions.apply(s, sequence), sequence);
        }

        void replay(Predicate<MachineState> enabled, MicroOp... ops) {
            add(enabled, null, ops);
        }
    }

    /** Walk each immutable goal expression once. At expansion time test only its destination. */
    static final class Index {
        private record Constraint(Function<MachineState, ValueSlot> read, ValueSlot wanted,
                                  Set<ProducerRequest> requests) {}
        private final List<Constraint> constraints = new ArrayList<>();

        Index(MachineState target) {
            for (ResourceNode node : ResourceNode.values()) add(s -> s.get(node), target.get(node));
            for (MemKey key : target.memKeys()) add(s -> s.getMem(key), target.getMem(key));
        }

        private void add(Function<MachineState, ValueSlot> read, ValueSlot wanted) {
            if (!(wanted instanceof ValueSlot.Unknown))
                constraints.add(new Constraint(read, wanted, ValueProducerTable.requestsFor(wanted)));
        }

        Set<ProducerRequest> missing(MachineState state) {
            if (constraints.size() == 1) {
                Constraint c = constraints.get(0);
                return c.read().apply(state).matches(c.wanted()) ? Set.of() : c.requests();
            }
            Set<ProducerRequest> result = new LinkedHashSet<>();
            for (Constraint c : constraints) {
                if (!c.read().apply(state).matches(c.wanted())) result.addAll(c.requests());
            }
            return Collections.unmodifiableSet(result);
        }
    }
}
