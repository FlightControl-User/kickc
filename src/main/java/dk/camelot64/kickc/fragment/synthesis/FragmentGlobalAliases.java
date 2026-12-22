package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.Registers;
import dk.camelot64.kickc.model.symbols.ProgramScope;
import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.values.VariableRef;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

/** Per-program proof for stores through ordinary zero-page pointer slots.
 * Allocation describes the slot only. The address reached through it needs
 * a separate proof for every reachable value of the pointer and index. */
public final class FragmentGlobalAliases implements Predicate<VariableRef> {
    private final Program program;
    private final Map<VariableRef, Boolean> pointers = new HashMap<>();
    private Boolean closed;

    public FragmentGlobalAliases(Program program) {
        this.program = program;
    }

    public static boolean ordinary(Variable variable) {
        return variable != null && variable.getScope() instanceof ProgramScope && variable.isKindLoadStore()
                && variable.getAllocation() instanceof Registers.RegisterZpMem zp && !zp.isAddressHardcoded()
                && variable.getRegister() == null && variable.getMemoryAddress() == null
                && !variable.isVolatile() && !variable.isNoModify() && !variable.isExport()
                && !variable.isDeclarationOnly() && !variable.isAsmLibraryExport() && !variable.isAsmLibraryImport();
    }

    @Override
    public boolean test(VariableRef pointer) {
        if (closed == null) {
            var bounds = new FragmentPointerBounds(program);
            closed = FragmentStorageOrigins.closed(program, root -> pointers.computeIfAbsent(root, bounds::bounded));
        }
        return closed && Boolean.TRUE.equals(pointers.get(pointer));
    }
}
