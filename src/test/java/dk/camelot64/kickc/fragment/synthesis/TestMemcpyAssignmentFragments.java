package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TestMemcpyAssignmentFragments {

    @Test
    void indexedObjectCopyUsesTheOriginalTwoRegisterLoop() {
        for (String type : List.of("vo", "ss")) {
            String signature = "p" + type + "z1_derefidx_vbuyy=_deref_p" + type + "c1_memcpy_vbuc2";
            String asm = generate(signature);
            assertEquals(13, FragmentAStarSolver.lastSolution().bytes(), asm);
            assertTrue(asm.contains("lda") && asm.contains("{c1},x") && asm.contains("sta ({z1}),y"), asm);
            assertTrue(asm.contains("cpx #{c2}") && asm.contains("bne !-"), asm);
            assertFalse(asm.contains("adc") || asm.contains("beq") || asm.contains("$fe"), asm);
        }
    }

    @Test
    void byteIndexCanWalkEitherSideOrBothWithoutStaging() {
        for (String signature : List.of(
                "pvoz1_derefidx_vbuaa=_deref_pvoc1_memcpy_vbuc2",
                "_deref_pvoc1=pvoz1_derefidx_vbuyy_memcpy_vbuc2",
                "pvoc1_derefidx_vbuxx=_deref_pvoc2_memcpy_vbuc3",
                "pvoc1_derefidx_vbuyy=pvoc2_derefidx_vbuyy_memcpy_vbuxx",
                "pvoz1_derefidx_vbuaa=_memset_vbuaa")) {
            String asm = generate(signature);
            assertTrue(asm.contains("bne"), asm);
            assertFalse(asm.contains("adc") || asm.contains("$fe"), asm);
        }
    }

    @ParameterizedTest
    @CsvSource({"char, 84, 0x2003", "int, 85, 0x2000"})
    void chooseIndexWidthBeforeScalingThreeByteElements(String type, int element, String base,
                                                         @TempDir Path temp) throws IOException {
        // Both cases land at $20ff. Only the word index can reach relative offsets 256 and 257.
        Path c = Files.writeString(temp.resolve("indexed-triple-" + type + ".c"), """
                #pragma struct_model(classic)
                typedef struct Triple { unsigned char a, b, c; } Triple;
                volatile unsigned int address;
                volatile unsigned %s input;
                void main() {
                    address = %s;
                    input = %d;
                    Triple* dest = (Triple*)address;
                    dest[input] = *(Triple*)0x4000;
                }
                """.formatted(type, base, element));
        byte[] ram = FragmentCompilation.run(temp, c, memory -> {
            memory[0x4000] = 0x11;
            memory[0x4001] = 0x22;
            memory[0x4002] = 0x33;
            memory[0x20fe] = 0x44;
            memory[0x2102] = 0x55;
        });
        for (int i = 0; i < 3; i++) assertEquals(0x11 * (i + 1), ram[0x20ff + i]);
        assertEquals(0x44, ram[0x20fe]);
        assertEquals(0x55, ram[0x2102]);
    }

    @Test
    public void zeroPagePointerMemcpyConstantSizeSolvesToTypedLoop() {
        String asm = generate("_deref_pvoz1=_deref_pvoz2_memcpy_vbuc1");
        assertTrue(asm.contains("ldy #0"), asm);
        assertPrivatePointers(asm);
        assertTrue(asm.contains("cpy #{c1}"), asm);
        assertTrue(asm.contains("bne !-"), asm);
    }

    @Test
    public void zeroPagePointerMemcpyXSizeSolvesToTypedLoop() {
        String asm = generate("_deref_pvoz1=_deref_pvoz2_memcpy_vbuxx");
        assertTrue(asm.contains("ldy #0"), asm);
        assertPrivatePointers(asm);
        assertTrue(asm.contains("dex"), asm);
        assertTrue(asm.contains("bne !-"), asm);
    }

    private static void assertPrivatePointers(String asm) {
        assertFalse(asm.contains("lda ({z2}),y"), asm);
        assertFalse(asm.contains("sta ({z1}),y"), asm);
        assertTrue(asm.contains("lda ($"), asm);
        assertTrue(asm.contains("sta ($"), asm);
    }

    @Test
    void immutableAddressesNeedNoScratchForByteCounts() {
        String asm = generate("_deref_pvoc1=_deref_pvoc2_memcpy_vbuxx");
        assertTrue(asm.contains("lda {c2},y"), asm);
        assertTrue(asm.contains("sta {c1},y"), asm);
        assertFalse(asm.contains("$fd"), asm);
        assertFalse(asm.contains("$fe"), asm);
    }

    @Test
    void literalZeroAndSingleByteHaveNoLoop() {
        assertTrue(generate("_deref_pvoz1=_memset_0").isBlank());
        assertTrue(generate("_deref_pvoz1=_deref_pvoz2_memcpy_0").isBlank());
        String one = generate("_deref_pvoz1=_deref_pvoz2_memcpy_1");
        assertTrue(one.contains("lda ({z2}),y"), one);
        assertTrue(one.contains("sta ({z1}),y"), one);
        assertFalse(one.contains("bne"), one);
    }

    @Test
    void directSmallCopiesAndFillsPreserveUnusedRegisters() {
        var shortCopy = template("_deref_pvoc1=_deref_pvoc2_memcpy_2").getClobber();
        assertFalse(shortCopy.isClobberX());
        assertFalse(shortCopy.isClobberY());
        assertFalse(template("_deref_pvoc1=_memset_vbuyy").getClobber().isClobberX());
        assertFalse(template("_deref_pvoc1=_memset_vbuxx").getClobber().isClobberX());
    }

    private static String generate(String signatureText) {
        return template(signatureText).getBody();
    }

    private static AsmFragmentTemplate template(String signatureText) {
        AsmFragmentTemplate template = AsmFragmentTableGenerator.generate(
                AsmFragmentSignature.parse(signatureText),
                TargetCpu.MOS6502);
        assertNotNull(template, signatureText);
        return template;
    }
}
