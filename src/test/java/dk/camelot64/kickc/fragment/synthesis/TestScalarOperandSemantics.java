package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNull;

class TestScalarOperandSemantics {
    @Test
    void preserveLiveRegistersAndShiftCounts(@TempDir Path output) throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                "vbsaa=_neg__sbyte_vbuaa", "vbsaa=vbsxx_ror_vbuxx", "vbsaa=vbsyy_ror_vbuyy",
                "vbuaa=vbuc1_rol_vbuaa", "vbuaa=vbuxx_rol_vbuaa", "vbsaa=vbuc1_plus_vbsaa",
                "vbuaa=pbuz1_derefidx_vbuyy_minus_vbuaa", "vbuxx=vbuxx_band_vbuaa",
                "vbuaa=pwuc1_derefidx_vbuxx_band_vbuaa", "vbuaa=pwuc1_derefidx_vbuyy_band_vbuaa"
        ), output);
    }

    @Test
    void readEveryContributingByteBeforeNarrowing(@TempDir Path output) throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                "vbuaa=pwuc1_derefidx_vbuxx_ror_2", "vbuaa=pwuc1_derefidx_vbuyy_ror_2",
                "vbuaa=pwuz1_derefidx_vbuyy_ror_1", "vbuaa=vwum1_ror_7",
                "vbuaa=vwum1_ror_8", "vbuaa=vwsm1_ror_13", "vbuaa=vwum1_ror_16",
                "vwsm1=vwsm2_band_vdsc1", "vwum1=vdum2_band_vwuc1",
                "vboaa=pvom1_neq_vbuaa", "vboaa=vbuaa_eq_pvom1", "vboaa=vwsm1_eq_vbsaa"
        ), output);
    }

    @Test
    void preserveIndependentIndirectAddresses(@TempDir Path output) throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                "pbum1_derefidx_vbuyy=pbum2_derefidx_vbuyy_band_vbuc1",
                "pbum1_derefidx_vbuyy=pbum2_derefidx_vbuyy_bor_vbuc1",
                "_deref_(qbuz1_derefidx_vbuc1)=vbuxx"
        ), output);
    }

    @Test
    void rejectMissingWidthAndOutOfBoundsFields() {
        for (String name : List.of("pvom1=pvoaa", "qvom1=qvoaa", "vssm1=vssm2",
                "vbuaa=vdum1_ror_2", "vbuaa=vwuaa_ror_2", "vwum1=vdum2_plus_vwuc1"))
            assertNull(AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(name), TargetCpu.MOS6502), name);
        for (String part : List.of("setbyte2", "setbyte3", "setword1")) {
            for (String register : List.of("vbuaa", "vbuxx", "vbuyy")) {
                String name = "vwum1=vwum1_" + part + "_" + register;
                assertNull(AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(name), TargetCpu.MOS6502), name);
            }
        }
    }
}
