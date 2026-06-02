package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.model.TargetCpu;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class TestFragmentSolveDiagnostics {

    @Test
    public void diagnosticsReportContainsSolveStatsAsmPathAndGoalStates() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        boolean ok = FragmentSolveDiagnostics.reportSignatures(
                List.of("vbuaa=vbuxx", "vwuz1=vwuz1_plus_1"),
                TargetCpu.MOS6502,
                new PrintStream(bytes, true, StandardCharsets.UTF_8));

        String report = bytes.toString(StandardCharsets.UTF_8);
        assertTrue(ok, report);
        assertTrue(report.contains("solveSeconds:"), report);
        assertTrue(report.contains("edgesConsideredEvaluated:"), report);
        assertTrue(report.contains("goalStart:"), report);
        assertTrue(report.contains("goalIntermediates:"), report);
        assertTrue(report.contains("goalEnd:"), report);
        assertTrue(report.contains("aStarChosenPath:"), report);
        assertTrue(report.contains("sourceRoute:"), report);
        assertTrue(report.contains("fragmentAsm:"), report);
        assertTrue(report.contains("txa"), report);
        assertTrue(report.contains("inc {z1}"), report);
    }
}

