package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Exercise layout, register lifetimes and overlapping accesses with actual MOS6502 assembly. */
class TestCompositionRules {
    private static final Path OUTPUT = Path.of("target/fragment-verification/composition");
    private static final List<String> REGISTERS = List.of("vbuaa", "vbuxx", "vbuyy");

    @Test
    void wordsAndInPlaceReplacements() throws IOException {
        List<String> cases = new ArrayList<>();
        for (String hi : REGISTERS) {
            for (String lo : REGISTERS) if (!hi.equals(lo)) cases.add("vwum1=" + hi + "_word_" + lo);
        }
        cases.add("vwum1=pbuz2_derefidx_vbuyy_word__deref_pbuz2");
        for (String reg : List.of("vbuxx", "vbuyy")) {
            for (String base : List.of("pvom1", "pvom2")) cases.add("pvom1=" + base + "_setbyte1_" + reg);
            for (String base : List.of("vwum1", "vwum2", "vwuc1")) {
                for (int i = 0; i < 2; i++) cases.add("vwum1=" + base + "_setbyte" + i + "_" + reg);
            }
            cases.add("vwum1=vbuc1_setbyte1_" + reg);
            String indexed = "pwuc1_derefidx_" + reg;
            cases.add(indexed + "=" + indexed + "_setbyte0_vbuaa");
        }
        Mos6502CorpusVerifier.verifyGenerated(cases, OUTPUT.resolve("words"));
    }

    @Test
    void makeLongUsesSignatureOrderAndRetainsRepeatedRegisterInputs() throws IOException {
        List<String> cases = new ArrayList<>();
        for (String fields : List.of(
                "vbuaa vbum2 vbuyy vbuxx", "vbuaa vbuxx vbum2 vbum3", "vbuaa vbuxx vbum2 vbuyy",
                "vbuaa vbuyy vbum2 vbuxx", "vbuaa vbuyy vbuxx vbum2", "vbuc1 vbuaa vbuxx vbuaa",
                "vbuc1 vbuaa vbuxx vbuxx", "vbuc1 vbuaa vbuxx vbuyy", "vbuxx vbuaa vbum2 vbuyy",
                "vbuxx vbuyy vbuaa vbuc1", "vbuxx vbuyy vbuaa vbum2", "vbuxx vbuyy vbum2 vbuaa",
                "vbuyy vbuaa vbuxx vbum2", "vbuyy vbuaa vbum2 vbuxx", "vbuyy vbuxx vbuaa vbum2",
                "vbuyy vbuxx vbum2 vbuaa")) {
            cases.add("vdum1=_makelong4_(" + fields.replace(" ", ")_(") + ")");
        }
        Mos6502CorpusVerifier.verifyGenerated(cases, OUTPUT.resolve("makelong4"));
    }

    @Test
    void projectionsAndReplacementsAtBothWidths() throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                "vwum1=_byte0_vwum1", "vwum1=_byte0_vwum2", "vwum1=_byte1_vwum2",
                "vwum1=_word0_vbsaa", "vwum1=_word0_vbuaa",
                "vdum1=vdum1_setbyte3_vbuxx", "vdum1=vdum2_setword1_vwum3",
                "vdum1=vdum2_setword0_vwum1", "vdum1=vwum1_dword_vwum2"
        ), OUTPUT.resolve("projections"));
    }

    @Test
    void rejectsReplacementThatWouldWriteBeyondTheWord() {
        for (String operation : List.of("setbyte2", "setbyte3", "setword1")) {
            for (String reg : REGISTERS) {
                String name = "vwum1=vwum1_" + operation + "_" + reg;
                assertNull(AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(name), TargetCpu.MOS6502), name);
            }
        }
    }
}
