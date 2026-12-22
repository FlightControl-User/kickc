package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentInstanceSpec;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAddresses;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAddresses.IndexRange;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAddresses.Symbolic;
import dk.camelot64.kickc.model.ConstantNotLiteral;
import dk.camelot64.kickc.model.Registers;
import dk.camelot64.kickc.model.operators.Operators;
import dk.camelot64.kickc.model.symbols.ProgramScope;
import dk.camelot64.kickc.model.symbols.Scope;
import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.types.SymbolTypePointer;
import dk.camelot64.kickc.model.values.*;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;

import static dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr.unwrapPar;

/** Collect only locations the compiler already knows, before template lookup. */
final class FragmentBindingAddresses {
    private final ProgramScope scope;
    private final Set<String> resolving = new HashSet<>();

    private FragmentBindingAddresses(ProgramScope scope) {
        this.scope = scope;
    }

    static FragmentAddresses resolve(AsmFragmentInstanceSpec instance) {
        var bindings = instance.getBindings();
        if (bindings == null || bindings.isEmpty() || instance.getProgram() == null) return FragmentAddresses.UNKNOWN;
        boolean rightShift = instance.getTypedSignature() instanceof AsmFragmentSignature.Assignment assignment
                && unwrapPar(assignment.getRValue()) instanceof AsmFragmentSignatureExpr.Binary binary
                && binary.getOperator() == Operators.SHIFT_RIGHT;
        // Explicit placements can overlap even when there is no pointer constant.
        // A right shift may also reorder reads inside one ordinary allocation.
        if (!rightShift && (bindings.size() < 2
                || bindings.keySet().stream().noneMatch(FragmentBindingAddresses::pointerBinding)
                && bindings.values().stream().noneMatch(FragmentBindingAddresses::fixedStorage)))
            return FragmentAddresses.UNKNOWN;
        var resolver = new FragmentBindingAddresses(instance.getProgram().getScope());
        var seen = new HashSet<String>();
        var bases = new HashMap<String, Integer>();
        var symbols = new HashMap<String, Symbolic>();
        var ranges = new HashMap<String, IndexRange>();
        for (var entry : bindings.entrySet()) {
            String name = entry.getKey();
            if (name.length() < 2) continue;
            // Match AsmFragmentInstance.getBoundValue's first binding for each short name.
            String key = name.substring(name.length() - 2);
            Value value = entry.getValue();
            if (!seen.add(key)) {
                // Coalescing can give a pointer and its destination the same
                // short slot. Retain the first address, but never let a later
                // volatile or explicitly placed input inherit ordinary storage.
                if ((key.startsWith("z") || key.startsWith("m"))
                        && (!(value instanceof Variable alias) || fixedStorage(alias)
                            || alias.getMemoryAddress() != null || !compilerOwned(alias)))
                    symbols.remove(key);
                continue;
            }
            Address address = null;
            if (pointerConstant(name) && value instanceof ConstantValue constant) {
                address = resolver.constant(constant);
            } else if ((key.startsWith("m") || key.startsWith("z")) && value instanceof Variable variable) {
                address = resolver.storage(variable);
                // Keep the numeric address for aliases, including coalesced slots.
                // A live allocator-owned zero-page slot is also independent of
                // separately emitted data, provided both accesses stay in bounds.
                if (address != null && variable.getAllocation() instanceof Registers.RegisterZpMem zp
                        && !zp.isAddressHardcoded() && variable.getMemoryAddress() == null && compilerOwned(variable)
                        && zp.getBytes() == variable.getType().getSizeBytes() && zp.getZp() >= 0
                        && zp.getZp() + zp.getBytes() <= 256)
                    symbols.put(key, new Symbolic(variable.getFullName(), 0, zp.getBytes(), true));
            }
            if (name.startsWith("vb") && instance.getTypedSignature() instanceof AsmFragmentSignature.Assignment a
                    && (indexes(a.getLValue(), name) || indexes(a.getRValue(), name))) {
                IndexRange range = null;
                if (value instanceof ConstantValue constant) {
                    Long index = resolver.integer(constant);
                    if (index != null && index >= -128 && index <= 255) {
                        int unsigned = index.intValue() & 255;
                        range = new IndexRange(unsigned, unsigned);
                    }
                } else if (value instanceof Variable index) {
                    range = FragmentIndexRanges.infer(instance.getProgram(), index);
                }
                if (range != null) {
                    var location = AsmFragmentGeneratorLocation.fromSignatureVar(name);
                    String slot = location != null && location.isRegister() ? location.destination().inputBinding() : key;
                    ranges.put(slot, range);
                }
            }
            if (address == null) continue;
            if (address.object == null) {
                if (address.offset >= 0 && address.offset <= 0xffff) bases.put(key, (int) address.offset);
            } else if (address.offset >= Integer.MIN_VALUE && address.offset <= Integer.MAX_VALUE) {
                symbols.put(key, new Symbolic(address.object, (int) address.offset, address.extent, address.separate));
            }
        }
        // A single compiler-owned table can establish ordinary memory even when
        // the byte index is unrestricted and there is no second known address.
        if (bases.size() < 2 && symbols.size() < 2 && ranges.isEmpty() && !(rightShift && !symbols.isEmpty())
                && symbols.entrySet().stream().noneMatch(entry -> entry.getKey().startsWith("c")
                        && entry.getValue().separate())) return FragmentAddresses.UNKNOWN;
        return new FragmentAddresses(bases, symbols, ranges);
    }

    private static boolean indexes(AsmFragmentSignatureExpr expr, String name) {
        expr = unwrapPar(expr);
        if (expr instanceof AsmFragmentSignatureExpr.DerefIdx i)
            return unwrapPar(i.getIndex()) instanceof AsmFragmentSignatureExpr.Variable v && name.equals(v.getName())
                    || indexes(i.getPointer(), name);
        if (expr instanceof AsmFragmentSignatureExpr.DerefSimple d) return indexes(d.getPointer(), name);
        if (expr instanceof AsmFragmentSignatureExpr.Unary u) return indexes(u.getOperand(), name);
        if (expr instanceof AsmFragmentSignatureExpr.Binary b) return indexes(b.getLeft(), name) || indexes(b.getRight(), name);
        return false;
    }

    private static boolean pointerBinding(String name) {
        return name.length() == 5 && (name.startsWith("p") || name.startsWith("q"))
                && (name.charAt(3) == 'c' || name.charAt(3) == 'z' || name.charAt(3) == 'm');
    }

    private static boolean pointerConstant(String name) {
        return pointerBinding(name) && name.charAt(3) == 'c';
    }

    private static boolean fixedStorage(Value value) {
        return value instanceof Variable variable && variable.isVariable()
                && variable.getAllocation() != null && variable.getAllocation().isAddressHardcoded();
    }

    /** The offset is absolute for a number and relative to the allocation for a symbol. */
    private record Address(String object, long offset, int extent, boolean separate) {
        static Address absolute(long address) {
            return new Address(null, address, 0, false);
        }

        Address shifted(long bytes) {
            return new Address(object, offset + bytes, extent, separate);
        }
    }

    private Address storage(Variable variable) {
        if (!variable.isVariable() || variable.isKindPhiMaster()) return null;
        var allocation = variable.getAllocation();
        if (allocation instanceof Registers.RegisterZpMem zp) return Address.absolute(zp.getZp());
        if (!(allocation instanceof Registers.RegisterMainMem mem)) return null;
        if (mem.getAddress() != null) return mem.isAddressHardcoded() ? Address.absolute(mem.getAddress()) : null;
        if (mem.isAddressHardcoded() || mem.getVariableRef() == null || !compilerOwned(variable)) return null;
        // Pass4CodeGeneration.addData emits a label alias for coalesced variables.
        Variable owner = scope.getVariable(mem.getVariableRef());
        if (owner == null || !compilerOwned(owner) || !mem.equals(owner.getAllocation()) || owner.isKindPhiMaster()
                || owner.getType().getSizeBytes() != mem.getBytes()
                || owner.getMemoryAddress() != null || owner.isArray()) return null;
        return allocation(owner, mem.getBytes());
    }

    private static boolean compilerOwned(Variable variable) {
        return !variable.isDeclarationOnly() && !variable.isAsmLibraryImport() && !variable.isAsmLibraryExport()
                && variable.getType() != null && !variable.isVolatile()
                && (!(variable.getType() instanceof SymbolTypePointer p) || ordinaryPointer(p));
    }

    private static boolean ordinaryPointer(SymbolTypePointer type) {
        return !type.isVolatile() && type.getElementType() != null && !type.getElementType().isVolatile();
    }

    private static Address allocation(Variable owner, int bytes) {
        if (bytes <= 0 || bytes > 0x10000) return null;
        // Only ordinary data emitted into the same segment is known to be laid out
        // sequentially. Custom linker segments may overlay one another.
        return new Address(owner.getFullName(), 0, bytes, Scope.SEGMENT_DATA_DEFAULT.equals(owner.getDataSegment()));
    }

    /** Reuse the emitted array extent when validating an indirect store origin. */
    static boolean contains(ProgramScope scope, Variable variable, ConstantArray data, long offset) {
        Address object = new FragmentBindingAddresses(scope).array(variable, data);
        return object != null && object.separate && offset >= 0 && offset < object.extent;
    }

    private Address array(Variable variable, ConstantArray data) {
        if (variable.getMemoryAddress() != null) {
            // Pass4CodeGeneration may insert alignment after setting the program counter.
            Address fixed = variable.getMemoryAlignment() == null ? constant(variable.getMemoryAddress()) : null;
            return fixed != null && fixed.object == null ? fixed : null;
        }
        if (!compilerOwned(variable) || !(variable.getType() instanceof SymbolTypePointer type)
                || !variable.isArray() || !type.getElementType().equals(data.getElementType())) return null;
        int width = type.getElementType().getSizeBytes();
        // addChunkData emits the initializer, then pads to the declared element count.
        Long count;
        if (data instanceof ConstantArrayFilled filled) count = integer(filled.getSize());
        else if (data instanceof ConstantArrayList list) count = (long) list.getElements().size();
        else return null; // Opaque KickAsm data has no guaranteed length.
        if (count == null || count < 0 || width <= 0) return null;
        Long declared = integer(variable.getArraySize());
        if (declared != null) count = Math.max(count, declared);
        return count > 0x10000 / width ? null : allocation(variable, count.intValue() * width);
    }

    private Long integer(ConstantValue value) {
        Address address = constant(value);
        return address != null && address.object == null ? address.offset : null;
    }

    private Address constant(ConstantValue value) {
        if (value == null) return null;
        if (value instanceof ConstantSymbolPointer || value instanceof ConstantRef) {
            SymbolRef ref = value instanceof ConstantSymbolPointer pointer ? pointer.getToSymbol() : (ConstantRef) value;
            if (ref == null || !(scope.getSymbol(ref) instanceof Variable variable) || variable.isDeclarationOnly()
                    || variable.isAsmLibraryImport() || !resolving.add(variable.getFullName())) return null;
            try {
                if (variable.isVariable()) return value instanceof ConstantSymbolPointer ? storage(variable) : null;
                if (variable.getInitValue() instanceof ConstantArray data) return array(variable, data);
                if (value instanceof ConstantSymbolPointer || !compilerOwned(variable)) return null;
                return constant(variable.getInitValue());
            } finally {
                resolving.remove(variable.getFullName());
            }
        }
        if (value instanceof ConstantCastValue cast && cast.getToType() instanceof SymbolTypePointer type)
            return ordinaryPointer(type) ? constant(cast.getValue()) : null;
        if (value instanceof ConstantBinary binary) {
            Address left = constant(binary.getLeft());
            Address right = constant(binary.getRight());
            if (left == null || right == null) return null;
            if (left.object == null && right.object == null) {
                Address number = literal(binary);
                if (number != null) return number;
                // The model cannot fold a fixed main-memory symbol to a literal.
            }
            // Pass1PointerSizeofFix already scaled offsets into bytes.
            if (binary.getOperator() == Operators.PLUS) {
                if (right.object == null) return left.shifted(right.offset);
                if (left.object == null) return right.shifted(left.offset);
            }
            if (binary.getOperator() == Operators.MINUS && right.object == null) return left.shifted(-right.offset);
            return null;
        }
        if (value instanceof ConstantCastValue cast && integer(cast.getValue()) == null) return null;
        if (value instanceof ConstantUnary unary && integer(unary.getOperand()) == null) return null;
        return literal(value);
    }

    private Address literal(ConstantValue value) {
        try {
            if (value.calculateLiteral(scope) instanceof ConstantEnumerable<?> number)
                return Address.absolute(number.getInteger());
        } catch (ConstantNotLiteral unresolved) {
            // No numeric address until assembly.
        }
        return null;
    }
}
