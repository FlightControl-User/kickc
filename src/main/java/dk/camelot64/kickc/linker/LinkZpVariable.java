package dk.camelot64.kickc.linker;

/**
 * Represents a zero-page memory allocation for the linker.
 * This class manages the zero-page memory addresses and their sizes.
 */
public class LinkZpVariable {

    /** The label of the variable */
    private String label;

    /** The library of the variable */
    private LinkLibrary linkLibrary;

    /** The starting address of the zero-page memory allocation. */
    private Integer address;

    /** The number of bytes allocated in the zero-page memory. */
    private final Integer size;

    /** Indicates if the address is hardcoded */
    private final boolean hardcoded;

    /**
     * Constructs a new LinkZeroPage instance with the specified zero-page address and size in bytes
     * and registering if the address is hardcoded.
     *
     * @param address the starting address of the zero-page memory allocation
     * @param size the number of bytes allocated in the zero-page memory
     * @param hardcoded indicates if the address is hardcoded.
     */
    public LinkZpVariable(LinkLibrary linkLibrary, String label, Integer address, Integer size, boolean hardcoded) {
        this.linkLibrary = linkLibrary;
        this.label = label;
        this.address = address;
        this.size = size;
        this.hardcoded = hardcoded;
    }

    /**
     * Gets the starting address of the zero-page memory allocation.
     *
     * @return the starting address of the zero-page memory allocation
     */
    public Integer getAddress() {
        return address;
    }

    /**
     * Sets the starting address of the zero-page memory allocation.
     *
     * @param address the starting address of the zero-page memory allocation to set
     */
    public void setAddress(Integer address) {
        this.address = address;
    }

    /**
     * Gets the number of bytes allocated in the zero-page memory.
     *
     * @return the number of bytes allocated in the zero-page memory
     */
    public Integer getSize() {
        return size;
    }

    /**
     * Evaluates whether the address is hardcoded.
     *
     * @return true if hardcoded.
     */
    public boolean isHardcoded() {
        return hardcoded;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public LinkLibrary getLinkLibrary() {
        return linkLibrary;
    }

    public void setLinkLibrary(LinkLibrary linkLibrary) {
        this.linkLibrary = linkLibrary;
    }

    public String getFullLabel() {
        return ((linkLibrary == null) ? "" : linkLibrary.getLibraryName() + ".") + label;
    }

    /**
     * Returns a string representation of the zero-page memory allocation.
     *
     * @return the starting address of the zero-page memory allocation as a string
     */
    @Override
    public String toString() {
        return address.toString();
    }
}
