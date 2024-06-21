package dk.camelot64.kickc.model.linker;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import dk.camelot64.kickc.model.Program;


public class LinkLibraryGlobals extends LinkBase {
    private HashMap<LinkLibrary, LinkGlobals> linkLibraryGlobalsHashMap;

    public LinkLibraryGlobals(Program program) {
        super(program);
        this.linkLibraryGlobalsHashMap = new HashMap<>();
    }

    public void setLinkLibraryGlobals(LinkLibrary linkLibrary, LinkGlobals addLinkGlobals) {
        linkLibraryGlobalsHashMap.put(linkLibrary, addLinkGlobals);
    }

    public LinkGlobals getLinkGlobals(LinkLibrary linkLibrary) {
        return linkLibraryGlobalsHashMap.get(linkLibrary);
    }

    public Set<LinkLibrary> getLinkLibraryKeySet() {
        return linkLibraryGlobalsHashMap.keySet();
    }

    public HashMap<LinkLibrary, LinkGlobals> getLinkLibraryGlobalsHashMap() {
        return linkLibraryGlobalsHashMap;
    }
}
