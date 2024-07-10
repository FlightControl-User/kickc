package dk.camelot64.kickc.linker;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a procedure node in the call graph of procedures.
 *
 * This class is used to manage the procedures and their called procedures in the call graph.
 */
public class LinkProcedureNode {

    /** The procedure represented by this node. */
    private final LinkProcedure linkProcedure;

    /** The list of nodes representing the procedures called by this procedure. */
    private final List<LinkProcedureNode> calledProcedures;

    /**
     * Constructs a new LinkNode instance with the specified procedure.
     *
     * @param linkProcedure the procedure represented by this node
     */
    public LinkProcedureNode(LinkProcedure linkProcedure) {
        this.linkProcedure = linkProcedure;
        this.calledProcedures = new ArrayList<>();
    }

    /**
     * Adds a called procedure to this node.
     *
     * @param node the node representing the called function to add
     */
    public void addCalledProcedure(LinkProcedureNode node) {
        calledProcedures.add(node);
    }

    /**
     * Gets the list of procedures called by this procedure.
     *
     * @return the list of nodes representing the called procedures
     */
    public List<LinkProcedureNode> getCalledProcedures() {
        return calledProcedures;
    }

    /**
     * Gets the procedure represented by this node.
     *
     * @return the procedure represented by this node
     */
    public LinkProcedure getProcedure() {
        return linkProcedure;
    }

    /**
     * Returns a string representation of the link node.
     *
     * @return the name of the procedure represented by this node
     */
    @Override
    public String toString() {
        return linkProcedure.getLinkProcedureName();
    }
}
