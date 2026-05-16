package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.MicroOps;

import java.util.ArrayList;
import java.util.List;

/**
 * Chosen path + emitted micro-op sequence.
 */
public record ByteAssignGraphSolution(
        List<ByteAssignGraphEdge> edges,
        MicroOps sequence,
        int bytes,
        double cycles) {

    static ByteAssignGraphSolution from(List<ByteAssignGraphEdge> edges) {
        List<MicroOps> parts = new ArrayList<>(edges.size());
        for (ByteAssignGraphEdge edge : edges) parts.add(edge.microOps());
        MicroOps sequence = MicroOps.concat(parts);
        return new ByteAssignGraphSolution(List.copyOf(edges), sequence,
                sequence.bytes(), sequence.cycles());
    }
}

