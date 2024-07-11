package dk.camelot64.kickc.linker;

import dk.camelot64.kickc.model.CompileError;

import java.util.LinkedList;
import java.util.Set;
import java.util.TreeMap;

/**
 * Manages the procedure calls in the linker.
 * This class keeps track of which procedures call which other procedures.
 */
public class LinkProcedureCalls {

    /** A map of caller procedures to the procedures they call. */
    private final TreeMap<String, LinkProcedures> calls;

    /**
     * Constructs a new LinkProcedureCalls instance.
     */
    public LinkProcedureCalls() {
        calls = new TreeMap<>();
    }

    /**
     * Adds the procedures called by a caller procedure.
     *
     * @param callerName the caller procedure
     * @param calledLinkProcedure the procedures called by the caller
     */
    public void addProcedureCalls(String callerName, LinkProcedures calledLinkProcedure) {
        calls.put(callerName, calledLinkProcedure);
    }

    /**
     * Gets the procedures called by a caller procedure.
     *
     * @param callerName the caller procedure
     * @return the procedures called by the caller, or null if none are found
     */
    public LinkProcedures getProceduresCalled(String callerName) {
        return calls.get(callerName);
    }

    /**
     * Gets the sorted set of caller procedures names.
     *
     * @return the sorted set of caller procedures names.
     */
    public Set<String> getCallerNames() {
        return calls.keySet();
    }

    /**
     * Gets a sorted list of the caller link procedures.
     *
     * @return the sorted list of the caller procedures.
     */
    public LinkedList<LinkProcedure> getCallerLinkProcedures(LinkLibraries linkLibraries) {
        LinkedList<LinkProcedure> linkProcedureList = new LinkedList<>();
        for(LinkLibrary linkLibrary : linkLibraries.getLibraries()) {
            LinkProcedures linkProcedures = linkLibrary.getLinkProcedures();
            for(String callerName : getCallerNames()) {
                LinkProcedure linkProcedure = linkProcedures.getProcedure(callerName, linkLibrary.getLibraryName());
                if(linkProcedure != null)
                    linkProcedureList.add(linkProcedure);
            }
        }
        return linkProcedureList;
    }
}
