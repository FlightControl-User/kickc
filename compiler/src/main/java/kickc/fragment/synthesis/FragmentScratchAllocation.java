package kickc.fragment.synthesis;

import kickc.asm.AsmChunk;
import kickc.asm.AsmFormat;
import kickc.asm.AsmLabelDecl;
import kickc.fragment.AsmFragmentInstanceSpec;
import kickc.fragment.microop.ScratchLayout;
import kickc.fragment.microop.ScratchSlot;
import kickc.model.CompileError;
import kickc.model.Program;

import java.util.*;

/**
 * One allocation per assembly generation, including register allocation trials.
 * A slot is always contained in one relocatable object. Two adjacent byte
 * variables in the compiler need not remain adjacent after linking.
 */
public final class FragmentScratchAllocation {
    private final FragmentScratchAvailability availability = new FragmentScratchAvailability();
    private final Map<String, List<Region>> contexts = new LinkedHashMap<>();
    private final List<Region> regions = new ArrayList<>();
    private boolean scoring;

    /** Register trials compare bytes, cycles and clobbers. None depend on the ZP address. */
    public void scoreOnly() {
        scoring = true;
    }

    /** A compiler-owned allocation that participates in ordinary object relocation. */
    public record Region(String name, int size, int address) {}

    public List<Region> regions() {
        return Collections.unmodifiableList(regions);
    }

    private record Space(String name, int offset, int size) {}

    public Map<String, String> bind(AsmFragmentInstanceSpec spec, AsmChunk chunk, ScratchLayout layout) {
        Map<String, String> operands = new HashMap<>();
        if (scoring) {
            // Metadata parsing and register trials never emit executable code.
            for (int i = 1; i <= layout.slots().size(); i++) operands.put("s" + i, "s" + i);
            return operands;
        }
        Program program = Objects.requireNonNull(spec, "Scratch placement needs a fragment specification").getProgram();
        var spaces = new ArrayList<Space>();
        for (var variable : availability.available(spec, chunk.getStatementIdx())) {
            String name = AsmFormat.getAsmSymbolName(program, variable, spec.getCodeScope());
            spaces.add(new Space(name, 0, variable.getAllocation().getBytes()));
        }
        // Place wider objects first. A byte spill must never split the only pointer pair.
        List<ScratchSlot> slots = new ArrayList<>(layout.slots());
        slots.sort(Comparator.comparingInt(ScratchSlot::byteSize).reversed());
        int requested = 0;
        for (var slot : slots) {
            int width = slot.byteSize();
            Space best = null;
            for (var space : spaces) {
                if (space.size >= width && (best == null || space.size < best.size)) best = space;
            }
            if (best == null) {
                String context = availability.context(program, chunk.getScopeLabel());
                var pool = contexts.computeIfAbsent(context, ignored -> new ArrayList<>());
                // Fragments in one execution context have disjoint temporary lifetimes.
                // Only grow each position to the maximum width actually requested.
                if (requested == pool.size()) {
                    String name = "__kickc_scratch_" + regions.size();
                    while (nameTaken(program, name)) name += "_";
                    Region region = new Region(name, width, -1);
                    regions.add(region);
                    pool.add(region);
                }
                Region region = pool.get(requested);
                if (region.size < width) {
                    var grown = new Region(region.name, width, -1);
                    regions.set(regions.indexOf(region), grown);
                    pool.set(requested, grown);
                    region = grown;
                }
                requested++;
                best = new Space(region.name, 0, region.size);
            } else {
                spaces.remove(best);
            }
            String key = "s" + (layout.slots().indexOf(slot) + 1);
            operands.put(key, best.name + (best.offset == 0 ? "" : "+" + best.offset));
            if (best.size > width) spaces.add(new Space(best.name, best.offset + width, best.size - width));
        }
        return operands;
    }

    private static boolean nameTaken(Program program, String name) {
        if (program.getScope().getLocalSymbol(name) != null) return true;
        // A local assembler label could shadow the generated global in a later procedure.
        for (var scope : program.getScope().getAllScopes(true))
            if (scope.getLocalSymbol(name) != null) return true;
        return false;
    }

    /** Plan all regions before publishing any labels. Wider slots take the smallest fitting holes first. */
    private List<Region> place(BitSet free, boolean required) {
        var result = new ArrayList<Region>();
        for (var region : regions.stream().sorted(Comparator.comparingInt(Region::size).reversed()).toList()) {
            int base = -1;
            int smallest = Integer.MAX_VALUE;
            for (int start = free.nextSetBit(0); start >= 0; start = free.nextSetBit(free.nextClearBit(start))) {
                int length = free.nextClearBit(start) - start;
                if (length >= region.size && length < smallest) {
                    base = start;
                    smallest = length;
                    if (length == region.size) break;
                }
            }
            if (base < 0) {
                if (!required) return null;
                throw new CompileError("Insufficient free zero page for fragment scratch (" + region.size
                        + " consecutive bytes required for " + region.name + ")");
            }
            free.clear(base, base + region.size);
            result.add(new Region(region.name, region.size, base));
        }
        return result;
    }

    /** Only final code needs physical addresses. Trials may still exceed zero page. */
    public boolean tryResolve(Program program) {
        if (scoring) throw new IllegalStateException("Cannot emit an allocation trial");
        if (regions.isEmpty()) return true;
        var placed = place(availability.unused(program), false);
        if (placed == null) return false;
        regions.clear();
        regions.addAll(placed);
        AsmChunk globals = program.getAsm().getChunks().stream()
                .filter(c -> "variables-zero-page".equals(c.getSource())).findFirst().orElseThrow();
        for (var region : placed)
            globals.addLine(new AsmLabelDecl(region.name, AsmFormat.getAsmNumber(region.address)));
        return true;
    }

    /** Ask the variable allocator for room only when local reuse and unused bytes are insufficient. */
    public BitSet requiredSpace(BitSet allocatable) {
        var held = new BitSet();
        for (Region region : place(allocatable, true)) {
            held.set(region.address, region.address + region.size);
        }
        return held;
    }
}
