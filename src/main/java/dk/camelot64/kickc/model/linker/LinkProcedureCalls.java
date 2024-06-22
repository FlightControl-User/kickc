package dk.camelot64.kickc.model.linker;

import java.util.HashMap;
import java.util.Set;

/**
 * Manages the procedure calls in the linker.
 * This class keeps track of which procedures call which other procedures.
 */
public class LinkProcedureCalls {

    /** A map of caller procedures to the procedures they call. */
    HashMap<LinkProcedure, LinkProcedures> calls;

    /**
     * Constructs a new LinkProcedureCalls instance.
     */
    public LinkProcedureCalls() {
        calls = new HashMap<>();
    }

    /**
     * Adds the procedures called by a caller procedure.
     *
     * @param callerLinkProcedure the caller procedure
     * @param calledLinkProcedure the procedures called by the caller
     */
    public void addProcedureCalls(LinkProcedure callerLinkProcedure, LinkProcedures calledLinkProcedure) {
        calls.put(callerLinkProcedure, calledLinkProcedure);
    }

    /**
     * Gets the procedures called by a caller procedure.
     *
     * @param callerLinkProcedure the caller procedure
     * @return the procedures called by the caller, or null if none are found
     */
    public LinkProcedures getProceduresCalled(LinkProcedure callerLinkProcedure) {
        return calls.get(callerLinkProcedure);
    }

    /**
     * Gets the set of caller procedures.
     *
     * @return the set of caller procedures
     */
    public Set<LinkProcedure> getLinkProcedures() {
        return calls.keySet();
    }
}
