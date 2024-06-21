package dk.camelot64.kickc.model.linker;

import dk.camelot64.kickc.model.Program;

import java.util.HashMap;
import java.util.Set;

public class LinkLibraryProcedures extends LinkBase{
    private HashMap<LinkLibrary, LinkProcedures> linkLibraryProceduresHashMap;

    public LinkLibraryProcedures(Program program) {
        super(program);
        this.linkLibraryProceduresHashMap = new HashMap<>();
    }

    public HashMap<LinkLibrary, LinkProcedures> getLinkLibraryProceduresHashMap() {
        return linkLibraryProceduresHashMap;
    }

    public Set<LinkLibrary> getLinkLibraries() {
        return linkLibraryProceduresHashMap.keySet();
    }

    public void addLinkLibraryProcedures(LinkLibrary linkLibrary, LinkProcedures addLinkProcedures) {
        LinkProcedures linkProcedures = linkLibraryProceduresHashMap.get(linkLibrary);
        if(linkProcedures == null) {
            linkProcedures = new LinkProcedures(program);
            linkLibraryProceduresHashMap.put(linkLibrary, linkProcedures);
        }
        linkProcedures.addLinkProcedures(addLinkProcedures);
    }

    public LinkProcedures getLinkProcedures(LinkLibrary linkLibrary) {
        return linkLibraryProceduresHashMap.get(linkLibrary);
    }

}
