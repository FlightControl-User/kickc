package dk.camelot64.kickc.model.linker;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Manages the collection of link libraries.
 * This class is used to add, retrieve, and manage link libraries.
 */
public class LinkLibraries {

    /** A map of library names to their corresponding link libraries. */
    private Map<String, LinkLibrary> libraries;

    /**
     * Constructs a new LinkLibraries instance.
     */
    public LinkLibraries() {
        this.libraries = new HashMap<>();
    }

    /**
     * Adds a link library to the collection.
     *
     * @param library the link library to add
     */
    public void addLinkLibrary(LinkLibrary library) {
        libraries.put(library.getLibraryName(), library);
    }

    /**
     * Gets a link library by its name.
     *
     * @param libraryName the name of the link library to retrieve
     * @return the link library with the specified name, or null if not found
     */
    public LinkLibrary getLinkLibrary(String libraryName) {
        return libraries.get(libraryName);
    }

    /**
     * Gets the set of all library names in the collection.
     *
     * @return the set of all library names
     */
    public Set<String> getLibraryNames() {
        return libraries.keySet();
    }

    /**
     * Gets the set of all link libraries in the collection.
     *
     * @return the set of all link libraries
     */
    public Set<LinkLibrary> getLibraries() {
        return new HashSet<>(libraries.values());
    }
}
