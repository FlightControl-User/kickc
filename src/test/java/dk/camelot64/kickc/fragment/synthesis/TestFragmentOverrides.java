package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.asm.AsmProgram;
import dk.camelot64.kickc.fragment.AsmFragmentInstanceSpec;
import dk.camelot64.kickc.fragment.signature.AsmFragmentBindings;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.CompileError;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.TargetPlatform;
import dk.camelot64.kickc.model.values.ScopeRef;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TestFragmentOverrides {
    private static final String NAME = "vbuaa=vbuxx";
    private static final String ROW = "c64 mos6502 mos6502-common/" + NAME + ".asm";
    @TempDir Path base;

    private AsmFragmentTemplateSynthesizer select(String manifest) throws IOException {
        Files.writeString(base.resolve("overrides.txt"), manifest);
        return new AsmFragmentTemplateMasterSynthesizer(base, () -> "c64")
                .getSynthesizer(TargetCpu.MOS6502);
    }

    @Test
    void exactOptInIsSharedByTypedLookupAndDiagnostics() throws IOException {
        var file = Files.createDirectories(base.resolve("mos6502-common")).resolve(NAME + ".asm");
        Files.writeString(file, "txa\r\nnop\r\n");
        var program = new Program();
        program.setAsmFragmentBaseFolder(base);
        program.initAsmFragmentMasterSynthesizer();
        var master = program.getAsmFragmentMasterSynthesizer();
        assertFalse(master.getSynthesizer(TargetCpu.MOS6502).getBestTemplates(NAME, null).iterator().next().isFile());
        Files.writeString(base.resolve("overrides.txt"), "# Only this CPU and machine\n" + ROW);
        program.setTargetPlatform(new TargetPlatform("c64"));
        var selected = master.getSynthesizer(TargetCpu.MOS6502);
        var result = selected.getBestTemplates(NAME, null).iterator().next();
        assertTrue(result.isFile());
        assertEquals("txa\nnop", result.getFragment().getBody());
        var signature = AsmFragmentSignature.parse(NAME);
        assertSame(result.getFragment(), selected.generateTemplate(NAME, signature));
        var request = new AsmFragmentInstanceSpec(program, signature, new AsmFragmentBindings(program), ScopeRef.ROOT);
        var asm = new AsmProgram(TargetCpu.MOS6502);
        asm.startChunk(ScopeRef.ROOT, null, NAME);
        selected.getFragmentInstance(request, null).generate(asm);
        assertEquals(2, asm.getCurrentChunk().getLines().size());
        assertTrue(asm.toString().contains("nop"));
        var repeated = selected.getBestTemplates(NAME, null);
        assertEquals(1, repeated.size());
        assertSame(result.getFragment(), repeated.iterator().next().getFragment());
        assertEquals(file.toRealPath(), selected.allFragmentFiles()[0].toPath());
        assertFalse(selected.getBestTemplates("vbuaa=vbuyy", null).iterator().next().isFile());
        assertFalse(master.getSynthesizer(TargetCpu.MOS6502X).getBestTemplates(NAME, null).iterator().next().isFile());
        program.setTargetPlatform(new TargetPlatform("vic20"));
        assertFalse(master.getSynthesizer(TargetCpu.MOS6502).getBestTemplates(NAME, null).iterator().next().isFile());
    }

    @Test
    void twoMachinesOnTheSameCpuCanSupplyDifferentFrames() throws IOException {
        String call = "call_phi_near";
        String entry = "isr_rom_min_c64_entry";
        for (String machine : java.util.List.of("c64", "vic20")) {
            var dir = Files.createDirectories(base.resolve(machine).resolve("mos6502-common"));
            Files.writeString(dir.resolve(call + ".asm"), machine.equals("c64") ? "pha\njsr {la1}\npla" : "jsr {la1}");
        }
        Files.writeString(base.resolve("c64/mos6502-common/" + entry + ".asm"), "");
        var c64 = select("c64 mos6502 c64/mos6502-common/" + call + ".asm\n"
                + "vic20 mos6502 vic20/mos6502-common/" + call + ".asm\n"
                + "c64 mos6502 c64/mos6502-common/" + entry + ".asm");
        var vic = new AsmFragmentTemplateSynthesizer(TargetCpu.MOS6502, base, "vic20");
        assertEquals("pha\njsr {la1}\npla", c64.generateTemplate(call, null).getBody());
        assertEquals("jsr {la1}", vic.generateTemplate(call, null).getBody());
        assertEquals("", c64.generateTemplate(entry, null).getBody());
        assertThrows(CompileError.class, () -> select("c64 mos6502 vic20/mos6502-common/" + call + ".asm"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"mos6502-common/vbuaa=vbuxx_temp.asm", "../vbuaa=vbuxx.asm",
            "mos6502-undoc/vbuaa=vbuxx.asm", "mos6502-common/vbuaa=vbuxx.asm", "bad row"})
    void invalidSelectedFilesAreCompileErrors(String path) throws IOException {
        // These files really exist. A missing file error must not mask a selection error.
        Files.writeString(Files.createDirectories(base.resolve("mos6502-common")).resolve(NAME + "_temp.asm"), "txa");
        Files.writeString(Files.createDirectories(base.resolve("mos6502-undoc")).resolve(NAME + ".asm"), "txa");
        assertThrows(CompileError.class, () -> select("c64 mos6502 " + path));
    }

    @Test
    void ambiguousOrEmptyOverridesNeverSilentlyFallBack() throws IOException {
        var file = Files.createDirectories(base.resolve("mos6502-common")).resolve(NAME + ".asm");
        Files.writeString(file, "txa");
        assertThrows(CompileError.class, () -> select(ROW + "\n" + ROW));
        Files.writeString(file, "  ");
        assertThrows(CompileError.class, () -> select(ROW));
    }
}
