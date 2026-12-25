package kickc.fragment.synthesis;

import kickc.CompileLog;
import kickc.asm.AsmProgram;
import kickc.fragment.AsmFragmentInstanceSpec;
import kickc.fragment.AsmFragmentTemplateUsages;
import kickc.fragment.signature.AsmFragmentBindings;
import kickc.fragment.signature.AsmFragmentSignature;
import kickc.model.CompileError;
import kickc.model.Program;
import kickc.model.TargetCpu;
import kickc.model.TargetPlatform;
import kickc.model.values.ScopeRef;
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
    void printedFragmentIncludesTheWidthsNeededToReloadIt() throws IOException {
        String call = "call__deref_(qprm1_derefidx_vbuaa)";
        var selected = select("").getBestTemplates(call, null).iterator().next();
        var log = new CompileLog();
        AsmFragmentTemplateUsages.logTemplate(log, selected, "");
        String printed = log.toString().split("\n", 2)[1].stripTrailing();
        assertTrue(printed.startsWith("  // @scratch 2 1\n"), printed);
        var reloaded = FragmentAssembly.template(call, printed, TargetCpu.MOS6502);
        assertEquals(selected.getFragment().render(0x67), reloaded.render(0x67).stripIndent());
        assertEquals("txa", FragmentAssembly.source(select("").generateTemplate(NAME, null)));
    }

    @Test
    void declaredScratchIsPartOfTheSelectedTemplate() throws IOException {
        var file = Files.createDirectories(base.resolve("mos6502-common")).resolve(NAME + ".asm");
        Files.writeString(file, "// @scratch 2 1\r\nstx {s2}\r\nlda {s2}\r\nsta {s1}+1");
        var selected = select(ROW).generateTemplate(NAME, null);
        assertEquals("stx {s2}\nlda {s2}\nsta {s1}+1", selected.getBody());
        assertEquals("stx $52\nlda $52\nsta $51", selected.render(0x52));
    }

    @ParameterizedTest
    @ValueSource(strings = {"stx {s1}", "// @scratch 2\nstx {s2}", "// @scratch 1\nstx {s1}+1",
            "// @scratch 0\nstx {s1}", "// @scratch 257\nstx {s1}",
            "// @scratch 1\nlda ({s1}),y", "// @scratch 2 1\nstx {s1}"})
    void invalidScratchDeclarationsAreRejected(String body) throws IOException {
        var file = Files.createDirectories(base.resolve("mos6502-common")).resolve(NAME + ".asm");
        Files.writeString(file, body);
        assertThrows(CompileError.class, () -> select(ROW));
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
