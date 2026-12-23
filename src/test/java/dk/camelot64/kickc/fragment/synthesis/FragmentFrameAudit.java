package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Generate the storage cross-products independently of the archived fragment corpus.
 * Run with a directory and one or more TargetCpu names. The report covers the
 * enumerated signatures. Expression trees can have arbitrary depth. */
public final class FragmentFrameAudit {
    private final Map<String, Set<String>> frames = new LinkedHashMap<>();
    private final List<String> registers = new ArrayList<>(List.of("aa", "xx", "yy"));

    private void add(String family, String signature) {
        frames.computeIfAbsent(family, key -> new LinkedHashSet<>()).add(signature);
    }

    private List<String> operands(String type, int slot, boolean source) {
        var result = new ArrayList<String>();
        if (type.startsWith("vb"))
            for (String register : registers) result.add(type + register);
        result.add(type + "z" + slot);
        result.add(type + "m" + slot);
        if (source) result.add(type + "c" + slot);
        return result;
    }

    private void stack(String family, String type, String value, boolean writable) {
        String frame = "_stackidx" + type + "_vbuc4";
        add(family, "_stackpush" + type + "_=" + value);
        add(family, frame + "=" + value);
        if (writable) {
            add(family, value + "=_stackpull" + type + "_");
            add(family, value + "=" + frame);
        }
    }

    private void enumerate() {
        for (String object : List.of("vssz1", "vssm1")) {
            for (int n = 1; n <= 255; ++n)
                stack("struct.literal", "struct_" + n, object, true);
            for (String size : operands("vbu", 2, true))
                stack("struct.bound", "struct_" + size, object, true);
        }
        for (String base : List.of("c1", "z1", "m1")) {
            add("call.table", "call__deref_(_deref_qpr" + base + ")");
            for (String index : operands("vbu", 2, true)) {
                add("call.table", "call__deref_(qpr" + base + "_derefidx_" + index + ")");
                for (String size : operands("vbu", 3, true))
                    stack("struct.indexed", "struct_" + size, "pss" + base + "_derefidx_" + index, true);
                for (String type : List.of("vbs", "vws", "vds")) {
                    for (String dst : List.of("z3", "m3")) {
                        add("shift.indexed-count", type + dst + "=" + type + "m4_ror_pbu" + base + "_derefidx_" + index);
                        add("shift.indexed-input", type + dst + "=p" + type.substring(1) + base + "_derefidx_" + index + "_ror_vbum4");
                    }
                }
            }
        }
        for (String element : List.of("bu", "bs", "bo", "wu", "ws", "du", "ds", "ss", "pr", "vo"))
            for (String prefix : List.of("p", "q")) {
                String type = prefix + element;
                for (String src : operands(type, 2, true)) {
                    stack("stack.pointer", "ptr", src, !src.endsWith("c2"));
                    for (String dst : operands(type, 1, false)) add("pointer.copy", dst + "=" + src);
                }
            }

        for (String type : List.of("vbu", "vbs", "vbo", "vwu", "vws", "vdu", "vds")) {
            String field = switch (type) {
                case "vbu" -> "byte";
                case "vbs" -> "sbyte";
                case "vbo" -> "bool";
                case "vwu" -> "word";
                case "vws" -> "sword";
                case "vdu" -> "dword";
                case "vds" -> "sdword";
                default -> throw new AssertionError(type);
            };
            var destinations = operands(type, 1, false);
            var results = operands("vbo", 1, false);
            for (String src : operands(type, 2, true)) {
                stack("stack.scalar", field, src, !src.endsWith("c2"));
                for (String dst : destinations) {
                    add("copy", dst + "=" + src);
                    if (!type.equals("vbo")) {
                        for (String op : List.of("rol", "ror"))
                            for (String count : operands("vbu", 3, true))
                                add("shift", dst + "=" + src + "_" + op + "_" + count);
                        for (String op : List.of("plus", "minus", "band", "bor", "bxor"))
                            for (String rhs : operands(type, 3, true))
                                add("alu", dst + "=" + src + "_" + op + "_" + rhs);
                    }
                }
                for (String dst : results)
                    for (String op : List.of("bool", "not")) add("truth", dst + "=_" + op + "_" + src);
                for (String rhs : operands(type, 3, true))
                    for (String op : List.of("eq", "neq", "lt", "le", "gt", "ge")) {
                        String compare = src + "_" + op + "_" + rhs;
                        add("branch", compare + "_then_la1");
                        for (String dst : results) add("boolean", dst + "=" + compare);
                    }
            }
            for (String base : List.of("c2", "z2", "m2"))
                for (String index : operands("vbu", 3, true)) {
                    String address = "p" + type.substring(1) + base + "_derefidx_" + index;
                    stack("stack.indexed", field, address, true);
                    for (String dst : destinations) add("load.indexed", dst + "=" + address);
                    for (String src : operands(type, 1, true)) add("store.indexed", address + "=" + src);
                }
        }
        for (String type : List.of("pws", "pdu"))
            for (String base : List.of("c1", "z2", "m2"))
                for (String index : List.of("vbuaa", "vbuyy"))
                    for (String otherType : List.of("pws", "pdu"))
                        for (String other : List.of("c2", "z3", "m3"))
                            for (String offset : operands("vbu", 5, false))
                                for (String op : List.of("eq", "lt")) {
                                    String condition = type + base + "_derefidx_" + index + "_" + op + "_"
                                            + otherType + other + "_derefidx_" + offset;
                                    add("indexed.wide", condition + "_then_la1");
                                    add("indexed.wide", "vboaa=" + condition);
                                }
        for (String base : List.of("c1", "z1", "m1"))
            for (String other : List.of("c2", "z2", "m2"))
                for (String a : operands("vbu", 3, true))
                    for (String b : operands("vbu", 4, true)) {
                        add("indexed.projection", "pbu" + base + "_derefidx_" + a + "=_byte_pwu" + other + "_derefidx_" + b);
                        for (String op : List.of("lt", "ge"))
                            add("indexed.compare", a + "_" + op + "_pbu" + base
                                    + "_derefidx_(pbu" + other + "_derefidx_" + b + ")_then_la1");
                    }
    }

    private static String check(String name, TargetCpu cpu) {
        try {
            var signature = AsmFragmentSignature.parse(name);
            if (signature == null || !signature.getName().equals(name)) return "parse";
            if (AsmFragmentTableGenerator.generate(signature, cpu) != null) return null;
            var stats = FragmentAStarSolver.lastStats();
            if (stats == null) return "no-goal";
            return stats.budgetExhausted() ? "limit" : "no-solution";
        } catch (RuntimeException e) {
            return e.getClass().getSimpleName();
        }
    }

    @Test
    void storageCombinations() throws IOException {
        var args = new ArrayList<String>();
        args.add("target/fragment-verification/frames");
        String targets = System.getProperty("kickc.fragment.cpus", "MOS6502,CSG65CE02");
        if ("all".equals(targets)) {
            for (TargetCpu cpu : TargetCpu.values()) args.add(cpu.name());
        } else {
            for (String name : targets.split(",")) args.add(name.strip());
        }
        main(args.toArray(String[]::new));
    }

    public static void main(String[] args) throws IOException {
        if (args.length < 2) throw new IllegalArgumentException("Expected output directory and CPU names");
        Path directory = Files.createDirectories(Path.of(args[0]));
        int failures = 0;
        try (var summary = new PrintWriter(Files.newBufferedWriter(directory.resolve("summary.tsv")));
             var gaps = new PrintWriter(Files.newBufferedWriter(directory.resolve("gaps.tsv")))) {
            summary.println("cpu\tfamily\ttested\tfailed");
            gaps.println("cpu\tfamily\treason\tsignature");
            for (int i = 1; i < args.length; ++i) {
                var cpu = TargetCpu.valueOf(args[i]);
                var audit = new FragmentFrameAudit();
                if (cpu.getCpu65xx().hasRegisterZ()) audit.registers.add("zz");
                String corpus = System.getProperty("kickc.fragment.corpus");
                if (corpus == null) audit.enumerate();
                else for (String line : Files.readAllLines(Path.of(corpus))) audit.add("corpus", line);
                for (var entry : audit.frames.entrySet()) {
                    int missing = 0;
                    for (String name : entry.getValue()) {
                        String reason = check(name, cpu);
                        if (reason == null) continue;
                        missing++;
                        gaps.println(cpu + "\t" + entry.getKey() + "\t" + reason + "\t" + name);
                    }
                    failures += missing;
                    summary.println(cpu + "\t" + entry.getKey() + "\t" + entry.getValue().size() + "\t" + missing);
                    summary.flush();
                    gaps.flush();
                }
            }
        }
        if (failures != 0) throw new AssertionError(failures + " unsolved frames. See " + directory);
    }
}
