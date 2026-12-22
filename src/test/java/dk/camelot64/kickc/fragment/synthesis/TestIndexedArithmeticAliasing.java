package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAddresses;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAddresses.IndexRange;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.runtime.InProcess6502Runtime;
import kickass.KickAssembler65CE02;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

import static dk.camelot64.kickc.fragment.synthesis.SignatureInputs.address;
import static org.junit.jupiter.api.Assertions.*;

/** Extra layouts are local to these tests. The standard corpus keeps its original input profiles. */
class TestIndexedArithmeticAliasing {
    private static final Pattern POINTER = Pattern.compile("[pq][a-z]{2}c([1-6])");
    private static final int ORIGIN = 0x1000;

    @Test
    void mutablePointersCanOverlapTheirStorageOrEachOther(@TempDir Path output) throws IOException {
        verify(List.of(
                "pvoz1=_deref_qvoz1_plus_vbuaa",
                "pbuz1_derefidx_vbuyy=pbuz1_derefidx_vbuyy_plus_vbuaa",
                "pwsz1_derefidx_vbuyy=pwsz1_derefidx_vbuyy_plus_vbsm2",
                "pwsm1_derefidx_vbuyy=pwsm2_derefidx_vbuyy_minus_vwsm3",
                "pdsm1_derefidx_vbuyy=pdsm2_derefidx_vbuyy_plus_vdsm3",
                "pdsm1_derefidx_vbuyy=pdsm1_derefidx_vbuyy_minus_vdsm2",
                "vwuz1=pwuz1_derefidx_vbuyy_minus_vwum2",
                "vwum1=vwum1_plus_pwuz2_derefidx_vbuyy"
        ), output);
    }

    @Test
    void absoluteIndexesCarryOutOfZeroPage(@TempDir Path output) throws IOException {
        // A, X and Y can each hold the original index. With a $d0 base the last
        // word starts at $01ce, even when the assembler sees a byte-sized base.
        verify(List.of(
                "pwsc1_derefidx_vbuaa=pwsc1_derefidx_vbuaa_minus_vbuxx",
                "pwsc1_derefidx_vbuaa=pwsc1_derefidx_vbuaa_minus_vbuyy",
                "pwsc1_derefidx_vbuxx=pwsc1_derefidx_vbuxx_plus_pwsc2_derefidx_vbuxx",
                "pwsc1_derefidx_vbuyy=pwsc1_derefidx_vbuyy_minus_vbuaa",
                "pwuc1_derefidx_vbuyy=pwuc1_derefidx_vbuyy_plus_pwuc2_derefidx_vbuxx",
                "vdum1=vdum2_plus_pduc1_derefidx_vbuxx"
        ), output);
    }

    @Test
    void symbolicLayoutsPreserveHighBytesAndStoredIndices(@TempDir Path output) throws IOException {
        var names = List.of(
                "vwum1=pwuc1_derefidx_vbuxx_plus_vbuaa",
                "vwum1=pwuc1_derefidx_vbuyy_plus_vbuaa",
                "pvom1=qvoc1_derefidx_vbuxx_plus_vbuc2",
                "pwuc1_derefidx_vbum1=pwuc1_derefidx_vbum1_plus_vwum2",
                "pduc1_derefidx_vbum1=pduc1_derefidx_vbum1_plus_pduc2_derefidx_vbum1",
                "pwuc1_derefidx_vbuyy=pwuc1_derefidx_vbuyy_plus_pwuc2_derefidx_vbuxx"
        );
        int relative = verify(names, output.resolve("relative"), IndexedArithmeticAudit.Mode.RELATIVE::facts);
        int symbolic = verify(names, output.resolve("symbolic"), IndexedArithmeticAudit.Mode.SYMBOLIC::facts);
        assertEquals(relative, symbolic);
    }

    @Test
    void partiallyOverlappingAbsoluteAddressesAndLiveRegisters(@TempDir Path output) throws IOException {
        verify(List.of(
                "pduc1_derefidx_vbuaa=pduc1_derefidx_vbuaa_plus_pduc2_derefidx_vbuaa",
                "pduc1_derefidx_vbum1=pduc1_derefidx_vbum1_plus_pduc2_derefidx_vbum1",
                "pduc1_derefidx_vbuxx=pduc1_derefidx_vbuxx_plus_vdum1",
                "pduc1_derefidx_vbuyy=pduc1_derefidx_vbuyy_plus_pduc2_derefidx_vbuyy",
                "pwuc1_derefidx_vbuxx=pwuc1_derefidx_vbuxx_minus_vwum1",
                "pwuc1_derefidx_vbuxx=pwuc1_derefidx_vbuxx_plus_vwuz1",
                "pwuc1_derefidx_vbuxx=pwuc1_derefidx_vbuxx_minus_vwuz1",
                "pwsc1_derefidx_vbuxx=pwsc1_derefidx_vbuxx_plus_pbsc2_derefidx_vbuyy",
                "vwsm1=pwsc1_derefidx_vbuyy_minus_pwsc2_derefidx_vbuxx",
                "vwum1=pwuc1_derefidx_vbuxx_plus_pwuc2_derefidx_vbuyy"
        ), output);
    }

    /** Alias the original storage or shift to either side. Absolute layouts include
     * a page boundary and a named input reached with the first or last index. */
    private record Layout(int base, int delta, int stride) {
        private static final Pattern DIRECT = Pattern.compile("[vpq][a-z]{2}([zm][1-6])");
        private static final Pattern INDEX = Pattern.compile("derefidx_vb[us](xx|yy|aa|[zm][1-6])");

        static List<Layout> forSignature(AsmFragmentSignature signature, Map<String, IndexRange> offsets) {
            String name = signature.getName();
            int stride = AliasScenario.hasWordPair(signature) ? 2 : 1;
            var bases = new LinkedHashSet<>(List.of(0x70ff));
            if (POINTER.matcher(name).find()) {
                if (name.contains("_derefidx_")) bases.add(0xd0);
                var target = DIRECT.matcher(name);
                while (target.find()) {
                    int base = address(target.group(1));
                    bases.add(base);
                    if (base > 255) {
                        bases.add(base - (256 - stride));
                        for (var range : offsets.values()) bases.add(base - range.max() / stride * stride);
                    }
                }
            }
            var layouts = new ArrayList<Layout>();
            for (int base : bases) for (int delta = -1; delta <= 1; delta++) layouts.add(new Layout(base, delta, stride));
            return layouts;
        }

        // Skip any layout whose relocation could hit scratch at $fc..$ff.
        boolean safe(SignatureInputs inputs) {
            if (base > 255) return true;
            var indices = INDEX.matcher(inputs.signature);
            while (indices.find()) {
                int index = switch (indices.group(1)) {
                    case "xx" -> inputs.x;
                    case "yy" -> inputs.y;
                    case "aa" -> inputs.a;
                    default -> inputs.before[address(indices.group(1))] & 255;
                };
                int first = base + index;
                if (first + 3 + stride >= 0xfc && first - stride < 0x100) return false;
            }
            return true;
        }

        /** Only addresses known at assembly time. In particular a pointer stored in
         * m1 contributes the address of m1, never the address it points to. */
        FragmentAddresses locations(String name) {
            var addresses = new HashMap<String, Integer>();
            var direct = DIRECT.matcher(name);
            while (direct.find()) addresses.put(direct.group(1), address(direct.group(1)));
            var slots = POINTER.matcher(name);
            int first = -1;
            while (slots.find()) {
                int slot = Integer.parseInt(slots.group(1));
                if (first < 0) first = slot;
                int displacement = slot == first ? delta * stride : 0;
                addresses.put("c" + slot, base + displacement);
            }
            return new FragmentAddresses(addresses);
        }
    }

    private record Fixture(String name, AsmFragmentSignature parsed, AsmFragmentTemplate template,
                           AliasScenario relocation, Layout layout, FragmentAddresses locations,
                           Map<String, IndexRange> offsets) {
        SignatureInputs inputs(int sample, int carry) {
            SignatureInputs inputs = new SignatureInputs(parsed, 2, sample, carry, offsets);
            locations.bases().forEach((key, pointer) -> {
                if (key.startsWith("c")) inputs.bindPointer(key.charAt(1) - '0', pointer);
            });
            if (relocation != null) relocation.relocate(inputs, layout.delta);
            return inputs;
        }
    }

    /** The same absolute binding is used for assembly and every execution of that assembled body. */
    static void verify(List<String> names, Path dir) throws IOException {
        verify(names, dir.resolve("unknown"), false);
        verify(names, dir.resolve("known"), true);
    }

    static void verify(List<String> names, Path dir, boolean provideAddresses) throws IOException {
        verify(names, dir, locations -> provideAddresses ? locations : FragmentAddresses.UNKNOWN);
    }

    /** Keep the addresses used for assembly independent of the facts available to the solver. */
    static int verify(List<String> names, Path dir, UnaryOperator<FragmentAddresses> factsFor) throws IOException {
        var fixtures = new ArrayList<Fixture>();
        for (String name : names) {
            var parsed = AsmFragmentSignature.parse(name);
            var templates = new HashMap<FragmentAddresses, AsmFragmentTemplate>();
            var relocations = AliasScenario.forAssignment(name);
            var offsets = FragmentIndexRanges.scaledOffsets(parsed);
            for (Layout layout : Layout.forSignature(parsed, offsets)) {
                var locations = layout.locations(name);
                var facts = factsFor.apply(locations);
                var template = templates.computeIfAbsent(facts, key -> key.equals(FragmentAddresses.UNKNOWN)
                        ? AsmFragmentTableGenerator.generate(parsed, TargetCpu.MOS6502)
                        : AsmFragmentTableGenerator.generate(parsed, TargetCpu.MOS6502, key));
                assertNotNull(template, name);
                if (relocations.isEmpty()) fixtures.add(new Fixture(name, parsed, template, null, layout, locations, offsets));
                for (var move : relocations) fixtures.add(new Fixture(name, parsed, template, move, layout, locations, offsets));
            }
        }
        List<String> failures = new ArrayList<>();
        int count = 0;
        for (int i = 0; i < fixtures.size(); i += 96)
            count += batch(fixtures.subList(i, Math.min(i + 96, fixtures.size())), dir, i, failures);
        System.out.println("Indexed arithmetic " + dir.getFileName() + " " + count + " executions for " + names.size() + " signatures");
        if (!failures.isEmpty()) {
            Files.write(dir.resolve("failures.txt"), failures);
            fail(String.join("\n", failures));
        }
        return count;
    }

    private static int batch(List<Fixture> fixtures, Path output, int id, List<String> failures) throws IOException {
        StringBuilder text = new StringBuilder("*=$1000\n");
        for (int i = 0; i < fixtures.size(); i++) text.append(".word f").append(i).append(", f").append(i).append(".end\n");
        for (int i = 0; i < fixtures.size(); i++) {
            var f = fixtures.get(i);
            text.append("f").append(i).append(": {\n// ").append(f.name).append('\n')
                    .append(f.inputs(0, 0).bind(f.template.getBody())).append("\nend:\nbrk\n}\n");
        }
        Path base = Files.createDirectories(output).toAbsolutePath();
        Path source = Files.writeString(base.resolve("indexed-" + id + ".asm"), text);
        Path binary = base.resolve("indexed-" + id + ".prg");
        assertEquals(0, KickAssembler65CE02.main2(new String[]{source.toString(), "-o", binary.toString()}));
        byte[] image = Files.readAllBytes(binary);
        assertTrue(image.length + ORIGIN < 0x6000);
        var cpu = new InProcess6502Runtime();
        int count = 0;
        for (int i = 0; i < fixtures.size(); i++) {
            var f = fixtures.get(i);
            int start = word(image, 2 + i * 4), end = word(image, 4 + i * 4);
            var writes = f.template.getClobber();
            int before = count;
            for (int n = 0; n < 32; n++) {
                int sample = n / 2;
                var in = f.inputs(sample, n % 2);
                if (!f.layout.safe(in)) continue;
                in.evaluate(f.parsed);
                cpu.resetTo(start);
                System.arraycopy(in.before, 0, cpu.getMemory(), 0, in.before.length);
                System.arraycopy(image, 2, cpu.getMemory(), ORIGIN, image.length - 2);
                cpu.setAccumulator(in.a);
                cpu.setX(in.x);
                cpu.setY(in.y);
                cpu.setStatus(in.status);
                var run = cpu.runUntilStop(1000);
                count++;
                String error = in.check(cpu.getMemory());
                // The shared corpus leaves the stack page unchecked. Our $d0 layouts
                // reach up to $01d3, well below the top of the stack at $01ff.
                if (f.layout.base <= 255) {
                    int offset = Arrays.mismatch(in.expected, 0x100, 0x1e0, cpu.getMemory(), 0x100, 0x1e0);
                    if (offset >= 0) {
                        int addr = 0x100 + offset;
                        error = String.format("memory $%04x expected $%02x got $%02x", addr,
                                in.expected[addr], cpu.getMemory()[addr]);
                    }
                }
                if (run.stopReason() != InProcess6502Runtime.StopReason.BRK || cpu.getProgramCounter() != end + 1)
                    error = "Unexpected control flow";
                else if (cpu.getStackPointer() != 255) error = "Unbalanced stack";
                else if ("aa".equals(in.result) && cpu.getAccumulator() != in.value) error = "Incorrect A result";
                else if ("xx".equals(in.result) && cpu.getX() != in.value) error = "Incorrect X result";
                else if ("yy".equals(in.result) && cpu.getY() != in.value) error = "Incorrect Y result";
                else if (!writes.isClobberA() && cpu.getAccumulator() != in.a) error = "Undeclared A clobber";
                else if (!writes.isClobberX() && cpu.getX() != in.x) error = "Undeclared X clobber";
                else if (!writes.isClobberY() && cpu.getY() != in.y) error = "Undeclared Y clobber";
                if (error != null) {
                    failures.add(f.name + " " + f.layout + " " + in.describe() + " " + error);
                    break;
                }
            }
            assertTrue(count > before, f.name + " " + f.layout);
        }
        return count;
    }

    private static int word(byte[] bytes, int position) {
        return (bytes[position] & 255) | ((bytes[position + 1] & 255) << 8);
    }
}
