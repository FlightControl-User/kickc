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
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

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
                    .toList();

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

    @Test
    public void sharedSequenceMotif_signaturesRemainByteExact() {
        assertByteExact("vbuaa=vbuaa_minus_vbuxx");
        assertByteExact("vbuaa=pbuc1_derefidx_vbuyy");
        assertByteExact("vbuaa_lt_pbuc1_derefidx_vbuyy_then_la1");
        assertByteExact("vbuaa_ge_0_then_la1");
    }

    @Test
    public void qPointerAndNestedDeref_signaturesMustGenerate() {
        assertGenerated("(_deref_qbuc1)_derefidx_vbuyy=vbuaa");
        assertGenerated("(_deref_qbuz1)_derefidx_vbum2=(_deref_qbuz1)_derefidx_vbum2_bor_pbuc1_derefidx_vbuxx");
        assertGenerated("(_deref_qbuz1)_derefidx_vbuxx=(_deref_qbuz1)_derefidx_vbuxx_bor_pbuc1_derefidx_vbum2");
        assertGenerated("(_deref_qbuz1)_derefidx_vbuxx=(_deref_qbuz1)_derefidx_vbuxx_bor_pbuc1_derefidx_vbuyy");
        assertGenerated("(_deref_qwuc1)_derefidx_vbuyy=vwuc2");
        assertGenerated("(_deref_qwuc1)_derefidx_vbuyy=vwum1");
        assertGenerated("(qbuc1_derefidx_vbuxx)_derefidx_vbuc2=vbuaa");
        assertGenerated("(qbuc1_derefidx_vbuyy)_derefidx_(pbuc2_derefidx_vbuxx)=vbuz1");
        assertGenerated("(qwuz1_derefidx_vbuyy)_derefidx_vbuc2=pwuz1_derefidx_vbuc2");
    }

    private static void assertByteExact(String signature) {
        AsmFragmentSignature parsed = AsmFragmentSignature.parse(signature);
        var template = AsmFragmentTableGenerator.generate(parsed, CPU);
        assertNotNull(template, "table generator returned null for " + signature);
        String generated = template.getBody();
        String disk = FragmentTestHelper.loadFragmentBody(FragmentTestHelper.MOS6502_COMMON_DIR, signature);
        assertNotNull(disk, "missing disk fragment for " + signature);
        assertEquals(disk, generated, "byte-exact mismatch for " + signature);
    }

    private static void assertGenerated(String signature) {
        AsmFragmentSignature parsed = AsmFragmentSignature.parse(signature);
        assertNotNull(parsed, "signature parse failed for " + signature);
        var template = AsmFragmentTableGenerator.generate(parsed, CPU);

        System.out.println("=== FRAGMENT SIGNATURE ===");
        System.out.println(signature);
        System.out.println("=== GENERATED FRAGMENT ===");
        System.out.println(template == null ? "<null>" : template.getBody());

        assertNotNull(template, "table generator returned null for " + signature);
    }

    private static String escapeCsv(String s) {
        if (s.contains(",") || s.contains("\"")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}


