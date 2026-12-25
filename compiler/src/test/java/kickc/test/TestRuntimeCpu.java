package kickc.test;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;

/** Exercise the CPU selected by the source through assembly and execution. */
class TestRuntimeCpu extends TestRuntimeBase {
    @Test
    void quadArithmetic() throws Exception {
        // 100 addends starting at 123456, each increasing by the preceding loop index.
        int sum = 100 * 123456 + 100 * 99 * 98 / 6;
        var fixture = RuntimeProgramCases.bytes(sum & 255, (sum >>> 8) & 255, (sum >>> 16) & 255, sum >>> 24);
        compileAndRuntime("compiler/cpu/cpu-45gs02.c", new RuntimeOptions().skipScreenImage().expect(fixture));
    }

    @Test
    void eightQueensOn65ce02() throws Exception {
        var fixture = RuntimeProgramCases.screen()
                .requireWrites(0x0400, 1000).requireWrites(0xd800, 1000)
                .expectUnchanged(0x0400 + 1000, 24).expectUnchanged(0xd800 + 1000, 24)
                .check("92 solutions and legal board", RuntimeAlgorithmChecks::eightQueens);
        compileAndRuntime("compiler/cpu/cpu-65ce02-eightqueens.c", new RuntimeOptions().skipScreenImage().expect(fixture));
    }

    @Test
    void cpuPragmaOverridesTheRtDefault() throws Exception {
        String source = "rt-wdc65c02.c";
        Files.writeString(getBinDir().toPath().resolve(source), """
                #pragma target(rt)
                #pragma cpu(wdc65c02)
                void main() {
                    asm {
                        stz $0400
                    }
                }
                """);
        var fixture = new RuntimeExpectations().initialize(0x0400, 0x55).expectBytes(0x0400, 0);
        compileAndRuntime(source, new RuntimeOptions().skipScreenImage().expect(fixture));
    }
}
