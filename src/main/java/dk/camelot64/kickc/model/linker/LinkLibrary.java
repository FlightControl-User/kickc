package dk.camelot64.kickc.model.linker;

import dk.camelot64.kickc.model.Program;

import java.util.HashMap;
import java.util.Set;

public class LinkLibrary extends LinkBase {
    private final String libraryName;

    private LinkGlobals linkGlobals;
    private LinkProcedures linkProcedures;

    public LinkLibrary(String libraryName, Program program) {
        super(program);
        this.libraryName = libraryName;
    }

    public String getLibraryName() {
        return libraryName;
    }

    public String toString() {
        return libraryName;
    }

    // LinkGlobals

    public void setLinkGlobals(LinkGlobals linkGlobals) {
        this.linkGlobals = linkGlobals;
    }

    public LinkGlobals getLinkGlobals() {
        return linkGlobals;
    }

    // LinkProcedures

    public LinkProcedures getLinkProcedures() {
        return linkProcedures;
    }

    public void setLinkProcedures(LinkProcedures linkProcedures) {
        this.linkProcedures = linkProcedures;
    }
}
