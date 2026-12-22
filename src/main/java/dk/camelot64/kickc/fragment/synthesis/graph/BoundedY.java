package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static dk.camelot64.kickc.fragment.microop.RegisterId.*;

/** Replace full address addition by walking Y over a live or private pointer.
 * Preserve the schedule's byte order and deferred stores. */
record BoundedY(int first, int end, Addr staged, Addr base, int extent, List<MicroOp> setup) {
    private static final Map<Class<? extends MicroOp>, AluOp> ALU = Arrays.stream(AluOp.values())
            .collect(Collectors.toUnmodifiableMap(op -> op.toMicroOp(Addr.imm(0)).getClass(), Function.identity()));

    List<MicroOp> apply(List<MicroOp> ops, FragmentAddresses addresses) {
        int last = ops.size() - 1;
        while (last >= end && !staged.equals(ops.get(last).addr())) last--;
        if (last < end) return null;

        var result = new ArrayList<>(ops.subList(0, first));
        // indexToA supplied the unsigned input for the staged addition.
        MicroOp index = ops.get(first);
        if (index instanceof MicroOp.Load load) result.add(new MicroOp.Load(Y, load.addr()));
        else if (index instanceof MicroOp.Transfer transfer) {
            if (transfer.src() != Y) {
                result.add(transfer);
                result.add(new MicroOp.Transfer(A, Y));
            }
        } else return null;
        result.addAll(setup);

        int offset = 0;
        for (int i = end; i <= last; i++) {
            MicroOp op = ops.get(i);
            if (op instanceof MicroOp.Load load && load.reg() == Y) {
                if (!(load.addr() instanceof Addr.ImmInt next) || next.value() < 0 || next.value() >= extent)
                    return null;
                while (offset != next.value()) {
                    boolean up = offset < next.value();
                    result.add(up ? new MicroOp.IncReg(Y) : new MicroOp.DecReg(Y));
                    offset += up ? 1 : -1;
                }
                continue;
            }
            if (staged.equals(op.addr())) {
                // A private pointer cannot be invalidated by a store through it.
                if (!staged.equals(base)) op = read(op);
                if (op == null) return null;
            } else if (!preservesTraversal(op, addresses)) return null;
            result.add(op);
        }
        result.addAll(ops.subList(last + 1, ops.size()));
        return result;
    }

    /** A store between reads must leave the pointer intact. */
    private boolean preservesTraversal(MicroOp op, FragmentAddresses addresses) {
        if (op instanceof MicroOp.Store store) {
            if (staged.equals(base) || store.addr() instanceof Addr.ZpScratch) return true;
            String pointer = ((Addr.ZpIndY) base).binding();
            if (store.addr() instanceof Addr.Zp a) return !addresses.overwritesPointer(a.binding(), 0, pointer);
            if (store.addr() instanceof Addr.Abs a) return !addresses.overwritesPointer(a.binding(), 0, pointer);
            if (store.addr() instanceof Addr.ZpOff a) return !addresses.overwritesPointer(a.binding(), a.offset(), pointer);
            if (store.addr() instanceof Addr.AbsOff a) return !addresses.overwritesPointer(a.binding(), a.offset(), pointer);
            return false;
        }
        return op instanceof MicroOp.Load load && load.reg() != Y
                || op instanceof MicroOp.LoadImm imm && imm.reg() != Y
                || op instanceof MicroOp.Push push && push.reg() == A
                || op instanceof MicroOp.Pull pull && pull.reg() == A
                || op instanceof MicroOp.Transfer t && t.src() == A && t.dst() == X
                || op instanceof MicroOp.Transfer t && t.src() == X && t.dst() == A
                || op instanceof MicroOp.Clc || op instanceof MicroOp.Sec
                || op instanceof MicroOp.Cmp cmp && cmp.reg() == A
                || op.addr() instanceof Addr.Acc || ALU.containsKey(op.getClass());
    }

    private MicroOp read(MicroOp op) {
        if (op instanceof MicroOp.Load load && load.reg() == A) return new MicroOp.Load(A, base);
        if (op instanceof MicroOp.Cmp cmp && cmp.reg() == A) return new MicroOp.Cmp(A, base);
        AluOp alu = ALU.get(op.getClass());
        return alu == null ? null : alu.toMicroOp(base);
    }
}
