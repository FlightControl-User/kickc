package dk.camelot64.kickc.model.linker;

/**
 * Represents a procedure in the linker.
 * This class manages the attributes and zero page information for a procedure.
 */
public class LinkProcedure {

    /** The name of the procedure. */
    String linkProcedureName;

    /** The name of the library containing the procedure. */
    String linkLibraryName;

    /** Indicates whether the procedure is exported. */
    boolean exported;

    /** The allocated level of the procedure. */
    int allocatedLevel;

    /** The zero page parameters, local values, and return values for the procedure. */
    LinkZeroPages ZPs;

    /** The size of the zero page. */
    int ZPSize;

    /** The assembly code to be executed at the beginning of the procedure. */
    String asmBegin;

    /** The assembly constants used in the procedure. */
    String asmConstants;

    /** The assembly variables used in the procedure. */
    String asmVariables;

    /** The assembly code for the zero page variables. */
    String asmZp;

    /** The assembly code to be executed at the end of the procedure. */
    String asmEnd;

    /** Indicates whether the procedure is called. */
    boolean called;

    /**
     * Constructs a new LinkProcedure instance with the specified name, library name, and export status.
     *
     * @param procedureName the name of the procedure
     * @param libraryName the name of the library containing the procedure
     * @param exported indicates whether the procedure is exported
     */
    public LinkProcedure(String procedureName, String libraryName, boolean exported) {
        this.linkProcedureName = procedureName;
        this.linkLibraryName = libraryName;
        this.exported = exported;
        ZPs = new LinkZeroPages();
        ZPSize = 0;
        allocatedLevel = -1;
        called = false;
    }

    /**
     * Checks if this procedure equals the specified procedure name and library name.
     *
     * @param linkProcedureName the name of the procedure to compare
     * @param linkLibraryName the name of the library to compare
     * @return true if the procedure name and library name match, false otherwise
     */
    public boolean equals(String linkProcedureName, String linkLibraryName) {
        if (this.linkProcedureName.equals(linkProcedureName)) {
            if (linkLibraryName == null) {
                return this.linkLibraryName == null;
            } else {
                return linkLibraryName.equals(this.linkLibraryName);
            }
        }
        return false;
    }

    /**
     * Checks if this procedure matches the specified procedure name and library name.
     *
     * @param linkProcedureName the name of the procedure to compare
     * @param linkLibraryName the name of the library to compare
     * @return true if the procedure matches the specified name and library, false otherwise
     */
    public boolean matches(String linkProcedureName, String linkLibraryName) {
        if (this.linkProcedureName.equals(linkProcedureName)) {
            if (isExported()) {
                return true;
            } else {
                if (linkLibraryName == null && this.linkLibraryName == null)
                    return true;
                return this.linkLibraryName != null && this.linkLibraryName.equals(linkLibraryName);
            }
        }
        return false;
    }

    /**
     * Adds a zero page variable to this procedure.
     *
     * @param label the label of the zero page variable
     * @param Zp the zero page variable to add
     */
    public void addZeroPage(String label, LinkZeroPage Zp) {
        ZPs.addLinkZeroPage(label, Zp);
    }

    /**
     * Updates a zero page variable for this procedure.
     *
     * @param linkZeroPageAddress the address of the zero page variable
     * @param linkZeroPageBytes the size in bytes of the zero page variable
     * @param linkZeroPageLabel the label of the zero page variable
     */
    public void updateZeroPage(int linkZeroPageAddress, int linkZeroPageBytes, String linkZeroPageLabel) {
        LinkZeroPage newZeroPage = new LinkZeroPage(linkZeroPageAddress, linkZeroPageBytes);
        addZeroPage(linkZeroPageLabel, newZeroPage);
    }

    /**
     * Sets the zero page parameters for this procedure.
     *
     * @param linkZPs the zero page parameters to set
     */
    public void setZPs(LinkZeroPages linkZPs) {
        ZPs = linkZPs;
    }

    /**
     * Gets a zero page variable by its label.
     *
     * @param label the label of the zero page variable
     * @return the zero page variable with the specified label
     */
    public LinkZeroPage getZp(String label) {
        return ZPs.getLinkZeroPage(label);
    }

    /**
     * Gets the zero page parameters for this procedure.
     *
     * @return the zero page parameters
     */
    public LinkZeroPages getZPs() {
        return ZPs;
    }

    /**
     * Sets the size of the zero page.
     *
     * @param ZPSize the size of the zero page to set
     */
    public void setZPSize(int ZPSize) {
        this.ZPSize = ZPSize;
    }

    /**
     * Gets the size of the zero page.
     *
     * @return the size of the zero page
     */
    public int getZPSize() {
        return ZPSize;
    }

    /**
     * Sets the assembly code to be executed at the beginning of the procedure.
     *
     * @param asmBegin the assembly code to set
     */
    public void setAsmBegin(String asmBegin) {
        this.asmBegin = asmBegin;
    }

    /**
     * Sets the assembly code for the zero page variables.
     *
     * @param asmZp the assembly code to set
     */
    public void setAsmZp(String asmZp) {
        this.asmZp = asmZp;
    }

    /**
     * Sets the assembly constants used in the procedure.
     *
     * @param asmConstants the assembly constants to set
     */
    public void setAsmConstants(String asmConstants) {
        this.asmConstants = asmConstants;
    }

    /**
     * Sets the assembly variables used in the procedure.
     *
     * @param asmVariables the assembly variables to set
     */
    public void setAsmVariables(String asmVariables) {
        this.asmVariables = asmVariables;
    }

    /**
     * Sets the assembly code to be executed at the end of the procedure.
     *
     * @param asmEnd the assembly code to set
     */
    public void setAsmEnd(String asmEnd) {
        this.asmEnd = asmEnd;
    }

    /**
     * Gets the assembly code to be executed at the beginning of the procedure.
     *
     * @return the assembly code to be executed at the beginning
     */
    public String getAsmBegin() {
        return asmBegin;
    }

    /**
     * Gets the assembly code for the zero page variables.
     *
     * @return the assembly code for the zero page variables
     */
    public String getAsmZp() {
        return asmZp;
    }

    /**
     * Gets the assembly constants used in the procedure.
     *
     * @return the assembly constants
     */
    public String getAsmConstants() {
        return asmConstants;
    }

    /**
     * Gets the assembly code to be executed at the end of the procedure.
     *
     * @return the assembly code to be executed at the end
     */
    public String getAsmEnd() {
        return asmEnd;
    }

    /**
     * Gets the assembly variables used in the procedure.
     *
     * @return the assembly variables
     */
    public String getAsmVariables() {
        return asmVariables;
    }

    /**
     * Gets the name of the procedure.
     *
     * @return the name of the procedure
     */
    public String getLinkProcedureName() {
        return linkProcedureName;
    }

    /**
     * Gets the name of the library containing the procedure.
     *
     * @return the name of the library containing the procedure
     */
    public String getLinkLibraryName() {
        return linkLibraryName;
    }

    /**
     * Gets the full name of the procedure including the library name.
     *
     * @return the full name of the procedure including the library name
     */
    public String getLinkProcedureLibraryName() {
        return ((linkLibraryName == null) ? "" : linkLibraryName + ".") + linkProcedureName;
    }

    /**
     * Sets whether the procedure is called.
     *
     * @param called true if the procedure is called, false otherwise
     */
    public void setCalled(boolean called) {
        this.called = called;
    }

    /**
     * Checks whether the procedure is called.
     *
     * @return true if the procedure is called, false otherwise
     */
    public boolean isCalled() {
        return called;
    }

    /**
     * Checks whether the procedure has an allocated level.
     *
     * @return true if the procedure has an allocated level, false otherwise
     */
    public boolean isAllocatedLevel() {
        return allocatedLevel != -1;
    }

    /**
     * Gets the allocated level of the procedure.
     *
     * @return the allocated level of the procedure
     */
    public int getAllocatedLevel() {
        return allocatedLevel;
    }

    /**
     * Sets the allocated level of the procedure.
     *
     * @param allocatedLevel the allocated level to set
     */
    public void setAllocatedLevel(int allocatedLevel) {
        this.allocatedLevel = allocatedLevel;
    }

    /**
     * Checks whether the procedure is exported.
     *
     * @return true if the procedure is exported, false otherwise
     */
    public boolean isExported() {
        return exported;
    }

    /**
     * Returns a string representation of the link procedure.
     *
     * @return the full name of the procedure including the library name and zero page information
     */
    @Override
    public String toString() {
        return (linkLibraryName != null ? (linkLibraryName + ".") : "") + linkProcedureName +
                " " +
                getZPs().toString();
    }
}
