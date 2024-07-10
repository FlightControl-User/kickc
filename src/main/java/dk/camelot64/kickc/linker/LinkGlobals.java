package dk.camelot64.kickc.linker;

import dk.camelot64.kickc.model.Program;

/**
 * Represents the global variables and settings for the linker.
 * This class is used to manage and access global configurations and settings during the linking process.
 */
public class LinkGlobals extends LinkBase {

    /** The zero-page variables for the linker. */
    LinkZpVariables linkZpVariables;

    /** The size of the zero-page. */
    private int zpSize;

    /** Assembly code to be executed at the beginning of the linking process. */
    private String asmBegin;

    /** Assembly constants used in the linking process. */
    private String asmConstants;

    /** Assembly variables used in the linking process. */
    private String asmVariables;

    /** Assembly code to be executed at the end of the linking process. */
    private String asmEnd;

    /**
     * Constructs a new LinkGlobals instance with the specified program.
     *
     * @param program the program being linked
     */
    public LinkGlobals(Program program) {
        super(program);
        this.linkZpVariables = new LinkZpVariables();
    }

    /**
     * Adds a zero-page variable to the global variables.
     *
     * @param globalLabel the label for the zero-page variable
     * @param Zp the zero-page variable to add
     */
    public void addZpVariable(String globalLabel, LinkZpVariable Zp) {
        linkZpVariables.addLinkZpVariable(globalLabel, Zp);
    }

    /**
     * Gets a zero-page variable by its label.
     *
     * @param globalLabel the label of the zero-page variable
     * @return the zero-page variable
     */
    public LinkZpVariable getZpVariable(String globalLabel) {
        return linkZpVariables.getLinkZpVariable(globalLabel);
    }

    /**
     * Gets all zero-page variables.
     *
     * @return the zero-page variables
     */
    public LinkZpVariables getLinkZpVariables() {
        return linkZpVariables;
    }

    /**
     * Sets the zero-page variables.
     *
     * @param linkZpVariables the zero-page variables to set
     */
    public void setLinkZpVariables(LinkZpVariables linkZpVariables) {
        this.linkZpVariables = linkZpVariables;
    }

    /**
     * Gets the size of the zero-page.
     *
     * @return the size of the zero-page
     */
    public int getZpSize() {
        return zpSize;
    }

    /**
     * Sets the size of the zero-page.
     *
     * @param zpSize the size to set
     */
    public void setZpSize(int zpSize) {
        this.zpSize = zpSize;
    }

/**
 * Sets the assembly code to be executed at the beginning of the linking process.
 *
 * @param asmBegin the assembly code to set
 */
public void setAsmBegin(String asmBegin) {
    this.asmBegin = asmBegin;
}

    /**
     * Sets the assembly code to be executed at the end of the linking process.
     *
     * @param asmEnd the assembly code to set
     */
    public void setAsmEnd(String asmEnd) {
        this.asmEnd = asmEnd;
    }

    /**
     * Sets the assembly constants used in the linking process.
     *
     * @param asmConstants the assembly constants to set
     */
    public void setAsmConstants(String asmConstants) {
        this.asmConstants = asmConstants;
    }

    /**
     * Sets the assembly variables used in the linking process.
     *
     * @param asmVariables the assembly variables to set
     */
    public void setAsmVariables(String asmVariables) {
        this.asmVariables = asmVariables;
    }

    /**
     * Gets the assembly code to be executed at the beginning of the linking process.
     *
     * @return the assembly code to be executed at the beginning
     */
    public String getAsmBegin() {
        return asmBegin;
    }

    /**
     * Gets the assembly constants used in the linking process.
     *
     * @return the assembly constants
     */
    public String getAsmConstants() {
        return asmConstants;
    }

    /**
     * Gets the assembly variables used in the linking process.
     *
     * @return the assembly variables
     */
    public String getAsmVariables() {
        return asmVariables;
    }

    /**
     * Gets the assembly code to be executed at the end of the linking process.
     *
     * @return the assembly code to be executed at the end
     */
    public String getAsmEnd() {
        return asmEnd;
    }
}

