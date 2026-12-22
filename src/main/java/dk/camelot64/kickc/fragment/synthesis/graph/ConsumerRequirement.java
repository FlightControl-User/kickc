package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.RegisterId;

import java.util.Objects;

/** The next statement is expected to load a byte of the result into a register.
 * Only the relative cost of that load affects this search. The consumer still
 * emits its own instructions and remains correct even if the prediction misses. */
public record ConsumerRequirement(int offset, RegisterId register) {
    public ConsumerRequirement {
        if (offset < 0) throw new IllegalArgumentException("Negative consumer offset");
        Objects.requireNonNull(register);
    }

    /** Reuse the registry's native addressing preferences. An indirect byte
     * fetch ultimately uses A, even when a transfer follows the load. */
    public static ConsumerRequirement index(boolean absolute, RegisterId target) {
        var base = absolute ? IndexedAddressRules.Base.ABSOLUTE : IndexedAddressRules.Base.ZP_POINTER;
        for (var form : ProducerRegistry.ADDRESSES)
            if (form.base() == base && form.preparation() == IndexedAddressRules.Preparation.NONE
                    && form.index() != null && form.destinations().contains(absolute ? target : RegisterId.A))
                return new ConsumerRequirement(0, form.index());
        return null;
    }

    /** Bind only a unique direct output. An indirect store has no reusable named slot. */
    Use bind(FragmentGoal goal) {
        String output = null;
        MicroOp.Load load = null;
        for (var key : goal.goalState().memKeys()) {
            // Empty machine states also contain unconstrained scratch slots.
            if (goal.goalState().getMem(key) instanceof ValueSlot.Unknown) continue;
            String name;
            int lane;
            if (key instanceof MemKey.Binding value) {
                name = value.name();
                lane = 0;
            } else if (key instanceof MemKey.BindingOff value) {
                name = value.name();
                lane = value.offset();
            } else return null;
            if (output != null && !output.equals(name)) return null;
            output = name;
            if (lane == offset) {
                Boolean zp = goal.bindings().get(key);
                if (zp == null) return null;
                load = new MicroOp.Load(register, BindingRules.address(name, zp, lane));
            }
        }
        return load == null || load.info(goal.cpu()) == null ? null : new Use(offset, load);
    }

    record Use(int offset, MicroOp.Load reload) {
        /** Price only the rewrites available to Pass5UnnecesaryLoadElimination.
         * Looking at the final store avoids guessing across flag or register clobbers. */
        MicroOp.OpcodeInfo cost(FragmentEdge edge, Cpu65xx cpu) {
            var ops = edge.ops();
            if (!ops.isEmpty() && ops.get(ops.size() - 1) instanceof MicroOp.Store store
                    && reload.addr().equals(store.addr())) {
                if (store.reg() == reload.reg()) return null;
                var transfer = new MicroOp.Transfer(store.reg(), reload.reg()).info(cpu);
                if (transfer != null) return transfer;
            }
            return reload.info(cpu);
        }
    }
}
