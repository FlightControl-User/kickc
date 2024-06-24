package dk.camelot64.kickc.linker;

import dk.camelot64.kickc.model.Program;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Manages the collection of link procedures.
 * This class is used to add, retrieve, and manage link procedures.
 */
public class LinkProcedures extends LinkBase {

    /** A set of link procedures. */
    List<LinkProcedure> procedures;

    /**
     * Constructs a new LinkProcedures instance with the specified program.
     *
     * @param program the program being linked
     */
    public LinkProcedures(Program program) {
        super(program);
        procedures = new ArrayList<>();
    }

    /**
     * Adds a link procedure to the collection.
     *
     * @param linkProcedure the link procedure to add
     */
    public void addProcedure(LinkProcedure linkProcedure) {
        procedures.add(linkProcedure);
    }

    /**
     * Gets a link procedure by its name and library name.
     *
     * @param linkProcedureName the name of the link procedure to retrieve
     * @param linkLibraryName the name of the library containing the procedure
     * @return the link procedure with the specified name and library, or null if not found
     */
    public LinkProcedure getProcedure(String linkProcedureName, String linkLibraryName) {
        for (LinkProcedure linkProcedure : getLinkProcedures()) {
            if (linkProcedure.equals(linkProcedureName, linkLibraryName))
                return linkProcedure;
        }
        return null;
    }

    /**
     * Gets a called link procedure by its name, called library name, and link library name.
     *
     * @param calledProcedureName the name of the called procedure
     * @param calledLibraryName the name of the library containing the called procedure
     * @param linkLibraryName the name of the link library
     * @return the called link procedure with the specified name and libraries, or null if not found
     */
    public LinkProcedure getProcedureCalled(String calledProcedureName, String calledLibraryName, String linkLibraryName) {
        for (LinkProcedure linkProcedure : getLinkProcedures()) {
            if (linkProcedure.equals(calledProcedureName, calledLibraryName))
                return linkProcedure;
        }
        return null;
    }

    /**
     * Adds all procedures from another LinkProcedures instance to this instance.
     *
     * @param procedures the LinkProcedures instance containing procedures to add
     */
    public void addLinkProcedures(LinkProcedures procedures) {
        for (LinkProcedure linkProcedure : procedures.getLinkProcedures()) {
            this.addProcedure(linkProcedure);
        }
    }

    /**
     * Gets the set of all link procedures.
     *
     * @return the set of all link procedures
     */
    public List<LinkProcedure> getLinkProcedures() {
        return procedures;
    }

    /**
     * Gets the root procedures that are not called by any other procedures.
     *
     * @param procedureCalls the LinkProcedureCalls instance containing the procedure call information
     * @return the set of root procedures
     */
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
