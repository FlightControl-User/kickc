package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentInstanceSpec;
import dk.camelot64.kickc.fragment.AsmFragmentInstanceSpecBuilder;
import dk.camelot64.kickc.fragment.signature.AsmFragmentBindings;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAddresses;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAddresses.IndexRange;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAddresses.Symbolic;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.Registers;
import dk.camelot64.kickc.model.operators.Operators;
import dk.camelot64.kickc.model.statements.StatementAssignment;
import dk.camelot64.kickc.model.symbols.ArraySpec;
import dk.camelot64.kickc.model.symbols.Scope;
import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.types.SymbolType;
import dk.camelot64.kickc.model.types.SymbolTypePointer;
import dk.camelot64.kickc.model.values.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TestSymbolicBindings {
    private final Program program = new Program();
    private final AsmFragmentBindings bindings = new AsmFragmentBindings(program);

    private FragmentAddresses resolve(String signature) {
        return FragmentBindingAddresses.resolve(new AsmFragmentInstanceSpec(program,
                AsmFragmentSignature.parse(signature), bindings, ScopeRef.ROOT));
    }

    private Variable word(String name) {
        var variable = new Variable(name, Variable.Kind.LOAD_STORE, SymbolType.WORD, program.getScope(),
                Variable.MemoryArea.MAIN_MEMORY, Scope.SEGMENT_DATA_DEFAULT, null);
        program.getScope().add(variable);
        variable.setAllocation(new Registers.RegisterMainMem(variable.getVariableRef(), 2, null, false));
        return variable;
    }

    private Variable array(String name, long count) {
        var size = new ConstantInteger(count);
        var type = new SymbolTypePointer(SymbolType.WORD, new ArraySpec(size), false, true);
        var variable = Variable.createConstant(name, type, program.getScope(),
                new ConstantArrayFilled(SymbolType.WORD, size), Scope.SEGMENT_DATA_DEFAULT);
        program.getScope().add(variable);
        return variable;
    }

    private static final String INDEXED = "vwum1=vwum1_plus_pwuc1_derefidx_vbuxx";
    private static final String COPY = "pwuc1_derefidx_vbuxx=pwuc2_derefidx_vbuxx";

    @Test
    void coalescedAliasesUseTheAllocationOwnerForBothDirectAndPointerBindings() {
        var owner = word("owner");
        var alias = word("alias");
        alias.setAllocation(owner.getAllocation());
        bindings.variables.put("vwum1", owner);
        bindings.variables.put("pwuc1", new ConstantSymbolPointer(alias.getRef()));
        var facts = resolve(INDEXED);
        assertEquals(new Symbolic("owner", 0, 2, true), facts.symbols().get("m1"));
        assertEquals(facts.symbols().get("m1"), facts.symbols().get("c1"));
    }

    @Test
    void ambiguousOrVolatileAliasesCannotSeparateAnIndexedRead() {
        var owner = word("owner");
        var alias = word("alias");
        bindings.variables.put("vwum1", owner);
        bindings.variables.put("pwuc1", new ConstantSymbolPointer(alias.getRef()));
        alias.setAllocation(new Registers.RegisterMainMem(null, 2, null, false));
        assertEquals(FragmentAddresses.UNKNOWN, resolve(INDEXED));
        alias.setAllocation(owner.getAllocation());
        alias.setType(SymbolType.WORD.getQualified(true, false));
        assertEquals(FragmentAddresses.UNKNOWN, resolve(INDEXED));
    }

    @Test
    void ordinaryArraySurvivesAsASingleBindingButNotThroughVolatileViews() {
        var data = array("data", 200);
        var signature = "pwuc1_derefidx_vbuxx=pwuc1_derefidx_vbuxx_minus_vbuaa";
        bindings.variables.put("pwuc1", data.getConstantRef());
        bindings.variables.put("vbuxx", new Variable("idx", Variable.Kind.LOAD_STORE, SymbolType.BYTE,
                program.getScope(), Variable.MemoryArea.MAIN_MEMORY, Scope.SEGMENT_DATA_DEFAULT, null));
        assertEquals(new Symbolic("data", 0, 400, true), resolve(signature).symbols().get("c1"));
        var type = new SymbolTypePointer(SymbolType.WORD.getQualified(true, false));
        bindings.variables.put("pwuc1", new ConstantCastValue(type, data.getConstantRef()));
        assertFalse(resolve(signature).symbols().containsKey("c1"));
        var alias = array("view", 200);
        alias.setMemoryAddress(data.getConstantRef());
        bindings.variables.put("pwuc1", alias.getConstantRef());
        assertFalse(resolve(signature).symbols().containsKey("c1"));
    }

    @Test
    void pointerAliasesUseByteOffsetsIncludingCastsAndSubtraction() {
        var data = array("data", 200);
        var offset = new ConstantBinary(new ConstantInteger(3L), Operators.MULTIPLY, new ConstantInteger(2L));
        var start = new ConstantBinary(data.getConstantRef(), Operators.PLUS, offset);
        var alias = Variable.createConstant("alias", new SymbolTypePointer(SymbolType.WORD), program.getScope(),
                new ConstantCastValue(new SymbolTypePointer(SymbolType.WORD), start), Scope.SEGMENT_DATA_DEFAULT);
        program.getScope().add(alias);
        bindings.variables.put("pwuc1", new ConstantBinary(alias.getConstantRef(), Operators.MINUS, new ConstantInteger(7L)));
        bindings.variables.put("pwuc2", new ConstantSymbolPointer(data.getRef()));
        var facts = resolve(COPY);
        assertEquals(new Symbolic("data", -1, 400, true), facts.symbols().get("c1"));
        assertEquals(new Symbolic("data", 0, 400, true), facts.symbols().get("c2"));
    }

    @Test
    void allocatedZeroPageRetainsNumericAliasesAndAnObjectBound() {
        var cell = word("cell");
        cell.setAllocation(new Registers.RegisterZpMem(3, 2));
        var data = array("data", 4);
        bindings.variables.put("vwuz1", cell);
        bindings.variables.put("pwuc1", data.getConstantRef());
        String signature = "vwuz1=pwuc1_derefidx_vbuxx";
        var facts = resolve(signature);
        assertEquals(3, facts.bases().get("z1"));
        assertEquals(new Symbolic("cell", 0, 2, true), facts.symbols().get("z1"));
        assertEquals(new Symbolic("data", 0, 8, true), facts.symbols().get("c1"));
        cell.setAllocation(new Registers.RegisterZpMem(3, 2, true));
        facts = resolve(signature);
        assertEquals(3, facts.bases().get("z1"));
        assertFalse(facts.symbols().containsKey("z1"));
    }

    @Test
    void concreteAddressesComeFromAllocatedStorageOrUnalignedPlacements() {
        var cell = word("cell");
        cell.setAllocation(new Registers.RegisterMainMem(cell.getVariableRef(), 2, 0x3001L, true));
        var data = array("data", 4);
        data.setMemoryAddress(new ConstantInteger(0x3000L));
        bindings.variables.put("pwuc1", new ConstantSymbolPointer(cell.getRef()));
        bindings.variables.put("pwuc2", data.getConstantRef());
        assertEquals(Map.of("c1", 0x3001, "c2", 0x3000), resolve(COPY).bases());
        cell.setAllocation(new Registers.RegisterZpMem(0x42, 2));
        assertEquals(0x42, resolve(COPY).bases().get("c1"));
        data.setMemoryAlignment(256);
        assertFalse(resolve(COPY).bases().containsKey("c2"));
    }

    @Test
    void onlyAnActualConstantByteIndexGetsAnUnsignedRange() {
        bindings.variables.put("vwum1", word("sum"));
        bindings.variables.put("pwuc1", array("data", 128).getConstantRef());
        bindings.variables.put("vbsc2", new ConstantInteger(-1L, SymbolType.SBYTE));
        bindings.variables.put("vbuc3", new ConstantCastValue(SymbolType.BYTE, new ConstantInteger(258L)));
        var facts = resolve("vwum1=pwuc1_derefidx_vbsc2_plus_vbuc3");
        assertEquals(Map.of("c2", new IndexRange(255, 255)), facts.ranges());
        assertEquals(Map.of("c3", new IndexRange(2, 2)),
                resolve("vwum1=pwuc1_derefidx_vbuc3_plus_vbsc2").ranges());
    }

    @Test
    void unsupportedOrExternallyPlacedObjectsDoNotClaimIndependence() {
        var other = array("other", 256);
        var data = array("data", 256);
        bindings.variables.put("pwuc1", data.getConstantRef());
        bindings.variables.put("pwuc2", other.getConstantRef());
        data.setDataSegment("Overlay");
        assertFalse(resolve(COPY).symbols().get("c1").separate());
        data.setDeclarationOnly(true);
        assertFalse(resolve(COPY).symbols().containsKey("c1"));
        data.setDeclarationOnly(false);
        data.setType(new SymbolTypePointer(SymbolType.NUMBER, new ArraySpec(), false, true));
        data.setInitValue(new ConstantArrayList(List.of(new ConstantInteger(1L)), SymbolType.NUMBER, null));
        assertFalse(resolve(COPY).symbols().containsKey("c1"));
    }

    @Test
    void scalarAddressesAndRecursiveDefinitionsAreNotLiteralPointerInitializers() {
        var variable = Variable.createConstant("n", SymbolType.WORD, program.getScope(),
                new ConstantInteger(0x4000L), Scope.SEGMENT_DATA_DEFAULT);
        program.getScope().add(variable);
        bindings.variables.put("pwuc1", new ConstantSymbolPointer(variable.getRef()));
        bindings.variables.put("pwuc2", new ConstantPointer(0x4100L, SymbolType.WORD));
        assertEquals(FragmentAddresses.UNKNOWN, resolve(COPY));
        bindings.variables.put("pwuc1", variable.getConstantRef());
        assertEquals(0x4000, resolve(COPY).bases().get("c1"));
        variable.setInitValue(new ConstantBinary(variable.getConstantRef(), Operators.PLUS, new ConstantInteger(1L)));
        assertEquals(FragmentAddresses.UNKNOWN, resolve(COPY));
    }

    @Test
    void aMaskedWordIndexFitsAnArraySmallerThanOnePage(@TempDir Path temp) throws IOException {
        Program compiled = FragmentCompilation.compile(temp, """
                volatile unsigned int __address(0xd010) input;
                volatile unsigned char __address(0xd012) idx;
                unsigned int table[16] = { 1, 2, 3 };
                void main() {
                    __ma __mem unsigned int sum = input;
                    sum += table[idx & 15];
                    *(unsigned int*)0x400 = sum;
                }
                """);
        for (var statement : compiled.getGraph().getAllStatements()) {
            if (!(statement instanceof StatementAssignment assignment)) continue;
            var spec = AsmFragmentInstanceSpecBuilder.assignment(assignment, compiled);
            if (!spec.getSignature().startsWith("vwum1=vwum1_plus_pwuc1_derefidx_")) continue;
            var facts = FragmentBindingAddresses.resolve(spec);
            assertEquals(32, facts.symbols().get("c1").extent());
            assertEquals(List.of(new IndexRange(0, 30)), List.copyOf(facts.ranges().values()), () ->
                    spec.getSignature() + " " + compiled.getGraph().getAllStatements());
            var cpu = dk.camelot64.kickc.model.TargetCpu.MOS6502;
            var bounded = AsmFragmentTableGenerator.generate(spec.getTypedSignature(), cpu, facts);
            var unbounded = AsmFragmentTableGenerator.generate(spec.getTypedSignature(), cpu,
                    new FragmentAddresses(facts.bases(), facts.symbols(), Map.of()));
            // Both are whole-word additions. Streaming needs no proof of separate objects.
            assertEquals(bounded.getBody(), unbounded.getBody());
            return;
        }
        fail("No masked word index in the compiled program");
    }

    @Test
    void compiledAssignmentRetainsTheAllocationAndArrayExtent(@TempDir Path temp) throws IOException {
        Program compiled = FragmentCompilation.compile(temp, """
                volatile unsigned int __address(0xd010) input;
                unsigned int table[256] = { 1, 2, 3 };
                void main() {
                    __ma __mem unsigned int sum = input;
                    sum += table[(unsigned char)input];
                    *(unsigned int*)0x400 = sum;
                }
                """);
        for (var statement : compiled.getGraph().getAllStatements()) {
            if (!(statement instanceof StatementAssignment assignment)) continue;
            var spec = AsmFragmentInstanceSpecBuilder.assignment(assignment, compiled);
            if (!spec.getSignature().startsWith("vwum1=vwum1_plus_pwuc1_derefidx_")) continue;
            var facts = FragmentBindingAddresses.resolve(spec);
            assertEquals(new Symbolic("main::sum", 0, 2, true), facts.symbols().get("m1"));
            assertEquals(new Symbolic("table", 0, 512, true), facts.symbols().get("c1"));
            return;
        }
        fail("No direct word addition with an indexed array operand");
    }
}
