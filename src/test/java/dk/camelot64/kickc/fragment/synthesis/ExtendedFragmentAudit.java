package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.synthesis.TestExtendedFragmentSemantics.Result;
import dk.camelot64.kickc.model.TargetCpu;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static dk.camelot64.kickc.fragment.synthesis.TestExtendedFragmentSemantics.check;

/**
 * Run the extended CPU semantic fixtures against an archived fragment comparison.
 * From the repository root, with the compiler and test classes on the classpath, run
 * <pre>
 * java dk.camelot64.kickc.fragment.synthesis.ExtendedFragmentAudit src/test/.target/20261221-205539 target/fragment-verification/alias-audit
 * </pre>
 * The output directory receives extended.csv and the assembled programs under ext/.
 * Reference and archived columns use the two original report bodies. Generated columns
 * use the current generator. Identical bodies share an execution result.
 * Vector counts include both initial carries. Cycles sum instruction metadata once
 * per instruction, regardless of loop count or branch direction.
 */
public final class ExtendedFragmentAudit {
    public static void main(String[] args) throws IOException {
        if (args.length != 2)
            throw new IllegalArgumentException("Expected a comparison report directory and an output directory");
        Path archive = Path.of(args[0]), output = Files.createDirectories(Path.of(args[1]).resolve("ext"));
        int count = 0, same = 0, refFailures = 0, genFailures = 0, archivedFailures = 0;
        try (var out = Files.newBufferedWriter(output.getParent().resolve("extended.csv"))) {
            out.write("index,cpu,directory,signature");
            for (String p : List.of("generated", "reference", "archived"))
                for (String field : List.of("status", "vectors", "failures", "bytes", "cycles", "first_failure"))
                    out.write("," + p + "_" + field);
            out.write(",generated_matches_archived,reference_matches_source,generated_sample,reference_sample,archived_sample");
            out.write(",current_reference_status,current_reference_vectors,current_reference_failures,current_reference_bytes,"
                    + "current_reference_cycles,current_reference_first_failure\n");
            for (var entry : CorpusMismatch.load(archive, CorpusMismatch.Group.EXTENDED)) {
                String id = Integer.toString(entry.index()), directory = entry.directory(), signature = entry.signature();
                TargetCpu cpu = TargetCpu.getTargetCpu(entry.cpu(), false);
                var pair = entry.bodies();
                String reference = pair.reference(), archived = pair.generated();
                Path manual = Path.of("src/main/fragment", directory, signature + ".asm");
                boolean sameReference = Files.exists(manual) && reference.equals(canonical(Files.readString(manual)));
                Result ref = check(cpu, signature, id + "-reference", reference, output, null);
                Result currentReference = sameReference ? ref
                        : check(cpu, signature, id + "-current-reference", Files.readString(manual), output, null);
                boolean identical = false;
                Result gen;
                try {
                    var template = AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(signature), cpu);
                    if (template == null) throw new IllegalStateException("No generated template");
                    String fresh = template.getBody();
                    identical = canonical(fresh).equals(archived);
                    gen = check(cpu, signature, id + "-generated", fresh, output, template.getClobber());
                } catch (RuntimeException | AssertionError ex) {
                    gen = new Result("ERROR", 0, 0, 0, 0, ex.toString(), "");
                }
                Result old = identical && !gen.status().equals("ERROR") ? gen
                        : check(cpu, signature, id + "-archived", archived, output, null);
                if (identical) same++;
                if (!gen.status().equals("PASS")) genFailures++;
                if (!ref.status().equals("PASS")) refFailures++;
                if (!old.status().equals("PASS")) archivedFailures++;
                out.write(String.join(",", id, entry.cpu(), directory, signature, gen.csv(), ref.csv(), old.csv(),
                        Boolean.toString(identical), Boolean.toString(sameReference),
                        gen.sample(), ref.sample(), old.sample(), currentReference.csv()) + "\n");
                out.flush();
                count++;
            }
        }
        System.out.printf("Rows=%d exact fresh/archived=%d nonpasses fresh=%d manual=%d archived=%d%n",
                count, same, genFailures, refFailures, archivedFailures);
    }

    // Case reports are line-oriented. Preserve all instruction spelling, whitespace and internal lines.
    private static String canonical(String text) {
        return String.join("\n", text.lines().toList());
    }
}
