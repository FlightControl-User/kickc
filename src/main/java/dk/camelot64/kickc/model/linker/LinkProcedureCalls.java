package dk.camelot64.kickc.model.linker;

import java.util.HashMap;
import java.util.Set;

public class LinkProcedureCalls {
    HashMap<String, LinkProcedures> calls;

    public LinkProcedureCalls() {
        calls = new HashMap<>();
    }

    public void addProcedureCalls(String caller, LinkProcedures called) {
        calls.put(caller, called);
    }

    public LinkProcedures getProceduresCalled(String caller) {
        return calls.get(caller);
    }

    public Set<String> getProcedureNames() {
        return calls.keySet();
    }
}
