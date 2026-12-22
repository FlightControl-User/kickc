package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.TargetCpu;
import kickass.KickAssembler65CE02;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Execute the wide CSG65CE02 assignments with an unsigned byte read through the Z register. */
class TestWideExtendedOperands {
    private static final TargetCpu TARGET = TargetCpu.CSG65CE02;
    private static final int M1 = 0x3000, M2 = 0x3020, Z2 = 0x20, Z3 = 0x30;
    private static final int BASE = 0x40f0;

    @ParameterizedTest
    @ValueSource(strings = {
            "vwsm1=vwsm1_plus_pbuz2_derefidx_vbuzz",
            "vwsm1=vwsm2_plus_pbuz3_derefidx_vbuzz",
            "vwum1=pbuz2_derefidx_vbuzz_rol_1",
            "vwum1=_word_pbuz2_derefidx_vbuzz"
    })
    void wideResultUsesTheUnsignedByteAtZ(String signature) throws IOException {
        ExtendedFragmentCpu cpu = assemble(signature);
        boolean shift = signature.contains("_rol_");
        boolean cast = signature.contains("_word_");
        boolean separateSource = signature.contains("vwsm2");
        int pointer = separateSource ? Z3 : Z2;
        int[] words = shift || cast ? new int[]{0} : new int[]{0, 0x7f, 0xff, 0x7fff, 0x8001, 0xff80, 0xffff};
        for (int z : new int[]{0, 1, 15, 16, 254, 255}) {
            for (int value : new int[]{0, 1, 0x7f, 0x80, 0xfe, 0xff}) {
                for (int word : words) {
                    for (int carry = 0; carry <= 1; carry++) {
                        cpu.reset(carry);
                        cpu.z = z;
                        cpu.write(pointer, 2, BASE);
                        cpu.write(BASE + cpu.getY(), 1, ~value);
                        cpu.write(BASE + z, 1, value);
                        cpu.write(BASE + z + 1, 1, 0xb5);
                        cpu.write(M1, 2, separateSource || shift || cast ? 0x5ac3 : word);
                        cpu.write(M2, 2, word);
                        int expected = cast ? value : shift ? value << 1 : (word + value) & 0xffff;
                        String input = signature + " Z=" + z + " byte=" + value + " word=" + word + " carry=" + carry;
                        assertFalse(cpu.execute(), input);
                        assertEquals(expected, cpu.read(M1, 2), input);
                        assertEquals(word, cpu.read(M2, 2), input);
                        assertEquals(BASE, cpu.read(pointer, 2), input);
                        assertEquals(value, cpu.read(BASE + z, 1), input);
                        assertEquals(0xff, cpu.getStackPointer(), input);
                    }
                }
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"vbuaa_eq_pbuz1_derefidx_vbuzz_then_la1", "vboaa=pbuz1_derefidx_vbuzz_eq_vbuaa"})
    void compareThroughZChecksBothBranchAndBoolean(String signature) throws IOException {
        var cpu = assemble(signature);
        boolean branch = signature.contains("_then_");
        for (int z : new int[]{0, 1, 15, 16, 254, 255}) {
            for (int a : new int[]{0, 1, 127, 128, 254, 255}) {
                for (int data : new int[]{a, a ^ 255}) {
                    for (int carry = 0; carry <= 1; carry++) {
                        cpu.reset(carry);
                        cpu.z = z;
                        cpu.setAccumulator(a);
                        cpu.write(Z2, 2, BASE);
                        cpu.write(BASE + cpu.getY(), 1, ~data);
                        cpu.write(BASE + z, 1, data);
                        assertEquals(branch && a == data, cpu.execute());
                        if (!branch) assertEquals(a == data ? 1 : 0, cpu.getAccumulator());
                        assertEquals(BASE, cpu.read(Z2, 2));
                        assertEquals(255, cpu.getStackPointer());
                    }
                }
            }
        }
    }

    private static ExtendedFragmentCpu assemble(String signature) throws IOException {
        var template = AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(signature), TARGET);
        assertNotNull(template, signature);
        String body = template.getBody()
                .replace("{m1}", Integer.toString(M1)).replace("{m2}", Integer.toString(M2))
                .replace("{la1}", "taken").replace("{z1}", Integer.toString(Z2))
                .replace("{z2}", Integer.toString(Z2)).replace("{z3}", Integer.toString(Z3));
        String source = ".cpu " + TARGET.getAsmName() + "\n*=$1000\n" + body + "\nbrk\ntaken: brk\n";
        Path dir = Files.createDirectories(Path.of("target/fragment-verification/wide-extended")).toAbsolutePath();
        Path asm = Files.writeString(dir.resolve(signature + ".asm"), source);
        Path prg = dir.resolve(signature + ".prg");
        assertEquals(0, KickAssembler65CE02.main2(new String[]{asm.toString(), "-o", prg.toString()}), source);
        return new ExtendedFragmentCpu(TARGET, Files.readAllBytes(prg));
    }
}
