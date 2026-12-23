package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.RegisterId;

import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Maps typed goal expressions to their independent producer inputs. */
public final class ValueProducerTable {

    public enum ProducerKind {
        BINDING(ValueSlot.Binding.class),
        CONST(ValueSlot.Const.class),
        RESULT(ValueSlot.Result.class),
        SHIFTED(ValueSlot.Shifted.class),
        SHIFTED_BY(ValueSlot.ShiftedBy.class),
        SIGN_EXTEND(ValueSlot.SignExtend.class),
        COMPARE(ValueSlot.CompareResult.class),
        INDEXED_LOAD(ValueSlot.IndexedLoad.class),
        COMPUTED_INDEX(null),
        WORD_VALUE(ValueSlot.WordValue.class),
        BYTE_OF(ValueSlot.ByteOf.class),
        STORED_INDEXED(ValueSlot.StoredIndexed.class),
        COPIED_MEMORY(ValueSlot.CopiedMemory.class),
        STACK_TRANSFER(ValueSlot.StackTransfer.class),
        FILLED_MEMORY(ValueSlot.FilledMemory.class);

        private final Class<? extends ValueSlot> type;
        private static final Map<Class<? extends ValueSlot>, ProducerKind> BY_TYPE =
                Arrays.stream(values()).filter(k -> k.type != null)
                        .collect(Collectors.toUnmodifiableMap(k -> k.type, k -> k));

        ProducerKind(Class<? extends ValueSlot> type) {
            this.type = type;
        }

        /** Direct request for the value type, or null when it has no direct mapping. */
        static ProducerKind forType(Class<?> type) {
            return BY_TYPE.get(type);
        }
    }

    /** One producer request derived from an unsatisfied sub-term. */
    public record ProducerRequest(ProducerKind kind, ValueSlot term) {
    }

    private ValueProducerTable() {
    }

    /**
     * Collect producer requests derived from unsatisfied goal sub-terms.
     */
    public static Set<ProducerRequest> collectRequests(MachineState state, FragmentGoal goal) {
        return goal.producerIndex().missing(state);
    }

    static Set<ProducerRequest> requestsFor(ValueSlot wanted) {
        Set<ProducerRequest> out = new LinkedHashSet<>();
        INPUTS.walk(wanted, out);
        return Collections.unmodifiableSet(out);
    }

    private static final ValueSlot.Visitor<Set<ProducerRequest>> INPUTS = new ValueSlot.Visitor<>() {
        @Override public boolean inputsFirst() { return true; }

        @Override public Step enter(ValueSlot term, Set<ProducerRequest> out) {
            ProducerKind kind = ProducerKind.forType(term.getClass());
            if (kind != null && !out.add(new ProducerRequest(kind, term))) return Step.SKIP;
            if (term instanceof ValueSlot.IndexedLoad load && needsIndexTransfer(load.ptr(), load.idx())
                    || term instanceof ValueSlot.StoredIndexed store && needsIndexTransfer(store.ptr(), store.idx())) {
                out.add(new ProducerRequest(ProducerKind.COMPUTED_INDEX, term));
            }
            // The addressing rule consumes a base directly. Only the index needs an
            // independent producer. A separate scalar use still visits the binding.
            if (term instanceof ValueSlot.IndexedLoad load && load.ptr() instanceof ValueSlot.Binding) {
                walk(load.idx(), out);
                return Step.SKIP;
            }
            if (term instanceof ValueSlot.WordValue word) {
                if (PointerRules.pointerBinding(word) != null) return Step.SKIP;
                // Fetch the pair as a unit. Its index can be produced independently even
                // when the pointer itself is a simple zero-page or absolute binding.
                ValueSlot.IndexedLoad lo = IndexedAddressRules.wordRead(word);
                if (lo != null) {
                    if (lo.ptr() instanceof ValueSlot.WordValue) walk(lo.ptr(), out);
                    if (lo.ptr() instanceof ValueSlot.WordValue || lo.idx() instanceof ValueSlot.Binding
                            && WideAccess.reg(lo.idx()) == null) walk(lo.idx(), out);
                    return Step.SKIP;
                }
            }
            return Step.DESCEND;
        }
    };

    private static boolean needsIndexTransfer(ValueSlot pointer, ValueSlot index) {
        if (index instanceof ValueSlot.Binding) {
            // Only Y can address every pointer class. Z can index (zp),Z but
            // still needs a transfer to X or Y for an absolute table.
            var reg = WideAccess.reg(index);
            return reg != null && reg != RegisterId.Y && (reg != RegisterId.X
                    || !(pointer instanceof ValueSlot.Binding base && base.name().startsWith("c")));
        }
        return true;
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
            String base = PointerRules.pointerBinding(req.term());
            if (base != null) out.add(base);
        }
        return Collections.unmodifiableSet(out);
    }

    /** Writable destinations may be needed even when no source reads that binding. */
    public static boolean shouldEmitBindingProducer(MemKey memKey, boolean writable, Set<ProducerRequest> requests) {
        return references(memKey, writable, referencedBindings(requests));
    }

    static boolean references(MemKey memKey, boolean writable, Set<String> refs) {
        if (writable) return true;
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
}
