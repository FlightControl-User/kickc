package kickc.fragment.synthesis;

import kickc.TmpDirManager;
import kickc.asm.AsmProgram;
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
        String multiply = "arithmetic/test-multiply-16bit";
        String array = "arrays/word-array-1";
        Path forward = Files.createDirectory(temp.resolve("forward"));
        Path reverse = Files.createDirectory(temp.resolve("reverse"));
        compileInFreshJvm(forward, multiply, array);
        compileInFreshJvm(reverse, array, multiply);
        for (String name : List.of(multiply, array)) {
            byte[] binary = Files.readAllBytes(output(forward, name, ".prg"));
            assertTrue(binary.length > 2, name + " has no payload");
            assertArrayEquals(binary, Files.readAllBytes(output(reverse, name, ".prg")), name);
        }
    }

    private static Path output(Path dir, String source, String extension) {
        return dir.resolve(Path.of(source).getFileName() + extension);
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
        Path dir = Path.of(args[0]).toAbsolutePath();
        TmpDirManager.init(dir);
        for (String name : List.of(args[1], args[2])) {
            var program = FragmentCompilation.compile(dir, Path.of("src/test/kc/compiler", name + ".c"), null, true);
            Path asm = output(dir, name, ".asm");
            Path prg = output(dir, name, ".prg");
            Files.writeString(asm, program.getAsm().toString(new AsmProgram.AsmPrintState(false), program));
            CharToPetsciiConverter.setCurrentEncoding("screencode_mixed");
            assertEquals(0, KickAssembler65CE02.main2(new String[]{asm.toString(), "-o", prg.toString()}), name);
        }
    }
}
