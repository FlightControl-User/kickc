package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.CpuClobber;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;

import java.util.List;

/**
 * One directed edge in the byte-assignment graph.
 *
 * <p>The emitted micro-ops and aggregate cost ({@code bytes/cycles/clobber}) are
 * carried by a single {@link MicroOps} payload, which must have cost metadata
 * ({@link MicroOps#hasCost()} == true).
 */
public record ByteAssignGraphEdge(
        ResourceNode from,
        ResourceNode to,
        MicroOps microOps) {

    public ByteAssignGraphEdge {
        if (!microOps.hasCost()) {
            throw new IllegalArgumentException("ByteAssignGraphEdge requires MicroOps with cost metadata");
        }
    }

    public List<MicroOp> ops()   { return microOps.getOps(); }
    public int bytes()           { return microOps.bytes(); }
    public double cycles()       { return microOps.cycles(); }
    public CpuClobber clobber()  { return microOps.clobber(); }
}
