package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceSetFactory;
import dk.camelot64.kickc.fragment.synthesis.graph.ShiftOp;
import dk.camelot64.kickc.fragment.synthesis.graph.ValueSlot;
import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

public class TestAssignmentByteShiftRegisterFragments {

    @Test
    void runtimeCountsAcrossStorageClasses() throws IOException {
        var signatures = new ArrayList<String>();
        for (String operation : List.of("vbs_ror_", "vbu_ror_", "vbu_rol_")) {
            String type = operation.substring(0, 3);
            for (String dst : List.of("aa", "xx", "yy", "z1", "m1"))
                for (String src : List.of("aa", "xx", "yy", "z2", "m2", "c1"))
                    for (String count : List.of("aa", "xx", "yy", "z3", "m3", "c2"))
                        signatures.add(type + dst + "=" + type + src + operation.substring(3) + "vbu" + count);
        }
        signatures.addAll(List.of("vbsz1=vbsz1_ror_vbuz2", "vbsm1=vbsm2_ror_vbum1",
                "vbsz1=pbsz2_derefidx_vbuyy_ror_vbum3", "vbsaa=vbsm1_ror_pbuc1_derefidx_vbuz2",
                "pbsz1_derefidx_vbuyy=vbsz2_ror_vbuxx", "pbsc1_derefidx_vbuz1=vbsz2_ror_vbum3",
                "vwsm1=vwsz2_ror_pbum3_derefidx_vbuxx", "vdsz1=vdsm2_ror_pbuz3_derefidx_vbuyy"));
        Mos6502CorpusVerifier.verifyGenerated(signatures, Path.of("target/fragment-verification/byte-counts"));
    }

    @Test
    void unknownSlotsCannotStandInForShiftInputs() {
        var cpu = TargetCpu.MOS6502.getCpu65xx();
        var resources = ResourceSetFactory.from(cpu);
        var input = new ValueSlot.Binding("xval");
        assertNull(FragmentGoal.byteShiftByValue(ResourceNode.A, null, ShiftOp.LSR,
                input, ValueSlot.UNKNOWN, resources, cpu));
        assertNull(FragmentGoal.byteShiftByValue(ResourceNode.A, null, ShiftOp.LSR,
                ValueSlot.UNKNOWN, input, resources, cpu));
        assertNull(FragmentGoal.byteShiftValue(ResourceNode.A, null, ShiftOp.LSR,
                1, new ValueSlot.ByteOf(ValueSlot.UNKNOWN, 0), resources, cpu));
    }

    @Test
    void nestedShiftsConsumeTheInnerResult() throws IOException {
        Mos6502CorpusVerifier.verifyGenerated(List.of(
                "vbuaa=(vbuz1_rol_vbuz2)_ror_vbuxx",
                "vbuaa=(vbuz1_rol_vbuz2)_ror_1",
                "vbuaa=(vbuz1_rol_vbuz2)_ror_0"
        ), Path.of("target/fragment-verification/nested-byte-shifts"));
    }

    @Test
    public void accumulatorShiftByYUsesCountdownLoop() {
        assertEquals("cpy #0\nbeq !e+\n!:\nasl\ndey\nbne !-\n!e:", generate("vbuaa=vbuaa_rol_vbuyy"));
    }

    @Test
    public void accumulatorShiftByXUsesCountdownLoop() {
        assertEquals("cpx #0\nbeq !e+\n!:\nasl\ndex\nbne !-\n!e:", generate("vbuaa=vbuaa_rol_vbuxx"));
    }

    @Test
    public void accumulatorShiftRightByYUsesCountdownLoop() {
        assertEquals("cpy #0\nbeq !e+\n!:\nlsr\ndey\nbne !-\n!e:", generate("vbuaa=vbuaa_ror_vbuyy"));
    }

    @Test
    public void accumulatorShiftRightByXUsesCountdownLoop() {
        assertEquals("cpx #0\nbeq !e+\n!:\nlsr\ndex\nbne !-\n!e:", generate("vbuaa=vbuaa_ror_vbuxx"));
    }

    private static String generate(String signatureText) {
        AsmFragmentTemplate template = AsmFragmentTableGenerator.generate(
                AsmFragmentSignature.parse(signatureText),
                TargetCpu.MOS6502);
        assertNotNull(template, signatureText);
        return template.getBody();
    }
}
