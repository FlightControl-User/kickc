package kickc.fragment.synthesis;

import kickc.fragment.TemporaryFragments;
import kickc.fragment.signature.AsmFragmentSignature;
import kickc.fragment.synthesis.graph.FragmentAddresses.IndexRange;
import kickc.model.TargetCpu;
import kickc.runtime.InProcess6502Runtime;
import kickass.KickAssembler65CE02;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Execute MOS6502 assembly against expected values from the parsed signature.
 * Pass {@code --generated-only signatures.txt output-dir} for one signature per line,
 * without requiring any original fragments. The default compares the mismatch manifest.
 */
public final class Mos6502CorpusVerifier {
    private static final Path ROOT = Path.of("src/main/fragment/mos6502-common");
    private static final Path MANIFEST = Path.of("src/test/resources/fragment/synthesis/mos6502-mismatches.txt");
    static final int SAMPLES = 48;
    private static final int ORIGIN = 0x1000;
    private final Path output;
    private final List<Program> pending = new ArrayList<>();
    private final InProcess6502Runtime cpu = new InProcess6502Runtime();
    private int batch;
    private final Consumer<SignatureInputs> initialize;

    private Mos6502CorpusVerifier(Path output, Consumer<SignatureInputs> initialize) {
        this.output = output;
        this.initialize = initialize;
    }

    private record Program(String source, Outcome outcome, String name, int profile, AsmFragmentSignature parsed,
                           Map<String, IndexRange> offsets) {}

    private static class Outcome {
        int tested, failed, rejected, minBytes = Integer.MAX_VALUE, maxBytes;
        long cycles;
        int outcomes;
        String failure = "";

        void fail(String message) {
            if (failure.isEmpty()) failure = message;
        }

        String fields() {
            return tested + "," + failed + "," + rejected + "," + (tested == 0 ? "" : minBytes) + ","
                    + (tested == 0 ? "" : maxBytes) + "," + cycles + ",\"" + failure.replace("\"", "'") + "\"";
        }

        boolean ok() { return tested > 0 && failed == 0 && rejected == 0; }
    }

    private record Case(String name, Outcome generated, Outcome reference) {
        String verdict() {
            if (!generated.ok()) return reference.ok() ? "generator" : "both";
            if (!reference.ok()) return "reference";
            int bytes = Integer.compare(generated.maxBytes, reference.maxBytes);
            int cycles = Long.compare(generated.cycles, reference.cycles);
            if (bytes == 0 && cycles == 0) return "tie";
            if (bytes <= 0 && cycles <= 0) return "generated_better";
            if (bytes >= 0 && cycles >= 0) return "reference_better";
            return "tradeoff";
        }
    }

    public static void main(String[] args) throws IOException {
        if (args.length > 0 && args[0].equals("--generated-only")) {
            if (args.length != 3) throw new IllegalArgumentException("--generated-only signatures.txt output-dir");
            var names = Files.readAllLines(Path.of(args[1])).stream().map(String::strip)
                    .filter(s -> !s.isEmpty() && !s.startsWith("#")).distinct().toList();
            verifyGenerated(names, Path.of(args[2]));
            return;
        }
        var dir = Path.of(args.length == 0 ? "target/fragment-verification/common" : args[0]);
        verify(Files.readAllLines(MANIFEST), dir);
        if (args.length > 1) verify(Files.readAllLines(Path.of(args[1])), dir.resolve("added"));
    }

    static void verify(List<String> signatures, Path dir) throws IOException {
        verify(signatures, dir, true);
    }

    static void verifyGenerated(List<String> signatures, Path dir) throws IOException {
        if (signatures.isEmpty()) throw new IllegalArgumentException("Expected at least one signature");
        verify(signatures, dir, false);
    }

    static void verify(List<String> signatures, Path dir, boolean compareReference) throws IOException {
        verify(signatures, dir, compareReference, input -> {});
    }

    static void verify(List<String> signatures, Path dir, boolean compareReference,
                       Consumer<SignatureInputs> initialize) throws IOException {
        verify(signatures, dir, compareReference ? Reference.COMPARE : Reference.SKIP, initialize);
    }

    /** Require the selected handwritten references to satisfy the same semantics as generated code. */
    static void verifyBoth(List<String> signatures, Path dir, Consumer<SignatureInputs> initialize) throws IOException {
        verify(signatures, dir, Reference.REQUIRE, initialize);
    }

    private enum Reference { SKIP, COMPARE, REQUIRE }

    private static void verify(List<String> signatures, Path dir, Reference reference,
                               Consumer<SignatureInputs> initialize) throws IOException {
        verify(signatures, dir, reference, initialize, Map.of());
    }

    /** Replay the exact pair saved by a corpus run even if a newer generator chooses differently. */
    static void replay(Map<String, CorpusMismatch.Bodies> pairs, Path dir, Consumer<SignatureInputs> initialize) throws IOException {
        if (pairs.isEmpty()) throw new IllegalArgumentException("Expected at least one pair");
        verify(List.copyOf(pairs.keySet()), dir, Reference.COMPARE, initialize, pairs);
    }

    private static void verify(List<String> signatures, Path dir, Reference reference,
                               Consumer<SignatureInputs> initialize, Map<String, CorpusMismatch.Bodies> pairs) throws IOException {
        boolean compareReference = reference != Reference.SKIP;
        var verifier = new Mos6502CorpusVerifier(Files.createDirectories(dir).toAbsolutePath(), initialize);
        var temporary = new TemporaryFragments();
        List<Case> cases = new ArrayList<>();
        for (String name : signatures) {
            if (temporary.exclude(name)) continue;
            var row = new Case(name, new Outcome(), new Outcome());
            cases.add(row);
            var parsed = AsmFragmentSignature.parse(name);
            // The grammar skips runs of underscores. Keep checking for other trailing tokens.
            if (!parsed.getName().replaceAll("_+", "_").equals(name.replaceAll("_+", "_"))) {
                if (!compareReference) {
                    row.generated.rejected++;
                    row.generated.fail("Parsed as " + parsed.getName());
                    continue;
                }
                System.out.println("Parsed as " + parsed.getName() + " for " + name);
            }
            CorpusMismatch.Bodies pair = pairs.get(name);
            if (pair == null) {
                var template = AsmFragmentTableGenerator.generate(parsed, TargetCpu.MOS6502);
                String referenceAsm = compareReference ? FragmentAssembly.template(name,
                        Files.readString(ROOT.resolve(name + ".asm")), TargetCpu.MOS6502).render(0xff) : null;
                pair = new CorpusMismatch.Bodies(template == null ? null : template.render(0xff), referenceAsm);
            }
            var offsets = FragmentIndexRanges.scaledOffsets(parsed);
            for (int p = 0; p < SignatureInputs.profiles(name); p++) {
                SignatureInputs bind = new SignatureInputs(parsed, p, 0, 0, offsets);
                // A fixture may relocate a constant pointer. Assemble with the same base as the evaluator.
                initialize.accept(bind);
                if (pair.generated() == null) {
                    row.generated.rejected++;
                    row.generated.fail("no solution");
                } else verifier.pending.add(new Program(bind.bind(pair.generated()), row.generated, name, p, parsed, offsets));
                if (compareReference) verifier.pending.add(new Program(bind.bind(pair.reference()), row.reference, name, p, parsed, offsets));
                if (verifier.pending.size() >= 32) verifier.flush();
            }
        }
        temporary.write(dir);
        verifier.flush();
        try (PrintWriter report = new PrintWriter(Files.newBufferedWriter(dir.resolve("results.csv")))) {
            report.println("signature,verdict,generated_tests,generated_failures,generated_rejected,generated_min_bytes,"
                    + "generated_max_bytes,generated_cycles,generated_example,reference_tests,reference_failures,"
                    + "reference_rejected,reference_min_bytes,reference_max_bytes,reference_cycles,reference_example");
            for (Case c : cases) {
                // Unsigned A >= 0 is tautological. Every other comparison must reach both outcomes.
                if (c.generated.outcomes != 0 && c.generated.outcomes != 3
                        && !c.name.equals("vbuaa_ge_0_then_la1")) {
                    c.generated.rejected++;
                    c.generated.fail("Only one comparison outcome tested");
                }
                report.println(c.name + "," + (compareReference ? c.verdict() : c.generated.ok() ? "pass" : "fail") + "," + c.generated.fields() + "," + c.reference.fields());
            }
        }
        long failed = cases.stream().filter(c -> !c.generated.ok()).count();
        System.out.println("Verified " + cases.size() + " signatures, generated failures " + failed);
        if (failed != 0) throw new AssertionError("See " + dir.resolve("results.csv"));
        if (reference == Reference.REQUIRE) {
            var broken = cases.stream().filter(c -> !c.reference.ok()).map(Case::name).toList();
            if (cases.size() != signatures.size() || !broken.isEmpty())
                throw new AssertionError("Skipped or incorrect references " + broken + " in " + dir.resolve("results.csv"));
        }
    }

    private void flush() throws IOException {
        if (!pending.isEmpty()) assemble(pending);
        pending.clear();
    }

    /** Align starts equally to avoid charging branch page crossings to only one implementation. */
    private void assemble(List<Program> programs) throws IOException {
        StringBuilder text = new StringBuilder("*=$1000\n");
        for (int i = 0; i < programs.size(); i++) text.append(".word f").append(i).append(", f").append(i).append(".branchTaken\n");
        for (int i = 0; i < programs.size(); i++) {
            var program = programs.get(i);
            text.append(".align $100\nf").append(i).append(": {\n// ").append(program.name)
                    .append("\n").append(program.source).append("\nbrk\nbranchTaken:\nbrk\n}\n");
        }
        String id = "batch-" + (++batch);
        Path asm = Files.writeString(output.resolve(id + ".asm"), text);
        Path prg = output.resolve(id + ".prg");
        if (KickAssembler65CE02.main2(new String[]{asm.toString(), "-o", prg.toString()}) != 0) {
            if (programs.size() > 1) {
                int mid = programs.size() / 2;
                assemble(programs.subList(0, mid));
                assemble(programs.subList(mid, programs.size()));
            } else {
                Program p = programs.get(0);
                p.outcome.rejected++;
                p.outcome.fail("assembly rejected profile=" + p.profile + " " + id);
            }
            return;
        }
        byte[] binary = Files.readAllBytes(prg);
        if (binary.length >= 0x6000 - ORIGIN) throw new IllegalStateException("Code overlaps test data");
        for (int i = 0; i < programs.size(); i++) {
            int start = word(binary, 2 + i * 4);
            int taken = word(binary, 4 + i * 4);
            Program p = programs.get(i);
            Outcome out = p.outcome;
            int bytes = taken - start - 1;
            out.minBytes = Math.min(out.minBytes, bytes);
            out.maxBytes = Math.max(out.maxBytes, bytes);
            for (int n = 0; n < 2 * SAMPLES; n++) {
                var in = new SignatureInputs(p.parsed, p.profile, n / 2, n % 2, p.offsets);
                initialize.accept(in);
                in.evaluate(p.parsed);
                if ("branch".equals(in.result) || p.name.startsWith("vbo") && p.name.contains("_"))
                    out.outcomes |= 1 << (int) in.value;
                out.tested++;
                String error = execute(binary, start, taken, in);
                if (error == null) out.cycles += cpu.getCycles() - 7;
                else {
                    out.failed++;
                    if (out.failure.isEmpty()) out.fail(in.describe() + " " + error);
                }
            }
        }
    }

    private String execute(byte[] binary, int start, int taken, SignatureInputs in) {
        cpu.resetTo(start);
        byte[] ram = cpu.getMemory();
        System.arraycopy(in.before, 0, ram, 0, ram.length);
        System.arraycopy(binary, 2, ram, ORIGIN, binary.length - 2);
        cpu.setAccumulator(in.a);
        cpu.setX(in.x);
        cpu.setY(in.y);
        cpu.setStatus(in.status);
        var run = cpu.runUntilStop(12000);
        if (run.stopReason() != InProcess6502Runtime.StopReason.BRK) return run.stopReason().toString();
        int destination = cpu.getProgramCounter() - taken;
        if (destination != 0 && !(destination == 1 && "branch".equals(in.result))) return "unexpected control flow";
        if (cpu.getStackPointer() != 255) return "unbalanced stack";
        if (in.result != null) {
            int actual = switch (in.result) {
                case "branch" -> destination;
                case "aa" -> cpu.getAccumulator();
                case "xx" -> cpu.getX();
                case "yy" -> cpu.getY();
                default -> throw new IllegalArgumentException(in.result);
            };
            if (actual != in.value) return in.result + " expected " + in.value + " got " + actual;
        }
        return in.check(ram);
    }

    private static int word(byte[] data, int offset) {
        return (data[offset] & 255) | ((data[offset + 1] & 255) << 8);
    }
}
