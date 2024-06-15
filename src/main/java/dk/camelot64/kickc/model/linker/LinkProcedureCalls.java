package dk.camelot64.kickc.model.linker;

import java.util.HashMap;
import java.util.Set;

public class LinkProcedureCalls {
    HashMap<LinkProcedure, LinkProcedures> calls;

    public LinkProcedureCalls() {
        calls = new HashMap<>();
    }

    public void addProcedureCalls(LinkProcedure callerLinkProcedure, LinkProcedures calledLinkProcedure) {
        calls.put(callerLinkProcedure, calledLinkProcedure);
    }

    public LinkProcedures getProceduresCalled(LinkProcedure callerLinkProcedure) {
        return calls.get(callerLinkProcedure);
    }

    public Set<LinkProcedure> getLinkProcedures() {
        return calls.keySet();
    }
}
