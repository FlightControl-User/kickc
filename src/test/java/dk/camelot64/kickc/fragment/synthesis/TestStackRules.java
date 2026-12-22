package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.statements.StatementSource;
import dk.camelot64.kickc.model.values.ConstantInteger;
import dk.camelot64.kickc.parser.AsmParser;
import dk.camelot64.kickc.runtime.InProcess6502Runtime;
import kickass.KickAssembler65CE02;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static dk.camelot64.kickc.model.TargetCpu.*;
import static org.junit.jupiter.api.Assertions.*;

/** The stack ABI is the oracle. No reference fragments or archived reports are needed. */
class TestStackRules {
    private static final int MEMORY = 0x600, POINTER = 0x6000, OFFSET = 254;
    private static final int[] DATA = {0x81, 0xa7, 0x44, 0xb6};

    private record Sample(String signature, int bytes, int valueBytes, TargetCpu cpu) {
        Sample(String signature, int bytes, int valueBytes) { this(signature, bytes, valueBytes, MOS6502); }
        Sample(String signature, int bytes) { this(signature, bytes, bytes); }

        boolean push() { return signature.startsWith("_stackpush"); }
        boolean pull() { return signature.contains("_stackpull"); }
        boolean store() { return signature.startsWith("_stackidx"); }
        boolean padding() { return signature.contains("padding"); }

        String assembly() {
            var parsed = AsmFragmentSignature.parse(signature);
            assertNotNull(parsed, signature);
            var template = AsmFragmentTableGenerator.generate(parsed, cpu);
            assertNotNull(template, signature);
            String body = template.getBody();
            AsmParser.parseAsm(body, new StatementSource(signature, 1, 1, body, -1, -1));
            String c1 = signature.contains("struct") && signature.contains("struct_vbuc") ? Integer.toString(bytes)
                    : signature.contains("derefidx") ? "$6000" : !push() ? Integer.toString(OFFSET)
                    : signature.endsWith("vbsc1") ? "-127" : "$b644a781";
            String c2 = signature.endsWith("vdsc2") ? "$b644a781" : Integer.toString(OFFSET);
            return body.replace("{m1}", "$600").replace("{z1}", "$20")
                    .replace("{c1}", c1).replace("{c2}", c2);
        }

        void execute(InProcess6502Runtime cpu, int address, int sp) {
            cpu.resetTo(address);
            cpu.setStackPointer(sp);
            cpu.setStatus(0x21);
            cpu.setAccumulator(DATA[0]);
            cpu.setY(signature.endsWith("vboyy") ? DATA[0] : signature.contains("struct_vbuyy") ? bytes : 255);
            byte[] ram = cpu.getMemory();
            Arrays.fill(ram, 0, 0x800, (byte) 0x5a);
            int first = push() ? sp - bytes + 1 : pull() ? sp + 1 : sp + 3 + OFFSET;
            int base = signature.contains("derefidx") ? POINTER + 255 : signature.endsWith("vbuz1") ? 0x20 : MEMORY;
            if (signature.endsWith("derefidx_vbum1")) ram[MEMORY] = (byte) 255;
            for (int i = 0; i < valueBytes; i++) ram[base + i] = (byte) DATA[i % DATA.length];
            // Poison the bytes above a narrow source. Widening must not read them.
            ram[base + valueBytes] = 0x55;
            if (!push() && !store() && !padding()) {
                for (int i = 0; i < bytes; i++) ram[0x100 + ((first + i) & 255)] = (byte) DATA[i % DATA.length];
                Arrays.fill(ram, MEMORY, MEMORY + valueBytes, (byte) 0xcc);
            }
            byte[] expected = Arrays.copyOf(ram, 0x800);
            if (!padding()) {
                boolean negative = signature.endsWith("vbsc1") || signature.endsWith("_stackpullsbyte_");
                for (int i = 0; i < Math.max(bytes, valueBytes); i++) {
                    int data = i < Math.min(bytes, valueBytes) ? DATA[i % DATA.length] : negative ? 255 : 0;
                    if (push() || store()) expected[0x100 + ((first + i) & 255)] = (byte) data;
                    else if (signature.contains("m1=")) expected[MEMORY + i] = (byte) data;
                }
            }
            assertEquals(InProcess6502Runtime.StopReason.BRK, cpu.runUntilStop(5000).stopReason(), signature);
            int delta = push() ? -bytes : pull() ? bytes : 0;
            assertEquals((sp + delta) & 255, cpu.getStackPointer(), signature);
            if (signature.contains("aa=")) assertEquals(DATA[0], cpu.getAccumulator(), signature);
            if (signature.contains("yy=")) assertEquals(DATA[0], cpu.getY(), signature);
            if (push() && padding()) {
                for (int i = 0; i < bytes; i++) {
                    int slot = 0x100 + ((first + i) & 255);
                    expected[slot] = ram[slot]; // Reserved bytes have no specified contents.
                }
            }
            assertArrayEquals(expected, Arrays.copyOf(ram, expected.length), signature + " SP=" + sp);
        }
    }

    private static void transfers(List<Sample> samples, String type, String variable, int width) {
        String slot = "_stackidx" + type + "_vbuc1";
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
        Path out = Files.createDirectories(Path.of("target/fragment-verification/stack")).toAbsolutePath();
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
        StringBuilder text = new StringBuilder("*=$1000\n");
        for (int i = 0; i < samples.size(); i++) text.append(".word f").append(i).append('\n');
        for (int i = 0; i < samples.size(); i++)
            text.append("f").append(i).append(": {\n").append(samples.get(i).assembly()).append("\nbrk\n}\n");
        Path source = Files.writeString(out.resolve("stack.asm"), text);
        Path output = out.resolve("stack.prg");
        assertEquals(0, KickAssembler65CE02.main2(new String[]{source.toString(), "-o", output.toString()}));
        byte[] binary = Files.readAllBytes(output);
        var cpu = new InProcess6502Runtime();
        System.arraycopy(binary, 2, cpu.getMemory(), 0x1000, binary.length - 2);
        for (int i = 0; i < samples.size(); i++) {
            int entry = (binary[2 + 2 * i] & 255) | ((binary[3 + 2 * i] & 255) << 8);
            for (int sp : new int[]{0, 1, 0x7d, 0xfe, 0xff}) samples.get(i).execute(cpu, entry, sp);
        }
    }

    @Test
    void rejectIncompatibleAccesses() {
        for (String name : List.of("_stackidxbyte_vbum1=vbuaa", "_stackpushbyte_=vwum1",
                "_stackpushstruct_2_=vwum1", "vbuaa=_stackpullword_", "vbuc1=_stackpullbyte_",
                "_stackpushpadding_0"))
            assertNull(AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(name), MOS6502), name);
        assertNull(AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse("_stackpullpadding_256"), MOS6502));
        var oversized = new AsmFragmentSignature.ExprSideEffect(
                new AsmFragmentSignatureExpr.StackPullPadding(new ConstantInteger(256L)));
        assertNull(AsmFragmentTableGenerator.generate(oversized, MOS6502));
    }
}
