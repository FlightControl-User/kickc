package dk.camelot64.kickc.fragment.synthesis.graph;

/**
 * Graph node kinds used by byte-assignment graph solving.
 */
public enum ResourceNode {
    A,
    X,
    Y,
    Z,
    B,
    M,
    C;

    /** Symbol used for an incoming register value in the fragment graph. */
    public String inputBinding() {
        return name().toLowerCase(java.util.Locale.ROOT) + "val";
    }
}

