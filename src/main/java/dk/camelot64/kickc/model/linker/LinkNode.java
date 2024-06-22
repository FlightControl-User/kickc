package dk.camelot64.kickc.model.linker;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a node in the call graph of procedures.
 * This class is used to manage the procedures and their called functions in the call graph.
 */
public class LinkNode {

    /** The procedure represented by this node. */
    private LinkProcedure linkProcedure;

    /** The list of nodes representing the procedures called by this procedure. */
    private List<LinkNode> calledProcedures;

    /**
     * Constructs a new LinkNode instance with the specified procedure.
     *
     * @param linkProcedure the procedure represented by this node
     */
    public LinkNode(LinkProcedure linkProcedure) {
        this.linkProcedure = linkProcedure;
        this.calledProcedures = new ArrayList<>();
    }

    /**
     * Adds a called function to this node.
     *
     * @param node the node representing the called function to add
     */
    public void addCalledFunction(LinkNode node) {
        calledProcedures.add(node);
    }

    /**
     * Gets the list of procedures called by this procedure.
     *
     * @return the list of nodes representing the called procedures
     */
    public List<LinkNode> getCalledProcedures() {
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
