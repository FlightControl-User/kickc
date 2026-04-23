package dk.camelot64.kickc.fragment.synthesis.graph;

import java.util.List;

/**
 * Optional explain output with chosen and rejected alternatives.
 */
public record ByteAssignGraphTrace(
        ByteAssignGraphSolution chosen,
        List<ByteAssignGraphSolution> rejected) {
}

