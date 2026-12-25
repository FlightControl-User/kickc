package kickc.fragment.synthesis;

import kickc.TmpDirManager;
import kickc.fragment.signature.AsmFragmentSignature;
import kickc.fragment.signature.AsmFragmentSignatureExpr;
import kickc.model.TargetCpu;
import kickc.model.statements.StatementSource;
import kickc.model.values.ConstantInteger;
import kickc.parser.AsmParser;
import kickc.runtime.InProcess6502Runtime;
import kickc.runtime.RuntimeCpu;
import kickass.KickAssembler65CE02;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;

import static kickc.model.TargetCpu.*;
import static org.junit.jupiter.api.Assertions.*;

/** The stack ABI is the oracle. No reference fragments or archived reports are needed. */
class TestStackRules {
    private static final Path OUTPUT = Path.of("target/fragment-verification/stack");
    private static final int MEMORY = 0x600, POINTER = 0x6000, OFFSET = 254;
    private static final int[] DATA = {0x81, 0xa7, 0x44, 0xb6};
    private static final int[] STACK_POINTERS = {0, 1, 0x7d, 0xfe, 0xff};

    @ParameterizedTest
    @ValueSource(ints = {10, 11})
    void classicStructStackCalls(int number, @TempDir Path output) throws IOException {
        if (TmpDirManager.MANAGER == null) TmpDirManager.init(Files.createDirectories(OUTPUT));
        Path source = Path.of("src/test/kc/compiler/stack-calls/procedure-callingconvention-stack-" + number + ".c");
        var program = FragmentCompilation.compile(output, source, "c64", true);
        assertEquals("c64", program.getTargetPlatform().getName());
        assertFalse(program.isWarnFragmentMissing());

        // Check the returned struct and the by-value argument to print(), including the nested Point.
        byte[] ram = FragmentCompilation.run(output.resolve("rt"), source, null);
        int pos = 0x400;
        for (int i = 0; i < 5; i++) {
            assertEquals(i, ram[pos++]);
            assertEquals(i / 2, ram[pos++]);
            if (number == 11) {
                assertEquals(i + 1, ram[pos++]);
                assertEquals(i * 2, ram[pos++]);
                assertEquals(' ', ram[pos++]);
            }
        }
    }

    private record Sample(String signature, int bytes, int valueBytes, TargetCpu cpu, int offset) {
        Sample(String signature, int bytes, int valueBytes, TargetCpu cpu) { this(signature, bytes, valueBytes, cpu, OFFSET); }
        Sample(String signature, int bytes, int valueBytes) { this(signature, bytes, valueBytes, MOS6502); }
        Sample(String signature, int bytes) { this(signature, bytes, bytes); }

        boolean push() { return signature.startsWith("_stackpush"); }
        boolean pull() { return signature.contains("_stackpull"); }
        boolean store() { return signature.startsWith("_stackidx"); }
        boolean padding() { return signature.contains("padding"); }
        boolean indexedValue() { return signature.contains("derefidx"); }

        // Distinct bytes across an entire stack page expose reversed or repeated chunks.
        int data(int i) { return signature.contains("struct") ? (0x81 + 37 * i) & 255 : DATA[i % DATA.length]; }

        String assembly() {
            var parsed = AsmFragmentSignature.parse(signature);
            assertNotNull(parsed, signature);
            var template = AsmFragmentTableGenerator.generate(parsed, cpu);
            assertNotNull(template, signature);
            String body = template.render(0xff);
            AsmParser.parseAsm(body, new StatementSource(signature, 1, 1, body, -1, -1));
            String c1 = signature.contains("struct_vbuc1") ? Integer.toString(bytes)
                    : signature.contains("c1_derefidx") ? "$6000" : !push() ? Integer.toString(offset)
                    : signature.endsWith("vbsc1") ? "-127" : "$b644a781";
            String c2 = signature.endsWith("vdsc2") ? "$b644a781" : Integer.toString(offset);
            return body.replace("{m1}", "$600").replace("{z1}", "$20")
                    .replace("{m2}", "$500").replace("{z2}", "$10")
                    .replace("{c1}", c1).replace("{c2}", c2);
        }

        void execute(InProcess6502Runtime cpu, int address, int sp) {
            if (cpu instanceof ExtendedFragmentCpu extended) {
                extended.reset(0x21);
                extended.setZ(bytes);
            } else cpu.resetTo(address);
            cpu.setStackPointer(sp);
            cpu.setStatus(0x21);
            cpu.setAccumulator(signature.contains("derefidx_vbuaa") ? 255 : signature.contains("struct_vbuaa") ? bytes : DATA[0]);
            cpu.setX(signature.contains("derefidx_vbuxx") ? 255 : signature.contains("struct_vbuxx") ? bytes : 0x4a);
            cpu.setY(signature.endsWith("vboyy") ? DATA[0] : signature.contains("struct_vbuyy") ? bytes : 255);
            byte[] ram = cpu.getMemory();
            Arrays.fill(ram, 0, 0x800, (byte) 0x5a);
            if (signature.contains("struct_vbuz2")) ram[0x10] = (byte) bytes;
            if (signature.contains("struct_vbum2")) ram[0x500] = (byte) bytes;
            int first = push() ? sp - bytes + 1 : pull() ? sp + 1 : sp + 3 + offset;
            int base = indexedValue() ? POINTER + 255
                    : signature.endsWith("vbuz1") || signature.contains("vssz1") ? 0x20 : MEMORY;
            if (indexedValue()) {
                if (!signature.contains("c1_derefidx")) {
                    int pointer = signature.contains("z1_derefidx") ? 0x20 : MEMORY;
                    ram[pointer] = (byte) POINTER;
                    ram[pointer + 1] = (byte) (POINTER >>> 8);
                }
                if (signature.contains("derefidx_vbum1")) ram[MEMORY] = (byte) 255;
                if (signature.contains("derefidx_vbum2")) ram[0x500] = (byte) 255;
                if (signature.contains("derefidx_vbuz2")) ram[0x10] = (byte) 255;
            }
            for (int i = 0; i < valueBytes; i++) ram[base + i] = (byte) data(i);
            // Poison the bytes above a narrow source. Widening must not read them.
            ram[base + valueBytes] = 0x55;
            if (!push() && !store() && !padding()) {
                for (int i = 0; i < bytes; i++) ram[0x100 + ((first + i) & 255)] = (byte) data(i);
                Arrays.fill(ram, base, base + valueBytes, (byte) 0xcc);
            }
            byte[] expected = indexedValue() ? ram.clone() : Arrays.copyOf(ram, 0x800);
            if (!padding()) {
                boolean negative = signature.endsWith("vbsc1") || signature.endsWith("_stackpullsbyte_");
                for (int i = 0; i < Math.max(bytes, valueBytes); i++) {
                    int data = i < Math.min(bytes, valueBytes) ? data(i) : negative ? 255 : 0;
                    if (push() || store()) expected[0x100 + ((first + i) & 255)] = (byte) data;
                    else if (indexedValue() || signature.contains("m1=") || signature.startsWith("vssz1="))
                        expected[base + i] = (byte) data;
                }
            }
            if (cpu instanceof ExtendedFragmentCpu extended) assertFalse(extended.execute(), signature);
            else assertEquals(InProcess6502Runtime.StopReason.BRK, cpu.runUntilStop(5000).stopReason(), signature);
            int delta = push() ? -bytes : pull() ? bytes : 0;
            assertEquals((sp + delta) & 255, cpu.getStackPointer(), signature);
            if (!indexedValue() && signature.contains("aa=")) assertEquals(DATA[0], cpu.getAccumulator(), signature);
            if (!indexedValue() && signature.contains("yy=")) assertEquals(DATA[0], cpu.getY(), signature);
            if (push() && padding()) {
                for (int i = 0; i < bytes; i++) {
                    int slot = 0x100 + ((first + i) & 255);
                    expected[slot] = ram[slot]; // Reserved bytes have no specified contents.
                }
            }
            // Only ABI scratch may change while preserving an address or runtime byte count.
            if (indexedValue() || signature.matches(".*struct_vbu(aa|xx|yy|zz|z2|m2)_.*"))
                System.arraycopy(ram, 0xfc, expected, 0xfc, 4);
            assertArrayEquals(expected, indexedValue() ? ram : Arrays.copyOf(ram, expected.length),
                    signature + " size=" + bytes + " offset=" + offset + " SP=" + sp);
        }
    }

    private static void transfers(List<Sample> samples, String type, String variable, int width) {
        boolean firstConstantBound = type.equals("struct_vbuc1") || variable.contains("c1_derefidx");
        String slot = "_stackidx" + type + (firstConstantBound ? "_vbuc2" : "_vbuc1");
        samples.add(new Sample(slot + "=" + variable, width));
        samples.add(new Sample(variable + "=" + slot, width));
        samples.add(new Sample(variable + "=_stackpull" + type + "_", width));
        samples.add(new Sample("_stackpush" + type + "_=" + (type.equals("ptr") ? "vwum1" : variable), width));
    }

    private static void sizedStructures(List<Sample> samples, int size) {
        samples.add(new Sample("_stackidxstruct_vbuc1_vbuc2=vssm1", size));
        samples.add(new Sample("vssm1=_stackidxstruct_vbuc1_vbuc2", size));
        samples.add(new Sample("vssm1=_stackpullstruct_vbuc1_", size));
        samples.add(new Sample("_stackpushstruct_vbuyy_=vssm1", size));
    }

    @Test
    void stackCorpus() throws IOException {
        var samples = new ArrayList<Sample>();
        transfers(samples, "byte", "vbuaa", 1);
        transfers(samples, "sbyte", "vbsaa", 1);
        transfers(samples, "word", "vwum1", 2);
        transfers(samples, "sword", "vwsm1", 2);
        transfers(samples, "dword", "vdum1", 4);
        transfers(samples, "sdword", "vdsm1", 4);
        transfers(samples, "ptr", "pvom1", 2);
        for (int i = 1; i <= 4; i++) transfers(samples, "struct_" + i, "vssm1", i);
        sizedStructures(samples, 7);
        samples.add(new Sample("_stackidxsdword_vbuc1=vdsc2", 4));
        samples.add(new Sample("vbsyy=_stackidxsbyte_vbuc1", 1));
        samples.add(new Sample("vdum1=_stackpullword_", 2, 4));
        samples.add(new Sample("vwum1=_stackpullbyte_", 1, 2));
        for (String source : List.of("_word_vbum1", "_word_vbuz1", "vbuaa", "vbuc1"))
            samples.add(new Sample("_stackpushword_=" + source, 2, 1));
        samples.add(new Sample("_stackpushword_=pwuc1_derefidx_vbuyy", 2));
        samples.add(new Sample("_stackpushword_=vwuc1", 2));
        samples.add(new Sample("_stackpushptr_=vwuc1", 2));
        samples.add(new Sample("_stackpushsword_=vbsc1", 2, 1));
        samples.add(new Sample("_stackpushsword_=vwsc1", 2));
        samples.add(new Sample("_stackpushsdword_=vdsc1", 4));
        samples.add(new Sample("_stackpushdword_=vduc1", 4));
        samples.add(new Sample("_stackpushdword_=vwum1", 4, 2));
        samples.add(new Sample("_stackpushdword_=_dword_pwuc1_derefidx_vbum1", 4, 2));
        for (int i = 1; i <= 4; i++) samples.add(new Sample("_stackpushpadding_" + i, i));
        for (int i = 1; i <= 14; i++) if (i != 13) samples.add(new Sample("_stackpullpadding_" + i, i));
        for (int i = 3; i <= 8; i++) samples.add(new Sample("_stackpullpadding_" + i, i, i, MOS6502X));
        for (String source : List.of("vboaa", "vbom1", "vboyy"))
            samples.add(new Sample("_stackidxbool_vbuc1=" + source, 1));
        for (String dst : List.of("vboaa", "vbom1"))
            samples.add(new Sample(dst + "=_stackpullbool_", 1));
        assertEquals(93, samples.size());
        for (int i : new int[]{10, 11, 12, 14})
            samples.add(new Sample("_stackpullpadding_$" + Integer.toHexString(i), i));

        sizedStructures(samples, 0);
        sizedStructures(samples, 255);
        samples.add(new Sample("vwsm1=_stackpullsbyte_", 1, 2));
        samples.add(new Sample("_stackpushpadding_19", 19));
        runSamples("stack", samples);
    }

    @Test
    void indexedStackTransfersCrossPage() throws IOException {
        var samples = new ArrayList<Sample>();
        // The byte index is 255. Byte 1 must land at $6100, without wrapping to $6000.
        for (String pointer : List.of("pssz1", "pssm1", "pssc1"))
            for (String index : List.of("vbuaa", "vbuxx", "vbuyy", "vbuz2", "vbum2"))
                transfers(samples, "struct_7", pointer + "_derefidx_" + index, 7);
        // Address calculation consumes A before the count is needed in the copy loop.
        transfers(samples, "struct_vbuaa", "pssm1_derefidx_vbuxx", 9);
        samples.add(new Sample("pwuz1_derefidx_vbuxx=_stackpullword_", 2));
        samples.add(new Sample("_stackidxword_vbuc1=pwum1_derefidx_vbuz2", 2, 2, MOS6502, 7));
        runSamples("stack-indexed", samples);
    }

    @Test
    void structSizesAndStorage() throws IOException {
        var samples = new ArrayList<Sample>();
        for (String value : List.of("vssz1", "vssm1")) {
            // Keep the object below the standalone fixture's explicit scratch region.
            int largeSize = value.equals("vssz1") ? 193 : 255;
            for (int size : new int[]{1, 2, 3, 4, 5, 17, 99, 100, largeSize})
                transfers(samples, "struct_" + size, value, size);
            for (String count : List.of("vbuc1", "vbuaa", "vbuxx", "vbuyy", "vbuz2", "vbum2"))
                for (int size : new int[]{0, 7, largeSize})
                    transfers(samples, "struct_" + count, value, size);
        }
        // SP+3+254 wraps to SP+1, the same address as a pull. Check other frame slots too.
        for (Sample sample : List.copyOf(samples)) {
            if (sample.push() || sample.pull()) continue;
            int offset = sample.bytes <= 4 ? 0 : 7;
            samples.add(new Sample(sample.signature, sample.bytes, sample.valueBytes, sample.cpu, offset));
        }
        runSamples("struct", samples);
    }

    @ParameterizedTest
    @EnumSource(value = TargetCpu.class, names = {"CSG65CE02", "MEGA45GS02"})
    void structSizeInZ(TargetCpu target) throws IOException {
        var samples = new ArrayList<Sample>();
        for (String value : List.of("vssz1", "vssm1"))
            transfers(samples, "struct_vbuzz", value, 7);
        for (Sample sample : samples) {
            var nativeSample = new Sample(sample.signature, sample.bytes, sample.valueBytes, target, 7);
            String asm = ".cpu " + target.getAsmName() + "\n*=$1000\n" + nativeSample.assembly() + "\nbrk\nbrk\n";
            byte[] binary = assemble(target.getName() + "-" + sample.signature, asm);
            var cpu = new ExtendedFragmentCpu(target, binary);
            for (int sp : STACK_POINTERS) nativeSample.execute(cpu, ExtendedFragmentCpu.START, sp);
        }
    }

    private static byte[] assemble(String name, String asm) throws IOException {
        Path out = Files.createDirectories(OUTPUT).toAbsolutePath();
        Path source = Files.writeString(out.resolve(name + ".asm"), asm);
        Path output = out.resolve(name + ".prg");
        assertEquals(0, KickAssembler65CE02.main2(new String[]{source.toString(), "-o", output.toString()}), name);
        return Files.readAllBytes(output);
    }

    private static void runSamples(String name, List<Sample> samples) throws IOException {
        StringBuilder text = new StringBuilder("*=$1000\n");
        for (int i = 0; i < samples.size(); i++) text.append(".word f").append(i).append('\n');
        for (int i = 0; i < samples.size(); i++)
            text.append("f").append(i).append(": {\n").append(samples.get(i).assembly()).append("\nbrk\n}\n");
        byte[] binary = assemble(name, text.toString());
        // The corpus mixes standard 6502 samples with 6502X instructions such as AXS.
        var machines = new EnumMap<TargetCpu, InProcess6502Runtime>(TargetCpu.class);
        for (int i = 0; i < samples.size(); i++) {
            var sample = samples.get(i);
            var cpu = machines.computeIfAbsent(sample.cpu(), target -> {
                var machine = new InProcess6502Runtime(RuntimeCpu.parse(target.getName()));
                System.arraycopy(binary, 2, machine.getMemory(), 0x1000, binary.length - 2);
                return machine;
            });
            int entry = (binary[2 + 2 * i] & 255) | ((binary[3 + 2 * i] & 255) << 8);
            for (int sp : STACK_POINTERS) sample.execute(cpu, entry, sp);
        }
    }

    @Test
    void rejectIncompatibleAccesses() {
        for (String name : List.of("_stackidxbyte_vbum1=vbuaa", "_stackpushbyte_=vwum1",
                "_stackpushstruct_2_=vwum1", "vbuaa=_stackpullword_", "vbuc1=_stackpullbyte_",
                "_stackpushstruct_1_=vssaa", "vssxx=_stackpullstruct_2_", "_stackpushpadding_0",
                "_stackpushstruct_256_=vssm1", "vssz1=_stackpullstruct_256_",
                "_stackidxstruct_256_vbuc1=vssm1", "vssz1=_stackidxstruct_256_vbuc1"))
            assertNull(AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(name), MOS6502), name);
        assertNull(AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse("_stackpullpadding_256"), MOS6502));
        var oversized = new AsmFragmentSignature.ExprSideEffect(
                new AsmFragmentSignatureExpr.StackPullPadding(new ConstantInteger(256L)));
        assertNull(AsmFragmentTableGenerator.generate(oversized, MOS6502));
    }
}
