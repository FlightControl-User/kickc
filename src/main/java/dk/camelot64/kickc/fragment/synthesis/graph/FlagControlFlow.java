package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.MicroOp;

import java.util.ArrayDeque;
import java.util.List;
import java.util.function.BiFunction;

import static dk.camelot64.kickc.fragment.synthesis.graph.FlagState.Bit.*;

/** Propagate facts through a fragment, retaining only those shared by every reachable exit. */
final class FlagControlFlow {
    private final MachineState[] incoming;
    private final boolean[] queued;
    private final ArrayDeque<Integer> pending = new ArrayDeque<>();

    private FlagControlFlow(int size) {
        incoming = new MachineState[size + 1]; // All exits share the final slot.
        queued = new boolean[size];
    }

    static MachineState run(MachineState start, List<MicroOp> ops,
                            BiFunction<MachineState, MicroOp, MachineState> step) {
        int exit = ops.size();
        FlagControlFlow flow = new FlagControlFlow(exit);
        flow.merge(0, start);
        while (!flow.pending.isEmpty()) {
            int pc = flow.pending.removeFirst();
            flow.queued[pc] = false;
            MachineState before = flow.incoming[pc];
            MicroOp op = inFlow(ops.get(pc));
            if (op == null || op instanceof MicroOp.Label) {
                flow.merge(pc + 1, before);
            } else if (op instanceof MicroOp.Branch branch) {
                BranchCond condition = branch.cond();
                FlagState.Bit taken = before.flags().taken(condition);
                if (taken != CLEAR)
                    flow.merge(target(ops, pc, branch.label()), assume(before, condition, true));
                if (taken != SET)
                    flow.merge(pc + 1, assume(before, condition, false));
            } else if (op instanceof MicroOp.Jump jump) {
                int next = !jump.indirect() && jump.target() instanceof Addr.Symbol symbol
                        ? target(ops, pc, symbol.name()) : exit;
                flow.merge(next, before);
            } else {
                MachineState after = step.apply(before, ops.get(pc));
                // A call can leave the fragment or return with the effects modeled by step.
                if (op instanceof MicroOp.Jsr || op instanceof MicroOp.Rti) flow.merge(exit, after);
                if (!(op instanceof MicroOp.Rti)) flow.merge(pc + 1, after);
            }
        }
        return flow.incoming[exit] == null ? MachineState.empty() : flow.incoming[exit];
    }

    /** After first discovery each iteration can only forget facts, including at a loop header. */
    private void merge(int pc, MachineState state) {
        MachineState previous = incoming[pc];
        if (previous != null) {
            state = previous.join(state);
            if (previous.equals(state)) return;
        }
        incoming[pc] = state;
        if (pc < queued.length && !queued[pc]) {
            pending.addLast(pc);
            queued[pc] = true;
        }
    }

    private static MicroOp inFlow(MicroOp op) {
        while (op instanceof MicroOp.Tagged tagged) {
            if (tagged.tag() == MicroOp.Tag.OUTSIDE_FLOW) return null;
            op = tagged.op();
        }
        return op;
    }

    /** KickAssembler counts matching local labels in the direction of the trailing signs. */
    private static int target(List<MicroOp> ops, int pc, String reference) {
        int end = reference.length();
        boolean local = reference.startsWith("!");
        char sign = reference.endsWith("-") ? '-' : '+';
        while (local && end > 0 && reference.charAt(end - 1) == sign) end--;
        int count = reference.length() - end;
        String label = reference.substring(0, end) + ":";
        int delta = sign == '-' ? -1 : 1;
        int start = count == 0 ? 0 : pc + delta;
        for (int i = start; i >= 0 && i < ops.size(); i += delta) {
            if (inFlow(ops.get(i)) instanceof MicroOp.Label candidate &&
                    candidate.name().equals(label) && --count <= 0) return i;
        }
        return ops.size();
    }

    /** Refine a previously unknown bit without discarding a symbolic predicate shared by both arms. */
    private static MachineState assume(MachineState state, BranchCond condition, boolean taken) {
        FlagState f = state.flags();
        FlagState.Bit bit = switch (condition) {
            case NEQ, LT_U, GE_S, PLUS, V_CLR -> FlagState.bit(!taken);
            default -> FlagState.bit(taken);
        };
        return state.withFlags(switch (condition) {
            case LT_U, GE_U -> f.c() == UNKNOWN ? f.withCarry(bit) : f;
            case EQ, NEQ -> f.z() == UNKNOWN ? new FlagState(f.c(), bit, f.n(), f.v(), f.d(), f.i(), f.e()) : f;
            case LT_S, GE_S, MINUS, PLUS -> f.n() == UNKNOWN ? new FlagState(f.c(), f.z(), bit, f.v(), f.d(), f.i(), f.e()) : f;
            case V_SET, V_CLR -> f.v() == UNKNOWN ? new FlagState(f.c(), f.z(), f.n(), bit, f.d(), f.i(), f.e()) : f;
            case JUMP -> f;
        });
    }
}
