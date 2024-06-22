package dk.camelot64.kickc.model.linker;

import dk.camelot64.kickc.model.Program;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Set;

/**
 * Represents a link library in the linker.
 * This class manages the global variables and procedures for a specific library.
 */
public class LinkLibrary extends LinkBase {

    /** The name of the link library. */
    private final String libraryName;

    /** The global variables for the link library. */
    private LinkGlobals linkGlobals;

    /** The procedures for the link library. */
    private LinkProcedures linkProcedures;

    /**
     * Constructs a new LinkLibrary instance with the specified library name and program.
     *
     * @param libraryName the name of the link library
     * @param program the program being linked
     */
    public LinkLibrary(String libraryName, Program program) {
        super(program);
        this.libraryName = libraryName;
    }

    /**
     * Gets the name of the link library.
     *
     * @return the name of the link library
     */
    public String getLibraryName() {
        return libraryName;
    }

    /**
     * Returns a string representation of the link library.
     *
     * @return the name of the link library
     */
    @Override
    public String toString() {
        return libraryName;
    }

    // LinkGlobals

    /**
     * Sets the global variables for the link library.
     *
     * @param linkGlobals the global variables to set
     */
    public void setLinkGlobals(LinkGlobals linkGlobals) {
        this.linkGlobals = linkGlobals;
    }

    /**
     * Gets the global variables for the link library.
     *
     * @return the global variables for the link library
     */
    public LinkGlobals getLinkGlobals() {
        return linkGlobals;
    }

    /**
     * Gets the list of zero pages for the link library.
     *
     * @return the list of zero pages for the link library.
     */
    public Collection<LinkZeroPage> getLinkGlobalsZeroPages() {
        return linkGlobals.getLinkZeroPages().getLinkZeroPages().values();
    }


    // LinkProcedures

    /**
     * Gets the procedures for the link library.
     *
     * @return the procedures for the link library
     */
    public LinkProcedures getLinkProcedures() {
        return linkProcedures;
    }

    /**
     * Sets the procedures for the link library.
     *
     * @param linkProcedures the procedures to set
     */
    public void setLinkProcedures(LinkProcedures linkProcedures) {
        this.linkProcedures = linkProcedures;
    }
}
