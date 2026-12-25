package kickc.fragment.synthesis;

import kickc.fragment.AsmFragmentInstanceSpec;
import kickc.fragment.signature.AsmFragmentSignature;
import kickc.model.CompileError;
import kickc.model.ConstantNotLiteral;
import kickc.model.Program;
import kickc.model.Registers;
import kickc.model.Registers.RegisterZpMem;
import kickc.model.symbols.Procedure;
import kickc.model.symbols.ProgramScope;
import kickc.model.symbols.Variable;
import kickc.model.types.SymbolTypeStruct;
import kickc.model.values.ConstantEnumerable;
import kickc.model.values.ScopeRef;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** One allocation snapshot per ASM generation, including each trial allocation. */
public final class FragmentScratchAvailability {
    private static final int LIMIT = 0x100;
    private final Map<ScopeRef, List<Variable>> locals = new HashMap<>();
    private final Map<String, Set<String>> contexts = new HashMap<>();
    private final BitSet unused = new BitSet(LIMIT);
    private ProgramScope scope;

    /** Storage outside the linker's regular ZP bindings must stay occupied after relocation. */
    public static Set<Integer> reservations(Program program) {
        var scope = program.getScope();
        var mask = reservationMask(program, scope.getAllProcedures(true), scope.getAllVars(true));
        var addresses = new LinkedHashSet<Integer>();
        mask.stream().forEach(addresses::add);
        return addresses;
    }

    private static BitSet reservationMask(Program program, Collection<Procedure> procedures, Collection<Variable> vars) {
        var mask = new BitSet(LIMIT);
        for (int addr : program.getReservedZps()) mask.set(addr);
        for (var procedure : procedures)
            if (procedure.getReservedZps() != null)
                for (int addr : procedure.getReservedZps()) mask.set(addr);
        for (var v : vars) {
            if (v.getAllocation() instanceof RegisterZpMem) continue;
            if (v.getMemoryAddress() != null) markAbsolute(mask, v, program.getScope());
            if (v.getAllocation() instanceof Registers.RegisterMainMem mem) mark(mask, mem);
        }
        return mask;
    }

    /** Unallocated bytes for new scratch storage. The caller owns the returned set. */
    public BitSet unused(Program program) {
        initialize(program);
        return (BitSet) unused.clone();
    }

    /** A single scratch area can be shared within an entry point, but never across an interrupt. */
    public String context(Program program, String scopeLabel) {
        initialize(program);
        var roots = contexts.get(scopeLabel);
        if (roots == null) return "";
        if (roots.size() > 1)
            throw new CompileError("Cannot allocate zero-page scratch in " + scopeLabel
                    + " because it is reachable from multiple interrupt contexts "
                    + roots.stream().map(root -> root.isEmpty() ? "normal code" : root).toList());
        return roots.iterator().next();
    }

    private void indexContexts(Program program) {
        for (var entry : program.getEntryPointBlocks()) {
            if (entry == null) continue;
            var root = program.getProcedure(entry);
            if (root == null) continue;
            String context = root.getInterruptType() == null ? "" : root.getFullName();
            contexts.computeIfAbsent(root.getFullName(), k -> new LinkedHashSet<>()).add(context);
            for (var called : program.getCallGraph().getRecursiveCalls(root.getRef()))
                if (called != null)
                    contexts.computeIfAbsent(called.getFullName(), k -> new LinkedHashSet<>()).add(context);
        }
    }

    /** Dead local allocations in address order. Keep the symbol so the linker can relocate it. */
    public List<Variable> available(AsmFragmentInstanceSpec instance, Integer statementIndex) {
        if (instance == null || statementIndex == null || instance.getProgram() == null) return List.of();
        var program = instance.getProgram();
        if (!program.hasLiveRangeVariablesEffective()
                || instance.getTypedSignature() instanceof AsmFragmentSignature.Call
                || instance.getTypedSignature() instanceof AsmFragmentSignature.CallBanked) return List.of();
        var infos = program.getStatementInfos();
        var statement = infos.getStatement(statementIndex);
        if (statement == null) return List.of();
        var block = infos.getBlock(statement);
        // A call-edge phi can execute in the caller with the callee's statement index.
        if (block == null || !block.getScope().equals(instance.getCodeScope())) return List.of();
        initialize(program);
        var candidates = locals.get(block.getScope());
        if (candidates == null) return List.of();

        // Liveness is live-out. Protect last-use inputs and all definitions as well.
        // For a phi block this covers every pending copy and every result already written.
        var busy = new BitSet(LIMIT);
        for (var ref : program.getLiveRangeVariablesEffective().getAliveEffective(statement))
            mark(busy, scope.getVariable(ref).getAllocation());
        for (var ref : program.getVariableReferenceInfos().getReferencedVars(statement))
            mark(busy, scope.getVariable(ref).getAllocation());
        for (var binding : instance.getBindings().values())
            if (binding instanceof Variable v) mark(busy, v.getAllocation());

        var result = new ArrayList<Variable>();
        for (var candidate : candidates)
            if (!overlaps(busy, (RegisterZpMem) candidate.getAllocation())) result.add(candidate);
        return result;
    }

    private void initialize(Program program) {
        if (scope == program.getScope()) return;
        scope = program.getScope();
        locals.clear();
        contexts.clear();
        unused.set(0, LIMIT);
        var procedures = scope.getAllProcedures(true);
        var variables = scope.getAllVars(true);
        var excluded = reservationMask(program, procedures, variables);
        excluded.set(0, 2); // Pass4RegistersFinalize starts allocating at $02.
        if (procedures.stream().anyMatch(p -> p.getInterruptType() != null)) indexContexts(program);

        var occupied = new BitSet(LIMIT);
        var representatives = new Variable[LIMIT];
        for (var v : variables) {
            // Declarations use -1 for size until the allocator knows the variable type.
            if (v.getRegister() instanceof RegisterZpMem fixed)
                mark(excluded, new RegisterZpMem(fixed.getZp(), v.getType().getSizeBytes()));
            if (!(v.getAllocation() instanceof RegisterZpMem zp)) continue;
            int start = zp.getZp();
            if (start < 0 || start >= LIMIT) continue;
            if (!privateLocal(v) || zp.isAddressHardcoded() || start + zp.getBytes() > LIMIT) {
                mark(excluded, zp);
                continue;
            }
            // Same-scope SSA versions may share a slot. Pass 5 tracks writes by
            // operand text, so all aliases must also use the same assembler name.
            var previous = representatives[start];
            if (previous != null && previous.getScope() == v.getScope()
                    && previous.getAsmName().equals(v.getAsmName())
                    && previous.getAllocation().equals(zp)) continue;
            if (overlaps(occupied, zp)) mark(excluded, zp);
            else representatives[start] = v;
            mark(occupied, zp);
        }
        unused.andNot(excluded);
        unused.andNot(occupied);
        for (var local : representatives) {
            if (local == null || overlaps(excluded, (RegisterZpMem) local.getAllocation())) continue;
            var owner = local.getScope().getRef();
            var roots = contexts.get(owner.getFullName());
            if (roots == null || roots.size() == 1 && roots.contains(""))
                locals.computeIfAbsent(owner, k -> new ArrayList<>()).add(local);
        }
    }

    private static boolean privateLocal(Variable v) {
        return v.getScope() instanceof Procedure owner && !owner.isAsmLibraryProcedure()
                && (v.isKindIntermediate() || v.isKindPhiVersion())
                && !v.isVolatile() && !v.isPermanent() && !v.isExport() && !v.isAsmLibraryImport()
                && v.getRegister() == null && v.getMemoryAddress() == null;
    }

    private static void markAbsolute(BitSet excluded, Variable v, ProgramScope scope) {
        try {
            if (v.getMemoryAddress().calculateLiteral(scope) instanceof ConstantEnumerable<?> address
                    && address.getInteger() >= 0 && address.getInteger() < LIMIT) {
                int start = address.getInteger().intValue();
                int bytes = SymbolTypeStruct.getMemberSizeBytes(v.getType(), v.getArraySize(), scope);
                excluded.set(start, Math.min(LIMIT, start + bytes));
            }
        } catch (ConstantNotLiteral ignored) {
            // Relocatable data labels have no fixed zero-page address.
        }
    }

    private static void mark(BitSet set, Registers.Register register) {
        if (register instanceof RegisterZpMem zp && zp.getZp() >= 0 && zp.getZp() < LIMIT)
            set.set(zp.getZp(), Math.min(LIMIT, zp.getZp() + zp.getBytes()));
        else if (register instanceof Registers.RegisterMainMem mem && mem.getAddress() != null
                && mem.getAddress() >= 0 && mem.getAddress() < LIMIT) {
            int start = mem.getAddress().intValue();
            set.set(start, Math.min(LIMIT, start + mem.getBytes()));
        }
    }

    private static boolean overlaps(BitSet bytes, RegisterZpMem allocation) {
        int next = bytes.nextSetBit(allocation.getZp());
        return next >= 0 && next < allocation.getZp() + allocation.getBytes();
    }
}
