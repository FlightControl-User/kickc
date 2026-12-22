package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentInstanceSpecBuilder;
import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.Registers;
import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.types.SymbolType;
import dk.camelot64.kickc.model.values.ConstantInteger;
import dk.camelot64.kickc.model.values.ScopeRef;
import dk.camelot64.kickc.runtime.InProcess6502Runtime;
import dk.camelot64.kickc.runtime.PrgLoader;
import kickass.KickAssembler65CE02;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Collectors;

import static dk.camelot64.kickc.model.TargetCpu.MOS6502;
import static org.junit.jupiter.api.Assertions.*;

/** Exercise the initial zero-page allocations even when register optimization removes them. */
class TestRuntimeProgramFragments {

    @Test
    void distinguishNegativeLiteralFromUnsignedByteWithSameLowBits() {
        var program = new Program();
        var scope = program.getScope();
        var word = scope.add(AsmFragmentTemplate.createLoadStore("word", SymbolType.WORD, scope,
                Variable.MemoryArea.ZEROPAGE_MEMORY, null));
        word.setAllocation(new Registers.RegisterZpMem(0x20, 2));
        var negative = AsmFragmentInstanceSpecBuilder.assignment(word.getVariableRef(),
                new ConstantInteger(-1L, SymbolType.BYTE), program, ScopeRef.ROOT);
        var positive = AsmFragmentInstanceSpecBuilder.assignment(word.getVariableRef(),
                new ConstantInteger(255L, SymbolType.BYTE), program, ScopeRef.ROOT);
        assertEquals("vwuz1=vwuc1", negative.getSignature());
        assertEquals("vwuz1=vbuc1", positive.getSignature());
    }

    @Test
    void constantShiftLeavesZeroPageCountIntact() throws IOException {
        String body = generate("vbuz1=vbuc1_rol_vbuz2").replace("{c1}", "$55")
                .replace("{z1}", "$20").replace("{z2}", "$21");
        byte[] binary = assemble("shift", body + "\nbrk");
        for (int count : new int[]{0, 1, 7, 8, 255}) {
            var cpu = load(binary);
            cpu.getMemory()[0x20] = (byte) 0xa5;
            cpu.getMemory()[0x21] = (byte) count;
            assertEquals(InProcess6502Runtime.StopReason.BRK, cpu.runUntilStop(1024).stopReason());
            assertEquals(count < 8 ? (0x55 << count) & 0xff : 0, cpu.getMemory()[0x20] & 0xff);
            assertEquals(count, cpu.getMemory()[0x21] & 0xff);
        }
    }

    @Test
    void callThroughTableWithZeroPageOffsetPreservesRegisters() throws IOException {
        String body = generate("call__deref_(qprc1_derefidx_vbuz1)").replace("{c1}", "$34f0")
                .replace("{z1}", "$20").replace("{la1}", "indirect");
        String caller = body.lines().filter(line -> !line.contains("@outside_flow")).collect(Collectors.joining("\n"));
        String trampoline = body.lines().filter(line -> line.contains("@outside_flow"))
                .map(line -> line.replace("@outside_flow", "")).collect(Collectors.joining("\n"));
        byte[] binary = assemble("call", caller + "\nbrk\n" + trampoline + "\n*=$2000\ninc $40\nrts");
        for (int index : new int[]{0, 15, 255}) {
            var cpu = load(binary);
            cpu.setAccumulator(0xa6);
            cpu.setY(0x67);
            cpu.getMemory()[0x20] = (byte) index;
            cpu.getMemory()[0x34f0 + index] = 0;
            cpu.getMemory()[0x34f1 + index] = 0x20;
            assertEquals(InProcess6502Runtime.StopReason.BRK, cpu.runUntilStop(64).stopReason());
            assertEquals(1, cpu.getMemory()[0x40]);
            assertEquals(0xff, cpu.getStackPointer());
            assertEquals(0xa6, cpu.getAccumulator());
            assertEquals(0x67, cpu.getY());
            assertEquals(index, cpu.getMemory()[0x20] & 0xff);
        }
    }

    private static String generate(String signature) {
        var template = AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(signature), MOS6502);
        assertNotNull(template, signature);
        return template.getBody();
    }

    private static byte[] assemble(String name, String body) throws IOException {
        Path dir = Files.createDirectories(Path.of("target/runtime-program-fragments")).toAbsolutePath();
        Path asm = Files.writeString(dir.resolve(name + ".asm"), "*=$1000\n" + body + "\n");
        Path prg = dir.resolve(name + ".prg");
        assertEquals(0, KickAssembler65CE02.main2(new String[]{asm.toString(), "-o", prg.toString()}), body);
        return Files.readAllBytes(prg);
    }

    private static InProcess6502Runtime load(byte[] binary) {
        var cpu = new InProcess6502Runtime();
        cpu.resetTo(PrgLoader.loadToMemory(binary, cpu.getMemory()).startAddress());
        return cpu;
    }
}
