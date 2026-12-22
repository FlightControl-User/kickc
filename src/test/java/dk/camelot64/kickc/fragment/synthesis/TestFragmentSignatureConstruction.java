package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentInstanceSpecBuilder;
import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.Registers;
import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.types.SymbolType;
import dk.camelot64.kickc.model.types.SymbolTypePointer;
import dk.camelot64.kickc.model.values.ConstantInteger;
import dk.camelot64.kickc.model.values.ConstantPointer;
import dk.camelot64.kickc.model.values.MemcpyValue;
import dk.camelot64.kickc.model.values.PointerDereferenceIndexed;
import dk.camelot64.kickc.model.values.PointerDereferenceSimple;
import dk.camelot64.kickc.model.values.ScopeRef;
import dk.camelot64.kickc.model.values.VariableRef;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class TestFragmentSignatureConstruction {
    @Test
    void indexedCopyNumbersConstantsIndependentlyOfPointerStorage() {
        Program program = new Program();
        var pointer = new SymbolTypePointer(SymbolType.VOID);
        var dst = variable(program, "dst", pointer, new Registers.RegisterZpMem(0x20, 2));
        var src = variable(program, "src", pointer, new Registers.RegisterZpMem(0x22, 2));
        var y = variable(program, "idx", SymbolType.BYTE, Registers.getRegisterY());
        var target = new PointerDereferenceIndexed(dst, y);
        var length = new ConstantInteger(3L, SymbolType.BYTE);
        var address = new ConstantPointer(0x400L, SymbolType.VOID);

        var indirect = AsmFragmentInstanceSpecBuilder.assignment(target,
                new MemcpyValue(new PointerDereferenceSimple(src), length, SymbolType.VOID), program, ScopeRef.ROOT);
        assertEquals("pvoz1_derefidx_vbuyy=_deref_pvoz2_memcpy_vbuc1", indirect.getSignature());
        assertEquals(program.getSymbolInfos().getVariable(src), indirect.getBindings().get("pvoz2"));
        assertEquals(length, indirect.getBindings().get("vbuc1"));

        var direct = AsmFragmentInstanceSpecBuilder.assignment(target,
                new MemcpyValue(new PointerDereferenceSimple(address), length, SymbolType.VOID), program, ScopeRef.ROOT);
        assertEquals("pvoz1_derefidx_vbuyy=_deref_pvoc1_memcpy_vbuc2", direct.getSignature());
        assertEquals(address, direct.getBindings().get("pvoc1"));
        assertEquals(length, direct.getBindings().get("vbuc2"));
    }

    private static VariableRef variable(Program program, String name, SymbolType type, Registers.Register register) {
        var scope = program.getScope();
        var variable = scope.add(AsmFragmentTemplate.createLoadStore(name, type, scope,
                Variable.MemoryArea.ZEROPAGE_MEMORY, null));
        variable.setAllocation(register);
        return variable.getVariableRef();
    }

    @Test
    void retiredNamesStayOutOfTheProductionLibrary() throws IOException {
        var library = Path.of("src/main/fragment/mos6502-common");
        var retired = Path.of("src/test/resources/fragment/retired");
        try (var files = Files.list(library)) {
            for (var file : files.filter(p -> p.toString().endsWith(".asm")).toList()) {
                var name = file.getFileName();
                assertFalse(name.toString().chars().anyMatch(Character::isWhitespace), name.toString());
            }
        }
        try (var files = Files.list(retired)) {
            for (var file : files.toList())
                assertFalse(Files.exists(library.resolve(file.getFileName())), file.toString());
        }
    }
}
