package dk.camelot64.kickc.fragment;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.synthesis.AsmFragmentTableGenerator;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Ground-truth coverage enumeration. For every {@code .asm} fragment under
 * {@code src/main/fragment/}, calls {@link AsmFragmentTableGenerator#generate}
 * and records one of: OK, MISMATCH, NULL, PARSE_ERROR.
 *
 * <p>Writes a CSV to {@code target/fragment-coverage-mos6502.csv}. This file is
 * consumed by {@code tools/analyze_fragments.py} to produce
 * {@code manual/optimizations/fragment_analysis.md}.
 *
 * <p>Run with: {@code mvn test -Dtest=TestFragmentTableGeneratorCoverage}.
 */
public class TestFragmentTableGeneratorCoverage {

    private static final TargetCpu CPU = TargetCpu.MOS6502;
    private static final Path FRAG_ROOT = Paths.get("src/main/fragment");
    private static final Path OUT_CSV = Paths.get("target/fragment-coverage-mos6502.csv");

    @Test
    public void enumerateAllFragments() throws IOException {
        Files.createDirectories(OUT_CSV.getParent());
        List<String[]> rows = new ArrayList<>();
        try (Stream<Path> walk = Files.walk(FRAG_ROOT)) {
            List<Path> asmFiles = walk
                    .filter(p -> p.toString().endsWith(".asm"))
                    .sorted()
                    .collect(Collectors.toList());

            for (Path asm : asmFiles) {
                String dir = asm.getParent().getFileName().toString();
                String sig = asm.getFileName().toString();
                sig = sig.substring(0, sig.length() - 4);
                String status;
                try {
                    if (FragmentTestHelper.isKnownUnparsableSignature(sig)) {
                        rows.add(new String[] {dir, sig, "PARSE_ERROR"});
                        continue;
                    }
                    AsmFragmentSignature parsed = AsmFragmentSignature.parse(sig);
                    if (parsed == null) {
                        status = "PARSE_ERROR";
                    } else {
                        var template = AsmFragmentTableGenerator.generate(parsed, CPU);
                        if (template == null) {
                            status = "NULL";
                        } else {
                            String generated = template.getBody();
                            String disk = FragmentTestHelper.loadFragmentBody(asm.getParent(), sig);
                            if (disk == null) {
                                status = "NULL";
                            } else if (disk.equals(generated)) {
                                status = "OK";
                            } else {
                                status = "MISMATCH";
                            }
                        }
                    }
                } catch (Throwable t) {
                    status = "PARSE_ERROR";
                }
                rows.add(new String[] {dir, sig, status});
            }
        }

        try (PrintWriter pw = new PrintWriter(Files.newBufferedWriter(OUT_CSV))) {
            pw.println("directory,signature,status");
            for (String[] r : rows) {
                pw.println(r[0] + "," + escapeCsv(r[1]) + "," + r[2]);
            }
        }

        long ok = rows.stream().filter(r -> r[2].equals("OK")).count();
        long mismatch = rows.stream().filter(r -> r[2].equals("MISMATCH")).count();
        long nul = rows.stream().filter(r -> r[2].equals("NULL")).count();
        long err = rows.stream().filter(r -> r[2].equals("PARSE_ERROR")).count();
        System.out.println("=== Fragment coverage enumeration ===");
        System.out.println("Total fragments: " + rows.size());
        System.out.println("  OK (byte-exact match):  " + ok);
        System.out.println("  MISMATCH (gen != disk): " + mismatch);
        System.out.println("  NULL (gen returns null):" + nul);
        System.out.println("  PARSE_ERROR:            " + err);
        System.out.println("Wrote: " + OUT_CSV.toAbsolutePath());
    }

    private static String escapeCsv(String s) {
        if (s.contains(",") || s.contains("\"")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}


