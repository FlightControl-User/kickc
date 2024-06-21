package dk.camelot64.kickc.model.linker;

import dk.camelot64.kickc.model.Program;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class LinkProcedures extends LinkBase {

    Set<LinkProcedure> procedures;

    public LinkProcedures(Program program) {
        super(program);
        procedures = new HashSet<>();
    }

    public void addProcedure(LinkProcedure linkProcedure) {
        procedures.add(linkProcedure);
    }

    public LinkProcedure getProcedure(String linkProcedureName, String linkLibraryName) {
        for(LinkProcedure linkProcedure: getLinkProcedures()) {
            if(linkProcedure.equals(linkProcedureName, linkLibraryName))
                return linkProcedure;
        }
        return null;
    }

    public LinkProcedure getProcedureCalled(String calledProcedureName, String calledLibraryName, String linkLibraryName) {
        for(LinkProcedure linkProcedure: getLinkProcedures()) {
            if(linkProcedure.equals(calledProcedureName, calledLibraryName))
                return linkProcedure;
        }
        return null;
    }

    public void addLinkProcedures(LinkProcedures procedures) {
        for (LinkProcedure linkProcedure : procedures.getLinkProcedures()) {
            this.addProcedure(linkProcedure);
        }
    }

    public Set<LinkProcedure> getLinkProcedures() {
        return procedures;
    }

    public Set<LinkProcedure> getRootProcedures(LinkProcedureCalls procedureCalls) {
        Set<LinkProcedure> allProcedures = new HashSet<>(procedures);
        Set<LinkProcedure> calledProcedures = new HashSet<>();

        for (LinkProcedure caller : procedureCalls.getLinkProcedures()) {
            LinkProcedures called = procedureCalls.getProceduresCalled(caller);
            if (called != null) {
                calledProcedures.addAll(called.getLinkProcedures());
            }
        }

        allProcedures.removeAll(calledProcedures);
        return allProcedures;
    }
}
