package dk.camelot64.kickc.model.linker;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class LinkProcedures {

    Map<String, LinkProcedure> procedures;

    public LinkProcedures() {
        procedures = new HashMap<>();
    }

    public void addProcedure(String procedureName, LinkProcedure procedure) {
        procedures.put(procedureName, procedure);
    }

    public LinkProcedure getProcedure(String procedureName) {
        return procedures.get(procedureName);
    }

    public Set<String> getProcedureNames() {
        return procedures.keySet();
    }
}
