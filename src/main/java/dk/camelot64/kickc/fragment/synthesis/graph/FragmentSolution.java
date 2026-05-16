package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.CpuClobber;
import dk.camelot64.kickc.fragment.microop.MicroOps;

import java.util.ArrayList;
import java.util.List;

/**
 * Result of a successful {@link FragmentAStarSolver} run: the sequence of edges chosen and
 * the flattened {@link MicroOps} ready for lowering.
 */
public final class FragmentSolution {

    private final List<FragmentEdge> edges;
    private final MicroOps sequence;
    private final int bytes;
    private final double cycles;
    private final CpuClobber clobber;

    private FragmentSolution(List<FragmentEdge> edges, MicroOps sequence) {
        this.edges    = List.copyOf(edges);
        this.sequence = sequence;
        this.bytes    = sequence.bytes();
        this.cycles   = sequence.cycles();
        this.clobber  = sequence.clobber();
    }

    static FragmentSolution from(List<FragmentEdge> edges) {
        List<MicroOps> parts = new ArrayList<>(edges.size());
        for (FragmentEdge edge : edges) parts.add(edge.microOps());
        return new FragmentSolution(edges, MicroOps.concat(parts));
    }

    public List<FragmentEdge> edges()  { return edges; }
    public MicroOps sequence()         { return sequence; }
    public int bytes()                 { return bytes; }
    public double cycles()             { return cycles; }
    public CpuClobber clobber()        { return clobber; }
}
