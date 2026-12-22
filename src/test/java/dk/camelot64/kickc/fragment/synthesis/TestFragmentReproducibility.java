package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.TmpDirManager;
import dk.camelot64.kickc.asm.AsmProgram;
import kickass.KickAssembler65CE02;
import kickass.nonasm.c64.CharToPetsciiConverter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TestFragmentReproducibility {
    @Test
    void coldAndWarmCompilationsProduceIdenticalBinaries(@TempDir Path temp) throws Exception {
        String multiply = "test-multiply-16bit";
        String array = "word-array-1";
        Path forward = Files.createDirectory(temp.resolve("forward"));
        Path reverse = Files.createDirectory(temp.resolve("reverse"));
        compileInFreshJvm(forward, multiply, array);
        compileInFreshJvm(reverse, array, multiply);
        for (String name : List.of(multiply, array)) {
            byte[] binary = Files.readAllBytes(forward.resolve(name + ".prg"));
            assertTrue(binary.length > 2, name + " has no payload");
            assertArrayEquals(binary, Files.readAllBytes(reverse.resolve(name + ".prg")), name);
        }
    }

    private static void compileInFreshJvm(Path dir, String first, String second) throws Exception {
        Path log = dir.resolve("compiler.log");
        String classpath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
        Process process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Xmx1g", "-Djava.io.tmpdir=" + dir, "-cp", classpath,
                TestFragmentReproducibility.class.getName(), dir.toString(), first, second)
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try {
            assertEquals(0, process.waitFor(), Files.readString(log));
        } finally {
            if (process.isAlive()) process.destroyForcibly().waitFor();
        }
    }

    /** Each source gets its own compiler, so only JVM warmup and process-wide state carry over. */
    public static void main(String[] args) throws Exception {
        Path dir = Path.of(args[0]);
        TmpDirManager.init(dir);
        for (String name : List.of(args[1], args[2])) {
            var program = FragmentCompilation.compile(dir, Path.of("src/test/kc", name + ".c"), "rt", true);
            Path asm = dir.resolve(name + ".asm");
            Path prg = dir.resolve(name + ".prg");
            Files.writeString(asm, program.getAsm().toString(new AsmProgram.AsmPrintState(false), program));
            CharToPetsciiConverter.setCurrentEncoding("screencode_mixed");
            assertEquals(0, KickAssembler65CE02.main2(new String[]{asm.toString(), "-o", prg.toString()}), name);
        }
    }
}
