package dk.camelot64.kickc.model.linker;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class LinkLibraries {
    private Map<String, LinkLibrary> libraries;

    public LinkLibraries() {
        this.libraries = new HashMap<>();
    }

    public void addLinkLibrary(LinkLibrary library) {
        libraries.put(library.getLibraryName(), library);
    }

    public LinkLibrary getLinkLibrary(String libraryName) {
        return libraries.get(libraryName);
    }

    public Set<String> getLibraryNames() {
        return libraries.keySet();
    }

    public Set<LinkLibrary> getLibraries() {
        return new HashSet<>(libraries.values());
    }
}
