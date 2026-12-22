package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.TargetCpu;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Local diagnostic for the two MOS6502 manifests. Excludes parsing, assembly and operand binding. */
public final class FragmentGenerationBenchmark {
    private static final TargetCpu CPU = TargetCpu.MOS6502;
    private static final int RUNS = 9;
    private record Request(String name, AsmFragmentSignature typed) {}

    public static void main(String[] args) throws IOException {
        List<Request> requests = new ArrayList<>();
        Path root = Path.of("src/test/resources/fragment/synthesis");
        for (String file : List.of("mos6502-mismatches.txt", "wide-mos6502.txt")) {
            for (String name : Files.readAllLines(root.resolve(file))) {
                if (name.isBlank() || name.startsWith("#") || name.contains("_temp")) continue;
                requests.add(new Request(name, AsmFragmentSignature.parse(name)));
            }
        }
        var synthesizer = new AsmFragmentTemplateSynthesizer(CPU, Path.of("src/main/fragment"));
        var bean = ManagementFactory.getThreadMXBean();
        var alloc = bean instanceof com.sun.management.ThreadMXBean extended && extended.isThreadAllocatedMemoryEnabled()
                ? extended : null;
        var expected = new ArrayList<AsmFragmentTemplate>();
        for (Request r : requests) {
            var template = AsmFragmentTableGenerator.generate(r.typed(), CPU);
            if (template == null || !template.equals(synthesizer.generateTemplate(r.name(), r.typed())))
                throw new AssertionError(r.name());
            expected.add(template);
        }
        System.out.printf("Verified %d templates. Medians over %d warm runs.%n", requests.size(), RUNS);
        long[][] nanos = new long[2][RUNS];
        long[][] bytes = new long[2][RUNS];
        for (int run = -3; run < RUNS; run++) {
            for (int order = 0; order < 2; order++) {
                int mode = order ^ (run & 1);
                long before = alloc == null ? 0 : alloc.getCurrentThreadAllocatedBytes();
                long start = System.nanoTime();
                for (int i = 0; i < requests.size(); i++) {
                    var r = requests.get(i);
                    var template = mode == 0 ? AsmFragmentTableGenerator.generate(r.typed(), CPU)
                            : synthesizer.generateTemplate(r.name(), r.typed());
                    if (!expected.get(i).equals(template)) throw new AssertionError(r.name());
                }
                if (run >= 0) {
                    nanos[mode][run] = System.nanoTime() - start;
                    if (alloc != null) bytes[mode][run] = alloc.getCurrentThreadAllocatedBytes() - before;
                }
            }
        }
        for (int i = 0; i < 2; i++) {
            Arrays.sort(nanos[i]);
            Arrays.sort(bytes[i]);
            System.out.printf(Locale.ROOT, "%s %.2f ms", i == 0 ? "Generate" : "Cache hit", nanos[i][RUNS / 2] / 1e6);
            if (alloc != null) System.out.printf(Locale.ROOT, ", %.2f MiB allocated", bytes[i][RUNS / 2] / 1048576.);
            System.out.println();
        }
    }
}
