package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAddresses;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAddresses.Symbolic;
import dk.camelot64.kickc.model.TargetCpu;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * Run from the repository root with no arguments, an output directory, or a frozen
 * indexed-arithmetic CSV followed by an output directory. The CSV selects cases and
 * supplies prior measurements. Only the assembler fixture defines addresses.
 */
public final class IndexedArithmeticAudit {
    private static final Path BASELINE = Path.of("src/test/resources/fragment/synthesis/indexed-arithmetic-baseline.csv");
    private static final Path OUTPUT = Path.of("target/fragment-verification/symbolic-73");
    private static final Path REFERENCES = Path.of("src/main/fragment/mos6502-common");
    private static final Pattern SLOT = Pattern.compile("([vpq])[a-z]{2}([czm][1-6])");

    enum Mode {
        GENERIC, NUMERIC, RELATIVE, SYMBOLIC;

        String label() { return name().toLowerCase(java.util.Locale.ROOT); }

        FragmentAddresses facts(FragmentAddresses fixture) {
            return switch (this) {
                case GENERIC -> FragmentAddresses.UNKNOWN;
                case NUMERIC -> fixture;
                case RELATIVE -> relative(fixture.bases());
                case SYMBOLIC -> allocations(fixture.bases());
            };
        }
    }

    /** Treat the test layout as one relocatable image. No known base, extent or separation. */
    private static FragmentAddresses relative(Map<String, Integer> slots) {
        var symbols = new TreeMap<String, Symbolic>();
        if (slots.isEmpty()) return FragmentAddresses.UNKNOWN;
        int origin = new TreeMap<>(slots).firstEntry().getValue();
        slots.forEach((key, base) -> symbols.put(key, new Symbolic("image", base - origin, 0, false)));
        return new FragmentAddresses(Map.of(), symbols, Map.of());
    }

    // Allocate four bytes per direct fixture slot. Absolute pointer fixtures reserve
    // enough bytes even for a four-byte access at the maximum unsigned byte index.
    private record Region(String slot, int base) {
        int end() { return base + (slot.startsWith("c") ? 255 + 4 : 4); }
    }

    /** Build the test allocations before execution. Overlapping spans share one identity.
     * Withhold separation for spans reaching scratch, stack, assembled code or RAM wrap. */
    private static FragmentAddresses allocations(Map<String, Integer> slots) {
        var regions = slots.entrySet().stream().map(e -> new Region(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingInt(Region::base).thenComparing(Region::slot)).toList();
        var symbols = new TreeMap<String, Symbolic>();
        int i = 0;
        while (i < regions.size()) {
            Region first = regions.get(i);
            int base = first.base(), end = first.end(), j = i + 1;
            while (j < regions.size() && regions.get(j).base() < end)
                end = Math.max(end, regions.get(j++).end());
            boolean separate = (end <= 0xfc || base >= 0x200) && (end <= 0x1000 || base >= 0x6000) && end <= 65536;
            while (i < j) {
                Region member = regions.get(i++);
                symbols.put(member.slot(), new Symbolic(first.slot(), member.base() - base,
                        separate ? end - base : 0, separate));
            }
        }
        return new FragmentAddresses(Map.of(), symbols, Map.of());
    }

    /** Numeric pointer constants come from the same bindings the assembler sees.
     * An address of a storage slot never describes a pointer held inside the slot. */
    private static FragmentAddresses locations(String name) {
        var bases = new TreeMap<String, Integer>();
        var variables = SLOT.matcher(name);
        while (variables.find()) {
            String key = variables.group(2);
            if (!key.startsWith("c")) bases.put(key, SignatureInputs.address(key));
            else if (!variables.group(1).equals("v")) {
                for (int p = 0; p < SignatureInputs.profiles(name); p++) {
                    var input = new SignatureInputs(name, p, 0);
                    String address = input.bind("{" + key + "}");
                    int base = Integer.decode(address.replace("$", "0x"));
                    if (bases.getOrDefault(key, base) != base)
                        throw new AssertionError("Inconsistent fixture binding " + key + " in " + name);
                    bases.put(key, base);
                }
            }
        }
        return new FragmentAddresses(bases);
    }

    private record Cost(long bytes, long cycles) {
        static Cost read(Map<String, String> row, String stem) {
            String bytes = row.getOrDefault(stem + "_max_bytes", row.get(stem + "_bytes"));
            return new Cost(Long.parseLong(bytes), Long.parseLong(row.get(stem + "_cycles")));
        }

        String versus(Cost other) {
            if (equals(other)) return "tie";
            if (bytes <= other.bytes && cycles <= other.cycles) return "better";
            if (bytes >= other.bytes && cycles >= other.cycles) return "worse";
            return "tradeoff";
        }

        String fields() { return bytes + "," + cycles; }
    }

    private record Case(int index, String name, int tests, Cost prior, Cost manual) {}

    /** Single-line CSV as emitted by the benchmark and execution verifier. */
    private static List<Map<String, String>> rows(Path path) throws IOException {
        var lines = Files.readAllLines(path);
        String[] header = lines.get(0).split(",");
        var rows = new ArrayList<Map<String, String>>();
        for (String line : lines.subList(1, lines.size())) {
            String[] fields = line.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)", -1);
            if (fields.length != header.length) throw new IllegalArgumentException(line);
            var row = new HashMap<String, String>();
            for (int i = 0; i < fields.length; i++) row.put(header[i], fields[i].replaceAll("^\"|\"$", ""));
            rows.add(row);
        }
        return rows;
    }

    private static Map<String, Cost> measure(List<Case> cases, Mode mode, Path dir) throws IOException {
        Files.createDirectories(dir);
        var bodies = new LinkedHashMap<String, CorpusMismatch.Bodies>();
        var metadata = new ArrayList<>(List.of("index\tsignature\trules\tclobber\tassembler_bases\tsolver_bases\tsolver_symbols"));
        for (Case c : cases) {
            var fixture = locations(c.name);
            var facts = mode.facts(fixture);
            var parsed = AsmFragmentSignature.parse(c.name);
            var template = AsmFragmentTableGenerator.generate(parsed, TargetCpu.MOS6502, facts);
            if (template == null) throw new AssertionError(c.name + " " + FragmentAStarSolver.lastStats());
            var rules = FragmentAStarSolver.lastSolution().edges().stream().map(edge -> edge.ruleName()).toList();
            Files.writeString(dir.resolve(c.index + ".asm"), template.getBody());
            metadata.add(c.index + "\t" + c.name + "\t" + rules + "\t" + template.getClobber() + "\t"
                    + new TreeMap<>(fixture.bases()) + "\t" + new TreeMap<>(facts.bases()) + "\t" + new TreeMap<>(facts.symbols()));
            String reference = Files.readString(REFERENCES.resolve(c.name + ".asm"));
            bodies.put(c.name, new CorpusMismatch.Bodies(template.getBody(), reference));
        }
        Files.write(dir.resolve("meta.tsv"), metadata);
        Mos6502CorpusVerifier.replay(bodies, dir, input -> {});
        var costs = new LinkedHashMap<String, Cost>();
        for (var row : rows(dir.resolve("results.csv"))) {
            var c = cases.get(costs.size());
            if (!c.name.equals(row.get("signature"))) throw new AssertionError("Unexpected row for " + c.name);
            for (String side : List.of("generated", "reference")) {
                if (Integer.parseInt(row.get(side + "_tests")) != c.tests || !"0".equals(row.get(side + "_failures"))
                        || !"0".equals(row.get(side + "_rejected"))) throw new AssertionError(row);
            }
            if (!Cost.read(row, "reference").equals(c.manual)) throw new AssertionError("Reference changed " + c.name);
            costs.put(c.name, Cost.read(row, "generated"));
        }
        if (costs.size() != cases.size()) throw new AssertionError("Missing or repeated cases");
        return costs;
    }

    public static void main(String[] args) throws IOException {
        if (args.length > 2) throw new IllegalArgumentException("Expected [baseline.csv] [output-dir]");
        var output = Files.createDirectories(args.length == 0 ? OUTPUT : Path.of(args[args.length - 1]));
        var cases = rows(args.length == 2 ? Path.of(args[0]) : BASELINE).stream().map(row -> new Case(
                Integer.parseInt(row.get("index")), row.get("signature"), Integer.parseInt(row.get("generic_tests")),
                Cost.read(row, "generic"), Cost.read(row, "manual"))).toList();
        var names = cases.stream().map(Case::name).toList();
        if (names.isEmpty() || names.stream().distinct().count() != names.size()
                || cases.stream().map(Case::index).distinct().count() != cases.size())
            throw new IllegalArgumentException("Expected distinct case IDs and signatures");
        var measurements = new LinkedHashMap<String, List<Cost>>();
        measurements.put("prior", cases.stream().map(Case::prior).toList());
        measurements.put("manual", cases.stream().map(Case::manual).toList());
        for (var mode : Mode.values()) {
            String label = mode.label();
            measurements.put(label, List.copyOf(measure(cases, mode, output.resolve(label)).values()));
        }
        var detail = new ArrayList<String>();
        var totals = new ArrayList<String>();
        detail.add("index,signature,mode,tests,bytes,cycles,vs_prior,vs_manual,prior_bytes,prior_cycles,manual_bytes,manual_cycles");
        totals.add("mode,signatures,tests,bytes,cycles,better_prior,tie_prior,worse_prior,tradeoff_prior,"
                + "better_manual,tie_manual,worse_manual,tradeoff_manual");
        for (var mode : measurements.entrySet()) {
            long bytes = 0, cycles = 0, tests = 0;
            var count = new HashMap<String, Integer>();
            for (int i = 0; i < cases.size(); i++) {
                Case c = cases.get(i);
                Cost cost = mode.getValue().get(i);
                String prior = cost.versus(c.prior), manual = cost.versus(c.manual);
                count.merge(prior + "_prior", 1, Integer::sum);
                count.merge(manual + "_manual", 1, Integer::sum);
                detail.add(c.index + "," + c.name + "," + mode.getKey() + "," + c.tests + "," + cost.fields()
                        + "," + prior + "," + manual + "," + c.prior.fields() + "," + c.manual.fields());
                bytes += cost.bytes;
                cycles += cost.cycles;
                tests += c.tests;
            }
            StringBuilder total = new StringBuilder(mode.getKey() + "," + cases.size() + "," + tests + "," + bytes + "," + cycles);
            for (String base : List.of("_prior", "_manual"))
                for (String rank : List.of("better", "tie", "worse", "tradeoff"))
                    total.append(',').append(count.getOrDefault(rank + base, 0));
            totals.add(total.toString());
        }
        Files.write(output.resolve("benchmark.csv"), detail);
        Files.write(output.resolve("totals.csv"), totals);
        var stress = new ArrayList<>(List.of("mode,signatures,tests"));
        for (var mode : Mode.values()) {
            String label = mode.label();
            int tested = TestIndexedArithmeticAliasing.verify(names, output.resolve("stress").resolve(label), mode::facts);
            stress.add(label + "," + cases.size() + "," + tested);
            Files.write(output.resolve("stress.csv"), stress);
        }
    }
}
