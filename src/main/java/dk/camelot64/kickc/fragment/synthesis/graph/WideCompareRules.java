package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.synthesis.graph.ProducerRegistry.Context;

import java.util.List;

import static dk.camelot64.kickc.fragment.microop.RegisterId.A;
import static dk.camelot64.kickc.fragment.synthesis.graph.WideRules.terminal;

/** Alternative schedules for comparisons with promotion or a chain of borrow flags. */
final class WideCompareRules {
    private WideCompareRules() {}

    /** Compare a byte to a direct word. CMP/CPX/CPY supplies the low comparison.
     * Loading the high byte preserves carry and distinguishes zero, positive and negative. */
    static void promoted(Context ctx) {
        if (!(ctx.goal().goalSpec() instanceof FragmentGoal.MultiByteCompareBranchSpec spec)) return;
        var test = ProducerRegistry.COMPARISONS.get(spec.compareOp());
        boolean byteFirst = spec.left().width() == 1;
        WideOperand narrow = byteFirst ? spec.left() : spec.right();
        WideOperand wide = byteFirst ? spec.right() : spec.left();
        if (test == null || narrow.width() != 1 || wide.width() != 2 || wide.indexed() || narrow.indexed()
                || narrow.signed() && (wide.signed() || !test.ordering() || !byteFirst)) return;
        var reg = narrow.register();
        if (reg != null && (!ctx.available(reg) || !byteFirst && test.ordering() || narrow.signed())) return;
        WideAccess plan = new WideAccess(ctx);
        var word = plan.bytes(wide, 2);
        var operand = reg == null ? plan.bytes(narrow, 1) : null;
        if (word == null || reg == null && operand == null) return;
        boolean less = test.unsignedBranch() == BranchCond.LT_U;
        boolean takeHigh = less == byteFirst;
        // Settle signed words from their high byte first when doing so keeps the low input live.
        boolean highFirst = test.ordering() && wide.signed() && reg != A;
        if (highFirst) testHigh(plan, word.get(1), true, takeHigh);
        if (reg != null) {
            plan.ops.add(new MicroOp.Cmp(reg, word.get(0).address()));
        } else if (byteFirst) {
            plan.load(operand.get(0));
            if (narrow.signed()) plan.ops.add(new MicroOp.Branch(BranchCond.MINUS, less ? "{la1}" : "!e+"));
            plan.ops.add(new MicroOp.Cmp(A, word.get(0).address()));
        } else {
            plan.load(word.get(0));
            plan.ops.add(new MicroOp.Cmp(A, operand.get(0).address()));
        }
        if (!test.ordering()) {
            plan.ops.add(new MicroOp.Branch(BranchCond.NEQ, test.mismatchTarget()));
            plan.load(word.get(1));
        } else if (!highFirst) testHigh(plan, word.get(1), wide.signed(), takeHigh);
        plan.ops.add(new MicroOp.Branch(test.unsignedBranch(), "{la1}"));
        if (test.ordering() ? !takeHigh || wide.signed() : test.unsignedBranch() == BranchCond.EQ)
            plan.ops.add(new MicroOp.Label("!e:"));
        terminal(ctx, plan);
    }

    private static void testHigh(WideAccess plan, WideAccess.Read high, boolean signed, boolean takeHigh) {
        plan.load(high);
        if (signed) plan.ops.add(new MicroOp.Branch(BranchCond.MINUS, takeHigh ? "!e+" : "{la1}"));
        plan.ops.add(new MicroOp.Branch(BranchCond.NEQ, takeHigh ? "{la1}" : "!e+"));
    }

    private static boolean literalZero(WideOperand operand) {
        return operand.storage() == WideOperand.Storage.IMMEDIATE && "0".equals(operand.binding());
    }

    /** A zero test uses the value's own width even when the comparison promotes it.
     * Retain the original reads and short circuits for potentially observable indexed inputs. */
    static void compareZero(Context ctx) {
        if (!(ctx.goal().goalSpec() instanceof FragmentGoal.MultiByteCompareBranchSpec spec)) return;
        var test = ProducerRegistry.COMPARISONS.get(spec.compareOp());
        if (test == null) return;
        boolean signFirst = false;
        WideOperand value;
        if (literalZero(spec.right())) {
            value = spec.left();
            if (test.ordering() && !value.signed()) return;
        } else if (literalZero(spec.left())) {
            value = spec.right();
            // For an unsigned value, 0 < x means x != 0 and 0 >= x means x == 0.
            if (test.ordering()) {
                signFirst = value.signed();
                test = ProducerRegistry.COMPARE_FROM_ZERO.get(spec.compareOp());
            }
        } else return;
        if (value.indexed() && !test.ordering()) return;
        WideAccess plan = new WideAccess(ctx, value);
        var bytes = plan.bytes(value, value.width());
        if (bytes == null) return;
        if (test.ordering()) {
            int high = bytes.size() - 1;
            if (value.indexed()) for (int i = 0; i < high; i++) plan.load(bytes.get(i));
            plan.load(bytes.get(high));
        } else {
            // For 0 < x or 0 >= x, first handle the sign. Then test the whole value for zero.
            int first = signFirst ? bytes.size() - 1 : 0;
            plan.load(bytes.get(first));
            if (signFirst) plan.ops.add(new MicroOp.Branch(BranchCond.MINUS,
                    test.unsignedBranch() == BranchCond.EQ ? "{la1}" : "!e+"));
            for (int i = 0; i < bytes.size(); i++)
                if (i != first) plan.ops.add(new MicroOp.Ora(plan.address(bytes.get(i))));
        }
        plan.ops.add(new MicroOp.Branch(test.branch(value.signed()), "{la1}"));
        if (signFirst && test.unsignedBranch() == BranchCond.NEQ) plan.ops.add(new MicroOp.Label("!e:"));
        terminal(ctx, plan);
    }

    static void compare(Context ctx) {
        if (!(ctx.goal().goalSpec() instanceof FragmentGoal.MultiByteCompareBranchSpec spec)) return;
        CompareRules.Condition test = ProducerRegistry.COMPARISONS.get(spec.compareOp());
        if (test == null) return;
        WideAccess plan = new WideAccess(ctx, spec.left(), spec.right());
        List<MicroOp> ops = plan.ops;
        var pair = plan.pair(spec.left(), spec.right(), spec.width());
        if (pair == null) return;
        boolean ordering = test.ordering();
        boolean needsEnd = test.unsignedBranch() == BranchCond.EQ;
        if (ordering && spec.left().signed() != spec.right().signed()) {
            // A negative signed operand is always smaller than the unsigned operand.
            // Otherwise their unsigned order is the mathematical order.
            plan.load(pair.signByte(spec.left().signed()));
            boolean taken = spec.left().signed() ? test.unsignedBranch() == BranchCond.LT_U
                    : test.unsignedBranch() == BranchCond.GE_U;
            ops.add(new MicroOp.Branch(BranchCond.MINUS, taken ? "{la1}" : "!e+"));
            needsEnd = !taken;
        }
        compareBytes(spec, test, plan, pair, test.mismatchTarget());
        ops.add(new MicroOp.Branch(test.branch(spec.signed()), "{la1}"));
        if (needsEnd) ops.add(new MicroOp.Label("!e:"));
        terminal(ctx, plan);
    }

    /** The borrow chain and short-circuit paths must agree on one flag at the join.
     * Only then can the ordinary byte Boolean rules turn that flag into zero or one. */
    static CompareRules.Plan booleanFlags(Context ctx, FragmentGoal.MultiByteCompareBranchSpec spec) {
        var test = ProducerRegistry.COMPARISONS.get(spec.compareOp());
        if (test == null) return null;
        var plan = new WideAccess(ctx, spec.left(), spec.right());
        var pair = plan.pair(spec.left(), spec.right(), spec.width());
        if (pair == null) return null;
        boolean mixed = test.ordering() && spec.left().signed() != spec.right().signed();
        if (mixed) {
            // A negative signed value is below every unsigned value. Set C to the
            // corresponding unsigned comparison result and skip the subtraction.
            boolean signedLeft = spec.left().signed();
            plan.load(pair.signByte(signedLeft));
            plan.ops.add(new MicroOp.Branch(BranchCond.PLUS, "!+"));
            plan.ops.add(signedLeft ? new MicroOp.Clc() : new MicroOp.Sec());
            plan.ops.add(new MicroOp.Branch(signedLeft ? BranchCond.LT_U : BranchCond.GE_U, "!cmp+"));
            plan.ops.add(new MicroOp.Label("!:"));
        }
        compareBytes(spec, test, plan, pair, "!cmp+");
        // Earlier mismatches arrive here with Z clear. Keep the join explicit
        // so single-CMP optimizations cannot replace the final comparison.
        if (mixed || !test.ordering()) plan.ops.add(new MicroOp.Label("!cmp:"));
        if (!plan.legal()) return null;
        return new CompareRules.Plan(test, plan.ops, s -> s.satisfies(ctx.goal().startState()),
                java.util.function.UnaryOperator.identity());
    }

    private static void compareBytes(FragmentGoal.MultiByteCompareBranchSpec spec, CompareRules.Condition test,
                                     WideAccess plan, WideAccess.Pair pair, String mismatchTarget) {
        var left = pair.left();
        var right = pair.right();
        var ops = plan.ops;
        boolean ordering = test.ordering();
        for (int i = 0; i < spec.width(); i++) {
            pair.extend(plan, i);
            // LDA supplies Z for a zero lane, including the high bytes of a promoted byte.
            // CMP is still required on the first lane of a borrow chain.
            if (!ordering && Addr.imm("#0").equals(left.get(i).address())) plan.load(right.get(i));
            else {
                plan.load(left.get(i));
                Addr rhs = plan.address(right.get(i));
                if (ordering && i > 0) ops.add(new MicroOp.Sbc(rhs));
                else if (ordering || !Addr.imm("#0").equals(rhs)) ops.add(new MicroOp.Cmp(A, rhs));
            }
            if (!ordering && i + 1 < spec.width())
                ops.add(new MicroOp.Branch(BranchCond.NEQ, mismatchTarget));
        }
        if (ordering && spec.signed()) ops.addAll(CompareRules.SIGN_CORRECTION);
    }
}
