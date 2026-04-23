package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.CpuClobber;
import dk.camelot64.kickc.fragment.microop.MicroOp;

import java.util.List;

/**
 * One directed edge in the byte-assignment graph.
 */
public record ByteAssignGraphEdge(
        ResourceNode from,
        ResourceNode to,
        List<MicroOp> ops,
        int bytes,
        double cycles,
        CpuClobber clobber) {
}

