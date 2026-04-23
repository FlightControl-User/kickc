package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.CpuClobber;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOpSequence;

import java.util.List;

/**
 * Result of a successful {@link FragmentAStarSolver} run: the sequence of edges chosen and
 * the flattened {@link MicroOpSequence} ready for lowering.
 */
public final class FragmentSolution {

    private final List<FragmentEdge> edges;
    private final MicroOpSequence sequence;
    private final int bytes;
    private final double cycles;
    private final CpuClobber clobber;

    private FragmentSolution(List<FragmentEdge> edges, MicroOpSequence sequence,
                             int bytes, double cycles, CpuClobber clobber) {
        this.edges    = List.copyOf(edges);
        this.sequence = sequence;
        this.bytes    = bytes;
        this.cycles   = cycles;
        this.clobber  = clobber;
    }

    static FragmentSolution from(List<FragmentEdge> edges) {
        int b = 0;
        double c = 0.0;
        CpuClobber clobber = CpuClobber.CLOBBER_NONE;
        MicroOpSequence.Builder seq = MicroOpSequence.builder();
        for (FragmentEdge edge : edges) {
            b += edge.bytes();
            c += edge.cycles();
            clobber = new CpuClobber(clobber, edge.clobber());
            for (MicroOp op : edge.ops()) {
                seq.add(op);
            }
        }
        return new FragmentSolution(edges, seq.build(), b, c, clobber);
    }

    public List<FragmentEdge> edges()  { return edges; }
    public MicroOpSequence sequence()  { return sequence; }
    public int bytes()                 { return bytes; }
    public double cycles()             { return cycles; }
    public CpuClobber clobber()        { return clobber; }
}
