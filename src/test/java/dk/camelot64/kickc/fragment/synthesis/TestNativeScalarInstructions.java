package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.statements.StatementSource;
import dk.camelot64.kickc.parser.AsmParser;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** Exercise the selected instructions through the public generator, assembler and CPU. */
class TestNativeScalarInstructions {
    @ParameterizedTest
    @CsvSource({
            "csg65ce02, vbuaa=_neg_vbuxx, neg, 2",
            "csg65ce02, vbsaa=_neg__sbyte_vbuaa, neg, 1",
            "csg65ce02, vbsaa=vbsaa_ror_4, asr, 4",
            "csg65ce02, vbsaa=vbsxx_ror_vbuxx, asr, 11",
            "csg65ce02, vbuaa=pbuz1_derefidx_vbuzz_minus_vbuaa, adc, 5",
            "csg65ce02, vbuzz=pbuc1_derefidx_vbuxx, ldz, 3",
            "csg65ce02, vbuzz=vbuzz_minus_2, dez, 2",
            "csg65ce02, vbuzz=vbuzz_plus_2, inz, 2",
            "wdc65c02, vbuaa=vbuaa_plus_2, inc, 2",
            "mos6502x, vbuaa=vbuaa_ror_7, anc, 3",
            "mos6502x, vbsxx=vbsxx_minus_4, axs, 3",
            "mos6502x, vbuxx=vbuaa_plus_vbuc1, axs, 3",
            "mos6502x, vbuxx=vbuc1_minus_vbuaa, axs, 5",
            "mos6502x, vbuxx=vbum1_minus_vbuc1, lax, 5",
            "mos6502x, _stackpullpadding_5, axs, 5"
    })
    void selectAndExecute(String target, String signature, String mnemonic, int maxBytes) throws IOException {
        var cpu = TargetCpu.getTargetCpu(target, false);
        var template = AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(signature), cpu);
        assertNotNull(template, signature);
        String body = template.getBody();
        AsmParser.parseAsm(body, new StatementSource(signature, 1, 1, body, -1, -1));
        assertTrue(body.lines().anyMatch(line -> line.equals(mnemonic) || line.startsWith(mnemonic + " ")), body);
        var output = Files.createDirectories(Path.of("target/fragment-verification/native-instructions"));
        var result = TestExtendedFragmentSemantics.check(cpu, signature, target + "-" + signature,
                body, output, template.getClobber());
        assertEquals("PASS", result.status(), result::detail);
        assertTrue(result.bytes() <= maxBytes, body);
    }
}
