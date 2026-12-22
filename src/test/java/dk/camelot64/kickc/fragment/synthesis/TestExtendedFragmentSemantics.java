package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentClobber;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.TargetCpu;
import kickass.KickAssembler65CE02;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Snapshot of the non-mos6502-common ASM_MISMATCH rows from run 20261221-172616.
 * Evaluate each assembly independently against the signature, including both input carries.
 * Handwritten fragments are comparison data and do not define the expected result.
 */
class TestExtendedFragmentSemantics {
    private static final Path CASES = Path.of("src/test/resources/fragment/synthesis/extended-mismatches.csv");
    private static final Path OUT = Path.of("target/fragment-verification/extended");
    private static final int M1 = 0x3000, M2 = 0x3020, Z1 = 0x20, Z2 = 0x30, Z3 = 0x40;
    private static final int TABLE = 0x40f0, DEST = 0x5267, CONSTANT = 0x57;
    private static final int[] BYTES = IntStream.range(0, 256).toArray();
    private static final int[] WIDE = {0, 1, 2, 0x7f, 0x80, 0xff, 0x100, 0x7fff, 0x8000, 0xffff, 0x10000,
            0xffffff, 0x1000000, 0x12345678, 0x7fffffff, 0x80000000, 0x89abcdef, 0xfffffffe, -1};

    public static void main(String[] args) throws IOException {
        new TestExtendedFragmentSemantics().verifyExtendedFragments();
    }

    @Test
    void indexedZOperationsExtendTheHighByteAndPreserveInputs() throws IOException {
        var cpu = TargetCpu.getTargetCpu("csg65ce02", false);
        Files.createDirectories(OUT);
        for (String name : List.of("vwsm1=_sword_pbsz2_derefidx_vbuzz", "vwsm1=vwsm2_plus_pbuz3_derefidx_vbuzz")) {
            String manual = Files.readString(Path.of("src/main/fragment/csg65ce02-common", name + ".asm"));
            Result reference = check(cpu, name, name + "-reference", manual);
            Result generated = check(cpu, name, name + "-generated", null);
            assertEquals("PASS", reference.status(), reference::detail);
            assertEquals("PASS", generated.status(), generated::detail);
        }
    }

    @Test
    void verifyExtendedFragments() throws IOException {
        Files.createDirectories(OUT);
        List<String> rows = Files.readAllLines(CASES);
        List<String> failures = new ArrayList<>();
        try (var out = Files.newBufferedWriter(OUT.resolve("results.csv"))) {
            out.write(rows.get(0) + ",generated_status,generated_vectors,generated_failures,generated_bytes,"
                    + "generated_cycles,generated_first_failure,reference_status,reference_vectors,reference_failures,"
                    + "reference_bytes,reference_cycles,reference_first_failure\n");
            for (String line : rows.subList(1, rows.size())) {
                String[] fields = line.split(",");
                TargetCpu cpu = TargetCpu.getTargetCpu(fields[1], false);
                String signature = fields[3];
                String ref = Files.readString(Path.of("src/main/fragment", fields[2], signature + ".asm"));
                Result generated = check(cpu, signature, fields[0] + "-generated", null);
                Result reference = check(cpu, signature, fields[0] + "-reference", ref);
                out.write(line + "," + generated.csv() + "," + reference.csv() + "\n");
                out.flush();
                if (!generated.status.equals("PASS")) failures.add(signature + " " + generated.detail);
                if (reference.status.equals("ERROR")) failures.add(signature + " reference " + reference.detail);
            }
        }
        assertEquals(66, rows.size() - 1);
        assertTrue(failures.isEmpty(), () -> String.join("\n", failures));
    }

    record Result(String status, int vectors, int failures, int bytes, double cycles, String detail, String sample) {
        String csv() {
            return status + "," + vectors + "," + failures + "," + bytes + "," + cycles + ",\""
                    + detail.replace("\"", "\"\"").replaceAll("[\\r\\n]+", " ") + "\"";
        }
    }

    private static Result check(TargetCpu cpu, String signature, String name, String body) {
        return check(cpu, signature, name, body, OUT, null);
    }

    static Result check(TargetCpu cpu, String signature, String name, String body, Path output, AsmFragmentClobber expectedClobber) {
        int vectors = 0, failures = 0;
        String first = "", sample = "";
        try {
            if (body == null) {
                var template = AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(signature), cpu);
                if (template == null) throw new IllegalStateException("No generated template for " + signature);
                body = template.getBody();
                expectedClobber = template.getClobber();
            }
            ExtendedFragmentCpu machine = assemble(cpu, signature, name, body, output);
            if (expectedClobber != null)
                assertEquals(new AsmFragmentClobber(machine.nativeClobber()), expectedClobber, signature);
            String[] parts = signature.split("=|_then_");
            boolean branch = signature.endsWith("_then_la1");
            boolean pull = signature.startsWith("_stackpullpadding_");
            String expression = branch || pull ? parts[0] : parts[1];
            String dest = branch ? "branch" : pull ? "stack" : parts[0];
            int[] primary = (dest.startsWith("vw") || dest.startsWith("vd") || dest.startsWith("pvo"))
                    && (!expression.contains("_derefidx_") || expression.startsWith("vw")) ? WIDE : BYTES;
            int[] secondary = secondary(dest.startsWith("_deref_") ? dest : expression);
            byte[] baseline = new byte[machine.getMemory().length];
            for (int a : primary) {
                for (int b : secondary) {
                    for (int carry = 0; carry <= 1; carry++) {
                        machine.reset(carry);
                        int expected = prepare(machine, dest, expression, a, b);
                        System.arraycopy(machine.getMemory(), 0, baseline, 0, baseline.length);
                        boolean taken = machine.executeCheckingClobber();
                        int actual = branch ? (taken ? 1 : 0) : pull ? machine.getStackPointer() : result(machine, dest);
                        // Ignore the declared output, stack, scratch and the self-modifying code itself.
                        int changed = changedMemory(machine, baseline, dest, body.contains("!+ +"));
                        vectors++;
                        boolean unbalanced = !pull && machine.getStackPointer() != 0xff;
                        if (vectors == 1) sample = describe(a, b, carry, expected, actual);
                        if (actual != expected || changed >= 0 || unbalanced || (!branch && taken)) {
                            if (failures++ == 0) first = describe(a, b, carry, expected, actual)
                                    + (changed < 0 ? "" : " wrote=$" + Integer.toHexString(changed))
                                    + (unbalanced ? " unbalanced stack" : "");
                        }
                    }
                }
            }
            return new Result(failures == 0 ? "PASS" : "FAIL", vectors, failures, machine.size(), machine.estimatedCycles(), first, sample);
        } catch (Exception | AssertionError ex) {
            return new Result("ERROR", vectors, failures, 0, 0, ex.toString(), sample);
        }
    }

    private static String describe(int a, int b, int carry, int expected, int actual) {
        return "input=" + a + " second=" + b + " carry=" + carry + " expected=" + expected + " actual=" + actual;
    }

    private static boolean shiftBySelf(String expression) {
        return expression.equals("vbsxx_ror_vbuxx") || expression.equals("vbsyy_ror_vbuyy");
    }

    private static int[] secondary(String expression) {
        if (shiftBySelf(expression)) return new int[]{0};
        if (expression.contains("_plus_pbuz")) return BYTES;
        if (expression.contains("_ror_vbu")) return new int[]{0, 1, 2, 3, 4, 5, 6, 7};
        if (expression.contains("_plus_vdum2")) return WIDE;
        if (expression.contains("_derefidx_") || expression.contains("_band_")
                || expression.startsWith("vbuzz_") && (expression.contains("_eq_") || expression.endsWith("_vbum1")))
            return new int[]{0, 1, 15, 16, 0x7f, 0x80, 0xfe, 0xff};
        return new int[]{0};
    }

    private static int prepare(ExtendedFragmentCpu cpu, String dest, String expression, int a, int b) {
        cpu.write(M1, 4, 0x81f406d2);
        cpu.write(Z1, 4, 0xfa2e1567);
        if (dest.equals("stack")) {
            cpu.setStackPointer(a);
            return (a + Integer.parseInt(expression.substring("_stackpullpadding_".length()))) & 255;
        }
        if (dest.startsWith("_deref_")) {
            cpu.setY(b);
            cpu.setAccumulator(a);
            cpu.write(Z1, 2, TABLE);
            cpu.write(TABLE, 1, 0x55); // Y=$ff must read the second byte at TABLE+256.
            cpu.write(TABLE + b, 2, DEST);
            cpu.write(DEST, 1, ~a);
            cpu.write(0x5567, 1, ~a);
            return a;
        }
        if (expression.contains("_derefidx_")) {
            cpu.write(TABLE + b, 1, a);
            if (expression.contains("_derefidx_vbuzz")) {
                cpu.z = b;
                int pointer = expression.contains("z3_") ? Z3 : expression.contains("z1_") ? Z1 : Z2;
                cpu.write(pointer, 2, TABLE);
                if (expression.startsWith("_sword_")) return (byte) a & 0xffff;
                if (expression.startsWith("_word_")) return a;
                if (expression.endsWith("_rol_1")) return a << 1;
                // a is the other operand. Vary the table byte independently of it.
                int value = b ^ 0x95;
                cpu.write(TABLE + b, 1, value);
                if (expression.contains("_plus_")) {
                    cpu.write(expression.startsWith("vwsm1") ? M1 : M2, 2, a);
                    return (a + value) & 0xffff;
                }
                cpu.setAccumulator(a);
                if (expression.contains("_minus_")) return (value - a) & 255;
                if (expression.contains("_eq_")) return value == a ? 1 : 0;
                throw new IllegalArgumentException(expression);
            }
            cpu.setX(b);
            return a;
        }
        String[] parts = expression.replace("_neg__sbyte_", "_neg_").split("_");
        int left = operand(cpu, parts[0].isEmpty() ? parts[2] : parts[0], a);
        if (shiftBySelf(expression))
            return ((byte) a >> Math.min(7, a)) & 255;
        int right = parts.length == 3 && !parts[0].isEmpty() ? operand(cpu, parts[2], parts[0].endsWith("c1") ? a : b) : 0;
        int result = switch (parts.length == 1 ? "copy" : parts[1]) {
            case "copy" -> left;
            case "neg" -> -left;
            case "inc" -> left + 1;
            case "dec" -> left - 1;
            case "plus" -> left + right;
            case "minus" -> left - right;
            case "band" -> left & right;
            case "rol" -> left << right;
            case "ror" -> dest.startsWith("vbs") ? (byte) left >> right :
                    dest.startsWith("vds") ? left >> right : left >>> right;
            case "eq" -> left == right ? 1 : 0;
            case "gt" -> left > right ? 1 : 0;
            default -> throw new IllegalArgumentException(expression);
        };
        return result & (-1 >>> (32 - width(dest) * 8));
    }

    private static int operand(ExtendedFragmentCpu cpu, String operand, int input) {
        if (operand.length() == 1) return Integer.parseInt(operand);
        String location = operand.substring(3);
        if (location.equals("c1")) return CONSTANT;
        switch (location) {
            case "aa" -> cpu.setAccumulator(input);
            case "xx" -> cpu.setX(input);
            case "yy" -> cpu.setY(input);
            case "zz" -> cpu.z = input;
            default -> cpu.write(address(operand), width(operand), input);
        }
        return input;
    }

    private static int width(String operand) {
        if (operand.startsWith("vd")) return 4;
        if (operand.startsWith("vw") || operand.startsWith("pvo")) return 2;
        return 1;
    }

    private static int address(String operand) {
        if (operand.startsWith("_deref_")) return DEST;
        return switch (operand.substring(3)) {
            case "m1" -> M1;
            case "m2" -> M2;
            case "z1" -> Z1;
            case "z2" -> Z2;
            default -> -1;
        };
    }

    private static int result(ExtendedFragmentCpu cpu, String dest) {
        return switch (dest.substring(3)) {
            case "aa" -> cpu.getAccumulator();
            case "xx" -> cpu.getX();
            case "yy" -> cpu.getY();
            case "zz" -> cpu.z;
            default -> cpu.read(address(dest), width(dest));
        };
    }

    private static int changedMemory(ExtendedFragmentCpu cpu, byte[] baseline, String dest, boolean selfModifying) {
        byte[] memory = cpu.getMemory();
        int address = address(dest);
        if (address != -1) System.arraycopy(memory, address, baseline, address, width(dest));
        if (selfModifying) System.arraycopy(memory, ExtendedFragmentCpu.START, baseline, ExtendedFragmentCpu.START, cpu.size());
        if (dest.equals("stack")) return Arrays.mismatch(memory, baseline);
        int offset = Arrays.mismatch(memory, 0, 0xfc, baseline, 0, 0xfc);
        if (offset >= 0) return offset;
        offset = Arrays.mismatch(memory, 0x200, memory.length, baseline, 0x200, baseline.length);
        return offset < 0 ? -1 : offset + 0x200;
    }

    private static ExtendedFragmentCpu assemble(TargetCpu cpu, String signature, String name, String body, Path output) throws IOException {
        int c1 = signature.contains("pbuc1") || signature.contains("qbuc1") ? TABLE : CONSTANT;
        String source = ".cpu " + cpu.getAsmName() + "\n*=$1000\n" + body.replace("{m1}", Integer.toString(M1))
                .replace("{m2}", Integer.toString(M2)).replace("{z1}", Integer.toString(Z1))
                .replace("{z2}", Integer.toString(Z2)).replace("{z3}", Integer.toString(Z3)).replace("{c1}", Integer.toString(c1))
                .replace("{la1}", "branchTaken") + "\nbrk\nbranchTaken: brk\n";
        Path asm = Files.writeString(output.resolve(name + ".asm"), source).toAbsolutePath();
        Path prg = output.resolve(name + ".prg").toAbsolutePath();
        if (KickAssembler65CE02.main2(new String[]{asm.toString(), "-o", prg.toString()}) != 0)
            throw new IllegalArgumentException("Assembly failed for " + asm);
        return new ExtendedFragmentCpu(cpu, Files.readAllBytes(prg));
    }
}
