package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOpSequence;

import java.util.List;

/**
 * Chosen path + emitted micro-op sequence.
 */
public record ByteAssignGraphSolution(
        List<ByteAssignGraphEdge> edges,
        MicroOpSequence sequence,
        int bytes,
        double cycles) {

    static ByteAssignGraphSolution from(List<ByteAssignGraphEdge> edges) {
        int bytes = 0;
        double cycles = 0.0;
        MicroOpSequence.Builder seq = MicroOpSequence.builder();
        for (ByteAssignGraphEdge edge : edges) {
            bytes += edge.bytes();
            cycles += edge.cycles();
            for (MicroOp op : edge.ops()) {
                seq.add(op);
            }
        }
        return new ByteAssignGraphSolution(List.copyOf(edges), seq.build(), bytes, cycles);
    }
}

