package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.CompileLog;
import dk.camelot64.kickc.Compiler;
import dk.camelot64.kickc.asm.AsmProgram;
import dk.camelot64.kickc.linker.AbiRegistry;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.TargetPlatform;
import dk.camelot64.kickc.parser.CParser;
import dk.camelot64.kickc.runtime.InProcess6502Runtime;
import dk.camelot64.kickc.runtime.PrgLoader;
import kickass.KickAssembler65CE02;
import kickass.nonasm.c64.CharToPetsciiConverter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Exercise the real C frontend, allocation, signature binding and fragment selection. */
public final class FragmentCompilation {
    private FragmentCompilation() {}

    public static Program compile(Path dir, String source) throws IOException {
        Files.createDirectories(dir);
        Path file = Files.writeString(Files.createTempFile(dir, "fragment-", ".c"), source);
        return compile(dir, file, "c64", false);
    }

    static Program compile(Path dir, Path file, String platformName, boolean assemble) throws IOException {
        Program program = new Program();
        Compiler compiler = new Compiler(program);
        compiler.setLog(new CompileLog());
        // Fragment-only tests can skip the assembler pass for long branches.
        compiler.setDisableLongBranchFix(!assemble);
        program.setAbiRegistry(new AbiRegistry());
        program.getOutputFileManager().setAssembleOutput(assemble);
        program.getOutputFileManager().setPrimaryCFile(file);
        program.getOutputFileManager().setCurrentDir(dir);
        program.getOutputFileManager().setOutputDir(dir);
        program.addIncludePath("src/main/kc/include");
        program.addLibraryPath("src/main/kc/lib");
        program.addTargetPlatformPath("src/main/kc/target");
        compiler.setAsmFragmentBaseFolder(Path.of("src/main/fragment"));
        program.initAsmFragmentMasterSynthesizer();
        TargetPlatform platform = CParser.loadPlatformFile(platformName, Path.of("."), program.getTargetPlatformPaths());
        program.setTargetPlatform(platform);
        program.addReservedZps(platform.getReservedZps());
        program.getOutputFileManager().setBinaryExtension(platform.getOutFileExtension());
        if (!compiler.compile(List.of(file), platform.getDefines()))
            throw new AssertionError("Skipped compilation of " + file);
        return program;
    }

    /** Compile an rt program, optionally seed RAM after loading it, then execute until main returns. */
    static byte[] run(Path dir, Path source, Consumer<byte[]> initialize) throws IOException {
        return execute(dir, source, initialize, null);
    }

    /** Seed an external pointer from a linked symbol without changing compiler alias information. */
    static byte[] runWithSymbols(Path dir, Path source, BiConsumer<byte[], String> initialize) throws IOException {
        return execute(dir, source, null, initialize);
    }

    private static byte[] execute(Path dir, Path source, Consumer<byte[]> initialize,
                                  BiConsumer<byte[], String> withSymbols) throws IOException {
        Program program = compile(Files.createDirectories(dir), source, "rt", false);
        String name = source.getFileName().toString().replaceFirst("\\.c$", "");
        // KickAssembler can hold the input file open beyond JUnit's temporary directory cleanup on Windows.
        Path output = Files.createDirectories(Path.of("target", "fragment-runtime", name)).toAbsolutePath();
        Path asm = output.resolve(name + ".asm"), prg = output.resolve(name + ".prg");
        Files.deleteIfExists(prg);
        Files.writeString(asm, program.getAsm().toString(new AsmProgram.AsmPrintState(false), program));
        CharToPetsciiConverter.setCurrentEncoding("screencode_mixed");
        var args = new java.util.ArrayList<>(List.of(asm.toString(), "-o", prg.toString()));
        if (withSymbols != null) args.add("-symbolfile");
        assertEquals(0, KickAssembler65CE02.main2(args.toArray(String[]::new)), name);

        var cpu = new InProcess6502Runtime();
        byte[] ram = cpu.getMemory();
        int start = PrgLoader.loadToMemory(Files.readAllBytes(prg), ram).startAddress();
        if (initialize != null) initialize.accept(ram);
        if (withSymbols != null) withSymbols.accept(ram, Files.readString(output.resolve(name + ".sym")));
        cpu.resetTo(start);
        var run = cpu.runUntilStop(10_000_000);
        assertEquals(InProcess6502Runtime.StopReason.BRK, run.stopReason(), run::toString);
        assertEquals(start + 3, run.programCounter(), run::toString);
        assertEquals(0xff, run.stackPointer(), run::toString);
        return ram;
    }
}
