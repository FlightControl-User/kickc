package dk.camelot64.kickc.model.linker;

/**
 * Represents the upstart assembly code for the linker.
 * This class manages the upstart assembly code used during the linking process.
 */
public class LinkUpstart {

    /** The upstart assembly code. */
    private String asmUpstart;

    /**
     * Constructs a new LinkUpstart instance with the specified upstart assembly code.
     *
     * @param asmUpstart the upstart assembly code
     */
    public LinkUpstart(String asmUpstart) {
        this.asmUpstart = asmUpstart;
    }

    /**
     * Gets the upstart assembly code.
     *
     * @return the upstart assembly code
     */
    public String getUpstartAsm() {
        return asmUpstart;
    }

    /**
     * Sets the upstart assembly code.
     *
     * @param asmUpstart the upstart assembly code to set
     */
    public void setAsmUpstart(String asmUpstart) {
        this.asmUpstart = asmUpstart;
    }
}
