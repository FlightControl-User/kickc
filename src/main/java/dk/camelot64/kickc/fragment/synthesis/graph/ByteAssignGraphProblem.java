package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;

/**
 * One byte-assignment graph solve request.
 */
public record ByteAssignGraphProblem(
        ResourceNode sourceNode,
        String sourceBinding,
        ResourceNode targetNode,
        String targetBinding,
        ResourceSet resources,
        Cpu65xx cpu) {

    public ByteAssignGraphProblem {
        if (sourceNode == null) throw new IllegalArgumentException("sourceNode is required");
        if (targetNode == null) throw new IllegalArgumentException("targetNode is required");
        if (resources == null) throw new IllegalArgumentException("resources is required");
        if (cpu == null) throw new IllegalArgumentException("cpu is required");
        if (targetNode == ResourceNode.C) {
            throw new IllegalArgumentException("target node cannot be constant");
        }
        if (!resources.contains(sourceNode) || !resources.contains(targetNode)) {
            throw new IllegalArgumentException("source/target nodes must be in active resource set");
        }
    }
}

